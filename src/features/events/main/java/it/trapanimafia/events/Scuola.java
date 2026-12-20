package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * The school that works (phase 16 [NC-55, NC-56]): the bell rings at half past eight, for the break at half past ten and a quarter to eleven, and at one;
 * at the break the children of the primary school run out into the yard; at one, in front of the schools, a parent of every small child waits by the gate,
 * and the street fills: the hour of the «uscita da scuola». Once a cycle a class goes on a trip, in a row behind its two teachers, the red caps on, to a
 * monument of the town and back for one. The parents say how their child is doing, with the marks of the last test.
 */
final class Scuola implements it.trapanimafia.dialogue.DialogueOptions.Provider {
	static final double ENTRY = 8.5, EXIT = 13, WAIT_FROM = 12.75, RECESS = 10.5, RECESS_END = 10.75;
	static final int HEARD = 48;
	/** The trip: the day of the cycle, when the class leaves, is there, starts back, is back; how many children, of which ages. */
	static final int TRIP_DAY = 8, CLASS = 16, TRIP_MIN = 8, TRIP_MAX = 10;
	static final double TRIP_GO = 9.25, TRIP_THERE = 9.9, TRIP_BACK = 11.6, TRIP_END = 12.5;
	static final List<it.trapanimafia.world.city.CityEnums.Landmark> TRIPS = List.of(it.trapanimafia.world.city.CityEnums.Landmark.TORRE_DI_LIGNY,
			it.trapanimafia.world.city.CityEnums.Landmark.PALAZZO_SENATORIO, it.trapanimafia.world.city.CityEnums.Landmark.SANTUARIO_ANNUNZIATA,
			it.trapanimafia.world.city.CityEnums.Landmark.MERCATO_PESCE, it.trapanimafia.world.city.CityEnums.Landmark.CATTEDRALE_SAN_LORENZO);
	static final double[] BELLS = {ENTRY, RECESS, RECESS_END, EXIT};

	/** A class on its trip: the school, where it goes, the children in their order, the teachers. */
	record Gita(int schoolX, int schoolZ, int toX, int toZ, it.trapanimafia.world.city.CityEnums.Landmark where, List<UUID> pupils, List<UUID> teachers) {
	}

	private static final long[] RANG = {Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE, Long.MIN_VALUE};
	private static volatile long tripDay = Long.MIN_VALUE;
	private static volatile Map<UUID, Gita> onTrip = Map.of();
	private static final Map<UUID, Long> ASKED = new HashMap<>();

	private Scuola() {
	}

