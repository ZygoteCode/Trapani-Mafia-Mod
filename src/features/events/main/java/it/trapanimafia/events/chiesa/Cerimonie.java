package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Messe;
import it.trapanimafia.world.guide.Messe.Tipo;
import it.trapanimafia.world.guide.Orari;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The great days of the families of the city (phase 23 [CC-8, CC-9, CC-10, CC-11]): a wedding on a Saturday, the first communions, the confirmations, a baptism. People of the census, in the clothes
 * of the day; inside while the rite lasts, of which nothing is shown, and then all before the church with the petals. Whoever is a friend is invited by telephone two days before, and may bring an
 * envelope; nobody asks for it.
 */
public final class Cerimonie implements DialogueOptions.Provider {
	/** One of them: where, what, who it is for (the bride first), who comes. */
	public record Festa(Chiesa chiesa, Messe.Cerimonia che, List<UUID> festeggiati, List<UUID> invitati) {
		boolean dentro(double hour) {
			return hour >= che.ora() && hour < che.fine();
		}

		/** Outside, before and after. */
		boolean fuori(double hour) {
			return hour >= che.ora() - 0.35 && hour < che.ora() || hour >= che.fine() && hour < che.fine() + 0.8;
		}
	}

	/** The envelopes one may bring, in cents, and how much they are liked: less than one thinks. */
	static final long[] BUSTE = {3_000, 6_000, 12_000};
	static final int[] GRADITE = {6, 9, 12};
	private static final double RAGGIO = 900;
	/** How many weddings, communions and the rest are followed in a day in the whole city. */
	private static final int AL_GIORNO = 8;

	private static long day = Long.MIN_VALUE;
	private static List<Festa> oggi = List.of();
	private static final Map<UUID, Festa> DI = new HashMap<>();
	private static final Set<String> INVITATI = new HashSet<>();

