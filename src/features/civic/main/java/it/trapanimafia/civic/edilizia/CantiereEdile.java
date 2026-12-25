package it.trapanimafia.civic.edilizia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.live.OpenGround;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The building sites of the fronts (phase 19 [UL-38]): every cycle of the town three palazzi or blocks of flats have their front done up, a scaffold two cells
 * out from the wall along a straight stretch of it, on the pavement, as high as the eaves; two days to put it up, the works, two days to take it down. Now and
 * then a monument has its restoration, longer: the Colombaia, the Purgatorio (Landmark). The hours of the site, the street it narrows. Pure.
 */
public final class CantiereEdile {
	public static final int PER_CYCLE = 3, MIN_RUN = 6, DISTANCE = 2, SETTING_UP = 2;
	/** The working day: from half past seven to five, an hour for lunch; never on Sundays nor on holidays. */
	public static final double FROM = 7.5, TO = 17.0, LUNCH_FROM = 12.5, LUNCH_TO = 13.5;
	/** The restorations: which monument in which cycle of four, how long. */
	public static final Landmark[] RESTAURI = {null, Landmark.COLOMBAIA, null, Landmark.CHIESA_PURGATORIO};
	public static final int RESTAURO_DAYS = 22;

	public enum Fase {
		MONTAGGIO, LAVORI, SMONTAGGIO
	}

	/**
	 * A site: the building (its index in the data), its name or its street, whether it is the restoration of a monument; the first day, how many days; the
	 * front and the columns the scaffold covers, how high it goes over the street.
	 */
	public record Sito(int building, String name, boolean restauro, long start, int days, Fronts.Front front, int c0, int c1, int height) {
		public boolean on(long day) {
			return day >= start && day < start + days;
		}

		public Fase fase(long day) {
			if (!on(day)) {
				return null;
			}
			long k = day - start;
			return k < SETTING_UP ? Fase.MONTAGGIO : k >= days - SETTING_UP ? Fase.SMONTAGGIO : Fase.LAVORI;
		}

		/** How many blocks of the scaffold stand on a day: half of it on the first and on the last day, all of it between. */
		public int standing(long day) {
			if (!on(day)) {
				return 0;
			}
			long k = day - start;
			return k == 0 || k == days - 1 ? Math.max(2, height / 2) : height;
		}

		/** The column of the scaffold before a column of the front, {x, z}. */
		public int[] cell(int c) {
			return new int[] {front.x(c) + front.side.dx * DISTANCE, front.z(c) + front.side.dz * DISTANCE};
		}

		/** Where the workers stand and the hoist hangs: before the middle of the scaffold, one more cell out. */
		public int[] middle() {
			int c = (c0 + c1) / 2;
			return new int[] {front.x(c) + front.side.dx * (DISTANCE + 1), front.z(c) + front.side.dz * (DISTANCE + 1)};
		}

		public long end() {
			return start + days;
		}
	}

	private CantiereEdile() {
	}

	/** The monument of a cycle, or null: the Colombaia only once, for then it is a museum; in its turn, afterwards, the one of the old clock. */
	public static Landmark restauro(long cycle) {
		Landmark m = RESTAURI[(int) Math.floorMod(cycle, (long) RESTAURI.length)];
		return m == Landmark.COLOMBAIA && cycle > 1 ? Landmark.PALAZZO_SENATORIO : m;
	}

