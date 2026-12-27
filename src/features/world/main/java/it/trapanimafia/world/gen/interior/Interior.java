package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The inside of one lot (TF-24): its stairs, its rooms storey by storey, their floors, walls, doors and lamps, and what stands
 * in them. The blocks of flats have a hall with the stairs and a dwelling on each side of the landings, the palazzi their
 * androne through to the court, the small houses the kitchen below and the bedrooms above, the shops a room behind the counter.
 * <p>
 * Pure: it writes the blocks as text, like the fronts.
 */
public final class Interior {
	/** What the house is as a whole. */
	enum Purpose {
		HOUSE, FLATS, PALAZZO, OFFICES, SCHOOL, HOTEL, WORKS
	}

	public final Plot plot;
	public final Stairs stairs;
	public final Voxels blocks;
	/** Every room of the lot, in the order of their numbers. */
	public final List<Space> spaces = new ArrayList<>();
	final Purpose purpose;
	/** What is done on the ground floor, null where there is no business. */
	public final Trade trade;
	final boolean shop;
	/** Whether a terrace is over it, and not a roof of tiles. */
	public final boolean flat;
	/** By storey and wall column: what stands there, seen from inside (Layout). */
	final byte[][] openings;
	/** By storey and column: the number of the room, 0 for none, -1 for an inner wall, -2 for a door in it. */
	final short[][] rooms;
	/** The inner doors: {storey, column, way, kind}. */
	final List<int[]> doors = new ArrayList<>();
	static final int OPENING = 0, INNER = 1, FRONT_DOOR = 2;
	private final Plot p;
	private final int w;
	private int units;
	/** What each room of a hospital is for; null for any other house. */
	java.util.Map<Space, Ospedale.Camera> camere;

	/** What changes by itself: {column, row, what it is (0 a lamp of the ceiling, 1 a television, 2 a lamp by a bed, 3 a mirror, 4 the washing), its room or 0}. */
	public final List<int[]> lights;

	/** Where whoever works there stands: behind the counter, at the desk. {x, z, the way they look: 0 north, 1 east, 2 south, 3 west, the row of the paving} */
	public final List<int[]> posts = new ArrayList<>();
	/** Where a customer stands or sits down: {x, z, the way they look, 1 for a seat, the row of the paving}. */
	public final List<int[]> customers = new ArrayList<>();

	private Interior(Plot p, Stairs stairs, byte[][] openings, Trade trade, Trade house, boolean flat) {
		this.plot = p;
		this.p = p;
		this.w = p.w;
		this.stairs = stairs;
		this.openings = openings;
		this.trade = trade;
		this.shop = trade != null;
		this.flat = flat;
		this.purpose = purpose(p, house);
		this.blocks = new Voxels(p.kind.length, p.height + 6);
		this.rooms = new short[p.levels][p.kind.length];
		for (int k = 0; k < p.levels; k++) {
			if (k > 1 && alike(k)) {
				repeat(k);
			} else {
				storey(k);
			}
		}
		if (ospedale()) {
			camere = Ospedale.assegna(this);
			Ospedale.varchi(this);
		}
		Fabric.write(this);
		lights = Lights.gather(this, blocks);
		blocks.seal();
	}

	/**
	 * @param trade what is done on the ground floor of this wing, null for nothing
	 * @param house what is done in the house as a whole: a court, a school, a hotel have the storeys above too
	 */
	public static Interior of(Plot p, Stairs stairs, byte[][] openings, Trade trade, Trade house, boolean flat) {
		return new Interior(p, stairs, openings, trade, house, flat);
	}

	/** Whether a business has the whole house, not only its ground floor: then one goes up from inside it. */
	public static boolean one(Plot p, Trade house) {
		return house != null && switch (house) {
			case COURT, TOWNHALL, HOTEL -> true;
			case CASERMA, OSPEDALE -> true;
			case POLICE, CLINIC, SCHOOL -> p.levels <= 3 || p.rooms >= 130;
			case MUSEUM -> p.levels <= 3;
			default -> false;
		};
	}

	static Purpose purpose(Plot p, Trade house) {
		if (one(p, house)) {
			return house == Trade.HOTEL ? Purpose.HOTEL : house == Trade.SCHOOL ? Purpose.SCHOOL : Purpose.OFFICES;
		}
		BuildingKind kind = p.building();
		return switch (kind) {
			case INDUSTRIAL, WAREHOUSE, GARAGE, SHED, KIOSK, SERVICE, TRAIN_STATION, TRANSPORTATION, SPORTS, GREENHOUSE -> Purpose.WORKS;
			case OFFICE, PUBLIC, GOVERNMENT, CIVIC, HOSPITAL, COMMERCIAL, RETAIL -> Purpose.OFFICES;
			case SCHOOL, UNIVERSITY -> Purpose.SCHOOL;
			case HOTEL, MONASTERY -> Purpose.HOTEL; // a corridor with a room behind every door
			default -> p.epoch == Epoch.WORKS ? Purpose.WORKS : p.levels <= 2 || p.levels == 3 && p.rooms < 45 ? Purpose.HOUSE
					: p.epoch == Epoch.POSTWAR || p.epoch == Epoch.COUNCIL || p.epoch == Epoch.VILLAGE ? Purpose.FLATS : Purpose.PALAZZO;
		};
	}

	/** Whether people live there, and put on the terrace what they have no room for. */
	boolean homely() {
		return purpose == Purpose.HOUSE || purpose == Purpose.FLATS || purpose == Purpose.PALAZZO;
	}

	/** Whether each storey is a world of its own, with its door on the stairs. */
	public static boolean flats(Plot p, Trade house) {
		Purpose purpose = purpose(p, house);
		return flats(purpose);
	}

	private static boolean flats(Purpose purpose) {
		return purpose != Purpose.HOUSE && purpose != Purpose.WORKS;
	}

	// ------------------------------------------------------------------ the storeys

