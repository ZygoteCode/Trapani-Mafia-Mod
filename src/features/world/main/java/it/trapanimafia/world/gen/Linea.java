package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import it.trapanimafia.world.gen.monument.Monument;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the walls that run askew really pass (phase 32-bis [NC2-12]), column of the plan by column: for the cell of a wall, the two ends of its stretch of the true line; for the cells before it, the
 * same wall and how far they are from it. The blocks of the world stay on the grid: this is for who draws them. Pure function of the data; what has been worked out is kept, a chunk at a time.
 */
public final class Linea {
	/** One side of a cell of wall: which front it is of, which column of it. */
	public record Lato(Fronts di, Front fronte, int c) {
		public Side side() {
			return fronte.side;
		}

		/** Whether another one is the same stretch of wall going on. */
		boolean segue(Lato o) {
			return o != null && o.fronte.side == fronte.side;
		}
	}

	/**
	 * A corner of a house, where the end ({@code capo}: 0, 1) of a wall that looks north or south meets that of one that looks west or east. Inwards, a cell stands before both walls at once; outwards,
	 * one touches only the corner.
	 */
	public record Angolo(Lato uno, int capo, Lato altro, int altroCapo, boolean rientrante) {
	}

	/** A column of the plan: the sides it has as a wall; or, before a wall, that wall and how many blocks from its cell (1, 2); and the corner it stands in. */
	public static final class Cella {
		public final Lato[] muro;
		public final Lato[] davanti;
		public final int[] lontano;
		public final Angolo angolo;

		Cella(Lato[] wall, Lato[] before, int[] far, Angolo corner) {
			muro = wall;
			davanti = before;
			lontano = far;
			angolo = corner;
		}
	}

	/** Where the walls are drawn on their line: nowhere, in a stretch of the Corso, in all the town and the province. */
	public enum Dove {
		NO, PROVA, TUTTO;

		public static Dove di(String word) {
			return "tutto".equals(word) ? TUTTO : "no".equals(word) ? NO : PROVA;
		}
	}

	/** The stretch of the trial: the houses of the Corso Vittorio Emanuele from the Cathedral towards the sea, those whose middle is in it. */
	public static final int[] PROVA = {-570, 150, -425, 262};
	private static volatile Dove dove = Dove.PROVA;

	/** On a server as its settings say, on a screen as the server does. */
	public static synchronized void dove(Dove where) {
		if (dove != where) {
			dove = where;
			versione++;
		}
	}

	public static Dove dove() {
		return dove;
	}

	private static volatile int versione;

	/** Whether the walls of a house are among those drawn on their line. */
	static boolean tocca(it.trapanimafia.world.city.CityFeatures.Building house) {
		if (dove != Dove.PROVA) {
			return dove == Dove.TUTTO;
		}
		var p = house.shape();
		int[] xs = p.ringX(0), zs = p.ringZ(0);
		double x = (java.util.Arrays.stream(xs).min().orElse(0) + java.util.Arrays.stream(xs).max().orElse(0)) / 20.0, z = (java.util.Arrays.stream(zs).min().orElse(0) + java.util.Arrays.stream(zs).max().orElse(0)) / 20.0;
		return x >= PROVA[0] && z >= PROVA[1] && x <= PROVA[2] && z <= PROVA[3];
	}

	private static final class Appunti {
		volatile int versione = -1;
		final Map<Integer, Fronts> fronti = new ConcurrentHashMap<>();
		final Map<Long, Cella[]> pezzi = new ConcurrentHashMap<>();
	}

	private static final Derivato<Appunti> NOTI = new Derivato<>((data, index) -> new Appunti());
	private static final Cella[] NIENTE = new Cella[0];
	/** How many chunks are remembered. */
	private static final int TANTI = 6_000;
	private static final Lato[] NESSUNO = {};

	private Linea() {
	}

	private static Fronts fronti(CityData data, CityIndex index, int building) {
		return NOTI.of(data).fronti.computeIfAbsent(building, k -> Fronts.of(data.buildings().get(k), (x, z) -> !CityTerrain.built(data, index, x, z)));
	}

	/** What a column of the plan has to do with a wall that runs askew; null for nearly all of them. */
	public static Cella di(CityData data, CityIndex index, int x, int z) {
		if (dove == Dove.NO) {
			return null;
		}
		Appunti notes = NOTI.of(data);
		Map<Long, Cella[]> known = notes.pezzi;
		if (notes.versione != versione) {
			known.clear();
			notes.fronti.clear();
			notes.versione = versione;
		}
		long key = (long) (x >> 4) << 32 | z >> 4 & 0xFFFFFFFFL;
		Cella[] here = known.get(key);
		if (here == null) {
			if (known.size() > TANTI) {
				known.clear();
			}
			known.put(key, here = pezzo(data, index, x >> 4 << 4, z >> 4 << 4));
		}
		return here == NIENTE ? null : here[(z & 15) << 4 | x & 15];
	}

