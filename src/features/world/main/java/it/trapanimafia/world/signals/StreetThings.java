package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Fixture;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.SignWords;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * What stands along the streets (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 4.2 and 4.4). First what OpenStreetMap has seen:
 * stops and give-ways, limits, the boards at the gates of the towns, level crossings, milestones, drinking fountains, letter boxes,
 * bins, racks, meters, notice boards, playgrounds. Then the signs that follow from how the streets are: one way and no entry at the
 * two ends of the one-way streets, the crossings of the larger streets, the pedestrian areas with their bollards, the car parks, the
 * schools, the hairpins of the mountain road. Each on the right of those who must read it, on the pavement, looking at them.
 * <p>
 * Pure function of the dataset; the generator puts the pieces up where it finds the cells free.
 */
public final class StreetThings {
	/**
	 * A piece of the furniture.
	 *
	 * @param x     the column of its first cell
	 * @param y     over the street, 1 for what stands on the ground
	 * @param way   the side it looks at: 0 north, 1 east, 2 south, 3 west
	 * @param state more of its state, as {@code turni=true}; empty for nothing
	 * @param words what is written on it, or null; {@code part} is the cell that keeps them
	 */
	public record Thing(String piece, int x, int y, int z, int way, String state, List<String> words, int part) {
	}

	/** What a sign at a junction asks of those who arrive: where they stop, which way they go, whether they must stop or only give way (phase 19 [UL-15]). */
	public record Obbligo(double x, double z, double hx, double hz, boolean stop) {
	}

	private record Known(List<Thing> all, Map<Long, List<Thing>> chunks, Map<Long, List<Obbligo>> obblighi) {
	}

	private static final Derivato<Known> KEPT = new Derivato<>(StreetThings::work);

	private final CityData data;
	private final CityIndex index;
	private final List<Thing> out = new ArrayList<>();
	private final List<Obbligo> obblighi = new ArrayList<>();
	private final Set<Long> taken = new HashSet<>();
	/** The vertices of the streets for cars, by position: {road, vertex}. */
	private final Map<Long, List<int[]>> corners = new HashMap<>();

	private StreetThings(CityData data, CityIndex index) {
		this.data = data;
		this.index = index;
	}