	private void storey(int k) {
		firstUnit = units;
		boolean[] free = p.free(k), hall = new boolean[free.length], walls = new boolean[free.length], keep = new boolean[free.length];
		boolean well = stairs.kind == Stairs.Kind.DOGLEG;
		for (int i = 0; i < free.length; i++) {
			if (stairs.takes(k, i)) {
				free[i] = false;
				hall[i] = well && stairs.role[i] == Stairs.LANDING;
				walls[i] = well && stairs.role[i] == Stairs.RING;
			}
		}
		// round a well of stairs the doors are chosen first, and only theirs are kept free
		for (int i : well ? new int[0] : stairs.steps(k)) {
			keep[i] = true;
		}
		int gate = k == 0 ? stairs.gate >= 0 ? stairs.gate : p.hall : -1;
		boolean common = well && flats(purpose) && !ospedale(), apart = k == 0 && shop && stairs.gate != p.hall && stairs.kind != Stairs.Kind.NONE && !ospedale();
		if (k == 0 && (common || apart)) {
			boolean[][] with = {free.clone(), hall.clone(), walls.clone()};
			hallway(with[0], with[1], with[2], gate);
			int size = shop ? stretch(with[0]) : LITTLE;
			if (size < LITTLE && over(k, free, hall, walls, keep, gate, size)) {
				return;
			}
			counter = -1;
			free = with[0];
			hall = with[1];
			walls = with[2];
		}
		if (well || apart) {
			apartments(k, free, hall, walls, keep, common || apart);
		} else {
			int entry = k == 0 && shop && p.hall >= 0 ? p.hall : gate;
			for (int i = 0; i < free.length && k == 0 && entry < 0; i++) {
				entry = free[i] ? i : entry; // walled in: nobody will see it
			}
			if (k > 0) {
				for (int a : stairs.arrivals(k)) {
					entry = entry < 0 && free[a] ? a : entry;
				}
			}
			whole(k, free, keep, entry);
		}
		// what is left of the hall is a room too
		int size = 0;
		for (boolean b : hall) {
			size += b ? 1 : 0;
		}
		if (size > 0) {
			space(k, 0, Use.HALL, cells(hall), gate);
		}
	}

	/** A shop with fewer columns than these gives up the hall: the stairs of the house go up from the shop. */
	private static final int LITTLE = 18;

	/** How large the shop would be: the stretch behind its door, or behind its windows. */
	private int stretch(boolean[] free) {
		int from = p.hall >= 0 && free[p.hall] ? p.hall : counter(free), n = 0;
		if (from >= 0) {
			for (int far : p.walk(from, free)) {
				n += far >= 0 ? 1 : 0;
			}
		}
		return n;
	}

	/**
	 * The house over the shop, as in the old streets: no hall, the stairs go up from the shop, behind a door where they are
	 * walled in. Of the stretches with a door on the street the shop has the largest that the stairs touch.
	 *
	 * @param least what the shop has with a hall: it must gain something
	 * @return false where it cannot be done
	 */
	private boolean over(int k, boolean[] free, boolean[] hall, boolean[] walls, boolean[] keep, int gate, int least) {
		boolean well = stairs.kind == Stairs.Kind.DOGLEG;
		boolean[] done = new boolean[free.length];
		int best = -1, most = least + 3;
		for (int start = 0; start < free.length; start++) {
			if (!free[start] || done[start]) {
				continue;
			}
			int[] walk = p.walk(start, free);
			boolean[] piece = new boolean[free.length];
			int size = 0;
			for (int i = 0; i < walk.length; i++) {
				if (walk[i] >= 0) {
					piece[i] = done[i] = true;
					size++;
				}
			}
			int door = p.hall >= 0 && piece[p.hall] ? p.hall : gate >= 0 && piece[gate] ? gate : outside(piece);
			boolean touched = well && !gaps(k, piece, hall, walls).isEmpty();
			for (int f : stairs.feet()) {
				touched |= !well && piece[f];
			}
			if (door >= 0 && touched && size > most) {
				most = size;
				best = door;
			}
		}
		if (best < 0) {
			return false;
		}
		counter = best;
		if (well) {
			apartments(k, free, hall, walls, keep, true);
			space(k, 0, Use.HALL, cells(hall), stairs.feet()[0]);
		} else {
			whole(k, free, keep, counter);
		}
		return true;
	}

	/** Whether a storey has its windows where the one below has them, and the same stairs. */
	private boolean alike(int k) {
		if (stairs.kind == Stairs.Kind.SPIRAL || stairs.kind == Stairs.Kind.STRAIGHT && k == p.levels - 1) {
			return false; // one gets off elsewhere
		}
		for (int i = 0; i < openings[k].length; i++) {
			if (p.kind[i] == Plot.WALL && openings[k][i] == Layout.NOTHING != (openings[k - 1][i] == Layout.NOTHING)) {
				return false;
			}
		}
		return true;
	}

	/** The plan of a storey like that of the one below: the dwellings stand one over the other. */
	private void repeat(int k) {
		int below = spaces.size(), more = 0;
		int[] number = new int[below + 1];
		for (int n = 0; n < below; n++) {
			Space s = spaces.get(n);
			if (s.storey == k - 1) {
				int unit = s.unit == 0 || purpose == Purpose.HOUSE ? s.unit : s.unit + units - firstUnit;
				more = Math.max(more, unit);
				Space copy = new Space(spaces.size() + 1, k, unit, s.use, s.cells, s.light);
				copy.entry = s.entry;
				spaces.add(copy);
				number[s.id] = copy.id;
			}
		}
		for (int i = 0; i < rooms[k].length; i++) {
			int id = rooms[k - 1][i];
			rooms[k][i] = (short) (id > 0 ? number[id] : id);
		}
		for (int n = 0, all = doors.size(); n < all; n++) {
			int[] d = doors.get(n);
			if (d[0] == k - 1) {
				doors.add(new int[] {k, d[1], d[2], d[3]});
			}
		}
		int first = units;
		units = Math.max(units, more);
		firstUnit = first;
	}

	/** How many dwellings were counted before the last storey. */
	private int firstUnit;

	private static int[] cells(boolean[] marked) {
		int n = 0;
		for (boolean b : marked) {
			n += b ? 1 : 0;
		}
		int[] out = new int[n];
		n = 0;
		for (int i = 0; i < marked.length; i++) {
			if (marked[i]) {
				out[n++] = i;
			}
		}
		return out;
	}

	private Space space(int k, int unit, Use use, int[] cells, int entry) {
		int light = 0;
		for (int i : cells) {
			for (int d = 0; d < 4; d++) {
				byte o = openings[k][i + p.step[d]];
				if (o != Layout.NOTHING && o != Layout.DOOR && o != Layout.SHUTTER) {
					light++;
					break;
				}
			}
		}
		Space s = new Space(spaces.size() + 1, k, unit, use, cells, light);
		s.entry = entry;
		spaces.add(s);
		for (int i : cells) {
			rooms[k][i] = (short) s.id;
		}
		return s;
	}

