package it.trapanimafia.world.gen.monument;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What stands in the halls of a building drawn by hand, and who works and waits there: put down once, piece by piece, then read column by column like the rest of the plan. The heights are those of
 * {@link Column}: 1 the cell over the floor of the ground storey.
 */
final class Mobilia {
	private static final List<String> WAYS = List.of("north", "east", "south", "west");

	private record Cosa(int y, String state) {
	}

	private final Map<Long, List<Cosa>> things = new HashMap<>();
	private final List<int[]> posts = new ArrayList<>(), guests = new ArrayList<>();

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** The way a side of the grid is counted by the citizens: 0 north, 1 east, 2 south, 3 west. */
	static int way(String facing) {
		return WAYS.indexOf(facing);
	}

	private static int dx(String facing) {
		return facing.equals("east") ? 1 : facing.equals("west") ? -1 : 0;
	}

	private static int dz(String facing) {
		return facing.equals("south") ? 1 : facing.equals("north") ? -1 : 0;
	}

	/** Any block at all. */
	Mobilia block(int x, int y, int z, String state) {
		things.computeIfAbsent(key(x, z), k -> new ArrayList<>(2)).add(new Cosa(y, state));
		return this;
	}

	/** A piece so many blocks wide and high: (x, z) is its first part, the others go to the right of whoever stands behind it, then up. */
	Mobilia put(String id, int x, int y, int z, String facing, int wide, int high) {
		String right = WAYS.get(way(facing) + 1 & 3);
		for (int part = 0; part < wide * high; part++) {
			int k = part % wide;
			block(x + dx(right) * k, y + part / wide, z + dz(right) * k, "trapani_mafia:" + id + "[facing=" + facing + (wide * high > 1 ? ",part=" + part : "") + "]");
		}
		return this;
	}

	Mobilia put(String id, int x, int z, String facing) {
		return put(id, x, 1, z, facing, 1, 1);
	}

	/** Where somebody works, looking that way. */
	Mobilia post(int x, int z, String facing) {
		posts.add(new int[] {x, z, way(facing)});
		return this;
	}

	/** Where somebody waits, standing. */
	Mobilia waits(int x, int z, String facing) {
		guests.add(new int[] {x, z, way(facing), 0});
		return this;
	}

	/** A chair for whoever waits. */
	Mobilia seat(String id, int x, int z, String facing) {
		guests.add(new int[] {x, z, way(facing), 1});
		return put(id, x, z, facing);
	}

	/** A bench so many blocks long, with a seat on each of them. */
	Mobilia bench(String id, int x, int z, String facing, int wide) {
		String right = WAYS.get(way(facing) + 1 & 3);
		for (int k = 0; k < wide; k++) {
			guests.add(new int[] {x + dx(right) * k, z + dz(right) * k, way(facing), 1});
		}
		return put(id, x, 1, z, facing, wide, 1);
	}

	/** A desk with whoever works at it, and before it the chair of whoever comes. */
	Mobilia desk(int x, int z, String facing) {
		put("scrivania_ufficio", x, 1, z, facing, 2, 1).put("sedia_ufficio", x - dx(facing), z - dz(facing), facing).post(x - dx(facing), z - dz(facing), facing);
		return seat("sedia_moderna", x + dx(facing), z + dz(facing), WAYS.get(way(facing) + 2 & 3));
	}

	/** A window with a clerk behind it and a place before it. */
	Mobilia window(int x, int z, String facing) {
		return put("sportello", x, 1, z, facing, 2, 2).post(x - dx(facing), z - dz(facing), facing).waits(x + 2 * dx(facing), z + 2 * dz(facing), WAYS.get(way(facing) + 2 & 3));
	}

	List<int[]> posts() {
		return posts;
	}

	List<int[]> guests() {
		return guests;
	}

	/** Puts what stands in the column (x, z). */
	void column(int x, int z, Column c) {
		for (Cosa cosa : things.getOrDefault(key(x, z), List.of())) {
			c.set(cosa.y, cosa.state);
		}
	}
}