	static void register() {
		Programme.register(Scuola::duty);
		it.trapanimafia.dialogue.DialogueOptions.register(new Scuola());
		// the red caps of the class on its trip, the booklet of the teachers
		it.trapanimafia.personaggi.CitizenAccessories.part = id -> {
			Gita g = onTrip.get(id);
			if (g == null) {
				return null;
			}
			return g.pupils().contains(id) ? new it.trapanimafia.personaggi.Accessorio[] {it.trapanimafia.personaggi.Accessorio.CAPPELLINO_ROSSO, null}
					: new it.trapanimafia.personaggi.Accessorio[] {null, it.trapanimafia.personaggi.Accessorio.OPUSCOLO};
		};
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 17) {
				tick(server);
			}
		});
	}

	/** Whether a day has lessons: Monday to Friday, when the schools are open. */
	static boolean lessons(long day) {
		return CityCalendar.weekday(day) < 5 && DailyEvents.school(day);
	}

	/** A child of the primary school: from six to eleven, still at school (the census counts them among the students). */
	static boolean pupil(Resident r) {
		int age = r.identity().age();
		return age >= 6 && age <= 11 && (r.profession() == Profession.STUDENTE || r.profession() == Profession.BAMBINO);
	}

	/** The parent who fetches a child: of the two, the one the hash of the child chooses. */
	static UUID fetcher(Resident child) {
		var parents = child.family().parents();
		if (parents.isEmpty()) {
			return null;
		}
		return parents.get((int) Math.floorMod(CityHash.mix(child.id().getLeastSignificantBits()), (long) parents.size()));
	}

	/** The school of a child: the nearest to home. */
	static PlaceBook.Place schoolOf(Resident child) {
		return child.home() == null ? null : PlaceBook.nearest(PlaceBook.get().schools, child.home().doorX(), child.home().doorZ());
	}

	/** The marks of the last test of a child in a cycle: Italian, mathematics; from four to ten, each child with a bent of their own. Pure. */
	static int[] marks(Resident child, long cycle) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(child.id().getMostSignificantBits() ^ cycle * 0x9A6E11AL));
		int bent = (int) Math.floorMod(CityHash.mix(child.id().getLeastSignificantBits()), 3L) - 1, base = 6 + rng.nextInt(3);
		return new int[] {Math.clamp(base + bent + rng.nextInt(3) - 1, 4, 10), Math.clamp(base - bent + rng.nextInt(3) - 1, 4, 10)};
	}

	/**
	 * The classes that go on their trip on a day: for each school the children from eight to ten who go there, at most sixteen, with one or two of its
	 * teachers, to the monument of the town nearest to it (of the two nearest, the one of the cycle). Pure but for the census, which it only reads.
	 */
	static List<Gita> trips(it.trapanimafia.residents.model.Census census, List<PlaceBook.Place> schools, Map<it.trapanimafia.world.city.CityEnums.Landmark, int[]> monuments, long day) {
		List<Gita> out = new ArrayList<>();
		if (CityCalendar.cycleDay(day) != TRIP_DAY || !lessons(day) || monuments.isEmpty()) {
			return out;
		}
		Map<PlaceBook.Place, List<Resident>> pupils = new HashMap<>(), teachers = new HashMap<>();
		for (Resident r : census.residents()) {
			if (!r.alive) {
				continue;
			}
			int age = r.identity().age();
			if (age >= TRIP_MIN && age <= TRIP_MAX && pupil(r) && r.home() != null) {
				PlaceBook.Place s = PlaceBook.nearest(schools, r.home().doorX(), r.home().doorZ());
				if (s != null) {
					pupils.computeIfAbsent(s, k -> new ArrayList<>()).add(r);
				}
			} else if (r.profession() == Profession.INSEGNANTE && r.work().hasPlace()) {
				PlaceBook.Place s = PlaceBook.nearest(schools, r.work().x(), r.work().z());
				if (s != null && Math.hypot(s.x() - r.work().x(), s.z() - r.work().z()) < 40) {
					teachers.computeIfAbsent(s, k -> new ArrayList<>()).add(r);
				}
			}
		}
		long cycle = day / CityCalendar.CYCLE;
		for (PlaceBook.Place s : schools) {
			List<Resident> kids = pupils.getOrDefault(s, List.of()), staff = teachers.getOrDefault(s, List.of());
			if (kids.size() < 6 || staff.isEmpty()) {
				continue;
			}
			List<Resident> chosen = new ArrayList<>(kids);
			chosen.sort(java.util.Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ cycle)));
			List<Map.Entry<it.trapanimafia.world.city.CityEnums.Landmark, int[]>> near = new ArrayList<>(monuments.entrySet());
			near.sort(java.util.Comparator.comparingDouble(e -> Math.hypot(e.getValue()[0] - s.x(), e.getValue()[1] - s.z())));
			var to = near.get((int) Math.floorMod(CityHash.mix(s.ref() ^ cycle), (long) Math.min(2, near.size())));
			out.add(new Gita(s.x(), s.z(), to.getValue()[0], to.getValue()[1], to.getKey(), chosen.subList(0, Math.min(CLASS, chosen.size())).stream().map(Resident::id).toList(),
					staff.subList(0, Math.min(2, staff.size())).stream().map(Resident::id).toList()));
		}
		return out;
	}

	/** Where the monuments of the trips are: the point of the street before them. */
	private static Map<it.trapanimafia.world.city.CityEnums.Landmark, int[]> monuments() {
		Map<it.trapanimafia.world.city.CityEnums.Landmark, int[]> out = new HashMap<>();
		var city = it.trapanimafia.world.CityRepository.get();
		if (city == null) {
			return out;
		}
		for (var l : TRIPS) {
			int[] at = it.trapanimafia.world.CityLocator.landmarkArrival(city, l);
			if (at != null) {
				out.put(l, at);
			}
		}
		return out;
	}

	private static Gita tripOf(UUID id, long day) {
		if (tripDay != day) {
			tripDay = day;
			Map<UUID, Gita> all = new HashMap<>();
			var census = ResidentsFeature.census();
			if (census != null) {
				for (Gita g : trips(census, PlaceBook.get().schools, monuments(), day)) {
					g.pupils().forEach(p -> all.put(p, g));
					g.teachers().forEach(t -> all.put(t, g));
				}
			}
			onTrip = Map.copyOf(all);
		}
		return onTrip.get(id);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		// the class on its trip, in a row behind the teachers: there, the visit, and back for one
		Gita g = hour >= TRIP_GO - 0.3 && hour < TRIP_END ? tripOf(r.id(), day) : null;
		if (g != null && hour >= TRIP_GO) {
			boolean back = hour >= TRIP_BACK;
			int x = back ? g.schoolX() : g.toX(), z = back ? g.schoolZ() : g.toZ();
			int k = g.pupils().indexOf(r.id());
			int ox = k < 0 ? 2 * g.teachers().indexOf(r.id()) - 1 : k % 4 * 1 - 2, oz = k < 0 ? -2 : 1 + k / 4;
			return new Programme.Duty(hour >= TRIP_THERE && !back ? Activity.VISIT : Activity.PASSEGGIATA, x + ox, z + oz);
		}
		// the break: the children of the primary school out in the yard
		if (hour >= RECESS && hour < RECESS_END && lessons(day) && pupil(r) && r.identity().age() >= 6) {
			PlaceBook.Place s = schoolOf(r);
			if (s != null) {
				long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
				return new Programme.Duty(Activity.SCHOOL, s.x() + (int) Math.floorMod(h, 11L) - 5, s.z() + (int) Math.floorMod(h >>> 12, 9L) - 4);
			}
		}
		if (hour < WAIT_FROM || hour >= EXIT + 0.1 || !lessons(day) || r.identity().age() < 20) {
			return null;
		}
		for (UUID id : r.family().children()) {
			Resident child = ResidentsFeature.resident(id);
			if (child == null || !child.alive || !pupil(child)
					|| !r.id().equals(fetcher(child)) || child.home() == null) {
				continue;
			}
			PlaceBook.Place school = PlaceBook.nearest(PlaceBook.get().schools, child.home().doorX(), child.home().doorZ());
			if (school == null) {
				return null;
			}
			long h = CityHash.mix(r.id().getLeastSignificantBits() ^ 0x5C0E1AL);
			return new Programme.Duty(Activity.PASSEGGIATA, school.x() + (int) Math.floorMod(h, 9L) - 4, school.z() + (int) Math.floorMod(h >>> 8, 7L) - 3);
		}
		return null;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!lessons(day)) {
			return;
		}
		int bell = -1;
		for (int k = 0; k < BELLS.length; k++) {
			if (hour >= BELLS[k] && hour < BELLS[k] + 0.1 && RANG[k] != day) {
				bell = k;
			}
		}
		if (bell < 0) {
			return;
		}
		RANG[bell] = day;
		for (PlaceBook.Place s : PlaceBook.get().schools) {
			for (ServerPlayer p : city.players()) {
				if (Math.hypot(p.getX() - s.x(), p.getZ() - s.z()) <= HEARD) {
					double y = CityTerrain.standY(s.x(), s.z()) + 3;
					for (int k = 0; k < 3; k++) {
						city.playSound(null, s.x() + 0.5, y, s.z() + 0.5, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2f, 1.6f + k * 0.05f);
					}
					break;
				}
			}
		}
	}

	// ------------------------------------------------------------------ how is the child doing at school

	private static Resident pupilOf(Resident r) {
		for (UUID id : r.family().children()) {
			Resident child = ResidentsFeature.resident(id);
			if (child != null && child.alive && pupil(child)) {
				return child;
			}
		}
		return null;
	}

	@Override
	public void collect(ServerPlayer p, it.trapanimafia.residents.entity.CittadinoEntity npc, Resident r, List<it.trapanimafia.dialogue.DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Resident child = r.identity().age() >= 20 ? pupilOf(r) : null;
		if (child != null && ASKED.getOrDefault(r.id(), Long.MIN_VALUE) != day) {
			out.add(new it.trapanimafia.dialogue.DialogueOptions.Option("scuola_pagella", net.minecraft.network.chat.Component.translatable("trapani_mafia.scuola.come_va",
					child.identity().firstName()), 35));
		}
	}

	@Override
	public it.trapanimafia.dialogue.DialogueOptions.Reply handle(ServerPlayer p, it.trapanimafia.residents.entity.CittadinoEntity npc, Resident r, String id) {
		if (!"scuola_pagella".equals(id)) {
			return null;
		}
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		Resident child = pupilOf(r);
		if (child == null) {
			return null;
		}
		ASKED.put(r.id(), day);
		String name = child.identity().firstName();
		Gita g = tripOf(child.id(), day);
		if (g != null && CityCalendar.hour(clock) < TRIP_END) {
			return say("trapani_mafia.scuola.gita", name, net.minecraft.network.chat.Component.translatable("trapani_mafia.scuola.meta." + g.where().name().toLowerCase(java.util.Locale.ROOT)));
		}
		int[] m = marks(child, day / CityCalendar.CYCLE);
		double mean = (m[0] + m[1]) / 2.0;
		return say(mean >= 8 ? "trapani_mafia.scuola.pagella.alto" : mean >= 6.5 ? "trapani_mafia.scuola.pagella.medio" : "trapani_mafia.scuola.pagella.basso", name, m[0], m[1]);
	}

	private static it.trapanimafia.dialogue.DialogueOptions.Reply say(String key, Object... args) {
		Object[][] in = new Object[3][];
		String[] codes = {"it_it", "en_us", "scn_it"};
		String[] text = new String[3];
		for (int k = 0; k < 3; k++) {
			Object[] a = args.clone();
			for (int j = 0; j < a.length; j++) {
				if (a[j] instanceof net.minecraft.network.chat.Component c) {
					a[j] = it.trapanimafia.core.ModLang.text(codes[k], c);
				}
			}
			in[k] = a;
			text[k] = it.trapanimafia.core.ModLang.text(codes[k], key, a);
		}
		String main = switch (it.trapanimafia.core.TrapaniConfig.get().dialogue.language) {
			case "it" -> text[0];
			case "en" -> text[1];
			default -> text[2];
		};
		return it.trapanimafia.dialogue.DialogueOptions.Reply.of(new it.trapanimafia.dialogue.Spoken(main, text[0], text[1], "comune"));
	}
}