	/**
	 * The way from the street door to the foot of the stairs, and on to the court where the house has one: a metre wide, two in
	 * the larger houses.
	 */
	private void hallway(boolean[] free, boolean[] hall, boolean[] walls, int gate) {
		boolean[] open = new boolean[free.length];
		for (int i = 0; i < open.length; i++) {
			open[i] = free[i] || walls[i] || hall[i];
		}
		if (gate < 0 || !open[gate]) {
			return;
		}
		int[] far = p.walk(gate, open);
		List<Integer> ends = new ArrayList<>();
		int foot = -1;
		for (int f : stairs.feet()) {
			foot = far[f] >= 0 && (foot < 0 || far[f] < far[foot]) ? f : foot;
		}
		if (foot >= 0) {
			ends.add(foot);
		}
		int court = -1;
		for (int i = 0; i < open.length; i++) {
			for (int d = 0; d < 4 && open[i] && i != gate; d++) {
				byte o = openings[0][i + p.step[d]];
				if ((o == Layout.DOOR || o == Layout.ARCH) && i + p.step[d] != p.door && far[i] >= 0 && (court < 0 || far[i] < far[court])) {
					court = i;
				}
			}
		}
		if (court >= 0 && !shop) {
			ends.add(court);
		}
		hall[gate] = true;
		for (int end : ends) {
			// back along the shortest way, straight on as long as it can
			int i = end, way = -1;
			while (i != gate) {
				hall[i] = true;
				int next = -1;
				for (int d = 0; d < 4; d++) {
					int n = i + p.step[d];
					if (far[n] == far[i] - 1 && far[n] >= 0 && (next < 0 || d == way)) {
						next = d;
					}
				}
				way = next;
				i += p.step[next];
			}
		}
		// the door of a palazzo is two wide
		for (int d = 0; d < 4; d++) {
			int n = gate + p.step[d];
			if (open[n] && openings[0][n + p.step[p.out < 0 ? 0 : p.out]] == Layout.ARCH && d != p.out) {
				hall[n] = true;
			}
		}
		if (p.rooms >= 90 && !shop) {
			boolean[] wide = hall.clone();
			for (int i = 0; i < open.length; i++) {
				if (hall[i] && stairs.role[i] == 0) {
					for (int d = 1; d <= 2; d++) {
						int n = i + p.step[d];
						wide[n] |= free[n] && !walls[n];
					}
				}
			}
			System.arraycopy(wide, 0, hall, 0, hall.length);
		}
		for (int i = 0; i < open.length; i++) {
			if (hall[i]) {
				free[i] = false;
				walls[i] = false;
			}
		}
		for (int i = 0; i < open.length; i++) {
			if (free[i] && p.beside(hall, i)) {
				free[i] = false;
				walls[i] = true;
			}
		}
	}

	/** The dwellings round a landing or a hall: each stretch left has its door there. */
	private void apartments(int k, boolean[] free, boolean[] hall, boolean[] walls, boolean[] keep, boolean common) {
		boolean[] done = new boolean[free.length];
		boolean over = k == 0 && counter >= 0;
		counter = over ? counter : k == 0 && shop ? p.hall >= 0 && free[p.hall] ? p.hall : counter(free) : -1;
		for (int start = 0; start < free.length; start++) {
			if (!free[start] || done[start]) {
				continue;
			}
			int[] walk = p.walk(start, free);
			boolean[] piece = new boolean[free.length];
			int size = 0;
			for (int i = 0; i < walk.length; i++) {
				if (walk[i] >= 0) {
					piece[i] = done[i] = true;
					size++;
				}
			}
			List<int[]> gaps = gaps(k, piece, hall, walls);
			boolean street = k == 0 && p.hall >= 0 && piece[p.hall];
			if (over && piece[counter]) {
				int[] up = gaps.getFirst();
				keep[up[0] + p.step[up[1]]] = true;
				cut(k, piece, keep, counter, false);
				rooms[k][up[0]] = -2;
				doors.add(new int[] {k, up[0], up[1], INNER});
				continue;
			}
			if (common && size >= 120 && gaps.size() > 1 && k > 0 && purpose != Purpose.OFFICES && purpose != Purpose.SCHOOL) {
				boolean[][] halves = halve(k, piece, gaps);
				if (halves != null) {
					dwelling(k, halves[0], walls, keep, gaps.get(0), common, false);
					dwelling(k, halves[1], walls, keep, gaps.get(1), common, false);
					continue;
				}
			}
			int own = k == 0 && !street && gaps.isEmpty() ? outside(piece) : -1;
			if (own >= 0) {
				int before = counter;
				cut(k, piece, keep, own, false);
				counter = before;
				continue;
			}
			dwelling(k, piece, walls, keep, gaps.isEmpty() ? null : gaps.getFirst(), common, street);
		}
		for (int i = 0; i < walls.length; i++) {
			if (walls[i] && rooms[k][i] == 0) {
				rooms[k][i] = -1;
			}
		}
	}

	/** The column of a stretch of the ground floor behind a door of its own, onto the street or the court; -1 for none. */
	private int outside(boolean[] piece) {
		for (int i = 0; i < piece.length; i++) {
			for (int d = 0; d < 4 && piece[i]; d++) {
				byte o = openings[0][i + p.step[d]];
				if (o == Layout.DOOR || o == Layout.ARCH) {
					return i;
				}
			}
		}
		return -1;
	}

	/** Where the shop is when its door is also the one of the stairs: a column behind its windows, or of the largest stretch. */
	private int counter(boolean[] free) {
		int best = -1, most = 0;
		for (int i = 0; i < free.length; i++) {
			if (free[i]) {
				int worth = 1;
				for (int d = 0; d < 4; d++) {
					worth += openings[0][i + p.step[d]] == Layout.SHOP ? 5 : 0;
				}
				if (worth > most) {
					most = worth;
					best = i;
				}
			}
		}
		return best;
	}

	private int counter = -1;

	/** Where a door can open from the hall into a stretch: {the wall column, the way in}, the best first. */
	private List<int[]> gaps(int k, boolean[] piece, boolean[] hall, boolean[] walls) {
		List<int[]> out = new ArrayList<>();
		for (int i = 0; i < piece.length; i++) {
			for (int d = 0; d < 4 && walls[i] && rooms[k][i] != -2; d++) {
				int in = i + p.step[d], from = i - p.step[d], side = p.step[d + 1 & 3];
				if (hall[from] && piece[in]) {
					boolean framed = !piece[i + side] && !hall[i + side] && !piece[i - side] && !hall[i - side];
					out.add(new int[] {i, d, (framed ? 0 : 50) + (k == 0 ? 0 : stairs.role[from] == Stairs.LANDING ? 0 : 5)});
				}
			}
		}
		out.sort((a, b) -> a[2] != b[2] ? Integer.compare(a[2], b[2]) : Integer.compare(a[0], b[0]));
		return out;
	}

