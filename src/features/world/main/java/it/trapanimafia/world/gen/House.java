package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Ospedali;
import it.trapanimafia.world.geo.TrapaniGrid;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import it.trapanimafia.world.gen.interior.Grounds;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Ospedale;
import it.trapanimafia.world.gen.interior.Plot;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Stairs;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.interior.Use;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReferenceArray;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;

/**
 * One building as the generator needs it: its fronts and, lot by lot, the stairs, what stands in the walls and before them
 * ({@link Facades}) and the rooms behind ({@link Interior}). The three depend on one another, the stairs on the door, the
 * windows on the stairs, the rooms on the windows: each lot is worked out whole when first asked for, and kept.
 */
public final class House {
	private static final Side[] SIDES = Side.values();

	public final Building building;
	public final Fronts fronts;
	private final Grounds grounds;
	private final IntFunction<Trade> trades;
	private final java.util.function.IntPredicate sells;
	/** Whether a lot is up on the mountain, where the low houses too have their roof of round tiles. */
	private final IntPredicate erice;
	private final AtomicReferenceArray<Part> lots;
	private final AtomicReferenceArray<List<Insegne.Hung>> hung;
	private final IntFunction<List<Insegne.Hung>> hanging;

	/** One lot: the sheet of each of its fronts, the inside of each of its wings. */
	public record Part(Map<Front, Facades.Sheet> sheets, Interior[] inside) {
		/** Whether a terrace is over the lot, and not a roof of tiles. */
		public boolean flat() {
			return inside[0].flat;
		}

		/** What the inner sides of a wall column wear, {@code rel} blocks over the street (Interior.lining). */
		public int lining(int x, int z, int rel) {
			int sides = 0, finish = 0;
			for (Interior in : inside) {
				int l = in.lining(x, z, rel);
				sides |= l & 15;
				finish = Math.max(finish, l >> 4);
			}
			return sides == 0 ? 0 : sides | finish << 4;
		}

		/** The wing with a room at a column, or null: a wall. */
		public Interior at(int x, int z) {
			for (Interior in : inside) {
				if (in.plot.room(x, z)) {
					return in;
				}
			}
			return null;
		}
	}

	/** @param trades what is done on the ground floor of a lot, null where there is no business */
	public House(CityData data, CityIndex index, int b, IntFunction<Trade> trades) {
		this(data, index, b, trades, li -> false);
	}

	/** @param sells whether one really buys in a lot: its windows show what is for sale, not a picture of it */
	public House(CityData data, CityIndex index, int b, IntFunction<Trade> trades, java.util.function.IntPredicate sells) {
		this.sells = sells;
		this.building = data.buildings().get(b);
		this.trades = trades;
		this.erice = lot -> data.city() && onTheMountain(CityTerrain.lotY(data, index, b, lot));
		this.grounds = Grounds.of(data, index, b);
		this.fronts = Fronts.of(building, (x, z) -> !CityTerrain.built(data, index, x, z));
		this.lots = new AtomicReferenceArray<>(Math.max(1, building.lots().size()));
		this.hung = new AtomicReferenceArray<>(Math.max(1, building.lots().size()));
		this.hanging = lot -> Insegne.of(data, index, b, lot, this);
	}

	public Part lot(int lot) {
		Part part = lots.get(lot);
		if (part == null) {
			lots.compareAndSet(lot, null, make(lot)); // two threads may work it out together: they find the same
			part = lots.get(lot);
		}
		return part;
	}

	/** What hangs on the fronts of a lot: the board of its shop, the number of the house, the names of the streets. */
	public List<Insegne.Hung> hung(int lot) {
		List<Insegne.Hung> here = hung.get(lot);
		if (here == null) {
			here = hanging.apply(lot);
			hung.set(lot, here); // whoever works it out at the same time finds the same
		}
		return here;
	}

	/** Whether a front of the building other than {@code front} has a piece of its own in a cell: where two walls meet in a corner. */
	boolean taken(Front front, int x, int y, int z) {
		for (Side side : SIDES) {
			Front other = fronts.at(x - side.dx, z - side.dz, side);
			if (other != null && other != front) {
				String[] out = sheet(other).out[other.column(x - side.dx, z - side.dz)];
				if (y < out.length && out[y] != null) {
					return true;
				}
			}
		}
		return false;
	}

	/** Whether something of that kind hangs in a cell, {@code y} blocks over the level of the lot. */
	boolean hangs(int lot, int x, int y, int z) {
		for (Insegne.Hung h : hung(lot)) {
			if (h.x() == x && h.y() == y && h.z() == z) {
				return true;
			}
		}
		return false;
	}

	public Facades.Sheet sheet(Front front) {
		return lot(front.lot).sheets.get(front);
	}

	/** How high the sheets of the fronts of a wall cell go; 0 where it has none. */
	int top(int x, int z) {
		int top = 0;
		for (Side side : SIDES) {
			Front front = fronts.at(x, z, side);
			top = front == null ? top : Math.max(top, sheet(front).top);
		}
		return top;
	}

