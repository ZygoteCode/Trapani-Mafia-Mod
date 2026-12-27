package it.trapanimafia.quotidiano.tempo;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.realestate.Pagine;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.OurPlaces;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who looks after somebody old at home (phase 32 [AD-6]): in one house in three of those where somebody is past eighty-two and alone. In the morning they go out together, slowly, as far as a bench; on Sunday mornings who works is free,
 * and meets the others at the Villa. Most have a contract; to who has only a promise one may say where it is done, and three days later they have one. And one morning they ask whether the player would stay in their place. Where they are
 * from is never said, because it has nothing to do with it. Server thread, but for what is pure.
 */
final class Assistenti implements DialogueOptions.Provider {
	/** Who is looked after, and by whom. */
	record Coppia(UUID anziano, UUID chi) {
	}

	static final String KIND = "mattinata", T = "trapani_mafia.assistente.";
	static final int ETA = 82, OGNI = 9;
	static final long PAGA = 3_600;
	private static final int VILLA_X = 248, VILLA_Z = 41;
	private static final Oggi SOSTITUITO = new Oggi("assistente_mattina");
	private static DelMondo<Map<String, Long>> contratti;
	private static Census of;
	private static int size = -1;
	private static List<Coppia> coppie = List.of();
	private static final Map<UUID, Coppia> PER = new HashMap<>();
	private static final Map<UUID, Mattinata> IN_CORSO = new HashMap<>();
	private static final Map<UUID, UUID> DA_CHI = new HashMap<>();

	private Assistenti() {
	}

	static void clear() {
		of = null;
		size = -1;
		coppie = List.of();
		PER.clear();
		IN_CORSO.clear();
		DA_CHI.clear();
	}

	static void register() {
		contratti = new DelMondo<>("quotidiano_contratti_casa", Codec.unboundedMap(Codec.STRING, Codec.LONG), Map.of());
		DialogueOptions.register(new Assistenti());
		Programme.register(Assistenti::compito);
		Pagine.register(KIND, new Pagine.Libro() {
			@Override
			public Pagina pagina(ServerPlayer p, String about) {
				Mattinata m = IN_CORSO.get(p.getUUID());
				Resident r = m == null ? null : ResidentsFeature.resident(DA_CHI.get(p.getUUID()));
				return r == null ? null : m.pagina(r.identity().firstName());
			}

			@Override
			public void tasto(ServerPlayer p, String about, String action) {
				Mattinata m = IN_CORSO.get(p.getUUID());
				if (m != null && action.matches("[0-2]")) {
					m.sceglie(Integer.parseInt(action));
					if (m.finita()) {
						finisce(p, m);
					}
				}
			}
		});
	}

