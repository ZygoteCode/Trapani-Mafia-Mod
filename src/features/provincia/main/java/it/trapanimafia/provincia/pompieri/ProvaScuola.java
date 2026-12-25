package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.Cunei;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.guide.Luoghi;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The evacuation drill of a school (phase 26 [VF-44]): twice a year, on a morning of lessons, the bell rings three times and a class comes out holding hands, up to the sign of the meeting point; there they are counted,
 * and one is always missing. Who plays gives the start, counts, goes and gets the one who is missing. Nobody is ever in danger. Pure.
 */
public final class ProvaScuola {
	/** From when to when the sign is there; at what hour it begins by itself. */
	public static final double DALLE = 9, ALLE = 12, COMUNQUE = 11.2;
	/** How many of a class come out with the teacher; how fast they go, in blocks a tick; how many ticks between one and the next. */
	static final int CLASSE = 11, DISTACCO = 9;
	static final double PASSO = 0.13;
	/** In spring and in autumn, for half of the towns a day, for the others another. */
	private static final int[][] GIORNI = {{10, 22}, {11, 24}};
	/** How far from the door on foot, at least; how far in a straight line; how many steps one looks. */
	private static final int DA = 11, VICINO = 9, PASSI = 56;

	public enum Fase {
		ATTESA, CAMPANELLA, USCITA, APPELLO, MANCA, RITORNO, FINE
	}

	/**
	 * Where: before the door they come out of, the sign of the meeting point, which way it looks (towards who comes); which way the door on the yard looks, or -1 where they use the door of the building; and the way from the
	 * one to the other, by its corners.
	 */
	public record Luogo(String comune, int x, int z, int mx, int mz, int verso, int uscita, List<int[]> via) {
		/** How long the way is. */
		public double lungo() {
			double all = 0;
			for (int k = 1; k < via.size(); k++) {
				all += Math.hypot(via.get(k)[0] - via.get(k - 1)[0], via.get(k)[1] - via.get(k - 1)[1]);
			}
			return all;
		}

		/** The point of the way so many blocks from the door. */
		double[] lungoLaVia(double far) {
			double left = Math.max(0, far);
			for (int k = 1; k < via.size(); k++) {
				int[] a = via.get(k - 1), b = via.get(k);
				double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
				if (left <= d) {
					double t = d == 0 ? 0 : left / d;
					return new double[] {a[0] + 0.5 + (b[0] - a[0]) * t, a[1] + 0.5 + (b[1] - a[1]) * t};
				}
				left -= d;
			}
			return new double[] {mx + 0.5, mz + 0.5};
		}

		/** The place of the k-th child before the sign: two rows of six, on the side the sign looks at. */
		double[] posto(int k) {
			int wx = verso == 1 ? 1 : verso == 3 ? -1 : 0, wz = verso == 2 ? 1 : verso == 0 ? -1 : 0;
			double out = 2.2 + k / 6 * 1.2, side = (k % 6 - 2.5) * 0.95;
			return new double[] {mx + 0.5 + wx * out - wz * side, mz + 0.5 + wz * out + wx * side};
		}

		/** Where the k-th child is, so many ticks after the bell: one behind the other, then each to their place. */
		public double[] fila(int k, int ticks) {
			double gone = Math.max(0, (ticks - k * DISTACCO) * PASSO), turn = Math.max(0, lungo() - 4);
			if (gone <= turn) {
				return lungoLaVia(gone);
			}
			double[] from = lungoLaVia(turn), to = posto(k);
			double t = Math.min(1, (gone - turn) / Math.max(0.5, Math.hypot(to[0] - from[0], to[1] - from[1])));
			return new double[] {from[0] + (to[0] - from[0]) * t, from[1] + (to[1] - from[1]) * t};
		}

		/** After how many ticks they are all there. */
		public int tutti() {
			return (int) Math.ceil((lungo() + 6) / PASSO) + CLASSE * DISTACCO;
		}
	}