	/** The piece in the wall at (x, z), {@code rel} blocks over the street; null for the plain wall. */
	public String wall(int x, int z, int rel) {
		for (Side side : SIDES) {
			Front front = fronts.at(x, z, side);
			Facades.Sheet sheet = front == null ? null : sheet(front);
			String piece = sheet == null || rel > sheet.top ? null : sheet.wall[front.column(x, z)][rel];
			if (piece != null) {
				return piece;
			}
		}
		return null;
	}

	/** How a lot has been worked out: what is needed to draw its rooms again. */
	private record Draft(Part part, Plot whole, List<Plot> wings, List<Stairs> stairs, Trade business, boolean flat) {
	}

	private Part make(int lot) {
		return draft(lot).part;
	}

	/**
	 * The rooms of a lot as they would be with something else done on its ground floor, its fronts, its doors and its stairs being those it has: for a house that changes hands while the town lives
	 * ({@link it.trapanimafia.world.live.Restituiti}).
	 */
	public Interior[] turned(int lot, Trade trade) {
		Draft d = draft(lot);
		byte[][] openings = Interior.openings(d.whole, d.part.sheets);
		Interior[] inside = new Interior[d.wings.size()];
		for (int k = 0; k < inside.length; k++) {
			inside[k] = Interior.of(d.wings.get(k), d.stairs.get(k), openings, k == 0 ? trade : null, d.business, d.flat);
		}
		return inside;
	}

	private Draft draft(int lot) {
		Plot whole = Plot.of(grounds, building, lot, fronts);
		Trade business = trades.apply(lot);
		boolean trade = business != null, flat = flat(building, whole.height, erice.test(lot));
		List<Front> mine = new ArrayList<>();
		for (Front f : fronts.all) {
			if (f.lot == lot) {
				mine.add(f);
			}
		}
		Map<Front, List<Integer>> doors = new IdentityHashMap<>();
		for (Front f : mine) { // the entrances that are on the map, beside the door every house has
			for (int c = 0; c < f.length(); c++) {
				if (Math.abs(c - f.door) > 2 && (Cancelli.ingresso(f.x(c), f.z(c), f.side) || Ospedali.pronto(building.osmRef(), f.x(c), f.z(c))) && doors.getOrDefault(f, List.of()).stream().noneMatch(d -> true)) {
					doors.computeIfAbsent(f, k -> new ArrayList<>()).add(c);
				}
			}
		}
		List<Plot> wings = whole.split();
		List<Stairs> stairs = new ArrayList<>();
		for (Plot wing : wings) {
			int gate = ways(wing, mine, doors);
			stairs.add(business == Trade.OSPEDALE ? Stairs.place(wing, Ospedale.scale(wing, gate), true) : trade && wing.hasDoor() ? overShop(wing, gate, mine, doors, business) : Stairs.place(wing, gate, Interior.flats(wing, business)));
		}
		Part part = build(whole, wings, stairs, mine, doors, business, flat);
		// what the stairs and the hall have cut off from every door gets one of its own, and the house is drawn again
		boolean shut = false;
		for (Interior in : part.inside) {
			for (Space s : in.spaces) {
				shut |= s.storey == 0 && s.use == Use.SEALED && s.size() >= 5 && door(in.plot, s.cells, mine, doors) >= 0;
			}
		}
		return new Draft(shut ? build(whole, wings, stairs, mine, doors, business, flat) : part, whole, wings, stairs, business, flat);
	}

	private Part build(Plot whole, List<Plot> wings, List<Stairs> stairs, List<Front> mine, Map<Front, List<Integer>> doors, Trade business, boolean flat) {
		Map<Front, Facades.Sheet> sheets = new IdentityHashMap<>();
		for (Front f : mine) {
			int[] more = doors.getOrDefault(f, List.of()).stream().mapToInt(Integer::intValue).toArray();
			byte[] behind = stairs.getFirst().behind(f);
			int[] landings = stairs.getFirst().landings();
			for (int k = 1; k < stairs.size(); k++) {
				byte[] other = stairs.get(k).behind(f);
				for (int c = 0; c < behind.length; c++) {
					behind[c] = (byte) Math.max(behind[c], other[c]);
				}
				landings = landings.length == 0 ? stairs.get(k).landings() : landings;
			}
			Facades.Sheet sheet = Facades.of(building, f, business, Interior.one(whole, business), new Facades.Behind(behind, landings, more));
			if (business != null && sells.test(whole.lot)) {
				sold(sheet);
			}
			sheets.put(f, sheet);
		}
		byte[][] openings = Interior.openings(whole, sheets);
		Interior[] inside = new Interior[wings.size()];
		for (int k = 0; k < inside.length; k++) {
			inside[k] = Interior.of(wings.get(k), stairs.get(k), openings, k == 0 ? business : null, business, flat);
		}
		for (Front f : mine) {
			Interior.shut(f, sheets.get(f), whole, inside);
		}
		return new Part(sheets, inside);
	}

