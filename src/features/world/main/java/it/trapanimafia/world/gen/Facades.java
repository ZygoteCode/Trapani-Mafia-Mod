package it.trapanimafia.world.gen;

import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Storeys;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import it.trapanimafia.world.gen.interior.Trade;

import java.util.ArrayList;
import java.util.List;

/**
 * The grammar of the fronts of Trapani (TF-5, docs/studi/TRAPANI_FEDELTA_VISIVA.md): what stands in the wall and before it,
 * column by column and storey by storey, as its epoch built it. The openings keep one above the other from the door up, in
 * bays of three to five metres, with a pier at each end:
 * <ul>
 *   <li>the palazzi of the old town: a portal of stone, the piano nobile with a French window and its balcony on corbels in
 *       every bay, string courses, pilasters or quoins at the ends, a cornice;</li>
 *   <li>the houses of San Pietro and of the Giudecca: few openings, not in order, the tufa showing under the plaster;</li>
 *   <li>the regular fronts of the nineteenth century, ashlar below and balconies above;</li>
 *   <li>the blocks of flats: wide windows with roller shutters, long balconies one over the other, garages and shops below;</li>
 *   <li>the low houses of the villages, the stone houses of Erice, the sheds of the port.</li>
 * </ul>
 * A sheet has two layers: the wall itself and the cell before it. Pure: the pieces are written as text, the generator turns
 * them into blocks, the tests read them.
 */
public final class Facades {
	private static final String MOD = "trapani_mafia:";
	/** The stone of portals and quoins. */
	private static final String STONE = MOD + "pietra_da_taglio";
	/** An opening with nothing in it. */
	static final String AIR = "minecraft:air";

	/** The wall of a front and the cells before it: {@code [column][height over the street]}, null for the plain wall and for nothing. */
	public static final class Sheet {
		public final String[][] wall, out;
		public final int top;

		Sheet(int columns, int top) {
			this.top = top;
			wall = new String[columns][top + 3];
			out = new String[columns][top + 3];
		}

		void wall(int c, int y, String state) {
			if (c >= 0 && c < wall.length && y > 0 && y <= top) {
				wall[c][y] = Names.one(state);
			}
		}

		void out(int c, int y, String state) {
			if (c >= 0 && c < out.length && y > 0 && y < out[c].length) {
				out[c][y] = Names.one(state);
			}
		}
	}

	private final Front front;
	/** The building, and the looks of its quarter (phase 19 [UL-37]), null outside the four that have some. */
	private final Building building;
	private final ProfiliQuartiere.Profilo quarter;
	private final Side side;
	private final int n;
	private final int[] floors;
	private final int levels;
	private final Sheet sheet;
	private final Epoch epoch;
	/** What the shop windows show, null where there are none; whether there are any. */
	private final String goods;
	private final boolean shop;
	/** Whether it is a public building, or a hotel: no garages on the ground floor, and windows there too. */
	private final boolean civic, hotel;
	private final int style;
	private final boolean main;
	private final BuildingKind kind;
	private final Behind behind;
	/** Whether it is one of the houses before the harbour that a photograph shows. */
	private final boolean marina;
	/** Whether it is the main body of a hospital: its doors never shut. */
	private final boolean hospital;

	/**
	 * What the inside of the house has to say about a front.
	 *
	 * @param columns  by column: 1 where the stairs or a wall of theirs stand behind, 2 for their landings halfway up, else 0; null
	 *                 for nothing to say
	 * @param landings the heights of the windows of those landings
	 * @param doors    the columns of the other doors: the one of the dwellings over a shop, those of a wing with no way in
	 */
	public record Behind(byte[] columns, int[] landings, int[] doors) {
		public static final Behind NOTHING = new Behind(null, new int[0], new int[0]);

		int at(int c) {
			return columns == null || c < 0 || c >= columns.length ? 0 : columns[c];
		}
	}

	private Facades(Building b, Front front, Trade trade, boolean whole, Behind behind) {
		this.behind = behind;
		this.front = front;
		this.building = b;
		this.quarter = ProfiliQuartiere.of(b);
		this.side = front.side;
		this.n = front.length();
		int high = b.lotHeight(front.lot);
		this.levels = b.lotLevels(front.lot);
		this.floors = Storeys.floors(levels, high);
		this.sheet = new Sheet(n, high);
		this.epoch = b.lotEpoch(front.lot);
		this.goods = trade == null ? null : trade.window();
		this.shop = goods != null;
		this.hotel = b.kind() == BuildingKind.HOTEL || whole && trade == Trade.HOTEL;
		this.civic = !hotel && (whole && trade != null || switch (b.kind()) {
			case SCHOOL, UNIVERSITY, HOSPITAL, OFFICE, PUBLIC, GOVERNMENT, CIVIC, TRANSPORTATION, TRAIN_STATION -> true;
			default -> false;
		});
		this.kind = b.kind();
		// council houses are all alike, block by block; every other lot has its own ways
		long ref = b.osmRef();
		int lotStyle = it.trapanimafia.world.city.CaseViste.style(b, front.lot);
		it.trapanimafia.world.city.CaseViste.Casa seen = it.trapanimafia.world.city.CaseViste.of(ref);
		this.marina = seen != null && seen.marina();
		this.hospital = it.trapanimafia.world.city.Ospedali.di(ref) != null;
		this.style = (int) Math.floorMod(CityHash.mix(epoch == Epoch.COUNCIL ? ref : ref * 31 + lotStyle), 1 << 20);
		this.main = front.door >= 0;
	}

	/** The sheet of a front. Churches and towers have none of this: the generator keeps its own openings for them. */
	public static Sheet of(Building b, Front front, boolean shop) {
		return of(b, front, shop ? Trade.VARIOUS : null, false, Behind.NOTHING);
	}

	/**
	 * @param trade what is done on the ground floor, null where there is no business: its windows show its goods
	 * @param whole whether that business has the whole house: a court, a school, a hotel
	 */
	public static Sheet of(Building b, Front front, Trade trade, boolean whole, Behind behind) {
		Facades f = new Facades(b, front, trade, whole, behind);
		f.draw();
		return f.sheet;
	}

	/** Whether a cornice of stone runs along the roof of a lot, over the street: the old town and its first enlargement. */
	public static boolean cornice(Building b, int lot) {
		return grammar(b.kind()) && switch (b.lotEpoch(lot)) {
			case BAROQUE, NINETEENTH, TWENTIETH -> b.lotLevels(lot) >= 2;
			case MEDIEVAL -> b.lotLevels(lot) >= 3 && Math.floorMod(CityHash.mix(b.osmRef() * 31 + lot), 2) == 0;
			default -> false;
		};
	}

