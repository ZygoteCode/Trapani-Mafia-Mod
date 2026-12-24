package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Stairs;
import it.trapanimafia.world.gen.interior.Use;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * A flat on fire (phase 26 [VF-20]): one of those the houses of the town really have, up the stairs behind a street door, with the rooms of its plan. Which room burns, who is still inside and where, from which window the smoke comes
 * out. Nothing of it is changed: the smoke and the flames are laid over it ({@link Fumo}, {@code FumoClient}). Pure.
 *
 * @param piano     the storey: 1 is the one over the street
 * @param suolo     the height one's feet are at in it, {@code soffitto} the height of the block of its ceiling
 * @param inizio    the room that burns, by its place in {@code stanze}; {@code fuoco} the column of the fire
 * @param soglia    the column behind the door of the flat, {@code fuori} the one before it, on the landing
 * @param persone   the columns where somebody is, the farthest from the door first
 * @param finestra  the cell before a window of it onto the street: x, y, z
 * @param classe    what burns in there at first
 */
public record Appartamento(int piano, int suolo, int soffitto, List<Stanza> stanze, int inizio, int[] fuoco, int[] soglia, int[] fuori, List<int[]> persone, int[] finestra, Estinguente.Classe classe) {
	/** A room: what it is for, its columns with those of its doors, the room one comes from (-1 the stairs), how many steps it is from the door of the flat. */
	public record Stanza(Use uso, List<int[]> colonne, int da, int passi) {
	}

	/** How large a flat is at least, in columns and in rooms; up to which storey the fire is; how many are in there at most. */
	static final int COLONNE = 26, STANZE = 3, PIANI = 3, DENTRO = 2;

	/** The flats of the house behind a street door, one of them at random; null where there is none to go up to. */
	public static Appartamento di(CityRepository.Loaded data, int doorX, int doorZ, int wx, int wz, SplittableRandom rng) {
		int b = CityLocator.buildingAt(data, doorX, doorZ);
		if (b < 0) {
			return null;
		}
		Building bd = data.data().buildings().get(b);
		int lot = -1;
		for (int k = 0; k < bd.lots().size(); k++) {
			lot = bd.lots().get(k).doorX() == doorX && bd.lots().get(k).doorZ() == doorZ ? k : lot;
		}
		House house = lot < 0 ? null : Houses.of(data.data(), data.index(), b);
		if (house == null) {
			return null;
		}
		House.Part part = house.lot(lot);
		Interior in = part.at(doorX - wx, doorZ - wz);
		if (in == null || in.stairs.kind == Stairs.Kind.NONE || in.stairs.kind == Stairs.Kind.LADDER) {
			return null;
		}
		int level = CityTerrain.lotY(data.data(), data.index(), b, lot);
		List<int[]> some = new ArrayList<>(); // storey, dwelling
		for (Space s : in.spaces) {
			if (s.storey >= 1 && s.storey <= PIANI && s.unit > 0 && s.use.home() && some.stream().noneMatch(o -> o[0] == s.storey && o[1] == s.unit)) {
				some.add(new int[] {s.storey, s.unit});
			}
		}
		while (!some.isEmpty()) {
			int[] one = some.remove(rng.nextInt(some.size()));
			Appartamento a = uno(in, part, level, one[0], one[1], wx, wz, rng);
			if (a != null) {
				return a;
			}
		}
		return null;
	}