	/**
	 * A wall that makes two dwellings of a storey, each with its door on the landing: the halves of the stretch, or null where it
	 * cannot be done without leaving something out.
	 */
	private boolean[][] halve(int k, boolean[] piece, List<int[]> gaps) {
		int[] a = gaps.getFirst();
		List<double[]> lines = new ArrayList<>(); // cost, axis, line, gap
		for (int g = 1; g < gaps.size(); g++) {
			int one = a[0] + p.step[a[1]], two = gaps.get(g)[0] + p.step[gaps.get(g)[1]];
			for (int axis = 0; axis < 2; axis++) {
				int s1 = axis == 0 ? one % w : one / w, s2 = axis == 0 ? two % w : two / w;
				for (int line = Math.min(s1, s2) + 1; line < Math.max(s1, s2); line++) {
					int before = 0, after = 0;
					double cost = 0;
					for (int i = 0; i < piece.length; i++) {
						if (piece[i]) {
							int s = axis == 0 ? i % w : i / w;
							before += s < line ? 1 : 0;
							after += s > line ? 1 : 0;
							cost += s == line ? 0.1 + windows(k, i) : 0;
						}
					}
					cost += Math.abs(before - after) * 0.12;
					if (Math.min(before, after) >= 42 && cost < 18) {
						lines.add(new double[] {cost, axis, line, g});
					}
				}
			}
		}
		lines.sort((x, y) -> Double.compare(x[0], y[0]));
		for (int n = 0; n < lines.size() && n < 8; n++) {
			double[] l = lines.get(n);
			boolean[] cut = piece.clone(), first = new boolean[piece.length], second = new boolean[piece.length];
			for (int i = 0; i < piece.length; i++) {
				if (piece[i] && (l[1] == 0 ? i % w : i / w) == (int) l[2]) {
					cut[i] = false;
				}
			}
			int[] gap = gaps.get((int) l[3]);
			int[] from = p.walk(a[0] + p.step[a[1]], cut), other = p.walk(gap[0] + p.step[gap[1]], cut);
			boolean whole = true;
			for (int i = 0; i < cut.length; i++) {
				first[i] = from[i] >= 0;
				second[i] = other[i] >= 0;
				whole &= !cut[i] || first[i] != second[i];
			}
			if (whole) {
				for (int i = 0; i < cut.length; i++) {
					if (piece[i] && !cut[i]) {
						rooms[k][i] = -1;
					}
				}
				gaps.set(1, gap);
				return new boolean[][] {first, second};
			}
		}
		return null;
	}

	private double windows(int k, int i) {
		double sum = 0;
		for (int d = 0; d < 4; d++) {
			byte o = openings[k][i + p.step[d]];
			sum += o == Layout.NOTHING ? 0 : o == Layout.DOOR || o == Layout.ARCH ? 80 : 5;
		}
		return sum;
	}

	/** One dwelling, shop or store behind a door of the hall. */
	private void dwelling(int k, boolean[] piece, boolean[] walls, boolean[] keep, int[] gap, boolean common, boolean street) {
		int[] cells = cells(piece);
		if (cells.length == 0) {
			return;
		}
		int entry = street ? p.hall : gap == null ? -1 : gap[0] + p.step[gap[1]];
		if (gap != null) {
			keep[gap[0] + p.step[gap[1]]] = true;
		}
		if (entry < 0) {
			space(k, 0, Use.SEALED, cells, -1);
			return;
		}
		if (cells.length < 3) {
			// a cupboard
			space(k, 0, Use.CLOSET, cells, entry);
		} else {
			cut(k, piece, keep, entry, common);
		}
		if (gap != null) {
			rooms[k][gap[0]] = -2;
			doors.add(new int[] {k, gap[0], gap[1], common ? k == 0 && !street ? INNER : street ? INNER : FRONT_DOOR : OPENING});
		}
	}

	/** A storey that is all one dwelling, the stairs among its rooms. */
	private void whole(int k, boolean[] free, boolean[] keep, int entry) {
		boolean[] done = new boolean[free.length];
		if (entry >= 0 && free[entry]) {
			int[] walk = p.walk(entry, free);
			boolean[] piece = new boolean[free.length];
			for (int i = 0; i < walk.length; i++) {
				piece[i] = done[i] = walk[i] >= 0;
			}
			cut(k, piece, keep, entry, false);
		}
		for (int i = 0; i < free.length; i++) {
			if (free[i] && !done[i]) {
				int[] walk = p.walk(i, free);
				boolean[] piece = new boolean[free.length];
				for (int j = 0; j < walk.length; j++) {
					if (walk[j] >= 0) {
						piece[j] = done[j] = true;
					}
				}
				int own = k == 0 ? outside(piece) : -1;
				if (own >= 0) {
					cut(k, piece, keep, own, false);
					continue;
				}
				space(k, 0, Use.SEALED, cells(piece), -1);
			}
		}
	}

	// ------------------------------------------------------------------ the rooms

	private static final int ANY = 1 << 20;

	/** From so many columns a storey of a hospital has corridors that reach everywhere. */
	private static final int CORSIE = 220;

	/** The plan of a storey of a hospital: its corridors first, a hall behind each door of the street, then the rooms along them. */
	private void corsie(int k, boolean[] piece, boolean[] keep, int entry, Layout layout) {
		List<int[]> doors = new ArrayList<>();
		if (k == 0) {
			int[] ps = it.trapanimafia.world.city.Ospedali.di(p.building.osmRef()).pronto();
			if (p.hall >= 0 && piece[p.hall]) {
				doors.add(new int[] {p.hall, p.out + 2 & 3});
			}
			for (int d = 0; ps != null && p.inside(ps[0], ps[1]) && d < 4; d++) {
				int at = p.index(ps[0], ps[1]), in = at + p.step[d];
				if (piece[in] && (p.open[at] >> (d + 2 & 3) & 1) != 0) {
					doors.add(new int[] {in, d});
					break;
				}
			}
		}
		boolean[] must = new boolean[piece.length];
		for (int i = 0; i < piece.length; i++) {
			must[i] = piece[i] && (keep[i] || i == entry);
		}
		Corsie ways = new Corsie(p, piece, must, doors);
		boolean[] rest = piece.clone(), hall = ways.corridoio.clone();
		for (int i = 0; i < rest.length; i++) {
			rest[i] &= !hall[i] && !ways.muri[i];
		}
		layout.around(rest, ways.muri, hall, entry, new Layout.Program(16, k == 0 ? 56 : 42, 2, 3, true, false));
	}