	private ProvaScuola() {
	}

	/** The towns with no school on the map: nobody comes out of a school that is not there. */
	static final java.util.Set<String> SENZA = java.util.Set.of("valderice", "buseto_palizzolo", "calatafimi_segesta", "vita");

	/** Whether it is the day of a town. */
	public static boolean oggi(Comuni.Profilo c, long day) {
		if (SENZA.contains(c.id())) {
			return false;
		}
		int d = CityCalendar.cycleDay(day);
		int[] days = GIORNI[Math.floorMod(Comuni.IDS.indexOf(c.id()), 2)];
		return (d == days[0] || d == days[1]) && !CityCalendar.holiday(day) && !CityCalendar.quiet(day) && CityCalendar.weekday(day) < 5;
	}

	/** How many schools one looks at; how far round the middle of the town; how far from the mark of a school one of its buildings can be. */
	private static final int SCUOLE = 14, GIRO = 6_000, CORTILE = 38;

	/** Looks for it, round the schools of a town: any thread. Null where there is none. */
	public static Luogo trova(String town) {
		int[] at = Piazze.centro(town);
		CityRepository.Loaded all = at == null ? null : CityRepository.at(at[0], at[1]);
		if (all == null) {
			return null;
		}
		List<Poi> schools = Luoghi.vicini(all, at[0], at[1], GIRO, k -> k == PoiKind.SCHOOL || k == PoiKind.KINDERGARTEN).stream().filter(p -> {
			Comuni.Profilo c = Comuni.at(p.blockX(), p.blockZ());
			return c != null && c.id().equals(town);
		}).limit(SCUOLE).toList();
		for (Poi school : schools) {
			CityRepository.Loaded data = CityRepository.at(school.blockX(), school.blockZ());
			for (int b : data == null ? List.<Integer>of() : edifici(data, school.blockX(), school.blockZ())) {
				Luogo l = daPorta(data, town, b);
				l = l == null ? daCortile(data, town, b) : l;
				if (l != null) {
					return l;
				}
			}
		}
		return null;
	}

	/** The buildings of a school: the one its mark is in, or else those the map calls schools in the same yard, or else the one with the longest walls. */
	private static List<Integer> edifici(CityRepository.Loaded data, int x, int z) {
		int here = CityLocator.buildingAt(data, x, z);
		if (here >= 0) {
			return List.of(here);
		}
		List<Integer> near = new ArrayList<>(), schools = new ArrayList<>();
		for (int b : data.index().buildings(x - CORTILE, z - CORTILE, x + CORTILE, z + CORTILE)) {
			(data.data().buildings().get(b).kind() == BuildingKind.SCHOOL ? schools : near).add(b);
		}
		near.sort(Comparator.comparingInt((Integer b) -> -Fronts.of(data.data().buildings().get(b), (cx, cz) -> true).all.stream().mapToInt(Fronts.Front::length).sum()));
		return schools.isEmpty() ? near.subList(0, Math.min(1, near.size())) : schools;
	}

	/** Out of its real door. */
	private static Luogo daPorta(CityRepository.Loaded data, String town, int b) {
		for (Lot lot : data.data().buildings().get(b).lots()) {
			int[] out = lot.doorX() == Integer.MIN_VALUE ? null : CityTerrain.doorSide(data.data(), data.index(), lot.doorX(), lot.doorZ());
			Luogo l = out == null ? null : davanti(data, town, out[0], out[1], -1);
			if (l != null) {
				return l;
			}
		}
		return null;
	}