	/** The pairs of a town: always the same for the same people. Pure. */
	static List<Coppia> coppie(Census c) {
		Map<Integer, Integer> people = new HashMap<>();
		c.residents().stream().filter(r -> r.alive).forEach(r -> people.merge(r.home().household(), 1, Integer::sum));
		List<Resident> free = new ArrayList<>(c.residents().stream().filter(r -> r.alive && r.faction.isEmpty() && (r.profession() == Profession.CASALINGO || r.profession() == Profession.DISOCCUPATO) && r.identity().age() >= 28 && r.identity().age() <= 62)
				.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() * 17))).toList());
		List<Coppia> out = new ArrayList<>();
		for (Resident old : c.residents()) {
			if (!old.alive || old.identity().age() < ETA || !old.faction.isEmpty() || people.getOrDefault(old.home().household(), 0) != 1 || Math.floorMod(CityHash.mix(old.id().getMostSignificantBits() * 13), 3L) != 0) {
				continue;
			}
			for (int k = 0; k < free.size(); k++) {
				Resident r = free.get(k);
				if (Math.hypot(r.home().doorX() - old.home().doorX(), r.home().doorZ() - old.home().doorZ()) < 2_500) {
					out.add(new Coppia(old.id(), r.id()));
					free.remove(k);
					break;
				}
			}
		}
		return List.copyOf(out);
	}

	private static void legge() {
		Census c = ResidentsFeature.census();
		if (c == null || c == of && c.changes() == size) {
			return;
		}
		of = c;
		size = c.changes();
		coppie = coppie(c);
		PER.clear();
		for (Coppia k : coppie) {
			PER.put(k.chi, k);
			PER.put(k.anziano, k);
		}
	}

	/** Whether they go out in the morning: a dry day, not too hot, no wind that pushes. Pure. */
	static boolean passeggiata(long day) {
		return CityCalendar.weekday(day) != 6 && !Allerte.di(day).almeno(Livello.GIALLA) && Allerte.piove(day, 10.5) == 0 && it.trapanimafia.core.CityWeather.of(day) != it.trapanimafia.core.CityWeather.Wind.MAESTRALE;
	}

	private static Programme.Duty compito(Resident r, long day, double hour) {
		if (hour < 8.4 || hour >= 19) {
			return null;
		}
		legge();
		Coppia k = PER.get(r.id());
		if (k == null) {
			return null;
		}
		Resident old = r.id().equals(k.anziano) ? r : of.get(k.anziano);
		boolean works = r.id().equals(k.chi);
		if (works && CityCalendar.weekday(day) == 6) { // their own morning
			return hour >= 10 && hour < 12.6 ? new Programme.Duty(Activity.PASSEGGIATA, VILLA_X, VILLA_Z) : null;
		}
		if (hour >= 10 && hour < 11.4 && passeggiata(day)) {
			PlaceBook.Place to = PlaceBook.get() == null ? null : PlaceBook.nearest(PlaceBook.get().strollSpots, old.home().doorX(), old.home().doorZ());
			return to == null || Math.hypot(to.x() - old.home().doorX(), to.z() - old.home().doorZ()) > 900 ? null : new Programme.Duty(Activity.PASSEGGIATA, to.x(), to.z());
		}
		return works && CityCalendar.weekday(day) < 6 && (hour < 13 || hour >= 16) ? new Programme.Duty(Activity.HOME, old.home().doorX(), old.home().doorZ()) : null;
	}

	/** Whether somebody has a contract: four in five have had one from the beginning, the others when somebody has told them where. */
	private static boolean contratto(MinecraftServer server, UUID who, long day) {
		return Math.floorMod(CityHash.mix(who.getLeastSignificantBits() * 41), 5L) != 0 || contratti.di(server).getOrDefault(who.toString(), Long.MAX_VALUE) <= day;
	}

	/** Once in a while: whose contract is there tells it. */
	static void tick(MinecraftServer server, long day) {
		for (Map.Entry<String, Long> e : Map.copyOf(contratti.di(server)).entrySet()) {
			if (e.getValue() == day && DETTI.add(e.getKey() + day)) {
				Resident r = ResidentsFeature.resident(UUID.fromString(e.getKey()));
				for (ServerPlayer p : r == null ? List.<ServerPlayer>of() : server.getPlayerList().getPlayers()) {
					if (r.relationOrNull(p.getUUID()) != null) {
						PhoneService.notify(p, Component.literal(r.identity().firstName()), e.getKey(), Component.translatable(T + "sms.contratto"));
						Vita.affetto(p, r, 8);
					}
				}
			}
		}
	}

	private static final Set<String> DETTI = new HashSet<>();

	private static void finisce(ServerPlayer p, Mattinata m) {
		IN_CORSO.remove(p.getUUID());
		Resident r = ResidentsFeature.resident(DA_CHI.remove(p.getUUID()));
		Pagine.chiudi(p);
		EconomyService.earn(p, PAGA, true, "trapani_mafia.ledger.assistenza", r == null ? "" : r.fullName());
		Vita.affetto(p, r, 2 + 3 * m.giuste());
		Vita.scrive(p, ChatFormatting.GREEN, m.giuste() >= Mattinata.PASSI - 1 ? "assistente.fine.bene" : "assistente.fine.cosi", Money.format(PAGA));
	}

	// ------------------------------------------------------------------ a word with them

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		legge();
		Coppia k = PER.get(r.id());
		if (k == null || !k.chi.equals(r.id())) {
			return;
		}
		long day = Vita.giorno(p);
		out.add(new DialogueOptions.Option("assistente/lavoro", Component.translatable(T + "opzione.lavoro"), 30));
		out.add(new DialogueOptions.Option("assistente/contratto", Component.translatable(T + "opzione.contratto"), 31));
		if (day - SOSTITUITO.getOrDefault(p.getUUID(), Long.MIN_VALUE / 2) >= OGNI && CityCalendar.weekday(day) < 6 && Vita.ora(p) >= 8.4 && Vita.ora(p) < 12) {
			out.add(new DialogueOptions.Option("assistente/sto_io", Component.translatable(T + "opzione.sto_io", Money.format(PAGA)), 32));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Coppia k = id.startsWith("assistente/") ? PER.get(r.id()) : null;
		if (k == null) {
			return null;
		}
		long day = Vita.giorno(p);
		MinecraftServer server = p.level().getServer();
		switch (id.substring(11)) {
			case "lavoro" -> {
				return DialogueOptions.Reply.of(Spoken.key(T + "lavoro." + Math.floorMod(r.id().getMostSignificantBits(), 4L), of.get(k.anziano).identity().firstName()));
			}
			case "contratto" -> {
				if (contratto(server, r.id(), day)) {
					return DialogueOptions.Reply.of(Spoken.key(T + "contratto.si"));
				}
				if (contratti.di(server).containsKey(r.id().toString())) {
					return DialogueOptions.Reply.of(Spoken.key(T + "contratto.arriva"));
				}
				Map<String, Long> all = new HashMap<>(contratti.di(server));
				all.put(r.id().toString(), day + 3);
				contratti.salva(server, Map.copyOf(all));
				r.relation(p.getUUID()).changeAffinity(3);
				ResidentsFeature.markDirty();
				return DialogueOptions.Reply.of(Spoken.key(T + "contratto.no", OurPlaces.CAF));
			}
			case "sto_io" -> {
				SOSTITUITO.put(p.getUUID(), day);
				IN_CORSO.put(p.getUUID(), new Mattinata(CityHash.mix(k.anziano.getLeastSignificantBits() ^ day)));
				DA_CHI.put(p.getUUID(), k.anziano);
				Pagine.mostra(p, KIND + ":");
				return new DialogueOptions.Reply(Spoken.key(T + "sto_io", of.get(k.anziano).identity().firstName()), true);
			}
			default -> {
				return null;
			}
		}
	}
}