	/** Cuts a stretch into rooms and says what each is for. */
	private void cut(int k, boolean[] piece, boolean[] keep, int entry, boolean common) {
		int size = cells(piece).length;
		if (ospedale() && size >= CORSIE) {
			Layout layout = new Layout(p, openings[k], keep);
			corsie(k, piece, keep, entry, layout);
			if (k == 0 && shop && (counter < 0 ? entry == p.hall : piece[counter])) {
				shop(k, layout, entry);
			} else {
				offices(k, layout);
			}
			return;
		}
		boolean trade = k == 0 && shop && (counter < 0 ? entry == p.hall : piece[counter]);
		boolean below = k == 0 && common && (purpose == Purpose.FLATS || purpose == Purpose.PALAZZO || shop);
		Layout layout = new Layout(p, openings[k], keep);
		if (trade) {
			int bath = size < 24 ? 0 : 1;
			layout.cut(piece, null, entry, switch (this.trade) {
				case SCHOOL -> new Layout.Program(26, 52, bath, 6, size > 90, false);
				case DOPOSCUOLA, BIBLIOTECA, GIOVANI, ANZIANI, RAGAZZI -> new Layout.Program(20, 70, bath, 3, size > 150, false);
				case OFFICE, COUNTERS, TOWNHALL, POLICE, CLINIC, NEWSROOM, ANTIRACKET, SPORTELLI -> new Layout.Program(13, 48, bath, 3, size > 120, false);
				case CASERMA -> new Layout.Program(15, 72, bath, 3, size > 110, false);
				case OSPEDALE -> new Layout.Program(16, 60, 2, 2, size > 110, false);
				case COURT -> new Layout.Program(16, 120, bath, 3, size > 240, false);
				case HOTEL, MUSEUM -> new Layout.Program(16, 64, bath, 3, size > 220, false);
				// a supermarket in a shed is one large hall with the store behind
				default -> new Layout.Program(16, this.trade.table() ? 34 : size > 200 ? ANY : 44, bath, 0.5, false, true);
			});
			shop(k, layout, entry);
		} else if (purpose == Purpose.WORKS) {
			layout.cut(piece, null, entry, new Layout.Program(20, ANY, 0, 0, false, true));
			settle(k, layout, r -> Use.WORKS);
		} else if (below && !(size >= 40 && lived())) {
			layout.cut(piece, null, entry, new Layout.Program(8, 26, 0, 0.3, size > 60, false));
			settle(k, layout, r -> r.corridor ? Use.CORRIDOR : shutter(k, r) ? Use.GARAGE : Use.CELLAR);
		} else if (purpose == Purpose.OFFICES) {
			layout.cut(piece, null, entry, ospedale() ? new Layout.Program(16, 44, size > 50 ? 2 : 0, 4, true, false) : council(k) ? new Layout.Program(9, 110, size > 50 ? 1 : 0, 4, true, false) : this.trade == Trade.CASERMA ? new Layout.Program(12, 44, size > 50 ? 1 : 0, 4, true, false) : new Layout.Program(9, 26, size > 50 ? 1 : 0, 4, true, false));
			offices(k, layout);
		} else if (purpose == Purpose.SCHOOL) {
			layout.cut(piece, null, entry, new Layout.Program(26, 52, 1, 6, true, false));
			settle(k, layout, r -> r.corridor ? Use.CORRIDOR : r.bath ? Use.BATH : r.size() >= 20 ? Use.CLASSROOM : r.light > 0 ? Use.OFFICE : Use.ARCHIVE);
		} else if (size > 170) {
			many(k, piece, keep, entry);
		} else {
			home(k, piece, keep, entry, purpose == Purpose.HOUSE && k > 0 && p.rooms < 110);
		}
	}

	/** Whether somebody lives on the ground floor, behind the hall. */
	private boolean lived() {
		return purpose == Purpose.PALAZZO && p.pick(101, 2) == 0 || p.epoch == Epoch.COUNCIL;
	}

	private boolean shutter(int k, Layout.Room r) {
		for (int i : r.cells) {
			for (int d = 0; d < 4; d++) {
				if (openings[k][i + p.step[d]] == Layout.SHUTTER) {
					return true;
				}
			}
		}
		return false;
	}

	/** A storey so large that there is a corridor with dwellings on both sides. */
	private void many(int k, boolean[] piece, boolean[] keep, int entry) {
		Layout layout = new Layout(p, openings[k], keep).cut(piece, null, entry, purpose == Purpose.HOTEL ? new Layout.Program(14, 30, 0, 8, true, false, true) : new Layout.Program(55, 115, 0, 8, true, false, true));
		for (int i : layout.stretch()) {
			if (layout.mark[i] == -1) {
				rooms[k][i] = -1;
			}
		}
		for (Layout.Room r : layout.rooms) {
			if (r.corridor || r.passage) {
				space(k, 0, r.reached ? Use.HALL : Use.SEALED, r.cells, entry);
			}
		}
		for (Layout.Gap g : layout.gaps) {
			rooms[k][g.cell()] = -2;
			boolean inner = g.to().corridor || g.to().passage;
			doors.add(new int[] {k, g.cell(), g.way(), inner ? INNER : FRONT_DOOR});
			if (!inner) {
				boolean[] part = new boolean[piece.length];
				for (int i : g.to().cells) {
					part[i] = true;
				}
				home(k, part, keep, g.cell() + p.step[g.way()], false);
			}
		}
		for (Layout.Room r : layout.rooms) {
			if (!r.reached) {
				space(k, 0, Use.SEALED, r.cells, -1);
			}
		}
	}

