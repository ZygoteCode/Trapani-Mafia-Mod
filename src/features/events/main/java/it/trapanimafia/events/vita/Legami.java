package it.trapanimafia.events.vita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.core.Riparo;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.dialogue.Voci;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The ties between the citizens, that change (leftover of the second phase [NC-28]): who goes to the same bar or works in the same place makes friends, who lives far off is forgotten; and two
 * neighbours stop speaking to each other, for a washing that drips or a ladder that never came back. When they meet they turn the other way. It passes by itself after some days; or somebody listens
 * to the one and to the other, and brings them to the bar: a handshake, a coffee, and it was nothing.
 */
public final class Legami implements DialogueOptions.Provider {
	/** The reasons for not speaking (the texts of trapani_mafia.lite.*), and those that need two friends: the cards, the recipe, the ladder. */
	static final int MOTIVI = 10;
	private static final Set<Integer> FRA_AMICI = Set.of(3, 4, 7);
	/** How many quarrels at a time in the whole town, how long they last in days, how near neighbours are. */
	static final int INSIEME = 14, DURA = 4, FINO = 12;
	static final double VICINI = 45;
	/** When the two meet at the bar to make peace. */
	static final double PACE_DALLE = 18.3, PACE = 18.7, PACE_ALLE = 19.3;
	/** How many friends one has at the most. */
	static final int AMICI = 6;

	/**
	 * Two who do not speak to each other.
	 *
	 * @param fine      the day it is over by itself
	 * @param sentito   which player has heard whom, and who has said yes: "a|player", "b|player", "sia|player", "sib|player"
	 * @param pace      the day they meet at the bar to make peace, or -1
	 * @param paciere   who has brought them together, or empty
	 */
	public record Lite(UUID a, UUID b, int motivo, long giorno, long fine, List<String> sentito, long pace, String paciere) {
		static final Codec<Lite> CODEC = RecordCodecBuilder.create(i -> i.group(UUIDUtil.CODEC.fieldOf("a").forGetter(Lite::a), UUIDUtil.CODEC.fieldOf("b").forGetter(Lite::b),
				Codec.INT.fieldOf("motivo").forGetter(Lite::motivo), Codec.LONG.fieldOf("giorno").forGetter(Lite::giorno), Codec.LONG.fieldOf("fine").forGetter(Lite::fine),
				Codec.STRING.listOf().optionalFieldOf("sentito", List.of()).forGetter(Lite::sentito), Codec.LONG.optionalFieldOf("pace", -1L).forGetter(Lite::pace),
				Codec.STRING.optionalFieldOf("paciere", "").forGetter(Lite::paciere)).apply(i, Lite::new));

		boolean di(UUID who) {
			return a.equals(who) || b.equals(who);
		}

		UUID altro(UUID who) {
			return a.equals(who) ? b : a;
		}

		String lato(UUID who) {
			return a.equals(who) ? "a" : "b";
		}

		Lite segna(String what) {
			List<String> all = new ArrayList<>(sentito);
			all.add(what);
			return new Lite(a, b, motivo, giorno, fine, List.copyOf(all), pace, paciere);
		}

		Lite incontro(long day, String who) {
			return new Lite(a, b, motivo, giorno, Math.max(fine, day + 1), sentito, day, who);
		}
	}

	private static DelMondo<List<Lite>> liti;
	/** When the two of a quarrel last turned the other way. */
	private static final Map<UUID, Long> VOLTATI = new HashMap<>();

	private Legami() {
	}