	/** Whether the barge goes to the Colombaia on a day: while its restoration lasts, on working days. */
	public static boolean chiatta(long day) {
		return day >= CityCalendar.CYCLE + 2 && day < CityCalendar.CYCLE + 2 + RESTAURO_DAYS && CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day);
	}

	/** Whether the men are at work at an hour of a day. */
	public static boolean working(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.holiday(day) && hour >= FROM && hour < TO && (hour < LUNCH_FROM || hour >= LUNCH_TO);
	}

	/** The sites of a cycle: the restoration of its monument, if it has one, and three fronts of the town. */
	public static List<Sito> of(CityData data, CityIndex index, long cycle) {
		List<Sito> out = new ArrayList<>();
		Landmark monument = restauro(cycle);
		long first = cycle * CityCalendar.CYCLE;
		if (monument != null) {
			for (int b = 0; b < data.buildings().size(); b++) {
				if (data.buildings().get(b).landmark() == monument) {
					Sito s = site(data, index, b, true, first + 2, RESTAURO_DAYS);
					if (s != null) {
						out.add(s);
						break;
					}
				}
			}
		}
		List<Integer> all = candidates(data);
		all.sort(Comparator.comparingLong(b -> CityHash.mix(data.buildings().get(b).osmRef() * 31 + cycle * 7919L)));
		for (int k = 0, found = 0; k < all.size() && found < PER_CYCLE && k < 400; k++) {
			int b = all.get(k);
			long ref = data.buildings().get(b).osmRef();
			int offset = (int) Math.floorMod(CityHash.mix(ref + cycle * 104729L), 11L), days = 8 + (int) Math.floorMod(CityHash.mix(ref * 13 + cycle), 9L);
			Sito s = site(data, index, b, false, first + offset, days);
			if (s != null) {
				out.add(s);
				found++;
			}
		}
		return out;
	}

	/** The sites at work on a day, those of its cycle and those of the cycle before that last into it. */
	public static List<Sito> on(CityData data, CityIndex index, long day) {
		long cycle = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		List<Sito> out = new ArrayList<>();
		for (long c = cycle - 1; c <= cycle; c++) {
			for (Sito s : of(data, index, c)) {
				if (s.on(day)) {
					out.add(s);
				}
			}
		}
		return out;
	}

	/** The buildings that may have their front done up: palazzi and blocks of flats of three storeys or more, in the town. */
	static List<Integer> candidates(CityData data) {
		List<Integer> out = new ArrayList<>();
		for (int b = 0; b < data.buildings().size(); b++) {
			Building bd = data.buildings().get(b);
			Epoch e = bd.epoch();
			double x = (bd.shape().minX + bd.shape().maxX) / 20.0, z = (bd.shape().minZ + bd.shape().maxZ) / 20.0;
			if (Facades.grammar(bd.kind()) && bd.levels() >= 3 && bd.landmark() == Landmark.NONE && x > -1400 && x < 3700 && z > -1500 && z < 1300
					&& (e == Epoch.BAROQUE || e == Epoch.NINETEENTH || e == Epoch.TWENTIETH || e == Epoch.POSTWAR)) {
				out.add(b);
			}
		}
		return out;
	}

	/** The site of a building: its front with the longest straight stretch with the pavement free for the scaffold, null where none is long enough. */
	static Sito site(CityData data, CityIndex index, int b, boolean restauro, long start, int days) {
		Building bd = data.buildings().get(b);
		Fronts fronts = Fronts.of(bd, (x, z) -> !CityTerrain.built(data, index, x, z));
		Fronts.Front best = null;
		int bestFrom = -1, bestTo = -1;
		for (Fronts.Front f : fronts.all) {
			if (f.yard || f.length() < MIN_RUN) {
				continue;
			}
			int from = -1;
			for (int c = 0; c <= f.length(); c++) {
				boolean fits = c < f.length() && f.room(c) && (from < 0 || f.level(c, from)) && free(data, index, f, c);
				if (fits && from < 0) {
					from = c;
				} else if (!fits && from >= 0) {
					if (c - from > bestTo - bestFrom + 1 || c - from == bestTo - bestFrom + 1 && best != null && f.door >= 0 && best.door < 0) {
						best = f;
						bestFrom = from;
						bestTo = c - 1;
					}
					from = fits ? c : -1;
					if (c < f.length() && f.room(c) && free(data, index, f, c)) {
						from = c; // a step of the wall starts a new stretch
					}
				}
			}
		}
		if (best == null || bestTo - bestFrom + 1 < MIN_RUN) {
			return null;
		}
		String name = data.string(bd.name());
		if (name == null || name.isBlank()) {
			int street = bd.lots().isEmpty() ? -1 : bd.lots().get(best.lot).street();
			name = street >= 0 ? data.string(data.roads().get(street).name()) : null;
		}
		// a long front has only part of it done up at a time: at most eighteen columns
		int c0 = bestFrom, c1 = Math.min(bestTo, bestFrom + 17);
		return new Sito(b, name == null ? "" : name, restauro, start, days, best, c0, c1, Math.max(4, bd.lotHeight(best.lot)));
	}

	/**
	 * Where the tower crane of a restoration stands: on the pavement a few cells past an end of the scaffold, one more cell out, with the cells round it free;
	 * {x, z, yaw} with the jib towards the monument, null where there is no room.
	 */
	public static int[] crane(CityData data, CityIndex index, Sito s) {
		Fronts.Side side = s.front().side;
		int ax = side.alongX() ? 1 : 0, az = side.alongX() ? 0 : 1;
		int[] last = s.cell(s.c1()), first = s.cell(s.c0());
		for (int k = 2; k <= 6; k++) {
			for (int[] from : new int[][] {{last[0], last[1], 1}, {first[0], first[1], -1}}) {
				int x = from[0] + ax * k * from[2] + side.dx, z = from[1] + az * k * from[2] + side.dz;
				boolean room = true;
				for (int dx = -1; dx <= 1 && room; dx++) {
					for (int dz = -1; dz <= 1 && room; dz++) {
						room = OpenGround.free(data, index, x + dx, z + dz, OpenGround.Where.PEOPLE);
					}
				}
				if (room) {
					return new int[] {x, z, (int) Math.round(Math.toDegrees(Math.atan2(side.dx, -side.dz)))};
				}
			}
		}
		return null;
	}

	private static boolean free(CityData data, CityIndex index, Fronts.Front f, int c) {
		int x = f.x(c) + f.side.dx * DISTANCE, z = f.z(c) + f.side.dz * DISTANCE;
		return OpenGround.free(data, index, x, z, OpenGround.Where.PEOPLE) && !CityTerrain.built(data, index, f.x(c) + f.side.dx, f.z(c) + f.side.dz);
	}
}