	/** A dwelling: as many rooms as it has space for, a kitchen, a bathroom, somewhere to sit and somewhere to sleep. */
	private void home(int k, boolean[] piece, boolean[] keep, int entry, boolean upstairs) {
		int size = cells(piece).length;
		int baths = size < 14 ? 0 : size < 80 || upstairs && size < 100 ? 1 : 2;
		if (upstairs && size < 24) {
			baths = 0;
		}
		Layout layout = new Layout(p, openings[k], keep).cut(piece, null, entry, new Layout.Program(9, size < 45 ? 24 : 20, baths, 6, true, false));
		int unit = purpose == Purpose.HOUSE ? 1 : ++units;
		units = Math.max(units, unit);
		List<Layout.Room> lived = new ArrayList<>();
		for (Layout.Room r : layout.rooms) {
			if (!r.reached) {
				space(k, unit, Use.SEALED, r.cells, -1);
			} else if (r.corridor) {
				space(k, unit, Use.CORRIDOR, r.cells, entry);
			} else if (r.bath) {
				space(k, unit, Use.BATH, r.cells, -1);
			} else if (r.light == 0 && r.size() <= 6 && layout.rooms.size() > 2 || r.size() < 4 && size >= 12) {
				space(k, unit, Use.CLOSET, r.cells, -1);
			} else {
				lived.add(r);
			}
		}
		Use[] uses = new Use[lived.size()];
		if (purpose == Purpose.HOTEL) {
			java.util.Arrays.fill(uses, Use.GUEST);
		} else if (upstairs) {
			lived.sort((a, b) -> Integer.compare(b.size(), a.size()));
			for (int r = 0; r < uses.length; r++) {
				Layout.Room room = lived.get(r);
				uses[r] = room.passage && room.light == 0 ? Use.CORRIDOR : r == 0 || room.size() >= 12 && r < 3 ? Use.BEDROOM : r == 3 ? Use.STUDY : Use.CHILDREN;
			}
		} else if (uses.length == 0) {
			join(k, layout);
			return;
		} else if (uses.length == 1) {
			uses[0] = size < 14 && purpose == Purpose.HOUSE && p.levels > 1 ? Use.LIVING_KITCHEN : p.levels > 1 && purpose == Purpose.HOUSE ? Use.LIVING_KITCHEN : Use.STUDIO;
		} else {
			// one sits in the large room with light near the door, cooks in a small one near it, sleeps in the others
			int living = best(lived, uses, r -> Math.min(24, r.size()) + (r.light > 0 ? 8 : 0) + (r.passage ? 6 : 0) + (contains(r, entry) ? 7 : 0));
			uses[living] = Use.LIVING;
			if (uses.length == 2) {
				uses[1 - living] = purpose == Purpose.HOUSE && p.levels > 1 ? Use.KITCHEN : Use.BEDROOM;
				if (uses[1 - living] == Use.BEDROOM) {
					uses[living] = Use.LIVING_KITCHEN;
				}
			} else {
				int kitchen = best(lived, uses, r -> 14 - Math.abs(r.size() - 11) * 0.8 + (r.light > 0 ? 6 : 0) + (near(layout, r, lived.get(living)) ? 4 : 0) - (r.passage ? 3 : 0));
				uses[kitchen] = Use.KITCHEN;
				boolean slept = false;
				int extra = 0;
				for (int r = 0; r < uses.length; r++) {
					if (uses[r] == null) {
						Layout.Room room = lived.get(r);
						boolean ground = purpose == Purpose.HOUSE && p.levels > 1;
						if (room.light == 0 && room.passage || room.size() < 7 && room.light == 0) {
							uses[r] = room.passage ? Use.CORRIDOR : Use.CLOSET;
						} else if (ground) {
							uses[r] = extra++ == 0 ? Use.DINING : extra == 2 ? Use.BEDROOM : Use.STUDY;
						} else if (!slept && room.size() >= 9) {
							uses[r] = Use.BEDROOM;
							slept = true;
						} else {
							uses[r] = extra++ == 2 ? Use.STUDY : room.size() >= 14 && extra == 2 ? Use.BEDROOM : extra == 4 ? Use.DINING : Use.CHILDREN;
						}
					}
				}
				if (!slept && !(purpose == Purpose.HOUSE && p.levels > 1)) {
					for (int r = uses.length - 1; r >= 0; r--) {
						if (uses[r] == Use.CHILDREN) {
							uses[r] = Use.BEDROOM;
							break;
						}
					}
				}
			}
		}
		for (int r = 0; r < uses.length; r++) {
			space(k, unit, uses[r], lived.get(r).cells, contains(lived.get(r), entry) ? entry : -1);
		}
		join(k, layout);
	}

	private interface Worth {
		double of(Layout.Room r);
	}

	private static int best(List<Layout.Room> rooms, Use[] taken, Worth worth) {
		int best = -1;
		double most = 0;
		for (int r = 0; r < taken.length; r++) {
			if (taken[r] == null && (best < 0 || worth.of(rooms.get(r)) > most)) {
				best = r;
				most = worth.of(rooms.get(r));
			}
		}
		return best;
	}

	private static boolean contains(Layout.Room r, int cell) {
		for (int i : r.cells) {
			if (i == cell) {
				return true;
			}
		}
		return false;
	}

	private static boolean near(Layout layout, Layout.Room a, Layout.Room b) {
		return a.from == b || b.from == a || a.from != null && a.from == b.from;
	}

	/**
	 * The rooms of a business: the one for the public is where one comes in, or the nearest to it where one comes into a corridor;
	 * the hall of the court is the largest. What the others are for depends on the trade.
	 */
	private void shop(int k, Layout layout, int entry) {
		int unit = ++units, n = 0;
		Layout.Room main = null;
		double most = 0;
		for (Layout.Room r : layout.rooms) {
			if (r.reached && !r.bath && !r.corridor) {
				int far = Integer.MAX_VALUE;
				for (int i : r.cells) {
					far = Math.min(far, Math.abs(i % w - entry % w) + Math.abs(i / w - entry / w));
				}
				double worth = trade == Trade.COURT ? r.size() : 10000 - far * 20 + Math.min(r.size(), 40);
				if (main == null || worth > most) {
					main = r;
					most = worth;
				}
			}
		}
		Layout.Room hall = council(k) ? aula(layout, main) : null;
		for (Layout.Room r : layout.rooms) {
			boolean first = contains(r, entry);
			Use use = !r.reached ? Use.SEALED : r == main ? Use.SHOP : r == hall ? Use.COUNCIL : r.bath ? Use.BATH : r.corridor ? Use.CORRIDOR : first ? Use.WAITING : switch (trade) {
				case CASERMA -> r.size() >= 24 ? Use.BACKROOM : desks(r, n++);
				case OSPEDALE -> corsia(r);
				case OFFICE, COUNTERS, TOWNHALL, POLICE, COURT, CLINIC, NEWSROOM, ANTIRACKET, SPORTELLI -> desks(r, n++);
				case SCHOOL, DOPOSCUOLA, RAGAZZI -> r.size() >= 20 ? Use.CLASSROOM : r.light > 0 ? Use.OFFICE : Use.ARCHIVE;
				case BIBLIOTECA, GIOVANI, ANZIANI -> r.size() >= 16 ? Use.SHOP : r.light > 0 ? Use.OFFICE : Use.ARCHIVE;
				case HOTEL -> r.light > 0 && r.size() >= 14 && n++ == 0 ? Use.DINING : Use.BACKROOM;
				case MUSEUM -> r.size() >= 12 ? Use.SHOP : Use.BACKROOM;
				default -> Use.BACKROOM;
			};
			space(k, unit, use, r.cells, first ? entry : -1);
		}
		join(k, layout);
	}