	static void register() {
		liti = new DelMondo<>("liti_vicini", Lite.CODEC.listOf(), List.of());
		DialogueOptions.register(new Legami());
		Programme.register(Legami::duty);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> VOLTATI.clear());
		Riparo.mondo(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 40 == 23) {
				tick(level);
			}
		});
	}

	/** The quarrel somebody is in, or null. */
	public static Lite lite(UUID who) {
		for (Lite l : liti == null ? List.<Lite>of() : liti.noto()) {
			if (l.di(who)) {
				return l;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ a day

	static void giorno(MinecraftServer server, Census c, long day) {
		List<Lite> before = liti.di(server), now = liti(c, before, day);
		amicizie(c, now, day);
		for (Lite l : now) {
			if (l.giorno() == day) {
				Resident a = c.get(l.a()), b = c.get(l.b());
				Voci.nasce("trapani_mafia.voce.lite", a.home().doorX(), a.home().doorZ(), day, a.displayName(), b.displayName(), "trapani_mafia.lite.per." + l.motivo());
			}
		}
		if (!now.equals(before)) {
			liti.salva(server, List.copyOf(now));
		}
	}

	/** The quarrels of a day: those that are over are over, one or two begin. Pure, but for the friendships of the census. */
	static List<Lite> liti(Census c, List<Lite> before, long day) {
		List<Lite> now = new ArrayList<>();
		Set<UUID> busy = new HashSet<>();
		for (Lite l : before) {
			Resident a = c.get(l.a()), b = c.get(l.b());
			if (a == null || b == null || !a.alive || !b.alive) {
				continue;
			}
			if (l.fine() <= day && l.pace() < day) {
				continue; // it has passed by itself
			}
			now.add(l);
			busy.add(l.a());
			busy.add(l.b());
		}
		List<Resident> all = c.residents();
		Set<UUID> parts = new HashSet<>(c.roles().values());
		int begin = now.size() < INSIEME / 2 ? 2 : now.size() < INSIEME ? 1 : 0;
		for (int k = 0; k < 400 && begin > 0; k++) {
			long roll = CityHash.mix(day * 0x9E3779B97F4A7C15L ^ k * 0x51ED27L ^ 0x117EL);
			Resident a = all.get((int) Math.floorMod(roll, (long) all.size()));
			if (!adatto(a, busy, parts)) {
				continue;
			}
			int motivo = (int) Math.floorMod(roll >>> 17, (long) MOTIVI);
			Resident b = FRA_AMICI.contains(motivo) ? amico(c, a, busy, parts, roll) : vicino(c, a, busy, parts, roll);
			if (b == null || Math.floorMod(roll >>> 33, 100L) >= carattere(a) + carattere(b)) {
				continue;
			}
			now.add(new Lite(a.id(), b.id(), motivo, day, day + DURA + Math.floorMod(roll >>> 41, (long) (FINO - DURA + 1)), List.of(), -1, ""));
			busy.add(a.id());
			busy.add(b.id());
			begin--;
		}
		return now;
	}

	private static boolean adatto(Resident r, Set<UUID> busy, Set<UUID> parts) {
		return r.alive && r.identity().age() >= 20 && r.faction.isEmpty() && !busy.contains(r.id()) && !parts.contains(r.id());
	}

	/** How easily somebody quarrels, out of a hundred. */
	static int carattere(Resident r) {
		return 12 + (r.has(Trait.IRACONDO) ? 26 : 0) + (r.has(Trait.PERMALOSO) ? 22 : 0) + (r.has(Trait.TESTARDO) ? 16 : 0) + (r.has(Trait.DIFFIDENTE) ? 8 : 0) - (r.has(Trait.GENEROSO) ? 8 : 0) - (r.has(Trait.ALLEGRO) ? 6 : 0);
	}

	private static Resident vicino(Census c, Resident a, Set<UUID> busy, Set<UUID> parts, long roll) {
		Resident best = null;
		long least = Long.MAX_VALUE;
		for (Resident o : c.residents()) {
			if (o != a && adatto(o, busy, parts) && o.home().household() != a.home().household() && !a.family().isRelative(o.id())
					&& Math.hypot(o.home().doorX() - a.home().doorX(), o.home().doorZ() - a.home().doorZ()) < VICINI) {
				long h = CityHash.mix(o.id().getLeastSignificantBits() ^ roll) >>> 1;
				if (h < least) {
					least = h;
					best = o;
				}
			}
		}
		return best;
	}

	private static Resident amico(Census c, Resident a, Set<UUID> busy, Set<UUID> parts, long roll) {
		List<UUID> friends = a.family().friends();
		for (int k = 0; k < friends.size(); k++) {
			Resident o = c.get(friends.get((int) Math.floorMod(roll + k, (long) friends.size())));
			if (o != null && adatto(o, busy, parts)) {
				return o;
			}
		}
		return null;
	}

	/** The friendships of a day: who has none finds one where they always go, somebody forgets who lives far away; the dead are not forgotten, but one does not go out with them. */
	static int amicizie(Census c, List<Lite> liti, long day) {
		int made = 0;
		List<Resident> all = c.residents();
		Set<UUID> cold = new HashSet<>();
		liti.forEach(l -> {
			cold.add(l.a());
			cold.add(l.b());
		});
		Posti places = Posti.di(all);
		for (int k = 0; k < all.size(); k++) {
			Resident r = all.get(k);
			if (!r.alive || r.identity().age() < 12) {
				continue;
			}
			long roll = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0xA71C0L);
			List<UUID> friends = r.family().friends();
			if (Math.floorMod(roll >>> 7, 24L) == 0) {
				List<UUID> left = new ArrayList<>(friends);
				left.removeIf(f -> c.get(f) == null || !c.get(f).alive);
				if (left.size() > 3) {
					UUID far = null;
					double most = 700;
					for (UUID f : left) {
						Resident o = c.get(f);
						double d = Math.hypot(o.home().doorX() - r.home().doorX(), o.home().doorZ() - r.home().doorZ());
						if (d > most) {
							most = d;
							far = f;
						}
					}
					left.remove(far);
				}
				if (left.size() != friends.size()) {
					amici(r, left);
					friends = left;
				}
			}
			if (friends.size() >= AMICI || cold.contains(r.id()) || Math.floorMod(roll, friends.isEmpty() ? 5L : friends.size() == 1 ? 60L : 900L) != 0) {
				continue;
			}
			Resident o = compagno(places, r, roll);
			if (o != null) {
				lega(r, o);
				made++;
			}
		}
		return made;
	}

	private static void amici(Resident r, List<UUID> friends) {
		Resident.Family f = r.family();
		r.setFamily(new Resident.Family(f.parents(), f.children(), List.copyOf(friends), f.spouse()));
	}

	/** They become friends, the one of the other. */
	static void lega(Resident a, Resident b) {
		for (Resident[] two : new Resident[][] {{a, b}, {b, a}}) {
			List<UUID> friends = two[0].family().friends();
			if (!friends.contains(two[1].id())) {
				List<UUID> more = new ArrayList<>(friends);
				more.add(two[1].id());
				amici(two[0], more);
			}
		}
	}

	/** Where everybody lives, works and has a coffee, in a row: on the first days a friend is looked for among thousands of people for a hundred of them, all in the same step. */
	private record Posti(List<Resident> all, int[] age, int[] x, int[] z, long[] bar, long[] work) {
		static Posti di(List<Resident> all) {
			int n = all.size();
			Posti p = new Posti(all, new int[n], new int[n], new int[n], new long[n], new long[n]);
			for (int i = 0; i < n; i++) {
				Resident r = all.get(i);
				p.age[i] = r.identity().age();
				p.x[i] = r.home().doorX();
				p.z[i] = r.home().doorZ();
				p.bar[i] = dove(r.habits().barX(), r.habits().barZ());
				p.work[i] = dove(r.work().x(), r.work().z());
			}
			return p;
		}

		static long dove(int x, int z) {
			return (long) x << 32 | z & 0xFFFFFFFFL;
		}
	}

	/** Somebody of about the same age who goes to the same bar, works or studies in the same place, or lives near. */
	private static Resident compagno(Posti p, Resident r, long roll) {
		Resident best = null;
		long least = Long.MAX_VALUE, bar = r.identity().age() >= 16 ? Posti.dove(r.habits().barX(), r.habits().barZ()) : Long.MIN_VALUE, work = r.work().hasPlace() ? Posti.dove(r.work().x(), r.work().z()) : Long.MIN_VALUE;
		int age = r.identity().age(), span = age < 20 ? 2 : 12, x = r.home().doorX(), z = r.home().doorZ();
		for (int i = 0; i < p.age.length; i++) {
			if (p.age[i] < 12 || Math.abs(p.age[i] - age) > span || p.bar[i] != bar && p.work[i] != work && Math.hypot(p.x[i] - x, p.z[i] - z) > 90) {
				continue;
			}
			Resident o = p.all.get(i);
			if (o == r || !o.alive || o.family().friends().size() >= AMICI || r.family().friends().contains(o.id()) || r.family().isRelative(o.id()) || o.home().household() == r.home().household()) {
				continue;
			}
			long h = CityHash.mix(o.id().getMostSignificantBits() ^ roll) >>> 1;
			if (h < least) {
				least = h;
				best = o;
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ in the street

	/** The two whose peace has been arranged go to the bar of the first one. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < PACE_DALLE - 0.3 || hour >= PACE_ALLE) {
			return null;
		}
		Lite l = lite(r.id());
		Resident a = l == null || l.pace() != day ? null : ResidentsFeature.resident(l.a());
		return a == null ? null : new Programme.Duty(Activity.BAR, a.habits().barX(), a.habits().barZ());
	}

	private static CittadinoEntity entity(UUID id) {
		return ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(id);
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		double hour = CityCalendar.hour(clock);
		for (Lite l : liti.di(city.getServer())) {
			if (l.pace() == day && hour >= PACE || l.pace() >= 0 && l.pace() < day) {
				pace(city, l, day);
				return;
			}
			CittadinoEntity a = entity(l.a()), b = entity(l.b());
			if (a == null || b == null || a.distanceTo(b) > 8 || l.pace() == day || now - VOLTATI.getOrDefault(l.a(), -9_999L) < 1_200) {
				continue;
			}
			VOLTATI.put(l.a(), now);
			CittadinoEntity first = city.getRandom().nextBoolean() ? a : b, second = first == a ? b : a;
			first.gesture(Gesto.SILENZIO);
			second.gesture(Gesto.NZU);
			Spoken.key("trapani_mafia.lite.passa." + city.getRandom().nextInt(3), second.resident() == null ? "" : second.resident().identity().firstName()).aloud(first, 80);
		}
	}

	/** They shake hands: a handshake before whoever is there, the friendship is back, and who has brought them together has two people who will remember it. */
	private static void pace(ServerLevel city, Lite l, long day) {
		MinecraftServer server = city.getServer();
		List<Lite> left = new ArrayList<>(liti.di(server));
		left.remove(l);
		liti.salva(server, List.copyOf(left));
		Resident a = ResidentsFeature.resident(l.a()), b = ResidentsFeature.resident(l.b());
		if (a == null || b == null || !a.alive || !b.alive) {
			return;
		}
		lega(a, b);
		CittadinoEntity ea = entity(l.a()), eb = entity(l.b());
		if (ea != null && eb != null && ea.distanceTo(eb) < 12) {
			ea.face(eb, 200);
			eb.face(ea, 200);
			ea.gesture(Gesto.STRETTA_DI_MANO);
			eb.gesture(Gesto.STRETTA_DI_MANO);
			Spoken.key("trapani_mafia.lite.pace." + l.motivo() % 3, b.identity().firstName()).aloud(ea, 110);
		}
		if (!l.paciere().isEmpty()) {
			UUID who = UUID.fromString(l.paciere());
			for (Resident r : List.of(a, b)) {
				r.relation(who).changeAffinity(8);
				r.relation(who).changeTrust(4);
				r.relation(who).remember("paciere:" + day);
			}
			ServerPlayer p = server.getPlayerList().getPlayer(who);
			if (p != null) {
				PhoneService.notify(p, Component.literal(a.displayName()), "amico", Component.translatable("trapani_mafia.lite.grazie", b.identity().firstName()));
			}
			Voci.nasce("trapani_mafia.voce.pace", a.habits().barX(), a.habits().barZ(), day, a.displayName(), b.displayName());
		}
		ResidentsFeature.markDirty();
	}

	// ------------------------------------------------------------------ who listens to the one and to the other

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Lite l = lite(r.id());
		Resident other = l == null ? null : ResidentsFeature.resident(l.altro(r.id()));
		if (other == null || l.pace() >= 0) {
			return;
		}
		String me = p.getUUID().toString(), mine = l.lato(r.id()), theirs = l.lato(other.id());
		boolean heard = l.sentito().contains(mine + "|" + me), heardOther = l.sentito().contains(theirs + "|" + me);
		if (!heard && (r.relation(p.getUUID()).knowsName || heardOther)) {
			out.add(new DialogueOptions.Option("lite_perche", Component.translatable("trapani_mafia.lite.opzione.perche", other.identity().firstName()), 33));
		} else if (heard && heardOther && !l.sentito().contains("si" + mine + "|" + me) && !l.sentito().contains("no" + mine + CityCalendar.day(p.level().getOverworldClockTime()) + "|" + me)) {
			out.add(new DialogueOptions.Option("lite_pace", Component.translatable("trapani_mafia.lite.opzione.pace", other.identity().firstName()), 32));
		}
	}

	/** How well one has to be liked for somebody to make peace because one asks. */
	static int serve(Resident r) {
		return 4 + (r.has(Trait.TESTARDO) ? 12 : 0) + (r.has(Trait.PERMALOSO) ? 7 : 0) + (r.has(Trait.IRACONDO) ? 5 : 0) - (r.has(Trait.GENEROSO) ? 5 : 0) - (r.has(Trait.ALLEGRO) ? 3 : 0);
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("lite_")) {
			return null;
		}
		MinecraftServer server = p.level().getServer();
		Lite l = lite(r.id());
		Resident other = l == null ? null : ResidentsFeature.resident(l.altro(r.id()));
		if (other == null) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		String me = p.getUUID().toString(), mine = l.lato(r.id()), name = other.identity().firstName();
		if ("lite_perche".equals(id)) {
			cambia(server, l, l.segna(mine + "|" + me));
			npc.gesture(Gesto.MANO_A_CARCIOFO);
			return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.lite." + l.motivo() + "." + mine, name));
		}
		if (r.relation(p.getUUID()).affinity < serve(r)) {
			cambia(server, l, l.segna("no" + mine + day + "|" + me));
			npc.gesture(Gesto.NZU);
			return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.lite.no." + Math.floorMod(r.id().getLeastSignificantBits(), 2L), name));
		}
		Lite said = l.segna("si" + mine + "|" + me);
		if (said.sentito().contains("sia|" + me) && said.sentito().contains("sib|" + me)) {
			long when = CityCalendar.hour(clock) < PACE_DALLE - 1 ? day : day + 1;
			cambia(server, l, said.incontro(when, me));
			npc.gesture(Gesto.STRETTA_DI_MANO);
			return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.lite.incontro." + (when == day ? "oggi" : "domani"), name));
		}
		cambia(server, l, said);
		return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.lite.si." + Math.floorMod(r.id().getLeastSignificantBits(), 2L), name));
	}

	private static void cambia(MinecraftServer server, Lite old, Lite now) {
		List<Lite> all = new ArrayList<>(liti.di(server));
		int at = all.indexOf(old);
		if (at >= 0) {
			all.set(at, now);
			liti.salva(server, List.copyOf(all));
		}
	}
}