	/** Whether the fronts of a kind of building follow the grammar of its epoch; churches, towers, ruins and canopies have their own ways. */
	public static boolean grammar(BuildingKind kind) {
		return switch (kind) {
			case CHURCH, CHAPEL, CATHEDRAL, TOWER, FORTIFICATION, CASTLE, RUINS, ROOF, GREENHOUSE, STADIUM, CONSTRUCTION, SILO, SEPOLTURA -> false;
			default -> true;
		};
	}

	private void draw() {
		switch (kind) {
			case SHED, KIOSK, SERVICE -> {
				hut();
				return;
			}
			case GARAGE -> {
				garages();
				return;
			}
			default -> {
			}
		}
		if (front.yard) {
			yard();
			return;
		}
		if (civic && (epoch == Epoch.POSTWAR || epoch == Epoch.COUNCIL || epoch == Epoch.VILLAGE)) {
			civic();
			return;
		}
		switch (epoch) {
			case BAROQUE -> palazzo(true);
			case NINETEENTH -> palazzo(false);
			case MEDIEVAL -> old();
			case TWENTIETH -> early();
			case POSTWAR, COUNCIL -> flats();
			case VILLAGE -> low();
			case COUNTRY, ERICE -> rustic();
			case WORKS -> shed();
		}
	}

	// ------------------------------------------------------------------ the bays

	/** A piece of the furniture turned to the street. */
	private String piece(String id, String... more) {
		StringBuilder s = new StringBuilder(MOD).append(id).append("[facing=").append(side.id);
		for (String m : more) {
			s.append(',').append(m);
		}
		return s.append(']').toString();
	}

	/** A hash of this lot for the choices that must not follow from one another. */
	private int pick(int salt, int of) {
		return (int) Math.floorMod(CityHash.mix(style * 7919L + salt), of);
	}

	/**
	 * The columns of the openings: over the door and on both its sides, or in the middle of equal bays where there is no door;
	 * about {@code pitch} columns from one to the next, never less than three, and a pier at each end.
	 */
	static int[] bays(int n, int door, double pitch) {
		List<Integer> out = new ArrayList<>();
		if (n < 3) {
			return door >= 0 ? new int[] {door} : new int[0];
		}
		if (door >= 0) {
			out.add(door);
			for (int way = -1; way <= 1; way += 2) {
				int room = way < 0 ? door : n - 1 - door; // the columns beyond the door
				int k = (int) Math.round((room - pitch / 2) / pitch);
				while (k > 0 && (room - 1.0) / k < 3) {
					k--;
				}
				double step = k == 0 ? 0 : Math.min(pitch + 1, (room - Math.min(pitch / 2, room - 3.0 * k)) / k);
				for (int i = 1; i <= k; i++) {
					int c = door + way * Math.min(room - 1, (int) Math.round(i * step));
					out.add(c);
				}
			}
		} else {
			int k = Math.max(1, (int) Math.round(n / pitch));
			while (k > 1 && n / (double) k < 3) {
				k--;
			}
			for (int i = 0; i < k / 2; i++) {
				int c = Math.max(1, (int) Math.floor((i + 0.5) * n / k));
				out.add(c);
				out.add(n - 1 - c);
			}
			if (k % 2 != 0) {
				out.add((n - 1) / 2);
			}
		}
		return out.stream().distinct().sorted().mapToInt(Integer::intValue).toArray();
	}

	/**
	 * The columns of the openings of this front: those of the grammar, moved by one where the wall climbs the grid in steps, so
	 * that a window stands in the straight of the wall, or else in the shelter of a step rather than on its edge.
	 */
	private int[] bays(double pitch) {
		int[] bays = bays(n, front.door, pitch);
		for (int i = 0; i < bays.length; i++) {
			int c = bays[i], best = c, rank = rank(c);
			for (int d = -1; d <= 1 && c != front.door; d += 2) {
				int other = c + d;
				boolean free = other >= 1 && other <= n - 2 && (i == 0 || other - bays[i - 1] >= 2) && (i == bays.length - 1 || bays[i + 1] - other >= 2);
				if (free && rank(other) < rank) {
					best = other;
					rank = rank(other);
				}
			}
			bays[i] = best;
		}
		return bays;
	}

	/** How ill a column suits an opening: 0 in the straight of the wall, 1 beside a step forward, 2 on an edge. */
	private int rank(int c) {
		return front.flat(c) ? 0 : front.bare(c) ? 2 : 1;
	}

	// ------------------------------------------------------------------ the pieces

	private static final String[] SHUTTERS = {"verde", "verde", "verde", "marrone", "grigia"};

	private String shutters() {
		return SHUTTERS[pick(3, SHUTTERS.length)];
	}

	/**
	 * Whether the shutters of an opening stand open: three out of five, the same at every hour; never on the edge of a step,
	 * where there is no wall to fold them back on, nor over the stairs.
	 */
	private boolean open(int c, int floor) {
		return Math.floorMod(CityHash.mix(style * 131L + c * 17L + floor * 5L), 20) < 12 && !front.bare(c) && behind.at(c) == 0;
	}

	/** A window of the old houses, two blocks high, its sill at {@code y}. */
	private void window(int c, int y, int floor) {
		for (int k = 0; k < 2; k++) {
			sheet.wall(c, y + k, piece("finestra_" + shutters(), "open=" + open(c, floor), "part=" + k));
		}
	}

	/** A French window three blocks high from the floor. */
	private void frenchWindow(int c, int y, int floor) {
		for (int k = 0; k < 3; k++) {
			sheet.wall(c, y + k, piece("portafinestra_" + shutters(), "open=" + open(c, floor), "part=" + k));
		}
	}

	/** A window of the ground floor behind its iron grille. */
	private void grille(int c, int y) {
		for (int k = 0; k < 2; k++) {
			sheet.wall(c, y + k, piece("finestra_inferriata", "part=" + k));
		}
	}

	/** Whether a balcony can stand before columns {@code c0} to {@code c1}: all in line, with room before them. */
	private boolean balconyFits(int c0, int c1) {
		for (int c = c0; c <= c1; c++) {
			if (c < 0 || c >= n || !front.level(c, c0) || !front.room(c)) {
				return false;
			}
		}
		return true;
	}