	private void offices(int k, Layout layout) {
		int unit = ++units, n = 0;
		Layout.Room hall = council(k) ? aula(layout, null) : null;
		for (Layout.Room r : layout.rooms) {
			space(k, unit, !r.reached ? Use.SEALED : r == hall ? Use.COUNCIL : r.corridor ? Use.CORRIDOR : r.bath ? Use.BATH : ospedale() ? corsia(r) : desks(r, n++), r.cells, -1);
		}
		join(k, layout);
	}

	/** Whether it is the main body of a hospital, whatever the wing. */
	boolean ospedale() {
		return it.trapanimafia.world.city.Ospedali.di(p.building.osmRef()) != null;
	}

	/** A room of a hospital before {@link Ospedale} says what it is: where one waits, where things are kept, where one is looked after. */
	private static Use corsia(Layout.Room r) {
		return r.passage ? Use.WAITING : r.size() < 9 ? r.light == 0 && r.size() >= 4 && r.id % 2 == 0 ? Use.BATH : Use.ARCHIVE : Use.OFFICE;
	}

	/** Whether the council of the town sits on a storey: on the first floor of the town hall, or on its only one. */
	private boolean council(int k) {
		return trade == Trade.TOWNHALL && k == (p.levels > 1 ? 1 : 0);
	}

	/** The room of the council: the largest one, when it has room for them; not the one the public comes into. */
	private static Layout.Room aula(Layout layout, Layout.Room not) {
		Layout.Room best = null;
		for (Layout.Room r : layout.rooms) {
			if (r != not && r.reached && !r.corridor && !r.bath && r.size() >= 40 && (best == null || r.size() > best.size())) {
				best = r;
			}
		}
		return best;
	}

	/** What a room of an office is for: the dark ones keep the papers, in those one walks through one waits. */
	private static Use desks(Layout.Room r, int n) {
		return r.light == 0 ? r.passage ? Use.WAITING : Use.ARCHIVE : r.passage ? Use.WAITING : r.size() >= 22 && n % 4 == 1 ? Use.MEETING : Use.OFFICE;
	}

	private interface Uses {
		Use of(Layout.Room r);
	}

	private void settle(int k, Layout layout, Uses uses) {
		int unit = ++units;
		for (Layout.Room r : layout.rooms) {
			space(k, unit, r.reached ? uses.of(r) : Use.SEALED, r.cells, -1);
		}
		join(k, layout);
	}

	/** Takes the inner walls and the doors of a plan over into the storey. */
	private void join(int k, Layout layout) {
		for (int i : layout.stretch()) {
			if (layout.mark[i] == -1 && rooms[k][i] == 0) {
				rooms[k][i] = -1;
			}
		}
		for (Layout.Gap g : layout.gaps) {
			rooms[k][g.cell()] = -2;
			Space to = spaces.get(rooms[k][g.cell() + p.step[g.way()]] - 1), from = spaces.get(rooms[k][g.cell() - p.step[g.way()]] - 1);
			to.entry = g.cell() + p.step[g.way()];
			// between the rooms one lives in by day there is often no door at all
			boolean day = (to.use == Use.KITCHEN || to.use == Use.DINING || to.use == Use.LIVING || to.use == Use.CORRIDOR) && (from.use == Use.LIVING || from.use == Use.CORRIDOR || from.use == Use.DINING);
			doors.add(new int[] {k, g.cell(), g.way(), day && Math.floorMod(CityHash.mix(p.seed + g.cell() * 31L), 3) == 0 ? OPENING : INNER});
		}
	}

	// ------------------------------------------------------------------ what the generator asks

	/** The room at a column of a storey, or null. */
	public Space at(int x, int z, int storey) {
		if (!p.inside(x, z) || storey < 0 || storey >= p.levels) {
			return null;
		}
		int id = rooms[storey][p.index(x, z)];
		return id > 0 ? spaces.get(id - 1) : null;
	}

	/** The doors inside a storey: the column of each in its wall, the one before it and the one behind, as one goes in from the stairs: {x, z, x, z, x, z}. */
	public List<int[]> doorways(int storey) {
		List<int[]> out = new ArrayList<>();
		for (int[] d : doors) {
			if (d[0] == storey) {
				int from = d[1] - p.step[d[2]], to = d[1] + p.step[d[2]];
				out.add(new int[] {p.x(d[1]), p.z(d[1]), p.x(from), p.z(from), p.x(to), p.z(to)});
			}
		}
		return out;
	}

	/** The storey a row belongs to, its ceiling included; -1 over the last one and in the street. */
	public int storeyAt(int rel) {
		for (int k = 0; k < p.levels; k++) {
			if (rel > p.floors[k] && rel <= p.floors[k + 1]) {
				return k;
			}
		}
		return -1;
	}

	/** The column behind the street door from which one goes up: {x, z}, or null. */
	public int[] gate() {
		int i = stairs.gate >= 0 && !ospedale() ? stairs.gate : p.hall;
		return i < 0 ? null : new int[] {p.x(i), p.z(i)};
	}

	/** The columns behind every door of the ground floor, onto the street or a court: {x, z}. */
	public List<int[]> doorsIn() {
		List<int[]> out = new ArrayList<>();
		for (int i = 0; i < p.kind.length; i++) {
			for (int d = 0; d < 4 && p.kind[i] == Plot.ROOM; d++) {
				byte o = openings[0][i + p.step[d]];
				if (o == Layout.DOOR || o == Layout.ARCH) {
					out.add(new int[] {p.x(i), p.z(i)});
					break;
				}
			}
		}
		return out;
	}

	/** The number of a column on the grid of the plan, for its {@link #blocks}. */
	public int column(int x, int z) {
		return p.index(x, z);
	}

	/** Whether the plan has something to say of the ground storey at a column: not beside a way that runs under the house. */
	public boolean storey0(int x, int z) {
		return rooms[0][p.index(x, z)] != 0 || stairs.role[p.index(x, z)] != 0;
	}

	/** The block of the plan at a column, {@code rel} blocks over the street; null where it has nothing to say. */
	public String block(int x, int z, int rel) {
		return p.inside(x, z) ? blocks.get(p.index(x, z), rel) : null;
	}