	private static Appartamento uno(Interior in, House.Part part, int level, int storey, int unit, int wx, int wz, SplittableRandom rng) {
		List<Space> rooms = in.spaces.stream().filter(s -> s.storey == storey && s.unit == unit && s.use != Use.SEALED).toList();
		if (rooms.size() < STANZE || rooms.stream().mapToInt(Space::size).sum() < COLONNE) {
			return null;
		}
		int[] window = finestra(in, part, level, storey, unit, wx, wz);
		if (window == null) {
			return null;
		}
		// which room is behind which door
		int floor = in.plot.floors[storey];
		Map<Integer, Integer> from = new HashMap<>();
		Map<Integer, List<int[]>> doors = new HashMap<>();
		int[] entry = null, landing = null;
		for (int[] d : in.doorways(storey)) {
			Space a = in.at(d[2], d[3], storey), to = in.at(d[4], d[5], storey);
			boolean ours = a != null && rooms.contains(a), inside = to != null && rooms.contains(to);
			if (inside && !ours && entry == null) {
				entry = new int[] {d[4], d[5]};
				landing = new int[] {d[2], d[3]};
				doors.computeIfAbsent(to.id, k -> new ArrayList<>()).add(new int[] {d[0], d[1]});
			} else if (inside && ours) {
				from.putIfAbsent(to.id, a.id);
				doors.computeIfAbsent(to.id, k -> new ArrayList<>()).add(new int[] {d[0], d[1]});
			}
		}
		if (entry == null) {
			return null;
		}
		Map<Long, Integer> steps = passi(in, storey, entry, rooms, doors);
		List<Space> reached = new ArrayList<>();
		Map<Integer, Integer> far = new HashMap<>();
		for (Space s : rooms) {
			int least = s.columns(in).stream().mapToInt(c -> steps.getOrDefault(key(c[0], c[1]), Integer.MAX_VALUE)).min().orElse(Integer.MAX_VALUE);
			if (least < Integer.MAX_VALUE) {
				reached.add(s);
				far.put(s.id, least);
			}
		}
		reached.sort(Comparator.comparingInt(s -> far.get(s.id)));
		int burns = -1;
		for (int k = 0; k < reached.size(); k++) {
			Use u = reached.get(k).use;
			burns = burns < 0 && (u == Use.KITCHEN || u == Use.LIVING_KITCHEN || u == Use.STUDIO) ? k : burns;
		}
		if (reached.size() < STANZE || burns < 0) {
			return null;
		}
		List<Stanza> out = new ArrayList<>();
		for (Space s : reached) {
			List<int[]> cells = new ArrayList<>(s.columns(in));
			cells.addAll(doors.getOrDefault(s.id, List.of()));
			int before = -1;
			for (int k = 0; k < out.size(); k++) {
				before = from.getOrDefault(s.id, 0) == reached.get(k).id ? k : before;
			}
			out.add(new Stanza(s.use, List.copyOf(cells), out.isEmpty() ? -1 : Math.max(0, before), far.get(s.id)));
		}
		// one fire in three is not on the stove but where one sits, or sleeps
		Estinguente.Classe what = Estinguente.Classe.OLIO;
		if (rng.nextInt(3) == 0) {
			for (int k = 0; k < out.size(); k++) {
				Use u = out.get(k).uso;
				if (u == Use.LIVING || u == Use.BEDROOM || u == Use.STUDY) {
					burns = k;
					what = rng.nextBoolean() ? Estinguente.Classe.LEGNO : Estinguente.Classe.ELETTRICO;
				}
			}
		}
		int[] fire = fuoco(in, reached.get(burns), floor, steps, what);
		if (fire == null) {
			return null;
		}
		List<int[]> people = new ArrayList<>();
		int many = 1 + rng.nextInt(DENTRO);
		for (int k = out.size() - 1; k >= 0 && people.size() < many; k--) {
			Use u = out.get(k).uso;
			if (k == burns || u == Use.CLOSET || u == Use.CORRIDOR && out.size() > 3) {
				continue;
			}
			int[] best = null;
			for (int[] c : reached.get(k).columns(in)) {
				if (steps.containsKey(key(c[0], c[1])) && Math.hypot(c[0] - fire[0], c[1] - fire[1]) > 2.5 && (best == null || steps.get(key(c[0], c[1])) > steps.get(key(best[0], best[1])))) {
					best = c;
				}
			}
			if (best != null) {
				people.add(best);
			}
		}
		return people.isEmpty() ? null : new Appartamento(storey, level + floor + 1, level + in.plot.floors[storey + 1], List.copyOf(out), burns, fire, entry, landing, List.copyOf(people), window, what);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Whether one can stand in a column of a storey: nothing on its floor that stops a man. */
	static boolean libera(Interior in, int x, int z, int floor) {
		for (int up = 1; up <= 2; up++) {
			String s = in.block(x, z, floor + up);
			if (s != null && !s.contains("air") && !s.contains("light") && !s.contains("carpet") && !s.contains("tappeto") && !s.contains("porta_") && !s.contains("_door")) {
				return false;
			}
		}
		return true;
	}

	/** How many steps every column of the flat is from its door. */
	private static Map<Long, Integer> passi(Interior in, int storey, int[] entry, List<Space> rooms, Map<Integer, List<int[]>> doors) {
		Map<Long, Integer> out = new HashMap<>();
		Map<Long, Boolean> gaps = new HashMap<>();
		doors.values().forEach(l -> l.forEach(d -> gaps.put(key(d[0], d[1]), true)));
		int floor = in.plot.floors[storey];
		ArrayDeque<int[]> queue = new ArrayDeque<>();
		queue.add(new int[] {entry[0], entry[1], 0});
		out.put(key(entry[0], entry[1]), 0);
		while (!queue.isEmpty()) {
			int[] c = queue.poll();
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int x = c[0] + d[0], z = c[1] + d[1];
				Space s = in.at(x, z, storey);
				boolean ours = s != null && rooms.contains(s) && libera(in, x, z, floor) || gaps.containsKey(key(x, z));
				if (ours && out.putIfAbsent(key(x, z), c[2] + 1) == null) {
					queue.add(new int[] {x, z, c[2] + 1});
				}
			}
		}
		return out;
	}