	private static Cella[] pezzo(CityData data, CityIndex index, int x0, int z0) {
		List<Lato>[] wall = null, before = null;
		List<Integer>[] far = null;
		Angolo[] corners = new Angolo[256];
		for (int b : index.buildings(x0 - 3, z0 - 3, x0 + 18, z0 + 18)) {
			if (!tocca(data.buildings().get(b)) || Monument.ofBuilding(data, b) != null) {
				continue; // they have plans of their own
			}
			Fronts all = fronti(data, index, b);
			for (Front f : all.all) {
				for (int end = 0; end <= 1 && f.side.alongX(); end++) {
					corner(all, f, end, corners, x0, z0);
				}
				for (int c = 0; c < f.length(); c++) {
					int x = f.x(c), z = f.z(c);
					if (x < x0 - 2 || x > x0 + 17 || z < z0 - 2 || z > z0 + 17 || !f.storto(c) && !accanto(all, f, c)) {
						continue;
					}
					if (wall == null) {
						wall = nuove();
						before = nuove();
						far = nuove();
					}
					Lato l = new Lato(all, f, c);
					if (x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16) {
						metti(wall, z - z0 << 4 | x - x0, l);
					}
					for (int k = 1; k <= (f.storto(c) ? 2 : 1); k++) {
						int ox = x + f.side.dx * k - x0, oz = z + f.side.dz * k - z0;
						if (ox >= 0 && ox < 16 && oz >= 0 && oz < 16) {
							metti(before, oz << 4 | ox, l);
							metti(far, oz << 4 | ox, k);
						}
					}
				}
			}
		}
		if (wall == null) {
			return NIENTE;
		}
		Cella[] out = new Cella[256];
		for (int i = 0; i < 256; i++) {
			if (wall[i] != null || before[i] != null || corners[i] != null) {
				out[i] = new Cella(wall[i] == null ? NESSUNO : wall[i].toArray(Lato[]::new), before[i] == null ? NESSUNO : before[i].toArray(Lato[]::new),
						far[i] == null ? new int[0] : far[i].stream().mapToInt(k -> k).toArray(), corners[i]);
			}
		}
		return out;
	}

	/** Notes the cell of the corner a wall that looks north or south has at an end, when one of the two walls runs askew. */
	private static void corner(Fronts all, Front f, int end, Angolo[] out, int x0, int z0) {
		int c = end == 0 ? 0 : f.length() - 1, x = f.x(c), z = f.z(c), step = end == 0 ? -1 : 1;
		Front g = angolo(all, f, c, end);
		boolean inward = g == null;
		int theirs = f.side == Side.SOUTH ? 1 : 0, ox = x + step, oz = z + f.side.dz, d;
		if (inward) { // the wall that comes out beside the cell before this one, and looks at it
			g = all.at(x + step, z + f.side.dz, step > 0 ? Side.WEST : Side.EAST);
			if (g == null) {
				return;
			}
			d = g.column(x + step, z + f.side.dz);
			theirs = 1 - theirs;
			ox = x;
			if (d != (theirs == 0 ? 0 : g.length() - 1)) {
				return;
			}
		} else {
			d = g.column(x, z);
		}
		if ((f.storto(c) || g.storto(d)) && ox >= x0 && ox < x0 + 16 && oz >= z0 && oz < z0 + 16) {
			out[oz - z0 << 4 | ox - x0] = new Angolo(new Lato(all, f, c), end, new Lato(all, g, d), theirs, inward);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T> List<T>[] nuove() {
		return new List[256];
	}

	private static <T> void metti(List<T>[] in, int i, T what) {
		if (in[i] == null) {
			in[i] = new ArrayList<>(2);
		}
		in[i].add(what);
	}

	/** Whether a straight column ends at the corner of a wall that is not: its last cell has to reach that. */
	private static boolean accanto(Fronts all, Front f, int c) {
		for (int end = 0; end <= 1; end++) {
			Front g = angolo(all, f, c, end);
			if (g != null && g.storto(g.column(f.x(c), f.z(c)))) {
				return true;
			}
		}
		return false;
	}

	/** The front that goes on round the corner at an end (0 or 1) of a column: that of the same cell, on the side the column looks to; null when there is none, or when the front goes on. */
	static Front angolo(Fronts all, Front f, int c, int end) {
		if (end == 0 ? c != 0 : c != f.length() - 1) {
			return null;
		}
		Side round = f.side.alongX() ? end == 1 ? Side.EAST : Side.WEST : end == 1 ? Side.SOUTH : Side.NORTH;
		Front g = all.at(f.x(c), f.z(c), round);
		if (g == null) {
			return null;
		}
		int d = g.column(f.x(c), f.z(c)), theirs = f.side == Side.SOUTH || f.side == Side.EAST ? 1 : 0;
		return (theirs == 0 ? d == 0 : d == g.length() - 1) ? g : null;
	}

	/** The end (0 the lower coordinate, 1 the higher) of a column on the true line, in the plan: {x, z}. */
	static double[] punto(Front f, int c, int end) {
		double along = f.from + c + end, across = f.linea(c, end);
		return f.side.alongX() ? new double[] {along, across} : new double[] {across, along};
	}

	/** The way out of a wall, a block long: at right angles to its true line, or to the grid where it is straight. */
	static double[] fuori(Front f, int c) {
		double[] a = punto(f, c, 0), b = punto(f, c, 1);
		double ux = b[0] - a[0], uz = b[1] - a[1], n = Math.hypot(ux, uz), s = -uz * f.side.dx + ux * f.side.dz < 0 ? -1 : 1;
		return new double[] {-uz / n * s, ux / n * s};
	}

	/** Where two walls meet at a corner of the house: the point both of their lines pass by; null when they never do, or too far from there. */
	static double[] incontro(Front f, int c, Front g, int d) {
		double[] a = punto(f, c, 0), b = punto(f, c, 1), p = punto(g, d, 0), q = punto(g, d, 1);
		double ux = b[0] - a[0], uz = b[1] - a[1], vx = q[0] - p[0], vz = q[1] - p[1], cross = ux * vz - uz * vx;
		if (Math.abs(cross) < 0.15) {
			return null;
		}
		double t = ((p[0] - a[0]) * vz - (p[1] - a[1]) * vx) / cross;
		double[] at = {a[0] + ux * t, a[1] + uz * t};
		return Math.hypot(at[0] - f.x(c) - 0.5, at[1] - f.z(c) - 0.5) > 2.4 ? null : at;
	}
}