	/** Out of the door with the panic bar, on the yard: two columns of a wall with level ground before them. */
	private static Luogo daCortile(CityRepository.Loaded data, String town, int b) {
		for (Fronts.Front f : Fronts.of(data.data().buildings().get(b), (x, z) -> !CityTerrain.built(data.data(), data.index(), x, z)).all) {
			if (f.yard || f.length() < 7) {
				continue;
			}
			int way = Scena.verso(f.side.dx, f.side.dz);
			boolean up = way == 1 || way == 2; // the first cell of a big piece is at the end to the right of who looks at it from behind
			for (int c = 2; c + 3 < f.length(); c++) {
				if (!f.level(c, c + 1) || f.cuneo(c) != null || f.cuneo(c + 1) != null) {
					continue;
				}
				int first = up ? c + 1 : c, x = f.x(first) + f.side.dx, z = f.z(first) + f.side.dz, ox = f.x(up ? c : c + 1) + f.side.dx, oz = f.z(up ? c : c + 1) + f.side.dz;
				if (passa(data, x, z) && passa(data, ox, oz) && CityTerrain.standY(x, z) == CityTerrain.standY(ox, oz)) {
					Luogo l = davanti(data, town, x, z, way);
					if (l != null) {
						return l;
					}
				}
			}
		}
		return null;
	}

	/** From a door on foot, never off the pavements and the yards: the nearest open ground where there is room for all of them. */
	private static Luogo davanti(CityRepository.Loaded data, String town, int x, int z, int exit) {
		int side = 2 * PASSI + 1, y = CityTerrain.standY(x, z);
		int[] from = new int[side * side], high = new int[side * side];
		java.util.Arrays.fill(from, -2);
		java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
		open.add(new int[] {x, z, 0});
		from[PASSI * side + PASSI] = -1;
		high[PASSI * side + PASSI] = y;
		while (!open.isEmpty()) {
			int[] at = open.poll();
			int cell = (at[1] - z + PASSI) * side + at[0] - x + PASSI;
			if (at[2] >= DA && Math.hypot(at[0] - x, at[1] - z) >= VICINO) {
				int[] before = {from[cell] % side - PASSI + x, from[cell] / side - PASSI + z}; // the sign looks at who comes
				for (int turn = 0; turn < 4; turn++) {
					Luogo l = new Luogo(town, x, z, at[0], at[1], Scena.verso(before[0] - at[0], before[1] - at[1]) + turn & 3, exit, List.of());
					if (libero(data, l) && Comuni.at(at[0], at[1]) != null && Comuni.at(at[0], at[1]).id().equals(town)) {
						return new Luogo(town, x, z, l.mx, l.mz, l.verso, exit, via(data, from, side, x, z, cell));
					}
				}
			}
			if (at[2] >= PASSI) {
				continue;
			}
			for (int way = 0; way < 4; way++) {
				int nx = at[0] + (way == 1 ? 1 : way == 3 ? -1 : 0), nz = at[1] + (way == 2 ? 1 : way == 0 ? -1 : 0), next = (nz - z + PASSI) * side + nx - x + PASSI;
				if (from[next] != -2 || !(at[2] < 2 ? Posto.libero(data, nx, nz) : passa(data, nx, nz))) {
					continue;
				}
				int here = CityTerrain.standY(nx, nz);
				if (Math.abs(here - high[cell]) <= 1) {
					from[next] = cell;
					high[next] = here;
					open.add(new int[] {nx, nz, at[2] + 1});
				}
			}
		}
		return null;
	}

	/** The way found, by its corners: straight where one can go straight. */
	private static List<int[]> via(CityRepository.Loaded data, int[] from, int side, int x, int z, int cell) {
		List<int[]> cells = new ArrayList<>();
		for (int c = cell; c >= 0; c = from[c]) {
			cells.addFirst(new int[] {c % side - PASSI + x, c / side - PASSI + z});
		}
		List<int[]> out = new ArrayList<>();
		out.add(cells.getFirst());
		for (int k = 0; k < cells.size() - 1; ) {
			int far = cells.size() - 1;
			while (far > k + 1 && !dritto(data, cells.get(k), cells.get(far))) {
				far--;
			}
			out.add(cells.get(far));
			k = far;
		}
		return List.copyOf(out);
	}