	/**
	 * A balcony {@code reach} columns to each side of {@code c}, narrower where the wall steps: the slab at the floor, the
	 * railing on it, closed at its ends.
	 */
	private boolean balcony(int c, int reach, int y, String slab, String railing) {
		for (int r = reach; r >= 0; r--) {
			int c0 = Math.max(0, c - r), c1 = Math.min(n - 1, c + r);
			if (balconyFits(c0, c1)) {
				gallery(c0, c1, y, slab, railing);
				return true;
			}
		}
		return false;
	}

	private void gallery(int c0, int c1, int y, String slab, String railing) {
		for (int c = c0; c <= c1; c++) {
			sheet.out(c, y, piece(slab));
			// the ends as seen in the model, drawn looking north: "est" is the end towards the next column clockwise
			boolean low = c == c0, high = c == c1, clockwise = side == Side.NORTH || side == Side.EAST;
			sheet.out(c, y + 1, piece(railing, "est=" + (clockwise ? high : low), "ovest=" + (clockwise ? low : high)));
		}
	}

	/** A string course along the front at the height of a floor, where no balcony stands. */
	private void course(int y, String id) {
		for (int c = 0; c < n; c++) {
			if (sheet.out[c][y] == null) {
				sheet.out(c, y, piece(id));
			}
		}
	}

	/** A pilaster from the ground to the cornice; none before a door. */
	private void pilaster(int c, int from, int to) {
		for (int y = from; y <= to && c != front.door; y++) {
			sheet.out(c, y, piece("lesena", "tratto=" + (y == from ? "base" : y == to ? "capitello" : "fusto")));
		}
	}

	/** Stones at the end of a front, long and short in turn. */
	private void quoins(int c, int inwards, int to) {
		for (int y = 1; y <= to; y++) {
			if (sheet.wall[c][y] == null) {
				sheet.wall(c, y, STONE);
			}
			if (y % 2 != 0 && sheet.wall[Math.clamp(c + inwards, 0, n - 1)][y] == null && n > 4) {
				sheet.wall(c + inwards, y, STONE);
			}
		}
	}

	/** A downpipe at one end of the front, at the other where a door is in the way. */
	private void pipe(int end) {
		int c = end == front.door ? n - 1 - end : end;
		for (int y = 1; y <= sheet.top && c != front.door; y++) {
			if (sheet.out[c][y] == null) {
				sheet.out(c, y, piece("pluviale"));
			}
		}
	}

	/** The door of the house, two blocks high. */
	private void door(String id) {
		if (hospital) {
			if (main) {
				passaggio(front.door);
			}
			for (int c : behind.doors) {
				passaggio(c);
			}
			return;
		}
		if (main) {
			doorAt(id, front.door);
		}
		otherDoors(id);
	}

	private void otherDoors(String id) {
		for (int c : behind.doors) {
			if (hospital && !front.yard) {
				passaggio(c);
				continue;
			}
			doorAt(id, c);
		}
	}

	/** The way into a hospital: two columns where the wall is straight, three blocks high, with nothing to open: whoever is carried in does not wait. Glass at its sides. */
	private void passaggio(int c) {
		int next = c + 1 < n && front.level(c, c + 1) ? c + 1 : c > 0 && front.level(c, c - 1) ? c - 1 : c, high = floors[1] >= 5 ? 3 : 2;
		for (int y = 1; y <= high; y++) {
			sheet.wall(c, y, AIR);
			sheet.wall(next, y, AIR);
			for (int side : new int[] {Math.min(c, next) - 1, Math.max(c, next) + 1}) {
				if (side > 0 && side < n - 1 && front.level(side, c)) {
					sheet.wall(side, y, "minecraft:glass");
				}
			}
		}
	}

	/** Whether a door, the one of the house or another, is at a column. */
	private boolean hasDoor(int c) {
		for (int d : behind.doors) {
			if (d == c) {
				return true;
			}
		}
		return c == front.door;
	}

	/** A door flush with the face of the wall: those of the game stand on the side they turn their back to. */
	private void doorAt(String id, int c) {
		boolean right = pick(11, 2) == 0;
		for (int k = 0; k < 2; k++) {
			sheet.wall(c, 1 + k, MOD + id + "[facing=" + side.opposite().id + ",half=" + (k == 0 ? "lower" : "upper") + ",hinge=" + (right ? "right" : "left") + "]");
		}
	}

	/**
	 * The palace door, two blocks wide and three high, in its portal of stone; its leaves stand open on the hall, for those
	 * who live there cannot pull them.
	 *
	 * @return whether there was room for it
	 */
	private boolean portal() {
		int d = front.door, next = d + (side == Side.NORTH || side == Side.EAST ? 1 : -1);
		int lo = Math.min(d, next), hi = Math.max(d, next);
		if (!main || floors[1] < 4 || lo < 1 || hi > n - 2 || !front.level(d, next)) {
			return false;
		}
		for (int k = 0; k < 6; k++) {
			sheet.wall(k % 2 == 0 ? d : next, 1 + k / 2, piece("portone_palazzo", "open=true", "part=" + k));
		}
		for (int y = 1; y <= 3; y++) {
			sheet.wall(lo - 1, y, STONE);
			sheet.wall(hi + 1, y, STONE);
		}
		if (floors[1] > 4) {
			for (int c = lo - 1; c <= hi + 1; c++) {
				sheet.wall(c, 4, STONE);
			}
		}
		return true;
	}

	/** Whether the door stands at a column or beside it. */
	private boolean byDoor(int c) {
		for (int d : behind.doors) {
			if (Math.abs(c - d) <= 1) {
				return true;
			}
		}
		return main && Math.abs(c - front.door) <= 1;
	}

	/** The shop windows between the piers, three blocks high, each with its rolling shutter. */
	private void shopWindows(int[] bays, int wide) {
		if (floors[1] < 4 && levels > 1 || sheet.top < 4) {
			return;
		}
		boolean shut = pick(17, 8) == 0;
		for (int bay : bays) {
			for (int c = bay - (wide - 1) / 2; c <= bay + wide / 2; c++) {
				if (c >= 1 && c <= n - 2 && !byDoor(c) && !front.bare(c) && behind.at(c) == 0) {
					for (int k = 0; k < 3; k++) {
						sheet.wall(c, 1 + k, piece("vetrina_strada_" + goods, "part=" + k));
						sheet.out(c, 1 + k, piece("serranda", "open=" + !shut, "part=" + k));
					}
				}
			}
		}
	}