	/**
	 * What the inner faces of a wall column wear at a height: the sides that look into a room (bit 0 north, 1 east, 2 south, 3
	 * west) and the finish from bit 4 on; 0 for a wall with nothing to show inside.
	 */
	public int lining(int x, int z, int rel) {
		if (!p.inside(x, z)) {
			return 0;
		}
		int i = p.index(x, z);
		if (p.kind[i] != Plot.WALL) {
			return 0;
		}
		int k = 0;
		while (k + 1 < p.levels && rel > p.floors[k + 1]) {
			k++;
		}
		int sides = 0;
		Finish finish = Finish.CALCE;
		for (int d = 0; d < 4; d++) {
			int n = i + p.step[d];
			if (n >= 0 && n < p.kind.length && p.kind[n] == Plot.ROOM) {
				sides |= 1 << d;
				Finish f = Fabric.finish(this, k, n, rel - p.floors[k]);
				finish = f.ordinal() > finish.ordinal() ? f : finish;
			}
		}
		return sides == 0 ? 0 : sides | finish.ordinal() << 4;
	}

	/** Where the rooms are, for the tests and the previews: a letter for each column of a storey. */
	public String[] drawing(int k) {
		String[] out = new String[p.h];
		for (int z = 0; z < p.h; z++) {
			StringBuilder s = new StringBuilder();
			for (int x = 0; x < p.w; x++) {
				int i = z * w + x, room = rooms[k][i];
				byte o = openings[k][i];
				s.append(p.kind[i] == Plot.OUT ? ' ' : p.kind[i] == Plot.WALL ? ".wWfsbDAg".charAt(o) : room == -1 ? '#' : room == -2 ? '+'
						: room > 0 ? letter(spaces.get(room - 1).use) : stairs.role[i] != 0 ? '=' : '?');
			}
			out[z] = s.toString();
		}
		return out;
	}

	private static char letter(Use use) {
		return switch (use) {
			case HALL -> 'h';
			case CORRIDOR -> 'c';
			case LIVING -> 'L';
			case KITCHEN -> 'K';
			case LIVING_KITCHEN -> 'M';
			case DINING -> 'T';
			case STUDIO -> 'U';
			case BEDROOM -> 'B';
			case CHILDREN -> 'C';
			case STUDY -> 'S';
			case BATH -> 'b';
			case CLOSET -> 'r';
			case SHOP -> 'N';
			case BACKROOM -> 'R';
			case CELLAR -> 'm';
			case GARAGE -> 'G';
			case WORKS -> 'O';
			case OFFICE -> 'F';
			case WAITING -> 'W';
			case MEETING -> 'E';
			case COUNCIL -> '$';
			case ARCHIVE -> 'a';
			case CLASSROOM -> 'Q';
			case GUEST -> 'H';
			case SEALED -> 'x';
		};
	}

	/** What stands in a wall at a storey, from the pieces of the front over its floor. */
	public static byte opening(String one, String two, String three) {
		byte a = kind(one);
		if (a == Layout.WINDOW) {
			return Layout.LOW_WINDOW;
		}
		if (a != Layout.NOTHING) {
			return a;
		}
		byte b = kind(two);
		return b != Layout.NOTHING ? b : kind(three);
	}

	private static byte kind(String piece) {
		if (piece == null) {
			return Layout.NOTHING;
		}
		if (piece.equals(Stairs.AIR) || piece.startsWith("trapani_mafia:portone")) {
			return Layout.ARCH;
		}
		if (!piece.startsWith("trapani_mafia:")) {
			return Layout.NOTHING;
		}
		String id = piece.substring(14);
		return id.startsWith("finestra_scala") ? Layout.BLOCKS : id.startsWith("finestra") ? Layout.WINDOW : id.startsWith("portafinestra") ? Layout.FRENCH
				: id.startsWith("porta_") ? Layout.DOOR : id.startsWith("vetrina_strada") ? Layout.SHOP : Layout.NOTHING;
	}

	/** What stands in each wall column at each storey, from the sheets of the fronts of the lot. */
	public static byte[][] openings(Plot p, Map<Fronts.Front, Facades.Sheet> sheets) {
		byte[][] out = new byte[p.levels][p.kind.length];
		sheets.forEach((f, sheet) -> {
			for (int c = 0; c < f.length(); c++) {
				int i = p.inside(f.x(c), f.z(c)) ? p.index(f.x(c), f.z(c)) : -1;
				for (int k = 0; k < p.levels && i >= 0; k++) {
					int y = p.floors[k];
					String[] wall = sheet.wall[c];
					if (out[k][i] == Layout.NOTHING) {
						out[k][i] = opening(wall[y + 1], y + 2 < wall.length ? wall[y + 2] : null, y + 3 < wall.length ? wall[y + 3] : null);
						if (k == 0 && out[k][i] == Layout.NOTHING && sheet.out[c][1] != null && sheet.out[c][1].startsWith("trapani_mafia:serranda")) {
							out[k][i] = Layout.SHUTTER;
						}
					}
				}
			}
		});
		return out;
	}

	/** Closes the shutters of the windows that have a wall or the stairs behind them, as in the old fronts that wanted one window more. */
	public static void shut(Fronts.Front f, Facades.Sheet sheet, Plot p, Interior[] wings) {
		for (int c = 0; c < f.length(); c++) {
			int x = f.x(c) - f.side.dx, z = f.z(c) - f.side.dz, i = p.inside(x, z) ? p.index(x, z) : -1;
			Interior in = null;
			for (Interior wing : wings) {
				in = i >= 0 && wing.p.kind[i] == Plot.ROOM ? wing : in;
			}
			for (int k = 0; k < p.levels && i >= 0; k++) {
				if (in != null && in.rooms[k][i] >= 0 && (in.stairs.role[i] == 0 || in.stairs.role[i] == Stairs.LANDING)) {
					continue;
				}
				for (int y = p.floors[k] + 1; y <= p.floors[k + 1]; y++) {
					String piece = sheet.wall[c][y];
					if (piece == null || !piece.contains("open=true") || !piece.contains("finestra_")) {
						continue;
					}
					sheet.wall[c][y] = piece.replace("open=true", "open=false");
					// the other half of a wide one
					int part = piece.indexOf("part="), other = part < 0 || !piece.contains("_moderna_") ? -1 : piece.charAt(part + 5) - '0' ^ 1;
					for (int d = -1; d <= 1 && other >= 0; d += 2) {
						String beside = c + d >= 0 && c + d < f.length() ? sheet.wall[c + d][y] : null;
						if (beside != null && beside.equals(piece.substring(0, part + 5) + other + "]")) {
							sheet.wall[c + d][y] = beside.replace("open=true", "open=false");
						}
					}
				}
			}
		}
	}
}