	private Cerimonie() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
			day = Long.MIN_VALUE;
			oggi = List.of();
			DI.clear();
			INVITATI.clear();
		});
		Programme.register(Cerimonie::duty);
		DialogueOptions.register(new Cerimonie());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 13) {
				tick(level);
			}
		});
	}

	// ------------------------------------------------------------------ who marries whom

	private static Resident primo(Census people, Chiesa c, long day, int salt, Predicate<Resident> fit) {
		Resident best = null;
		long least = Long.MAX_VALUE;
		for (Resident r : people.residents()) {
			if (!r.alive || Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()) > RAGGIO || !fit.test(r) || people.roles().containsValue(r.id())) {
				continue;
			}
			long roll = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 7_919L ^ salt * 104_729L) >>> 1;
			if (roll < least) {
				least = roll;
				best = r;
			}
		}
		return best;
	}

	private static volatile long nozzeDi = Long.MIN_VALUE;
	private static volatile boolean nozze;

	/** Whether somebody marries in the city on a day: worked out once for the day. */
	public static boolean nozze(long day) {
		CityRepository.Loaded city = CityRepository.get();
		Census people = it.trapanimafia.residents.ResidentsFeature.census();
		if (nozzeDi != day && city != null && people != null) {
			nozze = di(people, city, day).stream().anyMatch(f -> f.che().tipo() == Messe.Tipo.MATRIMONIO);
			nozzeDi = day;
		}
		return nozzeDi == day && nozze;
	}

	/** The feasts of a day in the city: always the same for the same people and the same day. */
	public static List<Festa> di(Census people, CityRepository.Loaded city, long day) {
		List<Festa> out = new ArrayList<>();
		Set<UUID> busy = new HashSet<>();
		List<Poi> churches = city.data().pois().stream().filter(p -> p.kind() == PoiKind.PLACE_OF_WORSHIP).sorted(Comparator.comparingLong(p -> CityHash.mix(p.osmRef() ^ day))).toList();
		for (Poi p : churches) {
			Chiesa c = Parrocchie.di(city, p);
			Messe.Cerimonia what = Messe.cerimonia(c.comunita(), c.ref(), day);
			if (what == null || out.size() >= AL_GIORNO) {
				continue;
			}
			List<UUID> whose = new ArrayList<>();
			switch (what.tipo()) {
				case MATRIMONIO -> {
					Resident bride = primo(people, c, day, 1, r -> r.identity().female() && r.identity().age() >= 23 && r.identity().age() <= 42 && r.family().spouse() == null && r.faction.isEmpty() && !busy.contains(r.id()));
					Resident groom = bride == null ? null : primo(people, c, day, 2, r -> !r.identity().female() && Math.abs(r.identity().age() - bride.identity().age()) <= 9 && r.identity().age() >= 23 && r.family().spouse() == null && r.faction.isEmpty()
							&& !busy.contains(r.id()) && !bride.family().isRelative(r.id()) && !r.identity().lastName().equals(bride.identity().lastName()) && r.profession() != it.trapanimafia.residents.model.Profession.PRETE);
					if (groom != null) {
						whose.add(bride.id());
						whose.add(groom.id());
					}
				}
				case COMUNIONE, CRESIMA -> {
					int from = what.tipo() == Tipo.COMUNIONE ? 8 : 13, to = what.tipo() == Tipo.COMUNIONE ? 11 : 16;
					people.residents().stream().filter(r -> r.alive && r.identity().age() >= from && r.identity().age() <= to && !busy.contains(r.id()) && Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()) < RAGGIO)
							.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day))).limit(10).forEach(r -> whose.add(r.id()));
				}
				default -> {
					Resident mother = primo(people, c, day, 3, r -> r.identity().female() && r.identity().age() >= 22 && r.identity().age() <= 42 && r.family().spouse() != null && !busy.contains(r.id()));
					if (mother != null) {
						whose.add(mother.id());
						whose.add(mother.family().spouse());
					}
				}
			}
			if (whose.isEmpty()) {
				continue;
			}
			// the families, then the friends of the neighbourhood
			Set<UUID> guests = new java.util.LinkedHashSet<>();
			for (UUID id : whose) {
				Resident r = people.get(id);
				if (r != null) {
					guests.addAll(r.family().parents());
					guests.addAll(r.family().children());
					guests.addAll(r.family().friends());
				}
			}
			guests.removeAll(whose);
			// where few live, or many are already at another feast, they come from farther off too
			for (double about : new double[] {RAGGIO, 3 * RAGGIO}) {
				int most = about > RAGGIO ? 12 : 22;
				people.residents().stream().filter(r -> r.alive && r.identity().age() >= 6 && !whose.contains(r.id()) && !busy.contains(r.id()) && !guests.contains(r.id()) && Math.hypot(r.home().doorX() - c.x(), r.home().doorZ() - c.z()) < about)
						.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getMostSignificantBits() ^ day * 31 ^ c.ref()))).limit(Math.max(0, most - guests.size())).forEach(r -> guests.add(r.id()));
			}
			busy.addAll(whose);
			busy.addAll(guests);
			out.add(new Festa(c, what, List.copyOf(whose), List.copyOf(guests)));
		}
		return List.copyOf(out);
	}

	/** The weddings of today, for who goes behind them afterwards (phase 32 [AD-50]). */
	public static List<Festa> matrimoni(long d) {
		return oggi(d).stream().filter(f -> f.che.tipo() == Tipo.MATRIMONIO).toList();
	}

	private static synchronized List<Festa> oggi(long d) {
		if (d != day) {
			Census people = ResidentsFeature.census();
			CityRepository.Loaded city = CityRepository.get();
			if (people == null || city == null) {
				return List.of();
			}
			day = d;
			oggi = di(people, city, d);
			DI.clear();
			for (Festa f : oggi) {
				f.festeggiati.forEach(id -> DI.put(id, f));
				f.invitati.forEach(id -> DI.putIfAbsent(id, f));
			}
		}
		return oggi;
	}

	// ------------------------------------------------------------------ what each does

	/** Where somebody is while it lasts: inside; before and after, round the couple in the churchyard. */
	private static Programme.Duty duty(Resident r, long d, double hour) {
		oggi(d);
		Festa f = DI.get(r.id());
		if (f == null) {
			return null;
		}
		if (f.dentro(hour)) {
			return new Programme.Duty(Activity.CHURCH, f.chiesa.x(), f.chiesa.z());
		}
		if (!f.fuori(hour)) {
			return null;
		}
		int[] at = posto(f, r.id(), hour >= f.che.fine());
		return new Programme.Duty(Activity.CHURCH, at[0], at[1]);
	}

	/** The place of each before the church: those the feast is for in the middle, the others in a half circle before them. */
	public static int[] posto(Festa f, UUID who, boolean after) {
		int[] s = f.chiesa.sagrato();
		int way = f.chiesa.verso(), dx = way == 1 ? 1 : way == 3 ? -1 : 0, dz = way == 2 ? 1 : way == 0 ? -1 : 0;
		int mine = f.festeggiati.indexOf(who);
		if (mine >= 0) {
			int n = f.festeggiati.size(), along = mine - n / 2 + (n % 2 == 0 && mine >= n / 2 ? 1 : 0);
			return new int[] {s[0] + dx + (dz == 0 ? 0 : along), s[1] + dz + (dx == 0 ? 0 : along)};
		}
		int k = Math.max(0, f.invitati.indexOf(who)), row = k % 2;
		double turn = -1.25 + 2.5 * (k / 2 + 0.5 * row) / Math.max(1, (f.invitati.size() + 1) / 2), far = (after ? 4 : 5) + row * 1.6;
		double base = Math.atan2(dz, dx);
		turn += turn < 0 ? -0.6 : 0.6; // the middle is left free: one has to see them
		return new int[] {(int) Math.round(s[0] + dx + Math.cos(base + turn) * far), (int) Math.round(s[1] + dz + Math.sin(base + turn) * far)};
	}

	/** What somebody wears that day, or null for their own clothes. */
	public static Abito abito(Festa f, Resident r) {
		int mine = f.festeggiati.indexOf(r.id());
		return mine < 0 ? null : f.che.tipo() == Tipo.MATRIMONIO ? mine == 0 ? Abito.SPOSA : Abito.SPOSO : f.che.tipo() == Tipo.COMUNIONE ? Abito.COMUNICANDO : null;
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), d = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		for (Festa f : oggi(d)) {
			boolean about = hour >= f.che.ora() - 0.5 && hour < f.che.fine() + 0.9;
			if (!about || city.players().stream().noneMatch(p -> Math.hypot(p.getX() - f.chiesa.x(), p.getZ() - f.chiesa.z()) < 120)) {
				continue;
			}
			for (UUID id : f.festeggiati) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				Abito dress = e == null || e.resident() == null ? null : abito(f, e.resident());
				if (dress != null) {
					CitizenAccessories.part(e, dress, dress == Abito.SPOSA ? Accessorio.VELO_SPOSA : null, dress == Abito.SPOSA ? Accessorio.BOUQUET : null, null, null);
				}
			}
			if (hour >= f.che.fine() && hour < f.che.fine() + 0.45) {
				petali(city, f);
			}
		}
		if (hour >= 10 && hour < 20) {
			inviti(city, d);
		}
	}

	/** The petals and the clapping when they come out. */
	private static void petali(ServerLevel city, Festa f) {
		int[] s = f.chiesa.sagrato();
		double y = CityTerrain.streetStandY(s[0], s[1]) + 2.6;
		if (f.che.tipo() == Tipo.MATRIMONIO) {
			city.sendParticles(ParticleTypes.CHERRY_LEAVES, s[0] + 0.5, y, s[1] + 0.5, 14, 1.8, 0.5, 1.8, 0.02);
		}
		if (!f.invitati.isEmpty()) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(f.invitati.get(city.getRandom().nextInt(f.invitati.size())));
			if (e != null) {
				e.gesture(city.getRandom().nextInt(3) == 0 ? Gesto.SALUTA : Gesto.CHIACCHIERA);
			}
		}
	}

	private static void inviti(ServerLevel city, long d) {
		Census people = ResidentsFeature.census();
		CityRepository.Loaded data = CityRepository.get();
		if (people == null || data == null || INVITATI.contains("giorno/" + (d + 2))) {
			return;
		}
		INVITATI.add("giorno/" + (d + 2));
		for (Festa f : di(people, data, d + 2)) {
			for (ServerPlayer p : city.players()) {
				boolean friend = f.festeggiati.stream().map(people::get).filter(java.util.Objects::nonNull).map(r -> r.relationOrNull(p.getUUID())).anyMatch(rel -> rel != null && rel.affinity >= 15);
				boolean near = Math.hypot(p.getX() - f.chiesa.x(), p.getZ() - f.chiesa.z()) < 350 && f.che.tipo() == Tipo.MATRIMONIO;
				if (!friend && !near) {
					continue;
				}
				Resident first = people.get(f.festeggiati.getFirst()), second = f.festeggiati.size() > 1 ? people.get(f.festeggiati.get(1)) : null;
				String name = first == null ? "" : first.identity().firstName(), other = second == null ? "" : second.identity().firstName();
				PhoneService.notify(p, Component.literal(name), "invito", Component.translatable("trapani_mafia.cerimonia.invito." + f.che.tipo().key(), name, other,
						f.chiesa.nome().isEmpty() ? Component.translatable("trapani_mafia.messa.chiesa") : Component.literal(f.chiesa.nome()), Orari.clock(f.che.ora()), f.chiesa.sagrato()[0], f.chiesa.sagrato()[1]));
				if (friend) {
					Segreteria.chiede(p, f, first);
				}
				it.trapanimafia.phone.Agenda.segna(p, d + 2, f.che.ora(), "trapani_mafia.agenda.cerimonia." + f.che.tipo().key(), name, other, f.chiesa.nome().isEmpty() ? "trapani_mafia.messa.chiesa" : f.chiesa.nome());
			}
		}
	}

	// ------------------------------------------------------------------ the envelope

	private static Festa sua(CittadinoEntity npc, Resident r, double hour) {
		Festa f = DI.get(r.id());
		return f != null && f.festeggiati.contains(r.id()) && hour >= f.che.ora() - 0.4 && hour < f.che.fine() + 0.9 ? f : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long clock = npc.level().getOverworldClockTime();
		if (sua(npc, r, CityCalendar.hour(clock)) == null || r.relation(p.getUUID()).memories.contains("auguri:" + CityCalendar.day(clock))) {
			return;
		}
		if (Segreteria.puo(p, sua(npc, r, CityCalendar.hour(clock)), r)) {
			out.add(new DialogueOptions.Option("auguri:padrino", Component.translatable("trapani_mafia.cerimonia.padrino"), 0));
		}
		out.add(new DialogueOptions.Option("auguri:-1", Component.translatable("trapani_mafia.cerimonia.auguri"), 1));
		for (int k = 0; k < BUSTE.length; k++) {
			out.add(new DialogueOptions.Option("auguri:" + k, Component.translatable("trapani_mafia.cerimonia.busta", Money.format(BUSTE[k])), 2 + k));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("auguri:")) {
			return null;
		}
		long clock = npc.level().getOverworldClockTime();
		if (id.equals("auguri:padrino")) {
			Festa own = sua(npc, r, CityCalendar.hour(clock));
			if (own == null || !Segreteria.puo(p, own, r)) {
				return null;
			}
			Segreteria.sta(p, own);
			npc.gesture(Gesto.STRETTA_DI_MANO);
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "compare_grazie", null).orElse(null));
		}
		int k = id.equals("auguri:-1") ? -1 : id.charAt(7) - '0';
		Resident.Relation rel = r.relation(p.getUUID());
		Festa f = sua(npc, r, CityCalendar.hour(clock));
		if (f == null || k >= BUSTE.length || rel.memories.contains("auguri:" + CityCalendar.day(clock))) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "thanks", Map.of()).orElse(null));
		}
		if (k >= 0 && !EconomyService.pay(p, BUSTE[k], "trapani_mafia.ledger.busta", r.fullName())) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "auguri_bastano", Map.of()).orElse(null));
		}
		for (UUID one : f.festeggiati) { // it is for all of them
			Resident who = ResidentsFeature.resident(one);
			if (who != null) {
				who.relation(p.getUUID()).remember("auguri:" + CityCalendar.day(clock));
				who.relation(p.getUUID()).changeAffinity(k < 0 ? 4 : GRADITE[k]);
			}
		}
		ResidentsFeature.markDirty();
		npc.gesture(Gesto.STRETTA_DI_MANO);
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, f.che.tipo() == Tipo.MATRIMONIO ? "auguri_sposi" : "auguri_festa", Map.of()).orElse(null));
	}
}