	/** Red awnings over the shop windows, let down from the line of the first floor: each is two columns wide. */
	private void awnings(int[] bays) {
		int way = side == Side.NORTH || side == Side.EAST ? 1 : -1;
		for (int bay : bays) {
			for (int c : new int[] {bay - way, bay + way}) {
				if (c >= 0 && c < n && c + way >= 0 && c + way < n && !byDoor(bay) && front.level(c, c + way) && sheet.out[c][floors[1]] == null && sheet.out[c + way][floors[1]] == null) {
					sheet.out(c, floors[1], piece("tenda_sole_rossa"));
				}
			}
		}
	}

	/** The door of a garage: a rolling shutter three columns wide, closed on a wall. */
	private void garage(int bay) {
		for (int c = bay - 1; c <= bay + 1; c++) {
			if (c >= 1 && c <= n - 2 && !byDoor(c)) {
				for (int k = 0; k < 3; k++) {
					sheet.wall(c, 1 + k, MOD + "cemento_facciata");
					sheet.out(c, 1 + k, piece("serranda", "open=false", "part=" + k));
				}
			}
		}
	}

	/** A whole storey of the wall in another stuff, from {@code y0} to {@code y1}. */
	private void dress(int y0, int y1, String state) {
		for (int c = 0; c < n; c++) {
			for (int y = y0; y <= y1; y++) {
				if (sheet.wall[c][y] == null) {
					sheet.wall(c, y, state);
				}
			}
		}
	}

	// ------------------------------------------------------------------ the old town and its first enlargement