	/** Whether one goes straight from a column to another. */
	static boolean dritto(CityRepository.Loaded data, int[] a, int[] b) {
		int steps = (int) Math.ceil(Math.hypot(b[0] - a[0], b[1] - a[1]) * 2), last = CityTerrain.standY(a[0], a[1]);
		for (int k = 1; k <= steps; k++) {
			double px = a[0] + 0.5 + (b[0] - a[0]) * (double) k / steps, pz = a[1] + 0.5 + (b[1] - a[1]) * (double) k / steps;
			int here = CityTerrain.standY((int) Math.floor(px), (int) Math.floor(pz));
			if (Math.abs(here - last) > 1) {
				return false;
			}
			last = here;
			for (int c = 0; c < 4; c++) { // with the width of who walks
				if (!passa(data, (int) Math.floor(px + (c % 2 == 0 ? -0.3 : 0.3)), (int) Math.floor(pz + (c < 2 ? -0.3 : 0.3)))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether a class goes by a column, or stands on it: a lawn will do; not the traffic, nor a fence, a tree, water, a sown field, a graveyard. */
	static boolean passa(CityRepository.Loaded data, int x, int z) {
		if (!Posto.libero(data, x, z) || Cunei.qui(data.data(), data.index(), x, z)) {
			return false;
		}
		int road = StreetLevels.pick(data.data(), data.index(), x, z, true).road();
		if (road >= 0) {
			var rd = data.data().roads().get(road);
			if (rd.kind() == RoadKind.RAIL || rd.kind() == RoadKind.STEPS || StreetLevels.carriageway(rd)) {
				return false;
			}
		}
		for (int b : data.index().barriers(x, z, x, z)) {
			if (data.data().barriers().get(b).line().distance(x * 10 + 5, z * 10 + 5) < 11) {
				return false;
			}
		}
		for (int t : data.index().trees(x, z, x, z)) {
			var tree = data.data().trees().get(t);
			if (Math.abs(tree.blockX() - x) <= 1 && Math.abs(tree.blockZ() - z) <= 1) {
				return false;
			}
		}
		for (int a : data.index().areas(x, z, x, z)) {
			var area = data.data().areas().get(a);
			switch (area.kind()) {
				case WATER, SALT_POND, WETLAND, CEMETERY, MILITARY, RAILWAY, FARMLAND, VINEYARD, ORCHARD -> {
					if (area.shape().containsBlock(x, z)) {
						return false;
					}
				}
				default -> {
				}
			}
		}
		return true;
	}

	/** Room for all of them before the sign, and for the two beside it. */
	private static boolean libero(CityRepository.Loaded data, Luogo l) {
		int y = CityTerrain.standY(l.mx, l.mz), sx = l.verso % 2 == 0 ? 2 : 0, sz = 2 - sx;
		if (!passa(data, l.mx, l.mz) || !passa(data, l.mx + sx, l.mz + sz) || !passa(data, l.mx - sx, l.mz - sz)) {
			return false;
		}
		for (int k = 0; k < 9; k++) { // not against a wall, where the shutters and the rain pipes are
			if (!Posto.libero(data, l.mx + k % 3 - 1, l.mz + k / 3 - 1)) {
				return false;
			}
		}
		for (int k = 0; k <= CLASSE; k++) { // for each of them, the one who comes last too
			double[] at = l.posto(k);
			int px = (int) Math.floor(at[0]), pz = (int) Math.floor(at[1]);
			if (!passa(data, px, pz) || Math.abs(CityTerrain.standY(px, pz) - y) > 1) {
				return false;
			}
		}
		return true;
	}

	/** The answers to «how many are there»: the right one among them, in an order of its own. */
	static int[] quanti(int there, long seed) {
		int shift = (int) Math.floorMod(seed, 3L);
		return new int[] {there - shift, there + 1 - shift, there + 2 - shift};
	}
}