	private static Known known(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	private static Known work(CityData data, CityIndex index) {
		StreetThings made = made(data, index);
		List<Thing> all = List.copyOf(made.out);
		Map<Long, List<Thing>> chunks = new HashMap<>();
		for (Thing t : all) {
			// a big piece may reach into the chunk beside
			Set<Long> keys = new HashSet<>();
			for (int dx = -3; dx <= 3; dx += 3) {
				for (int dz = -3; dz <= 3; dz += 3) {
					keys.add(key(t.x + dx >> 4, t.z + dz >> 4));
				}
			}
			keys.forEach(c -> chunks.computeIfAbsent(c, n -> new ArrayList<>()).add(t));
		}
		Map<Long, List<Obbligo>> signs = new HashMap<>();
		for (Obbligo o : made.obblighi) {
			signs.computeIfAbsent(key((int) Math.floor(o.x) >> 5, (int) Math.floor(o.z) >> 5), n -> new ArrayList<>()).add(o);
		}
		return new Known(all, chunks, signs);
	}

	/** Everything there is in the city. */
	public static List<Thing> of(CityData data, CityIndex index) {
		return known(data, index).all;
	}

	/** What the signs ask of who drives, in the squares of thirty-two blocks about a place. */
	public static List<Obbligo> obblighi(CityData data, CityIndex index, double x, double z) {
		Map<Long, List<Obbligo>> all = known(data, index).obblighi;
		List<Obbligo> near = new ArrayList<>();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				near.addAll(all.getOrDefault(key(((int) Math.floor(x) >> 5) + dx, ((int) Math.floor(z) >> 5) + dz), List.of()));
			}
		}
		return near;
	}

	/** What may stand, at least in part, in a chunk. */
	public static List<Thing> in(CityData data, CityIndex index, int chunkX, int chunkZ) {
		return known(data, index).chunks.getOrDefault(key(chunkX, chunkZ), List.of());
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	public static List<Thing> plan(CityData data, CityIndex index) {
		return List.copyOf(made(data, index).out);
	}

	private static StreetThings made(CityData data, CityIndex index) {
		StreetThings s = new StreetThings(data, index);
		s.vertices();
		for (Fixture f : data.fixtures()) {
			s.fixture(f);
		}
		s.borders();
		if (!data.city()) {
			s.gates();
		}
		s.levelCrossings();
		s.playgrounds();
		s.oneWays();
		s.pedestrianAreas();
		s.planters();
		s.avenueLamps();
		s.masts(MASTS, "torre_faro", -330, 170, 45, 5);
		s.masts(CANDELABRA, "lampione_grande", -880, -340, 28, 1);
		s.crossings();
		s.bollards();
		s.carParks();
		s.schools();
		s.hairpins();
		s.litterBins();
		s.hydrants();
		return s;
	}

	// ------------------------------------------------------------------ the ground

	/** The side of the blocks nearest to a direction. */
	static int way(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	/** Whether a post can stand on a column: ground, off the carriageways, the fences and the trees, nothing of ours beside it. */
	private boolean free(int x, int z, boolean carriageway) {
		if (taken.contains(key(x, z)) || !CityTerrain.land(data, x, z) || CityTerrain.built(data, index, x, z) || !carriageway && !BusStops.offCarriageway(data, index, x + 0.5, z + 0.5)) {
			return false;
		}
		for (int b : index.barriers(x - 1, z - 1, x + 1, z + 1)) {
			Barrier barrier = data.barriers().get(b);
			if (barrier.line().distance(x * 10 + 5, z * 10 + 5) < 11) {
				return false;
			}
		}
		for (int t : index.trees(x, z, x, z)) {
			var tree = data.trees().get(t);
			if (Math.abs(tree.blockX() - x) <= 1 && Math.abs(tree.blockZ() - z) <= 1) {
				return false;
			}
		}
		for (int d = 0; d < 4; d++) { // not before a door
			int nx = x + (d == 1 ? 1 : d == 3 ? -1 : 0), nz = z + (d == 2 ? 1 : d == 0 ? -1 : 0);
			for (int b : index.buildings(nx, nz, nx, nz)) {
				for (var l : data.buildings().get(b).lots()) {
					if (l.doorX() == nx && l.doorZ() == nz) {
						return false;
					}
				}
			}
		}
		return true;
	}

	private void add(String piece, int x, int y, int z, int way, String state, List<String> words, int part) {
		taken.add(key(x, z));
		out.add(new Thing(piece, x, y, z, way, state, words, part));
	}

	private void add(String piece, int[] cell, int way) {
		if (cell != null) {
			add(piece, cell[0], 1, cell[1], way, "", null, 0);
		}
	}

	/** The pavement on the right of those who go {@code (hx, hz)} through a point of a street {@code half} blocks wide on each side; null for none. */
	private int[] right(double x, double z, double hx, double hz, double half) {
		for (double off : new double[] {1.2, 1.9, 2.6}) {
			for (double along : new double[] {0, -1.2, 1.2, -2.4, 2.4}) {
				int cx = (int) Math.floor(x - hz * (half + off) + hx * along), cz = (int) Math.floor(z + hx * (half + off) + hz * along);
				if (free(cx, cz, false)) {
					return new int[] {cx, cz};
				}
			}
		}
		return null;
	}

	/** The free column nearest to a point, within {@code reach}; null for none. */
	private int[] near(double x, double z, int reach) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		int[] best = null;
		double least = reach + 0.5;
		for (int dz = -reach; dz <= reach; dz++) {
			for (int dx = -reach; dx <= reach; dx++) {
				double d = Math.hypot(bx + dx + 0.5 - x, bz + dz + 0.5 - z);
				if (d < least && free(bx + dx, bz + dz, false)) {
					least = d;
					best = new int[] {bx + dx, bz + dz};
				}
			}
		}
		return best;
	}

	private static double half(Road r) {
		return Math.max(1.0, r.widthDm() / 20.0);
	}

	/** The street for cars nearest to a point within some blocks, or null. */
	private Road road(double x, double z, double within) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z), w = (int) Math.ceil(within);
		Road best = null;
		double least = within;
		for (int ri : index.roads(bx - w, bz - w, bx + w, bz + w)) {
			Road r = data.roads().get(ri);
			if (r.kind().carriesCars() && r.kind() != RoadKind.TRACK && r.layer() == 0 && r.line().size() > 1) {
				double d = Math.sqrt(SignalPlan.distanceSq(r.line(), x, z));
				if (d < least) {
					least = d;
					best = r;
				}
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ what the map has

	private static final Set<String> LIMITS = Set.of("30", "40", "50", "80", "100");

	private void fixture(Fixture f) {
		double x = f.xDm() / 10.0, z = f.zDm() / 10.0;
		String note = f.note() < 0 ? null : data.string(f.note());
		switch (data.string(f.what())) {
			case "stop" -> atJunction(x, z, note, "cartello_stop");
			case "precedenza" -> atJunction(x, z, note, "cartello_precedenza");
			case "limite" -> {
				if (LIMITS.contains(note)) {
					int[] at = facing(x, z, null);
					if (at != null) {
						add("cartello_limite_" + note, new int[] {at[0], at[1]}, at[2]);
					}
				}
			}
			case "citta" -> {
				int[] at = note == null ? null : facing(x, z, note);
				int[] two = at == null ? null : pair(at[0], at[1], at[2]);
				if (two != null) {
					taken.add(key(two[2], two[3]));
					add("cartello_citta", two[0], 1, two[1], at[2], "", SignWords.fit(note, 25, 6.4, 0.5), 4);
				}
			}
			case "miliare" -> {
				Road r = road(x, z, 8);
				double[] axis = r == null ? null : SignalPlan.tangent(r.line(), x, z);
				int[] at = r == null ? null : right(x, z, axis[0], axis[1], half(r));
				if (at != null && note != null) {
					add("pietra_miliare", at[0], 1, at[1], way(-axis[0], -axis[1]), "", List.of("km", note), 0);
				}
			}
			case "fontanella" -> {
				int[] at = near(x, z, 4);
				if (at != null) {
					add("fontanella", at[0], 1, at[1], towardStreet(at), "turni".equals(note) ? "turni=true" : "", null, 0);
				}
			}
			case "cestino" -> simple("cestino_rifiuti", x, z);
			case "cassetta_lettere" -> simple("cassetta_lettere", x, z);
			case "ricarica" -> simple("colonnina_ricarica", x, z);
			case "parchimetro" -> simple("parchimetro", x, z);
			case "bacheca" -> simple("bacheca", x, z);
			case "sos" -> simple("colonnina_sos", x, z);
			case "rastrelliera" -> row("rastrelliera", x, z, List.of("rastrelliera"));
			case "cassonetto" -> row("cassonetto", x, z, List.of("cassonetto_verde", "cassonetto_azzurro", "cassonetto_giallo"));
			case "paletto", "dissuasore" -> {
				// they stand on the street itself, where the map has them
				int bx = f.blockX(), bz = f.blockZ();
				if (free(bx, bz, true)) {
					add(data.string(f.what()), new int[] {bx, bz}, 0);
				}
			}
			case "defibrillatore" -> onWall("defibrillatore", x, z, 2);
			case "votiva" -> {
				// on the wall of a house, or by itself along the path
				if (!onWall("edicola_votiva", x, z, 2)) {
					simple("edicola_votiva", x, z);
				}
			}
			case "meridiana" -> onWall("meridiana", x, z, 4);
			default -> {
			}
		}
	}

	private int towardStreet(int[] cell) {
		double x = cell[0] + 0.5, z = cell[1] + 0.5;
		Road r = road(x, z, 14);
		if (r == null) {
			return (int) Math.floorMod(CityHash.mix(cell[0] * 31L + cell[1]), 4);
		}
		double[] q = BusStops.nearestPoint(r, x, z);
		return way(q[0] - x, q[1] - z);
	}

	/** Two free columns on the same level, side by side across the view of who looks at a piece, the nearest to a place: {x, z, x, z}. */
	private int[] pair(int x, int z, int way) {
		int dx = way == 0 ? 1 : way == 2 ? -1 : 0, dz = way == 1 ? 1 : way == 3 ? -1 : 0;
		int[] best = null;
		double least = 5;
		for (int oz = -4; oz <= 4; oz++) {
			for (int ox = -4; ox <= 4; ox++) {
				int cx = x + ox, cz = z + oz;
				double d = Math.hypot(ox, oz);
				if (d < least && free(cx, cz, false) && free(cx + dx, cz + dz, false) && CityTerrain.streetY(cx, cz) == CityTerrain.streetY(cx + dx, cz + dz)) {
					least = d;
					best = new int[] {cx, cz, cx + dx, cz + dz};
				}
			}
		}
		return best;
	}

	private void simple(String piece, double x, double z) {
		int[] at = near(x, z, 4);
		if (at != null) {
			add(piece, at, towardStreet(at));
		}
	}

	/** Pieces two blocks long one after the other, along the street, as many as find room. */
	private void row(String what, double x, double z, List<String> pieces) {
		int[] at = near(x, z, 5);
		if (at == null) {
			return;
		}
		int way = towardStreet(at), dx = way == 0 ? 1 : way == 2 ? -1 : 0, dz = way == 1 ? 1 : way == 3 ? -1 : 0; // to the right of the piece, seen from behind
		int cx = at[0], cz = at[1], level = CityTerrain.streetY(cx, cz);
		for (String piece : pieces) {
			if (!free(cx, cz, false) || !free(cx + dx, cz + dz, false) || CityTerrain.streetY(cx, cz) != level || CityTerrain.streetY(cx + dx, cz + dz) != level) {
				return;
			}
			taken.add(key(cx + dx, cz + dz));
			add(piece, new int[] {cx, cz}, way);
			cx += 2 * dx;
			cz += 2 * dz;
		}
	}

	/** On the wall of a house nearest to a point, {@code y} blocks over the street. */
	private boolean onWall(String piece, double x, double z, int y) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		int[] best = null;
		double least = 9;
		for (int dz = -8; dz <= 8; dz++) {
			for (int dx = -8; dx <= 8; dx++) {
				int cx = bx + dx, cz = bz + dz;
				double d = Math.hypot(cx + 0.5 - x, cz + 0.5 - z);
				if (d >= least || !free(cx, cz, true)) {
					continue;
				}
				for (int w = 0; w < 4; w++) {
					int wx = cx - (w == 1 ? 1 : w == 3 ? -1 : 0), wz = cz - (w == 2 ? 1 : w == 0 ? -1 : 0);
					if (CityTerrain.built(data, index, wx, wz)) {
						least = d;
						best = new int[] {cx, cz, w};
					}
				}
			}
		}
		if (best != null) {
			add(piece, best[0], y, best[1], best[2], "", null, 0);
		}
		return best != null;
	}

	/** A sign that the map has beside a junction, for those who arrive there. */
	private void atJunction(double x, double z, String direction, String piece) {
		Road r = road(x, z, 4);
		if (r == null) {
			return;
		}
		Polyline2 l = r.line();
		double[] axis = SignalPlan.tangent(l, x, z);
		boolean back;
		if ("backward".equals(direction)) {
			back = true;
		} else if ("forward".equals(direction) || r.hasFlag(CityEnums.FLAG_ONEWAY)) {
			back = false;
		} else { // towards the end of the street that is nearer
			back = Math.hypot(l.x(0) / 10.0 - x, l.z(0) / 10.0 - z) < Math.hypot(l.x(l.size() - 1) / 10.0 - x, l.z(l.size() - 1) / 10.0 - z);
		}
		double hx = back ? -axis[0] : axis[0], hz = back ? -axis[1] : axis[1];
		add(piece, right(x, z, hx, hz, half(r)), way(-hx, -hz));
		obblighi.add(new Obbligo(x, z, hx, hz, piece.equals("cartello_stop")));
	}

	/**
	 * Where a sign of the map stands and which way it looks: {x, z, way}. A node beside the street is for those who have it on their
	 * right; one on the street itself for those who arrive in the town it names, or go along it.
	 */
	private int[] facing(double x, double z, String town) {
		Road r = road(x, z, 16);
		if (r == null) {
			return null;
		}
		double[] axis = SignalPlan.tangent(r.line(), x, z), q = BusStops.nearestPoint(r, x, z);
		double aside = (x - q[0]) * -axis[1] + (z - q[1]) * axis[0]; // to the right of the axis
		double way = aside < -0.5 ? -1 : 1;
		if (Math.abs(aside) <= 0.5 && town != null) {
			double[] middle = middle(town, x, z);
			way = middle != null && (middle[0] - x) * axis[0] + (middle[1] - z) * axis[1] < 0 ? -1 : 1;
		}
		double hx = axis[0] * way, hz = axis[1] * way;
		int[] at = Math.abs(aside) > half(r) ? near(x, z, 3) : null;
		at = at == null ? right(q[0], q[1], hx, hz, half(r)) : at;
		return at == null ? null : new int[] {at[0], at[1], way(-hx, -hz)};
	}

	/**
	 * The signs at the entrance of the hamlets of Misiliscemi (docs/studi/TRAPANI.md, 22): the comune was born in 2021 out of the hamlets of the south, and the sign
	 * says the name of the hamlet and, under it, of its comune, facing whoever comes in. Marausa is where the study places it.
	 */
	private void borders() {
		List<Object[]> hamlets = new ArrayList<>();
		for (Poi p : data.pois()) {
			String name = data.string(p.name());
			if (p.kind() == PoiKind.QUARTIERE && "Misiliscemi".equals(it.trapanimafia.world.CityPlaces.comuneOf(name))) {
				hamlets.add(new Object[] {name, p.xDm() / 10.0, p.zDm() / 10.0});
			}
		}
		hamlets.add(new Object[] {"Marausa", -539.0, 8662.0});
		List<double[]> put = new ArrayList<>();
		for (Object[] h : hamlets) {
			String name = (String) h[0];
			double cx = (double) h[1], cz = (double) h[2], reach = 420;
			for (Road r : data.roads()) {
				RoadKind k = r.kind();
				if (k != RoadKind.PRIMARY && k != RoadKind.SECONDARY && k != RoadKind.TERTIARY && k != RoadKind.TRUNK && k != RoadKind.UNCLASSIFIED || r.layer() != 0) {
					continue;
				}
				for (int i = 1; i < r.line().size(); i++) {
					double ax = r.line().x(i - 1) / 10.0, az = r.line().z(i - 1) / 10.0, bx = r.line().x(i) / 10.0, bz = r.line().z(i) / 10.0;
					double da = Math.hypot(ax - cx, az - cz) - reach, db = Math.hypot(bx - cx, bz - cz) - reach;
					if (da * db > 0) {
						continue;
					}
					double f = da / (da - db), x = ax + (bx - ax) * f, z = az + (bz - az) * f;
					if (put.stream().anyMatch(q -> Math.hypot(q[0] - x, q[1] - z) < 150)) {
						continue;
					}
					put.add(new double[] {x, z});
					int[] at = facing(x, z, name);
					int[] two = at == null ? null : pair(at[0], at[1], at[2]);
					if (two != null) {
						taken.add(key(two[2], two[3]));
						List<String> words = new ArrayList<>(SignWords.fit(name, 25, 6.4, 0.5));
						words.add("Comune di Misiliscemi");
						add("cartello_citta", two[0], 1, two[1], at[2], "", words, 4);
					}
				}
			}
		}
	}

	/** From how closely the houses stand one is in the town; how little is built on where the country still is. */
	private static final double WITHIN = 0.10, WITHOUT = 0.055;
	/** How far from the middle of a town its gates are looked for, and how far one from the other, in blocks; how many it has at most. */
	private static final int REACH = 3400, APART = 320, GATES = 12;

	/** A gate of a town: where a road comes in, and which way. */
	public record Porta(String comune, double x, double z, double hx, double hz) {
	}

	/**
	 * The gates of the towns of the province (phase 20 [PV-3]): where a road comes out of the fields and in among the houses, the farthest first, never two close to each
	 * other. From the houses alone: OpenStreetMap has almost none of these signs.
	 */
	public static List<Porta> gates(CityData data) {
		it.trapanimafia.world.gen.Abitato lived = it.trapanimafia.world.gen.Abitato.of(data);
		List<Porta> out = new ArrayList<>();
		for (it.trapanimafia.core.provincia.Comuni.Profilo town : it.trapanimafia.core.provincia.Comuni.all()) {
			it.trapanimafia.core.provincia.Mappa.Confini c = it.trapanimafia.core.provincia.Mappa.get().confini(town.istat());
			if (c == null || c.x() < data.regionMinX() - REACH || c.x() > data.regionMaxX() + REACH || c.z() < data.regionMinZ() - REACH || c.z() > data.regionMaxZ() + REACH) {
				continue;
			}
			List<Porta> found = new ArrayList<>();
			for (Road r : data.roads()) {
				RoadKind k = r.kind();
				if (k != RoadKind.PRIMARY && k != RoadKind.SECONDARY && k != RoadKind.TERTIARY && k != RoadKind.TRUNK && k != RoadKind.UNCLASSIFIED || r.layer() != 0
						|| Math.max(r.line().minX / 10 - c.x(), c.x() - r.line().maxX / 10) > REACH || Math.max(r.line().minZ / 10 - c.z(), c.z() - r.line().maxZ / 10) > REACH) {
					continue;
				}
				for (int i = 1; i < r.line().size(); i++) {
					double ax = r.line().x(i - 1) / 10.0, az = r.line().z(i - 1) / 10.0, bx = r.line().x(i) / 10.0, bz = r.line().z(i) / 10.0, length = Math.hypot(bx - ax, bz - az);
					for (double at = 0; at < length; at += 10) {
						double x = ax + (bx - ax) * at / length, z = az + (bz - az) * at / length, hx = (bx - ax) / length, hz = (bz - az) / length;
						if ((c.x() - x) * hx + (c.z() - z) * hz < 0) {
							hx = -hx; // the way that goes to the town
							hz = -hz;
						}
						if (lived.at((int) x, (int) z) >= WITHIN && lived.at((int) (x - 10 * hx), (int) (z - 10 * hz)) < WITHIN && Math.hypot(c.x() - x, c.z() - z) < REACH
								&& mean(lived, x, z, -hx, -hz, 9) < WITHOUT && mean(lived, x, z, hx, hz, 6) >= WITHIN && data.inRegion((int) x, (int) z)
								&& town.equals(it.trapanimafia.core.provincia.Comuni.at(x, z))) {
							found.add(new Porta(town.nome(), x, z, hx, hz));
						}
					}
				}
			}
			found.sort(java.util.Comparator.comparingDouble(p -> -Math.hypot(p.x - c.x(), p.z - c.z())));
			List<Porta> kept = new ArrayList<>();
			for (Porta p : found) {
				if (kept.size() < GATES && kept.stream().noneMatch(q -> Math.hypot(q.x - p.x, q.z - p.z) < APART)) {
					kept.add(p);
				}
			}
			out.addAll(kept);
		}
		return out;
	}

	private static double mean(it.trapanimafia.world.gen.Abitato lived, double x, double z, double hx, double hz, int steps) {
		double sum = 0;
		for (int k = 1; k <= steps; k++) {
			sum += lived.at((int) (x + 10 * k * hx), (int) (z + 10 * k * hz));
		}
		return sum / steps;
	}

	/** At each gate the name of the town with how many live there, and a little farther in the limit of fifty. */
	private void gates() {
		for (Porta p : gates(data)) {
			Road r = road(p.x, p.z, 12);
			int[] at = r == null ? null : right(p.x, p.z, p.hx, p.hz, half(r)), two = at == null ? null : pair(at[0], at[1], way(-p.hx, -p.hz));
			if (two == null) {
				continue;
			}
			taken.add(key(two[2], two[3]));
			List<String> words = new ArrayList<>(SignWords.fit(p.comune, 25, 6.4, 0.5));
			for (it.trapanimafia.core.provincia.Comuni.Profilo town : it.trapanimafia.core.provincia.Comuni.all()) {
				if (town.nome().equals(p.comune)) {
					words.add(String.format(java.util.Locale.ITALY, "%,d abitanti", town.abitanti()));
				}
			}
			add("cartello_citta", two[0], 1, two[1], way(-p.hx, -p.hz), "", words, 4);
			int[] limit = right(p.x + 14 * p.hx, p.z + 14 * p.hz, p.hx, p.hz, half(r));
			if (limit != null) {
				add("cartello_limite_50", limit, way(-p.hx, -p.hz));
			}
			// the panel that says how fast one is going (phase 19 [NC3-125]): farther in, on the main roads
			double[] in = it.trapanimafia.world.RoadWalk.along(r, p.x, p.z, p.hx, p.hz, 46);
			double yaw = Math.toRadians(in[2]), hx = -Math.sin(yaw), hz = Math.cos(yaw);
			add("pannello_velocita", right(in[0], in[1], hx, hz, half(r)), way(-hx, -hz));
		}
	}

	/** The middle of the town or the quarter of a name nearest to a point, or null. */
	private double[] middle(String town, double x, double z) {
		double[] best = null;
		double least = 9000;
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.QUARTIERE && town.equalsIgnoreCase(data.string(p.name()))) {
				double d = Math.hypot(p.xDm() / 10.0 - x, p.zDm() / 10.0 - z);
				if (d < least) {
					least = d;
					best = new double[] {p.xDm() / 10.0, p.zDm() / 10.0};
				}
			}
		}
		return best;
	}

	/** The gates of the railway: one on each side of the rails, on the right of those who arrive, and the triangle some way before. */
	private void levelCrossings() {
		List<Fixture> nodes = new ArrayList<>(data.fixtures().stream().filter(f -> "passaggio_livello".equals(data.string(f.what()))).toList());
		while (!nodes.isEmpty()) {
			Fixture first = nodes.removeFirst();
			List<Fixture> here = new ArrayList<>(List.of(first));
			nodes.removeIf(f -> Math.hypot(f.xDm() - first.xDm(), f.zDm() - first.zDm()) < 180 && here.add(f));
			double x = first.xDm() / 10.0, z = first.zDm() / 10.0;
			Road r = road(x, z, 5);
			if (r == null) {
				continue;
			}
			double[] axis = SignalPlan.tangent(r.line(), x, z);
			double lo = 0, hi = 0; // the rails, along the street
			for (Fixture f : here) {
				double t = (f.xDm() / 10.0 - x) * axis[0] + (f.zDm() / 10.0 - z) * axis[1];
				lo = Math.min(lo, t);
				hi = Math.max(hi, t);
			}
			for (int side = -1; side <= 1; side += 2) {
				double hx = -side * axis[0], hz = -side * axis[1], t = side < 0 ? lo - 4 : hi + 4;
				add("passaggio_livello", right(x + axis[0] * t, z + axis[1] * t, hx, hz, half(r)), way(-hx, -hz));
				double[] before = along(r, x, z, side > 0, 45);
				if (before != null) {
					add("cartello_passaggio_livello", right(before[0], before[1], -before[2], -before[3], half(r)), way(before[2], before[3]));
				}
			}
		}
	}

	/** The point of a street some way from another, towards its end or its beginning, and the direction one went: {x, z, dx, dz}; null past it. */
	private static double[] along(Road r, double x, double z, boolean forward, double far) {
		Polyline2 l = r.line();
		int n = l.size(), at = 1;
		double least = Double.MAX_VALUE, px = x, pz = z;
		for (int i = 1; i < n; i++) {
			double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, ux = l.x(i) / 10.0 - ax, uz = l.z(i) / 10.0 - az, len2 = ux * ux + uz * uz;
			double t = len2 == 0 ? 0 : Math.clamp(((x - ax) * ux + (z - az) * uz) / len2, 0.0, 1.0), d = Math.hypot(ax + t * ux - x, az + t * uz - z);
			if (d < least) {
				least = d;
				at = i;
				px = ax + t * ux;
				pz = az + t * uz;
			}
		}
		double left = far;
		for (int i = forward ? at : at - 1; i >= 0 && i < n; i += forward ? 1 : -1) {
			double ux = l.x(i) / 10.0 - px, uz = l.z(i) / 10.0 - pz, len = Math.hypot(ux, uz);
			if (len >= left && len > 1e-6) {
				return new double[] {px + ux / len * left, pz + uz / len * left, ux / len, uz / len};
			}
			left -= len;
			px += ux;
			pz += uz;
		}
		return null;
	}

	// ------------------------------------------------------------------ what follows from the streets

	private void vertices() {
		for (int ri = 0; ri < data.roads().size(); ri++) {
			Road r = data.roads().get(ri);
			if (r.kind().carriesCars() && r.kind() != RoadKind.TRACK && r.layer() == 0) {
				for (int v = 0; v < r.line().size(); v++) {
					corners.computeIfAbsent(key(r.line().x(v), r.line().z(v)), k -> new ArrayList<>(2)).add(new int[] {ri, v});
				}
			}
		}
	}

	private static double length(Polyline2 l) {
		double sum = 0;
		for (int i = 1; i < l.size(); i++) {
			sum += Math.hypot(l.x(i) - l.x(i - 1), l.z(i) - l.z(i - 1)) / 10.0;
		}
		return sum;
	}

	/** One way where a one-way street begins, no entry where it ends, when another street is there to turn from. */
	private void oneWays() {
		for (int ri = 0; ri < data.roads().size(); ri++) {
			Road r = data.roads().get(ri);
			Polyline2 l = r.line();
			int n = l.size();
			if (!r.hasFlag(CityEnums.FLAG_ONEWAY) || !r.kind().carriesCars() || r.kind() == RoadKind.MOTORWAY || r.kind() == RoadKind.TRUNK || r.kind() == RoadKind.SERVICE
					|| r.layer() != 0 || n < 2 || r.name() < 0 || length(l) < 18 || l.x(0) == l.x(n - 1) && l.z(0) == l.z(n - 1)) {
				continue;
			}
			if (turnsHere(ri, r, 0)) {
				double[] p = along(r, l.x(0) / 10.0, l.z(0) / 10.0, true, 5);
				if (p != null) {
					add("cartello_senso_unico", right(p[0], p[1], p[2], p[3], half(r)), way(-p[2], -p[3]));
				}
			}
			if (turnsHere(ri, r, n - 1)) {
				double[] p = along(r, l.x(n - 1) / 10.0, l.z(n - 1) / 10.0, false, 4.5);
				if (p != null) {
					add("cartello_divieto_accesso", right(p[0], p[1], p[2], p[3], half(r)), way(-p[2], -p[3]));
				}
			}
		}
	}

	/** Whether another street meets a one-way street at one of its ends, and it does not simply go on there. */
	private boolean turnsHere(int ri, Road r, int vertex) {
		boolean others = false;
		for (int[] c : corners.getOrDefault(key(r.line().x(vertex), r.line().z(vertex)), List.of())) {
			if (c[0] == ri) {
				continue;
			}
			Road o = data.roads().get(c[0]);
			if (o.name() == r.name() && o.hasFlag(CityEnums.FLAG_ONEWAY) && c[1] == (vertex == 0 ? o.line().size() - 1 : 0)) {
				return false;
			}
			others |= o.kind() != RoadKind.SERVICE;
		}
		return others;
	}

	/** Where a pedestrian street opens on the traffic: its sign, and a row of bollards that lets people through. */
	private void pedestrianAreas() {
		for (Road r : data.roads()) {
			Polyline2 l = r.line();
			int n = l.size();
			if (r.kind() != RoadKind.PEDESTRIAN || r.layer() != 0 || n < 2 || r.widthDm() < 30 || length(l) < 15) {
				continue;
			}
			for (int end = 0; end < n; end += n - 1) {
				double across = 0;
				for (int[] c : corners.getOrDefault(key(l.x(end), l.z(end)), List.of())) {
					across = Math.max(across, half(data.roads().get(c[0])));
				}
				double[] p = across == 0 ? null : along(r, l.x(end) / 10.0, l.z(end) / 10.0, end == 0, across + 1.6);
				if (p == null) {
					continue;
				}
				double half = half(r), gx = p[0], gz = p[1];
				boolean real = data.fixtures().stream().anyMatch(f -> data.string(f.what()).equals("paletto") && Math.hypot(f.xDm() / 10.0 - gx, f.zDm() / 10.0 - gz) < 12);
				for (double off = -half + 0.9; !real && off <= half - 0.8; off += 2.1) {
					int bx = (int) Math.floor(p[0] - p[3] * off), bz = (int) Math.floor(p[1] + p[2] * off);
					if (free(bx, bz, false)) {
						add("paletto", new int[] {bx, bz}, 0);
					}
				}
				for (double in : new double[] {1.4, 2.4, 0.6}) {
					int cx = (int) Math.floor(p[0] + p[2] * in - p[3] * (half - 0.5)), cz = (int) Math.floor(p[1] + p[3] * in + p[2] * (half - 0.5));
					if (free(cx, cz, false)) {
						add("cartello_area_pedonale", new int[] {cx, cz}, way(-p[2], -p[3]));
						break;
					}
				}
			}
		}
	}

	/** The streets whose lamps are known from photographs: black poles with the lamp hanging from a crook, along both pavements. */
	private static final Set<String> CROOKS = Set.of("Via Giovanbattista Fardella");
	/** The avenue on the quay of the ferries, with its iron candelabra of five lanterns. */
	private static final Set<String> CANDELABRA = Set.of("Viale Regina Elena");
	/** The street along the harbour, lit by the high masts of the quays. */
	private static final Set<String> MASTS = Set.of("Via Ammiraglio Staiti");

	/** Whether a column is beside a street that has its own lamps, where the generator puts none of the others. */
	public static boolean ownLamps(CityData data, CityIndex index, int x, int z) {
		for (int r : index.roads(x - 8, z - 8, x + 8, z + 8)) {
			Road road = data.roads().get(r);
			if (road.name() >= 0 && (CROOKS.contains(data.string(road.name())) || MASTS.contains(data.string(road.name())) || CANDELABRA.contains(data.string(road.name()))) && road.line().distance(x * 10 + 5, z * 10 + 5) < road.widthDm() / 2.0 + 30) {
				return true;
			}
		}
		return false;
	}

	/** The lamps of Via Fardella: one every twenty-four metres on the pavement of each carriageway, those of one side halfway between those of the other. */
	private void avenueLamps() {
		for (Road r : data.roads()) {
			if (r.name() < 0 || !CROOKS.contains(data.string(r.name())) || !r.kind().carriesCars() || length(r.line()) < 20) {
				continue;
			}
			Polyline2 l = r.line();
			double whole = length(l);
			for (double far = (r.osmRef() & 1) == 0 ? 8 : 20; far < whole - 5; far += 24) {
				double[] p = along(r, l.x(0) / 10.0, l.z(0) / 10.0, true, far);
				// on the right of those who drive: the other side is the reservation
				for (double more = 0; p != null && more < 6; more += 1.5) {
					double hx = p[2], hz = p[3], out = half(r) + 0.9;
					int x = (int) Math.floor(p[0] + hx * more - hz * out), z = (int) Math.floor(p[1] + hz * more + hx * out);
					if (free(x, z, false)) {
						add("lampione_pastorale", new int[] {x, z}, way(hz, -hx));
						break;
					}
				}
			}
		}
	}

	/** The lamps along the harbour, on the side of the quay: the high masts as far from the carriageway as a car is long, the candelabra on its pavement. */
	private void masts(Set<String> streets, String piece, int from, int to, int apart, int off) {
		for (int at = from; at <= to; at += apart) {
			double edge = Double.NEGATIVE_INFINITY;
			for (Road r : data.roads()) {
				Polyline2 l = r.line();
				if (r.name() < 0 || !streets.contains(data.string(r.name())) || l.minX > at * 10 || l.maxX < at * 10) {
					continue;
				}
				for (int s = 1; s < l.size(); s++) {
					double ax = l.x(s - 1), bx = l.x(s);
					if (Math.min(ax, bx) <= at * 10 && Math.max(ax, bx) >= at * 10 && ax != bx) {
						edge = Math.max(edge, (l.z(s - 1) + (l.z(s) - l.z(s - 1)) * (at * 10 - ax) / (bx - ax)) / 10 + half(r));
					}
				}
			}
			for (int more = off; edge > Double.NEGATIVE_INFINITY && more < off + 7; more++) {
				int z = (int) Math.floor(edge + more);
				if (free(at, z, false)) {
					add(piece, new int[] {at, z}, 0);
					break;
				}
			}
		}
	}

	/**
	 * The stone planters with their oleanders (E-10): along the wide pedestrian streets, against one side and the other by turns, and at
	 * the corners of the squares where nobody drives.
	 */
	private void planters() {
		for (Road r : data.roads()) {
			if (r.kind() != RoadKind.PEDESTRIAN || r.layer() != 0 || r.widthDm() < 55 || length(r.line()) < 24) {
				continue;
			}
			Polyline2 l = r.line();
			double half = half(r) - 0.7, whole = length(l);
			int side = (CityHash.mix(r.osmRef()) & 1) == 0 ? 1 : -1;
			for (double far = 12; far < whole - 8; far += 28, side = -side) {
				double[] p = along(r, l.x(0) / 10.0, l.z(0) / 10.0, true, far);
				for (double more = 0; p != null && more < 5; more += 1.2) {
					int x = (int) Math.floor(p[0] + p[2] * more - p[3] * half * side), z = (int) Math.floor(p[1] + p[3] * more + p[2] * half * side);
					if (planter(x, z)) {
						break;
					}
				}
			}
		}
		for (Area a : data.areas()) {
			if (a.kind() != AreaKind.PEDESTRIAN || a.shape().areaSquareMetres() < 250) {
				continue;
			}
			double[] c = a.shape().centroid();
			int[] xs = a.shape().ringX(0), zs = a.shape().ringZ(0);
			int put = 0;
			double lastX = 1e9, lastZ = 1e9;
			for (int i = 0; i < xs.length && put < 8; i++) {
				// a step in from the corner, towards the middle
				double x = xs[i] / 10.0, z = zs[i] / 10.0, dx = c[0] / 10 - x, dz = c[1] / 10 - z, d = Math.hypot(dx, dz);
				if (d < 6 || Math.hypot(x - lastX, z - lastZ) < 14) {
					continue;
				}
				int px = (int) Math.floor(x + dx / d * 2.2), pz = (int) Math.floor(z + dz / d * 2.2);
				if (a.shape().containsBlock(px, pz) && planter(px, pz)) {
					put++;
					lastX = x;
					lastZ = z;
				}
			}
		}
	}

	/** A planter in a column, if there is still room to walk by it: nothing within a step, no door before it. */
	private boolean planter(int x, int z) {
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (taken.contains(key(x + dx, z + dz))) {
					return false;
				}
			}
		}
		for (Benches.Bench b : Benches.of(data, index)) {
			if (Math.abs(b.ax() - x) < 3 && Math.abs(b.az() - z) < 3) {
				return false;
			}
		}
		if (!free(x, z, false)) {
			return false;
		}
		// the square ones of tufa in the new town, the round bowls of grey stone in the old one
		add(it.trapanimafia.world.gen.Piazzali.oldTown(x, z) ? "fioriera_tonda" : "fioriera", new int[] {x, z}, 0);
		return true;
	}

	/** The sign of the crossings of the larger streets, where no traffic light minds them. */
	private void crossings() {
		List<SignalPlan.Signal> lights = SignalPlan.of(data, index);
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			Road r = SignalPlan.nearestCarRoad(data, index, c.x(), c.z());
			if (r == null || StreetLevels.rank(r.kind()) < 6 || lights.stream().anyMatch(s -> Math.hypot(s.x() - c.x(), s.z() - c.z()) < 25)) {
				continue;
			}
			for (int way = 1; way >= (r.hasFlag(CityEnums.FLAG_ONEWAY) ? 1 : -1); way -= 2) {
				double hx = c.axisX() * way, hz = c.axisZ() * way;
				add("cartello_attraversamento", right(c.x() - hx * 2.8, c.z() - hz * 2.8, hx, hz, c.halfWidth()), way(-hx, -hz));
			}
		}
	}

	/** The black bollards of Via Fardella (photographs): two on each side of a crossing, at the edge of the pavement, so that nobody parks on it. */
	private void bollards() {
		for (Crossings.Crossing c : Crossings.of(data, index)) {
			Road r = SignalPlan.nearestCarRoad(data, index, c.x(), c.z());
			if (r == null || r.name() < 0 || !CROOKS.contains(data.string(r.name()))) {
				continue;
			}
			for (int side = -1; side <= 1; side += 2) {
				for (double along : new double[] {-Crossings.HALF_LENGTH - 0.9, Crossings.HALF_LENGTH + 0.9}) {
					double out = c.halfWidth() + 0.8;
					int x = (int) Math.floor(c.x() + c.axisX() * along - c.axisZ() * out * side), z = (int) Math.floor(c.z() + c.axisZ() * along + c.axisX() * out * side);
					if (free(x, z, false)) {
						add("paletto", new int[] {x, z}, 0);
					}
				}
			}
		}
	}

	/** The P of the car parks, on the street that leads there, for those who have them on their right. */
	private void carParks() {
		for (Area a : data.areas()) {
			if (a.kind() != AreaKind.PARKING || a.shape().areaSquareMetres() < 300) {
				continue;
			}
			double[] best = null;
			double least = 18;
			Road street = null;
			int[] xs = a.shape().ringX(0), zs = a.shape().ringZ(0);
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				double x = (xs[i] + xs[j]) / 20.0, z = (zs[i] + zs[j]) / 20.0;
				Road r = road(x, z, least);
				if (r != null && r.kind() != RoadKind.SERVICE) {
					double d = Math.sqrt(SignalPlan.distanceSq(r.line(), x, z));
					if (d < least) {
						least = d;
						street = r;
						best = new double[] {x, z};
					}
				}
			}
			if (street == null) {
				continue;
			}
			double[] q = BusStops.nearestPoint(street, best[0], best[1]), axis = SignalPlan.tangent(street.line(), q[0], q[1]);
			double side = (best[0] - q[0]) * -axis[1] + (best[1] - q[1]) * axis[0];
			double way = side < 0 && !street.hasFlag(CityEnums.FLAG_ONEWAY) ? -1 : 1;
			add("cartello_parcheggio", right(q[0], q[1], axis[0] * way, axis[1] * way, half(street)), way(-axis[0] * way, -axis[1] * way));
		}
	}

	/** Mind the children: on both sides of a school, some way before its door. */
	private void schools() {
		for (Poi p : data.pois()) {
			if (p.kind() != PoiKind.SCHOOL && p.kind() != PoiKind.KINDERGARTEN) {
				continue;
			}
			Road r = road(p.xDm() / 10.0, p.zDm() / 10.0, 45);
			if (r == null || r.kind() == RoadKind.SERVICE) {
				continue;
			}
			double[] q = BusStops.nearestPoint(r, p.xDm() / 10.0, p.zDm() / 10.0);
			for (int end = 0; end < (r.hasFlag(CityEnums.FLAG_ONEWAY) ? 1 : 2); end++) {
				double[] before = along(r, q[0], q[1], end == 1, 30);
				if (before != null && out.stream().noneMatch(t -> t.piece.equals("cartello_bambini") && Math.hypot(t.x - before[0], t.z - before[1]) < 40)) {
					add("cartello_bambini", right(before[0], before[1], -before[2], -before[3], half(r)), way(before[2], before[3]));
				}
			}
		}
	}

	/** Before the hairpins of the roads that climb the mountain. */
	private void hairpins() {
		for (Road r : data.roads()) {
			if (StreetLevels.rank(r.kind()) < 6 || r.kind() == RoadKind.MOTORWAY || r.layer() != 0 || length(r.line()) < 120) {
				continue;
			}
			Polyline2 l = r.line();
			double last = -1000, walked = 0;
			for (int i = 1; i < l.size() - 1; i++) {
				walked += Math.hypot(l.x(i) - l.x(i - 1), l.z(i) - l.z(i - 1)) / 10.0;
				double[] back = along(r, l.x(i) / 10.0, l.z(i) / 10.0, false, 18), on = along(r, l.x(i) / 10.0, l.z(i) / 10.0, true, 18);
				if (back == null || on == null || -back[2] * on[2] - back[3] * on[3] > -0.35 || walked - last < 160) {
					continue;
				}
				last = walked;
				for (int end = 0; end < (r.hasFlag(CityEnums.FLAG_ONEWAY) ? 1 : 2); end++) {
					double[] before = along(r, l.x(i) / 10.0, l.z(i) / 10.0, end == 1, 45);
					if (before != null) {
						add("cartello_curve", right(before[0], before[1], -before[2], -before[3], half(r)), way(before[2], before[3]));
					}
				}
			}
		}
	}

	/** A bin beside the benches and the bus stops, where the map has none yet: one bench in two, one stop in three. */
	private void litterBins() {
		List<double[]> places = new ArrayList<>();
		for (Benches.Bench b : Benches.of(data, index)) {
			if (Math.floorMod(CityHash.mix(b.ax() * 31L + b.az()), 2) == 0) {
				places.add(new double[] {b.ax() - 1.6 * b.axisX() + 0.5, b.az() - 1.6 * b.axisZ() + 0.5});
			}
		}
		for (BusStops.Stop b : BusStops.of(data, index)) {
			if (Math.floorMod(CityHash.mix(b.signX() * 31L + b.signZ()), 3) == 0) {
				places.add(new double[] {b.signX() + 1.6, b.signZ() + 1.6});
			}
		}
		for (double[] p : places) {
			if (out.stream().noneMatch(t -> t.piece.equals("cestino_rifiuti") && Math.hypot(t.x - p[0], t.z - p[1]) < 15)) {
				simple("cestino_rifiuti", p[0], p[1]);
			}
		}
	}

	/** How far one hydrant is from the next along a street, and how near two of them may be; how near a house must be for a street to have them. */
	private static final double EACH = 105, NEAREST = 72, LIVED = 22;

	/**
	 * The red hydrants (phase 26 [VF-8]): the map has none, so they are put as they are in every town, one every hundred metres of the streets that have houses along them, on the pavement, looking at the carriageway. Last of all: they
	 * take the room that the others leave.
	 */
	private void hydrants() {
		Map<Long, List<int[]>> known = new HashMap<>();
		int cell = (int) NEAREST;
		for (Road r : data.roads()) {
			if (!r.kind().carriesCars() || r.kind() == RoadKind.TRACK || r.kind() == RoadKind.MOTORWAY || r.kind() == RoadKind.TRUNK || r.layer() != 0 || length(r.line()) < 30) {
				continue;
			}
			Polyline2 l = r.line();
			double whole = length(l), first = 12 + Math.floorMod(CityHash.mix(r.osmRef()), 30);
			for (double far = first; far < whole - 6; far += EACH) {
				for (double more = 0; more <= 30; more += 5) { // a door, a tree, a car park: a few steps farther on
					double[] p = along(r, l.x(0) / 10.0, l.z(0) / 10.0, true, far + more);
					int[] at = p == null ? null : hydrant(p, half(r), known, cell);
					if (at != null) {
						known.computeIfAbsent(key(Math.floorDiv(at[0], cell), Math.floorDiv(at[1], cell)), k -> new ArrayList<>()).add(at);
						add("idrante_colonna", at, at[2]);
						break;
					}
				}
			}
		}
	}

	private int[] hydrant(double[] p, double half, Map<Long, List<int[]>> known, int cell) {
		int cx = Math.floorDiv((int) p[0], cell), cz = Math.floorDiv((int) p[1], cell);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				for (int[] o : known.getOrDefault(key(cx + dx, cz + dz), List.of())) {
					if (Math.hypot(o[0] - p[0], o[1] - p[1]) < NEAREST) {
						return null;
					}
				}
			}
		}
		int w = (int) LIVED, x = (int) p[0], z = (int) p[1];
		if (index.buildings(x - w, z - w, x + w, z + w).length == 0) {
			return null;
		}
		for (int side = 1; side >= -1; side -= 2) {
			int[] at = right(p[0], p[1], p[2] * side, p[3] * side, half);
			if (at != null) {
				return new int[] {at[0], at[1], way(p[3] * side, -p[2] * side)};
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ the playgrounds

	/** Swings, a slide and a tuna to ride on, where the map has a playground: as many as find room. */
	private void playgrounds() {
		for (Area a : data.areas()) {
			if (a.kind() == AreaKind.PLAYGROUND) {
				double[] c = a.shape().centroid();
				playground(c[0] / 10, c[1] / 10, 9, a);
			}
		}
		for (Fixture f : data.fixtures()) {
			if ("giochi".equals(data.string(f.what()))) {
				playground(f.xDm() / 10.0, f.zDm() / 10.0, 7, null);
			}
		}
	}

	/** @param area what the pieces must stand in, or null for any ground about the point */
	private void playground(double x, double z, int reach, Area area) {
		record Place(int x, int z, long order) {
		}
		List<Place> places = new ArrayList<>();
		for (int dz = -reach; dz <= reach; dz++) {
			for (int dx = -reach; dx <= reach; dx++) {
				int cx = (int) Math.floor(x) + dx, cz = (int) Math.floor(z) + dz;
				places.add(new Place(cx, cz, CityHash.mix(cx * 31L + cz * 7919L)));
			}
		}
		places.sort(java.util.Comparator.comparingLong(Place::order));
		// {piece, blocks to its right, blocks towards whoever looks at it}, with a step to walk round
		Object[][] pieces = {{"altalena", 2, 1}, {"scivolo", 0, 3}, {"dondolo", 0, 1}, {"dondolo", 0, 1}};
		for (Object[] piece : pieces) {
			for (Place p : places) {
				int way = (int) Math.floorMod(p.order >> 8, 4), fx = way == 1 ? 1 : way == 3 ? -1 : 0, fz = way == 2 ? 1 : way == 0 ? -1 : 0, rx = -fz, rz = fx;
				if (stands(p.x, p.z, rx, rz, fx, fz, (int) piece[1], (int) piece[2], area)) {
					for (int r = -1; r <= (int) piece[1] + 1; r++) {
						for (int f = -1; f <= (int) piece[2]; f++) {
							taken.add(key(p.x + rx * r + fx * f, p.z + rz * r + fz * f));
						}
					}
					out.add(new Thing((String) piece[0], p.x, 1, p.z, way, "", null, 0));
					break;
				}
			}
		}
	}

	private boolean stands(int x, int z, int rx, int rz, int fx, int fz, int wide, int deep, Area area) {
		int level = CityTerrain.streetY(x, z);
		for (int r = 0; r <= wide; r++) {
			for (int f = -1; f <= deep; f++) {
				int cx = x + rx * r + fx * f, cz = z + rz * r + fz * f;
				if (!free(cx, cz, false) || CityTerrain.streetY(cx, cz) != level || area != null && !area.shape().containsBlock(cx, cz)) {
					return false;
				}
			}
		}
		return true;
	}
}