	/** A palazzo: of the seventeenth and eighteenth centuries, or of the grid of 1869. */
	private void palazzo(boolean baroque) {
		int[] bays = bays(baroque ? 4.3 : 4);
		boolean noble = levels >= 3, grand = noble && n >= 6;
		boolean portal = grand && portal();
		if (!portal) {
			door(baroque || noble ? "porta_noce" : "porta_verde");
		}
		if (shop) {
			shopWindows(bays, 3);
			if (marina) {
				awnings(bays);
			}
		} else {
			for (int c : bays) {
				if (!hasDoor(c) && !(portal && Math.abs(c - front.door) <= 2) && floors[1] >= 4) {
					grille(c, 2);
				}
			}
		}
		String railing = baroque ? "ringhiera_panciuta" : "ringhiera_dritta";
		boolean every = !baroque || pick(5, 3) != 0; // a balcony in every bay of the piano nobile, or in every other one
		boolean pediments = grand && pick(61, 3) != 0;
		for (int k = 1; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i];
				boolean wide = main || k == 1;
				boolean out = high >= 4 && (marina ? k > 1 : wide && (k == 1 && every || (i + k + style) % 2 == 0 && (k < 3 || !baroque)));
				if (out && balcony(c, 1, y, "lastra_balcone", k == 1 ? railing : "ringhiera_dritta")) {
					frenchWindow(c, y + 1, k);
					if (k == 1 && pediments && high >= 5) {
						sheet.out(c, y + 4, piece(baroque && i % 2 != 0 ? "timpano_curvo" : "timpano"));
					}
				} else {
					window(c, high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		if (noble && (pick(7, 2) == 0 || !baroque)) {
			dress(2, floors[1] - 1, MOD + "bugnato_liscio");
		}
		for (int k = 1; k < levels; k++) {
			if (k == 1 || !baroque) {
				course(floors[k], "marcapiano");
			}
		}
		if (n >= 7 && noble) {
			switch (pick(9, 3)) {
				case 0 -> {
					pilaster(0, 1, sheet.top - 1);
					pilaster(n - 1, 1, sheet.top - 1);
				}
				case 1 -> {
					quoins(0, 1, sheet.top);
					quoins(n - 1, -1, sheet.top);
				}
				default -> pipe(0);
			}
		} else {
			pipe(0);
		}
	}

	/** The houses of the medieval quarters: openings where they were needed, plaster that has let go. */
	private void old() {
		int[] bays = bays(4.6);
		boolean portal = levels >= 3 && n >= 7 && pick(19, 3) == 0 && portal();
		if (!portal) {
			door(pick(21, 2) == 0 ? "porta_noce" : "porta_verde");
			if (main && pick(23, 2) == 0) {
				// the jambs and the lintel of an old portal
				for (int y = 1; y <= 3; y++) {
					for (int d = -1; d <= 1; d += 2) {
						if (front.door + d >= 0 && front.door + d < n) {
							sheet.wall(front.door + d, y, STONE);
						}
					}
				}
				sheet.wall(front.door, 3, STONE);
			}
		}
		if (shop) {
			shopWindows(bays, 2);
		}
		for (int k = shop ? 1 : 0; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i], roll = Math.floorMod(CityHash.mix(style * 31L + i * 7L + k * 3L), 12);
				if (k == 0) {
					if (!hasDoor(c) && !(portal && Math.abs(c - front.door) <= 2) && roll < 6 && high >= 4) {
						grille(c, 2);
					}
				} else if (roll < 3 && high >= 4 && balcony(c, roll == 0 ? 1 : 0, y, "lastra_balcone", "ringhiera_dritta")) {
					frenchWindow(c, y + 1, k);
				} else if (roll < 11) {
					window(c, high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		// the tufa shows where the damp has taken the plaster, low down above all
		for (int c = 0; c < n; c++) {
			for (int y = 1; y < sheet.top; y++) {
				int patch = Math.floorMod(CityHash.at((front.from + c) / 3, y / 2 * 100 + front.x(0), 47), 100);
				if (sheet.wall[c][y] == null && patch < (y <= 3 ? 34 : 12)) {
					sheet.wall(c, y, MOD + "intonaco_scrostato");
				}
			}
		}
		if (pick(25, 2) == 0) {
			pipe(n - 1);
		}
	}

	/** The houses of the first half of the twentieth century. */
	private void early() {
		int[] bays = bays(3.8);
		door(pick(21, 3) == 0 ? "porta_noce" : "porta_verde");
		if (shop) {
			shopWindows(bays, 3);
		} else {
			for (int c : bays) {
				if (!hasDoor(c) && floors[1] >= 4) {
					grille(c, 2);
				}
			}
		}
		for (int k = 1; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				if (high >= 4 && main && (i + style) % 2 == 0 && balcony(bays[i], 1, y, "lastra_balcone", "ringhiera_dritta")) {
					frenchWindow(bays[i], y + 1, k);
				} else {
					window(bays[i], high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		course(floors[Math.min(1, levels)] == sheet.top ? 1 : floors[1], "marcapiano");
		pipe(0);
	}

	// ------------------------------------------------------------------ the blocks of flats

	private static final String[] RAILINGS = {"ringhiera_moderna", "parapetto_muratura", "parapetto_vetro", "ringhiera_moderna"};
	private static final String[] FRAMES = {"bianca", "bianca", "marrone", "grigia"};

	/** A wide window of the flats, two columns and one block, its roller shutter over it; one column where there is no room for two. */
	private void modernWindow(int c, int y, int floor) {
		opening("finestra_moderna_", c, y, floor, 1);
	}

	private void modernDoor(int c, int y, int floor) {
		opening("portafinestra_moderna_", c, y, floor, 2);
	}

	private void opening(String id, int bay, int y, int floor, int high) {
		String frame = FRAMES[pick(31, FRAMES.length)];
		int way = side == Side.NORTH || side == Side.EAST ? 1 : -1;
		// the two columns of the opening in line, with the wall on both sides: the bay and the next, or one further back
		for (int c : new int[] {bay, bay - way}) {
			int next = c + way;
			if (Math.min(c, next) >= 0 && Math.max(c, next) < n && behind.at(c) == 0 && behind.at(next) == 0 && front.level(c, next) && !front.bare(c) && !front.bare(next)
					&& plain(c, y, high) && plain(next, y, high) && plain(c - way, y, high) && plain(next + way, y, high)) {
				for (int k = 0; k < high; k++) {
					sheet.wall(c, y + k, piece(id + frame, "open=" + open(bay, floor), "part=" + 2 * k));
					sheet.wall(next, y + k, piece(id + frame, "open=" + open(bay, floor), "part=" + (2 * k + 1)));
				}
				return;
			}
		}
		// a wall that climbs the grid in steps has no room for two: a narrow one, in the shelter of a step
		int c = bay + way >= 0 && bay + way < n && behind.at(bay + way) == 0 && (behind.at(bay) != 0 || rank(bay + way) < rank(bay)) ? bay + way : bay;
		if (plain(c, y, high) && behind.at(c) == 0) {
			String narrow = id.replace("_moderna_", "_stretta_") + frame;
			for (int k = 0; k < high; k++) {
				sheet.wall(c, y + k, high == 1 ? piece(narrow, "open=" + open(bay, floor)) : piece(narrow, "open=" + open(bay, floor), "part=" + k));
			}
		}
	}

	/** Whether nothing is in the wall yet at a column, over some rows; beyond the ends of the front there is nothing to mind. */
	private boolean plain(int c, int y, int high) {
		for (int k = 0; k < high && c >= 0 && c < n; k++) {
			if (sheet.wall[c][y + k] != null) {
				return false;
			}
		}
		return true;
	}

	private void flats() {
		boolean council = epoch == Epoch.COUNCIL;
		int[] bays = bays(5);
		door("porta_alluminio");
		if (shop) {
			shopWindows(bays, 4);
		} else if (hotel) {
			for (int c : bays) {
				if (!byDoor(c)) {
					modernWindow(c, floors[1] >= 4 ? 2 : 1, 0);
				}
			}
		} else if (main && !council && floors[1] >= 4) {
			for (int i = 0; i < bays.length; i++) {
				if (!hasDoor(bays[i]) && (i + style) % 3 != 0) {
					garage(bays[i]);
				}
			}
		}
		stairwell();
		String railing = council ? "parapetto_muratura" : RAILINGS[pick(33, RAILINGS.length)];
		// Casa Santa: the balconies run along the front on every floor, one over the other
		boolean continuous = ProfiliQuartiere.has(building, ProfiliQuartiere.Tratto.BALCONI_CONTINUI, 51L + front.lot * 7L + side.ordinal());
		for (int k = 1; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i];
				if (behind.at(c) == 2) {
					continue; // the landings have their own
				}
				if ((i + style) % 3 == 1) {
					modernWindow(c, y + 2 < floors[k + 1] ? y + 2 : y + 1, k);
				} else {
					modernDoor(c, y + 1, k);
				}
			}
			if (main || pick(35, 2) == 0 || continuous) {
				longBalconies(bays, y, railing);
			}
			if (high >= 3 && pick(37 + k, 4) == 0 && bays.length > 1) {
				airConditioner(bays, y);
			}
			verandas(y, high, k);
		}
		portico();
		if (pick(39, 2) == 0) {
			for (int k = 1; k < levels; k++) {
				int y = floors[k];
				for (int c = 0; c < n; c++) {
					sheet.wall(c, y, MOD + "intonaco_bianco"); // the edge of the slabs, painted white
				}
			}
		}
		dress(1, Math.max(1, floors[1] - 1), switch (council ? 3 : pick(41, 5)) {
			case 0 -> MOD + "klinker";
			case 1 -> MOD + "piastrelle_facciata";
			case 2 -> STONE;
			default -> MOD + "cemento_facciata";
		});
		pipe(n - 1);
	}

	/**
	 * A public building of the last century, a school, a hospital, the courts: windows in close rows from the ground up, a pale
	 * band at every floor, no balconies; the door of two leaves under its canopy, the flags over it.
	 */
	private void civic() {
		int[] bays = bays(3.6);
		door("porta_alluminio");
		if (main && !hospital) {
			int next = front.door + (side == Side.NORTH || side == Side.EAST ? 1 : -1);
			if (next >= 1 && next <= n - 2 && front.level(front.door, next) && behind.at(next) == 0 && !front.bare(next)) {
				doorAt("porta_alluminio", next);
			}
			if (floors[1] >= 4 && sheet.top > 5) {
				for (int c = Math.min(front.door, next) - 1; c <= Math.max(front.door, next) + 1; c++) {
					if (c >= 0 && c < n && front.room(c) && front.level(c, front.door)) {
						sheet.out(c, 3, piece("soletta_balcone"));
					}
				}
				sheet.out(front.door, 5, piece("bandiere_facciata"));
			}
		}
		stairwell();
		for (int k = 0; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int c : bays) {
				if (k == 0 && (byDoor(c) || byDoor(c + 1) || byDoor(c - 1))) {
					continue;
				}
				modernWindow(c, high >= 4 ? y + 2 : y + 1, k);
			}
			for (int c = 0; c < n && k > 0; c++) {
				sheet.wall(c, y, MOD + (pick(47, 2) == 0 ? "cemento_facciata" : "intonaco_bianco"));
			}
		}
		dress(1, Math.max(1, floors[1] - 1), pick(41, 2) == 0 ? MOD + "klinker" : MOD + "cemento_facciata");
		pipe(n - 1);
	}

	/** The glass blocks that light the stairs, one at each landing between two storeys. */
	private void stairwell() {
		for (int c = 0; c < n; c++) {
			if (behind.at(c) == 2 && behind.at(c - 1) != 2) {
				for (int y : behind.landings) {
					sheet.wall(c, y, piece("finestra_scala"));
				}
			}
		}
	}

	/**
	 * Fontanelle Sud (phase 19 [UL-37]): some balconies closed from end to end with white aluminium and glass, the panel below and the glass above, as so many
	 * have been over the years; balcony by balcony, as the quarter's share says.
	 */
	private void verandas(int y, int high, int k) {
		if (quarter == null || quarter.share(ProfiliQuartiere.Tratto.VERANDE) <= 0 || high < 3) {
			return;
		}
		int from = -1;
		for (int c = 0; c <= n; c++) {
			boolean balcony = c < n && sheet.out[c][y] != null && sheet.out[c][y].contains("soletta_balcone") && sheet.out[c][y + 1] != null
					&& (sheet.out[c][y + 1].contains("parapetto") || sheet.out[c][y + 1].contains("ringhiera"));
			if (balcony && from < 0) {
				from = c;
			} else if (!balcony && from >= 0) {
				if (ProfiliQuartiere.has(building, ProfiliQuartiere.Tratto.VERANDE, 4001L + k * 131L + from * 17L + front.lot)) {
					boolean clockwise = side == Side.NORTH || side == Side.EAST;
					for (int d = from; d < c; d++) {
						boolean low = d == from, last = d == c - 1;
						String east = "est=" + (clockwise ? last : low), west = "ovest=" + (clockwise ? low : last);
						sheet.out(d, y + 1, piece("veranda_bassa", east, west));
						for (int up = 2; up < high; up++) {
							sheet.out(d, y + up, piece("veranda_alta", east, west));
						}
					}
				}
				from = -1;
			}
		}
	}

	/**
	 * Cappuccinelli (phase 19 [UL-37]): on the street front of a block, the square pillars of plastered concrete every few columns before the ground floor,
	 * holding the slab of the first floor; never before the door nor at the ends.
	 */
	private void portico() {
		if (!main || epoch != Epoch.COUNCIL || levels < 3 || floors.length < 2 || floors[1] < 3
				|| !ProfiliQuartiere.has(building, ProfiliQuartiere.Tratto.PORTICI, 61L + front.lot * 7L + side.ordinal())) {
			return;
		}
		int pitch = Math.max(2, quarter.measures().getOrDefault("passo_pilastri", 3)), top = floors[1], first = -1, last = -1;
		for (int c = 1; c < n - 1; c++) {
			// every few columns counting from the door, never by it; before its own cell of the wall, however the block lies on the grid
			if (Math.floorMod(c - front.door, pitch) != 0 || Math.abs(c - front.door) < 2 || !front.room(c) || behind.at(c) == 2 || hasDoor(c) || byDoor(c)) {
				continue;
			}
			boolean free = true;
			for (int y = 1; y < top; y++) {
				free &= sheet.out[c][y] == null;
			}
			if (!free) {
				continue;
			}
			for (int y = 1; y < top; y++) {
				sheet.out(c, y, piece("pilastro_portico", "tratto=" + (y == 1 ? "base" : y == top - 1 ? "capitello" : "fusto")));
			}
			first = first < 0 ? c : first;
			last = c;
		}
		// the slab over it, where the balconies of the first floor have not put it already
		for (int c = first; c >= 0 && c <= last; c++) {
			if (sheet.out[c][top] == null && front.room(c) && behind.at(c) != 2) {
				sheet.out(c, top, piece("soletta_balcone"));
			}
		}
	}

	/** Balconies from one opening to the next, all along the front but before the stairs. */
	private void longBalconies(int[] bays, int y, String railing) {
		if (bays.length == 0) {
			return;
		}
		int from = -1;
		for (int c = 0; c <= n; c++) {
			boolean landing = behind.at(c) == 2;
			boolean fits = c < n && !landing && c >= bays[0] - 1 && c <= bays[bays.length - 1] + 2 && front.room(c) && (from < 0 || front.level(c, from));
			if (fits && from < 0) {
				from = c;
			} else if (!fits && from >= 0) {
				if (c - from >= 2) {
					gallery(from, c - 1, y, "soletta_balcone", railing);
				}
				from = c < n && !landing && front.room(c) ? c : -1;
			}
		}
		// the awnings over some of them
		if (pick(43, 3) == 0) {
			String cloth = new String[] {"verde", "arancio", "azzurra"}[pick(45, 3)];
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i];
				if (Math.floorMod(CityHash.mix(style + y * 91L + i), 4) == 0 && c + 1 < n && sheet.out[c][y] != null && sheet.out[c][y].contains("soletta") && sheet.out[c][y + 2] == null) {
					sheet.out(c, y + 2, piece("tenda_sole_" + cloth));
				}
			}
		}
	}

	private void airConditioner(int[] bays, int y) {
		int c = bays[0] + 3;
		if (c < n - 1 && sheet.wall[c][y + 2] == null && sheet.out[c][y + 2] == null) {
			sheet.out(c, y + 2, piece("condizionatore"));
		}
	}

	// ------------------------------------------------------------------ the low houses

	/** A house of the villages: a door, a window, a garage, a balcony over them. */
	private void low() {
		int[] bays = bays(4);
		door(new String[] {"porta_verde", "porta_alluminio", "porta_noce", "porta_verde"}[pick(21, 4)]);
		boolean modern = pick(51, 3) == 0;
		if (shop) {
			shopWindows(bays, 3);
		} else {
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i];
				if (byDoor(c)) {
					continue;
				}
				if (main && floors[1] >= 4 && (i + style) % 4 == 1 && c > 1 && c < n - 2 && Math.abs(c - front.door) > 2) {
					garage(c);
				} else if (floors[1] >= 4) {
					grille(c, 2);
				}
			}
		}
		for (int k = 1; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i];
				boolean out = main && high >= 3 && (c == front.door || bays.length == 1 || (i + style) % 3 == 0);
				if (out && balcony(c, modern ? 2 : 1, y, modern ? "soletta_balcone" : "lastra_balcone", !modern ? "ringhiera_dritta" : pick(53, 2) == 0 ? "parapetto_muratura" : "ringhiera_moderna")) {
					if (high >= 4 && !modern) {
						frenchWindow(c, y + 1, k);
					} else if (modern) {
						modernDoor(c, y + 1, k);
					} else {
						window(c, y + 1, k);
					}
				} else if (modern) {
					modernWindow(c, y + 2 < floors[k + 1] ? y + 2 : y + 1, k);
				} else {
					window(c, high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		if (pick(55, 3) == 0) {
			pipe(n - 1);
		}
	}

	/** The stone houses of Erice and those among the fields: thick walls, few small openings. */
	private void rustic() {
		int[] bays = bays(epoch == Epoch.ERICE ? 4.4 : 5);
		door(pick(21, 2) == 0 ? "porta_noce" : "porta_verde");
		if (shop) {
			shopWindows(bays, 2);
		}
		for (int k = 0; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int i = 0; i < bays.length; i++) {
				int c = bays[i], roll = Math.floorMod(CityHash.mix(style * 31L + i * 7L + k * 3L), 12);
				if (k == 0) {
					if (!hasDoor(c) && !shop && roll < 7 && high >= 4) {
						grille(c, 2);
					}
				} else if (main && c == front.door && high >= 4 && roll < 4 && balcony(c, 0, y, "lastra_balcone", "ringhiera_dritta")) {
					frenchWindow(c, y + 1, k);
				} else if (roll < 10) {
					window(c, high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		if (epoch == Epoch.ERICE && main && pick(57, 3) == 0) {
			for (int y = 1; y <= 3; y++) {
				for (int d = -1; d <= 1; d += 2) {
					if (front.door + d >= 0 && front.door + d < n) {
						sheet.wall(front.door + d, y, MOD + "conci_erice");
					}
				}
			}
			sheet.wall(front.door, 3, MOD + "conci_erice");
		}
	}

	/** A shed: a great rolling door, a strip of windows under the eaves. */
	private void shed() {
		if (building.shape().areaSquareMetres() > 180 && sheet.top >= 5) {
			switch (capannone(building)) {
				case PREFABBRICATO -> prefab();
				case LAMIERA -> sheeted();
				case OFFICINA -> workshop();
			}
			return;
		}
		door("porta_alluminio");
		int top = sheet.top;
		int[] bays = bays(6);
		if (main && n >= 8) {
			for (int c : bays) {
				if (Math.abs(c - front.door) > 3 && c > 1 && c < n - 2) {
					garage(c);
					break;
				}
			}
		}
		if (top >= 5) {
			for (int c = 2; c < n - 2; c += 3) {
				String frame = "grigia";
				int next = c + 1;
				boolean clockwise = side == Side.NORTH || side == Side.EAST;
				if (front.level(c, next)) {
					sheet.wall(c, top - 2, piece("finestra_moderna_" + frame, "open=true", "part=" + (clockwise ? 0 : 1)));
					sheet.wall(next, top - 2, piece("finestra_moderna_" + frame, "open=true", "part=" + (clockwise ? 1 : 0)));
				}
			}
		}
		pipe(0);
	}

	/** The three ways a shed of the industrial zones is made (phase 19 [UL-30]): slabs of concrete put up in a week, a frame dressed in sheet iron, the old workshop of brick and plaster. */
	public enum Capannone {
		PREFABBRICATO, LAMIERA, OFFICINA
	}

	/** Which of them a building is: the small and low ones are the oldest. */
	public static Capannone capannone(Building b) {
		int h = (int) Math.floorMod(CityHash.mix(b.osmRef() * 31 + 0xCA9), 10L);
		boolean low = b.height() <= 6 && b.shape().areaSquareMetres() < 900;
		return low && h < 6 ? Capannone.OFFICINA : h % 5 < 3 ? Capannone.PREFABBRICATO : Capannone.LAMIERA;
	}

	/** The big doors of a side: where there are four clear columns at one level, away from the door of the house; on the front one, or two on a long one, elsewhere at most one. The first column of each. */
	private List<Integer> largePorts(int wide) {
		List<Integer> out = new ArrayList<>();
		// a wall that climbs the grid in steps has few straight stretches of four
		int most = main ? n >= 34 ? 2 : 1 : n >= 26 && pick(95 + side.ordinal(), 2) == 0 ? 1 : 0;
		int from = main && front.door >= 0 && front.door < n / 2 ? front.door + 4 : 3;
		for (int c = from; c + wide + 2 <= n && out.size() < most; c++) {
			boolean fits = true;
			for (int d = 0; d < wide && fits; d++) {
				fits = !byDoor(c + d) && front.room(c + d) && front.level(c, c + d);
			}
			if (fits) {
				out.add(c);
				c += n / 2;
			}
		}
		return out;
	}

	/** As wide as the wall lets them: the first column of each and how many. */
	private int portWidth(int wide) {
		while (wide > 2 && largePorts(wide).isEmpty()) {
			wide--;
		}
		return wide;
	}

	/** Slabs of concrete between pillars, a strip of windows under the roof, a band of colour along the top, doors that go up in sections. */
	private void prefab() {
		int top = sheet.top;
		String[] bands = {"acciaio_blu", "lamiera_verde", "lamiera_rossa"};
		int colour = pick(96, 3);
		door("porta_alluminio");
		for (int c = 0; c < n; c++) {
			boolean pillar = c % 6 == 0 || c == n - 1;
			for (int y = 1; y <= top; y++) {
				if (sheet.wall[c][y] == null) {
					sheet.wall(c, y, MOD + (pillar ? "cemento_vista" : y == top ? bands[colour] : "cemento_facciata"));
				}
			}
		}
		if (top >= 6) {
			for (int c = 1; c < n - 2; c++) {
				if (c % 6 != 1 && c % 6 != 3) {
					continue;
				}
				boolean clockwise = side == Side.NORTH || side == Side.EAST;
				if (front.level(c, c + 1) && c + 1 < n - 1) {
					sheet.wall(c, top - 1, piece("finestra_moderna_grigia", "open=true", "part=" + (clockwise ? 0 : 1)));
					sheet.wall(c + 1, top - 1, piece("finestra_moderna_grigia", "open=true", "part=" + (clockwise ? 1 : 0)));
				}
			}
		}
		String paint = new String[] {"blu", "verde", "grigio"}[colour];
		int wide = portWidth(4);
		for (int c : largePorts(wide)) {
			int high = Math.min(4, top - 2);
			for (int d = 0; d < wide; d++) {
				for (int y = 1; y <= high; y++) {
					sheet.out(c + d, y, piece((y == 2 && high > 2 ? "portellone_oblo_" : "portellone_") + paint));
				}
			}
		}
		pipe(0);
	}

	/** A frame of steel dressed in sheet iron over a foot of concrete; a door of the same that slides along its rail. */
	private void sheeted() {
		int top = sheet.top;
		String skin = MOD + new String[] {"acciaio_bianco", "lamiera_verde", "acciaio_blu", "acciaio_bianco"}[pick(97, 4)];
		door("porta_alluminio");
		for (int c = 0; c < n; c++) {
			for (int y = 1; y <= top; y++) {
				if (sheet.wall[c][y] == null) {
					sheet.wall(c, y, y == 1 ? MOD + "cemento_vista" : skin);
				}
			}
		}
		for (int c = 3; c < n - 2 && top >= 5; c += 5) {
			sheet.wall(c, top - 1, piece("finestra_ferro"));
		}
		String leaf = pick(98, 2) == 0 ? "scorrevole_verde" : "scorrevole_ruggine";
		int wide = portWidth(4);
		for (int c : largePorts(wide)) {
			int high = Math.min(4, top - 2);
			for (int d = 0; d < wide; d++) {
				sheet.out(c + d, high + 1, piece("rotaia_portone"));
				for (int y = 1; y <= high; y++) {
					sheet.out(c + d, y, piece(leaf));
				}
			}
		}
		pipe(0);
		pipe(n - 1);
	}

	/** The workshop of the fifties and sixties: brick piers, plaster that comes off, tall iron windows of small panes. */
	private void workshop() {
		int top = sheet.top;
		door("porta_verde");
		String field = MOD + new String[] {"intonaco_scrostato", "intonaco_grigio", "tufo"}[pick(99, 3)];
		for (int c = 0; c < n; c++) {
			boolean pier = c % 5 == 0 || c == n - 1;
			for (int y = 1; y <= top; y++) {
				if (sheet.wall[c][y] == null) {
					sheet.wall(c, y, pier || y == top ? MOD + "mattoni_rossi" : field);
				}
			}
			if (!pier && c % 5 >= 2 && c % 5 <= 3 && !byDoor(c) && top >= 5) {
				for (int k = 0; k < levels; k++) { // one after the other up to the roof where it is one room, a pane under every floor where there are offices
					int y = floors[k], high = floors[k + 1] - y;
					for (int w = levels == 1 ? 3 : y + 2; w <= (levels == 1 ? 4 : y + Math.min(3, high - 1)); w++) {
						sheet.wall(c, w, piece("finestra_ferro"));
					}
				}
			}
		}
		for (int c : largePorts(3)) {
			for (int d = 0; d < 3; d++) {
				for (int k = 0; k < 3; k++) {
					sheet.wall(c + d, 1 + k, MOD + "cemento_facciata");
					sheet.out(c + d, 1 + k, piece("serranda", "open=false", "part=" + k));
				}
				sheet.wall(c + d, 4, MOD + "mattoni_rossi");
			}
		}
		pipe(0);
	}

	/** A store, a kiosk, a cabin: a door and, where there is room, a little window. */
	private void hut() {
		door(pick(21, 2) == 0 ? "porta_alluminio" : "porta_verde");
		if (n >= 5 && sheet.top >= 3 && !front.yard) {
			int c = main && front.door < n / 2 ? n - 2 : 1;
			if (!byDoor(c)) {
				sheet.wall(c, 2, piece("finestra_scala"));
			}
		}
	}

	/** Garages in a row. */
	private void garages() {
		if (front.yard || sheet.top < 3) {
			return;
		}
		for (int c = 1; c + 2 < n; c += 4) {
			for (int d = 0; d < 3 && (main || front.room(c)); d++) {
				for (int k = 0; k < Math.min(3, sheet.top); k++) {
					sheet.wall(c + d, 1 + k, MOD + "cemento_facciata");
					sheet.out(c + d, 1 + k, piece("serranda", "open=false", "part=" + k));
				}
			}
		}
		door("porta_alluminio");
	}

	// ------------------------------------------------------------------ behind

	/**
	 * Onto a courtyard (TF-9): plain windows, pipes, and the way out of the hall of the ground floor, so that from the street
	 * door one walks through the house to the court: an arch of stone in the palazzi, a door in the other houses.
	 */
	private void yard() {
		boolean modern = epoch == Epoch.POSTWAR || epoch == Epoch.COUNCIL || epoch == Epoch.VILLAGE && pick(51, 3) == 0;
		int[] bays = bays(4);
		if (n >= 3 && floors[1] >= 3) {
			way(modern);
		}
		otherDoors(modern ? "porta_alluminio" : "porta_verde");
		for (int k = 0; k < levels; k++) {
			int y = floors[k], high = floors[k + 1] - y;
			for (int c : bays) {
				if (Math.floorMod(CityHash.mix(style + c * 13L + k * 5L), 5) == 0 || k == 0 && (Math.abs(c - n / 2) < 3 || byDoor(c))) {
					continue;
				}
				if (modern) {
					modernWindow(c, y + 2 < floors[k + 1] ? y + 2 : y + 1, k);
				} else {
					window(c, high >= 4 ? y + 2 : y + 1, k);
				}
			}
		}
		if (n >= 3) {
			pipe(0);
		}
	}

	/** The way out into the court, in the middle of the front or a column beside it where the wall is straight. */
	private void way(boolean modern) {
		int c = n / 2;
		for (int d : new int[] {c - 1, c + 1}) {
			if (d >= 1 && d <= n - 2 && rank(d) < rank(c)) {
				c = d;
			}
		}
		boolean palazzo = epoch == Epoch.BAROQUE || epoch == Epoch.MEDIEVAL || epoch == Epoch.NINETEENTH;
		int next = c + 1;
		if (palazzo && floors[1] >= 4 && next <= n - 2 && front.level(c - 1, c) && front.level(c, next) && front.level(next, next + 1)) {
			for (int y = 1; y <= 3; y++) {
				sheet.wall(c, y, AIR);
				sheet.wall(next, y, AIR);
				sheet.wall(c - 1, y, STONE);
				sheet.wall(next + 1, y, STONE);
			}
			if (floors[1] > 4) {
				sheet.wall(c, 4, STONE);
				sheet.wall(next, 4, STONE);
			}
			return;
		}
		doorAt(modern ? "porta_alluminio" : "porta_verde", c);
	}
}