	/** Where it burns: the stove of a kitchen, else what stands against a wall; a column one can come near to. */
	private static int[] fuoco(Interior in, Space s, int floor, Map<Long, Integer> steps, Estinguente.Classe what) {
		int[] best = null;
		int most = Integer.MIN_VALUE;
		for (int[] c : s.columns(in)) {
			int beside = 0;
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				beside += steps.containsKey(key(c[0] + d[0], c[1] + d[1])) ? 1 : 0;
			}
			String is = in.block(c[0], c[1], floor + 1);
			boolean stove = is != null && (is.contains("fornell") || is.contains("cucina_gas") || is.contains("piano_cottura") || is.contains("cucina")), full = !steps.containsKey(key(c[0], c[1]));
			boolean seat = is != null && (is.contains("divano") || is.contains("poltrona") || is.contains("letto") || is.contains("tv"));
			int worth = beside == 0 ? Integer.MIN_VALUE + 1 : (what == Estinguente.Classe.OLIO && stove || what != Estinguente.Classe.OLIO && seat ? 1_000 : 0) + (full ? 100 : 0) + beside;
			if (worth > most) {
				most = worth;
				best = c;
			}
		}
		return most <= Integer.MIN_VALUE + 1 ? null : new int[] {best[0], best[1]};
	}

	/** The cell before a window of the flat on the side of the street door, the nearest to the middle of the front; null where none looks there. */
	private static int[] finestra(Interior in, House.Part part, int level, int storey, int unit, int wx, int wz) {
		int[] best = null;
		int least = Integer.MAX_VALUE;
		for (Map.Entry<Fronts.Front, Facades.Sheet> e : new LinkedHashMap<>(part.sheets()).entrySet()) {
			Fronts.Front f = e.getKey();
			if (f.side.dx != wx || f.side.dz != wz || f.yard) {
				continue;
			}
			for (int c = 0; c < f.length(); c++) {
				Space s = in.at(f.x(c) - wx, f.z(c) - wz, storey);
				if (s == null || s.unit != unit) {
					continue;
				}
				for (int y = in.plot.floors[storey] + 1; y < in.plot.floors[storey + 1] && y <= e.getValue().top; y++) {
					String wall = e.getValue().wall[c][y];
					int off = Math.abs(c - (f.door >= 0 ? f.door : f.length() / 2));
					if (wall != null && wall.contains("finestra_") && !wall.contains("finestra_scala") && off < least) {
						least = off;
						best = new int[] {f.x(c) + wx, level + y, f.z(c) + wz};
					}
				}
			}
		}
		return best;
	}

	/** The room a point is in, by its place among them; -1 out of the flat. */
	public int stanza(double x, double y, double z) {
		if (y < suolo - 0.6 || y > soffitto + 0.2) {
			return -1;
		}
		int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
		for (int k = 0; k < stanze.size(); k++) {
			for (int[] c : stanze.get(k).colonne) {
				if (c[0] == cx && c[1] == cz) {
					return k;
				}
			}
		}
		return -1;
	}
}