	/** The windows of a shop where one really buys. */
	private static void sold(Facades.Sheet sheet) {
		String picture = "trapani_mafia:vetrina_strada_";
		for (String[] column : sheet.wall) {
			for (int y = 1; y < column.length; y++) {
				if (column[y] != null && column[y].startsWith(picture)) {
					column[y] = picture + "vera" + column[y].substring(column[y].indexOf('['));
				}
			}
		}
	}

	/** Whether one really buys in a lot. */
	public boolean sells(int lot) {
		return sells.test(lot);
	}

	/** The dwellings over a shop have a door of their own on the street, where its front is long enough; else they go up through it. */
	private Stairs overShop(Plot plot, int gate, List<Front> mine, Map<Front, List<Integer>> doors, Trade business) {
		Stairs stairs = null;
		Front at = null;
		int column = -1;
		for (Front f : mine) {
			if (plot.levels > 1 && !Interior.one(plot, business) && f.door >= 0 && !f.yard && f.length() >= 7) {
				for (int c : new int[] {1, f.length() - 2, 2, f.length() - 3}) {
					int foot = plot.behind(f, c);
					if (foot < 0 || Math.abs(c - f.door) < 3 || f.bare(c)) {
						continue;
					}
					Stairs s = Stairs.place(plot, foot, true);
					if (s.good() && (stairs == null || s.cost() < stairs.cost())) {
						stairs = s;
						at = f;
						column = c;
					}
				}
			}
		}
		if (stairs == null) {
			return Stairs.place(plot, gate, Interior.flats(plot, business));
		}
		doors.computeIfAbsent(at, f -> new ArrayList<>()).add(column);
		return stairs;
	}

	/**
	 * Every part of the ground floor needs a way in: where the street door does not lead there, because the house is of two wings
	 * or a lane runs through it, another door is opened; the stairs start from the largest part.
	 *
	 * @return the column behind the door from which one goes up
	 */
	private static int ways(Plot plot, List<Front> mine, Map<Front, List<Integer>> doors) {
		List<int[]> parts = plot.ground();
		int gate = plot.gate(), home = -1, largest = -1;
		for (int k = 0; k < parts.size(); k++) {
			home = plot.hasDoor() && Plot.has(parts.get(k), gate) ? k : home;
			largest = largest < 0 || parts.get(k).length > parts.get(largest).length ? k : largest;
		}
		for (int k = 0; k < parts.size(); k++) {
			int[] part = parts.get(k);
			if (k == home || part.length < 4) {
				continue;
			}
			int foot = door(plot, part, mine, doors);
			if (foot >= 0 && k == largest && (home < 0 || parts.get(home).length * 5 < part.length * 2)) {
				gate = foot;
			}
		}
		return gate;
	}

	/** Opens a door in the fronts for a part of the ground floor, onto the street before the court; the column behind it, or -1. */
	private static int door(Plot plot, int[] part, List<Front> mine, Map<Front, List<Integer>> doors) {
		Front best = null;
		int column = -1;
		double least = Double.MAX_VALUE;
		for (Front f : mine) {
			for (int c = 0; c < f.length(); c++) {
				int foot = plot.behind(f, c), near = f.door >= 0 ? Math.abs(c - f.door) : 9;
				if (foot < 0 || !Plot.has(part, foot) || near == 0) {
					continue;
				}
				// beside the street door only where there is no other place: a door with a wall behind it, on a front three steps long
				double cost = (near <= 2 ? 12 - near : 0) + (f.yard ? 6 : 0) + (f.flat(c) ? 0 : f.bare(c) ? 8 : 3) + (c == 0 || c == f.length() - 1 ? 5 : 0) + Math.abs(c - f.length() / 2.0) * 0.2;
				for (int other : doors.getOrDefault(f, List.of())) {
					cost += Math.abs(c - other) <= 1 ? 20 : 0;
				}
				if (cost < least) {
					least = cost;
					best = f;
					column = c;
				}
			}
		}
		if (best == null || least >= 30) {
			return -1;
		}
		doors.computeIfAbsent(best, f -> new ArrayList<>()).add(column);
		return plot.behind(best, column);
	}

	/** Whether a ground block is of Erice, the town on the mountain, more than four hundred metres up. */
	public static boolean onTheMountain(int level) {
		return level >= TrapaniGrid.SEA_SURFACE_Y + 400;
	}

	/** Whether a building has a terrace instead of a roof of tiles: the little rooms down in the city, not the low houses of Erice. */
	public static boolean flat(Building b, int height, boolean erice) {
		if (Stili.dammuso(b)) {
			return false; // the vault of a dammuso, however low it is
		}
		return switch (b.roof()) {
			case FLAT, NONE -> true;
			default -> height < 4 || height < 6 && !erice;
		};
	}
}
