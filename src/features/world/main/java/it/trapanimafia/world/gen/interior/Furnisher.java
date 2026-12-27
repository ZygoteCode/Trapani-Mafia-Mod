package it.trapanimafia.world.gen.interior;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.gen.CityHash;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Puts the furniture in one room (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, 7.2). It knows the rules and not the tastes: a
 * wardrobe wants a wall behind it and no window, a sink may stand under one, nothing stands before a door, and whatever is put
 * down one must still be able to walk from the door to every other door and to every piece already there. What a room is
 * furnished with is for the recipes ({@link Homes}) to say.
 * <p>
 * A piece faces whoever uses it: {@code facing} is the way one looks at the wall from, its back is on the other side.
 */
final class Furnisher {
	/** The cells a piece takes: to its right as it looks, up, towards whoever uses it; read from the list the furniture comes from. */
	private static final Map<String, int[][]> PARTS = parts();
	private static final int[][] ONE = {{0, 0, 0}};
	private static final String MOD = "trapani_mafia:";

	/** A piece that was put down: its first cell, the way it faces, the cells it takes on the floor, those one uses it from. */
	record Piece(String id, int cell, int facing, int[] floor, int[] before) {
	}

	/** Says how well a piece would stand at a cell facing a way; less than 0 to refuse. */
	interface Worth {
		double of(int cell, int facing);
	}

	final Interior in;
	final Plot p;
	private final Voxels out;
	Space s;
	/** The row of the paving, the rows of air over it. */
	int floor, rows;
	/** By column of the plot: 0 out of the room, 1 free, 2 taken by something low, 3 by something tall. */
	private final byte[] use;
	/** The columns before the doors and the long windows: nothing may stand there. */
	private final boolean[] keep;
	/** Where a board to be read hangs, and the column before it: nothing tall stands there. */
	private final boolean[] letto;
	/** The columns one must be able to reach: those before the doors, one of those before each piece. */
	private final List<int[]> reach = new ArrayList<>();
	final List<Piece> pieces = new ArrayList<>();
	private final int[] queue, seen;
	private int round;
	private int salt;

	Furnisher(Interior in) {
		this.in = in;
		this.p = in.plot;
		this.out = in.blocks;
		use = new byte[p.kind.length];
		keep = new boolean[p.kind.length];
		letto = new boolean[p.kind.length];
		queue = new int[p.kind.length];
		seen = new int[p.kind.length];
	}

	private static Map<String, int[][]> parts() {
		Map<String, int[][]> out = new HashMap<>();
		try (InputStream in = Furnisher.class.getResourceAsStream("/data/trapani_mafia/arredi/interni.json")) {
			if (in == null) {
				return out; // without the furniture the houses stay empty
			}
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("pieces")) {
				JsonObject piece = e.getAsJsonObject();
				JsonArray cells = piece.getAsJsonArray("parts");
				int[][] parts = new int[cells.size()][];
				for (int k = 0; k < parts.length; k++) {
					JsonArray c = cells.get(k).getAsJsonArray();
					parts[k] = new int[] {c.get(0).getAsInt(), c.get(1).getAsInt(), c.get(2).getAsInt()};
				}
				out.put(piece.get("id").getAsString(), parts);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return out;
	}

	/** Whether there is anything to furnish with. */
	static boolean ready() {
		return !PARTS.isEmpty();
	}

	// ------------------------------------------------------------------ the room

	/** Starts on a room: what is in the way of its doors and of its windows is known from the plan. */
	void enter(Space room) {
		s = room;
		floor = p.floors[room.storey];
		rows = p.floors[room.storey + 1] - floor - 1;
		Arrays.fill(use, (byte) 0);
		Arrays.fill(keep, false);
		Arrays.fill(letto, false);
		reach.clear();
		pieces.clear();
		salt = 0;
		for (int i : room.cells) {
			use[i] = 1;
		}
		for (int i : room.cells) {
			boolean door = i == room.entry || in.stairs.takes(room.storey, i);
			for (int d = 0; d < 4; d++) {
				int n = i + p.step[d];
				byte o = in.openings[room.storey][n];
				door |= p.kind[n] == Plot.ROOM && (in.rooms[room.storey][n] == -2 || stair(n, room.storey)) || o == Layout.DOOR || o == Layout.ARCH;
				keep[i] |= o == Layout.FRENCH || o == Layout.SHUTTER;
			}
			if (door) {
				keep[i] = true;
				reach.add(new int[] {i});
			}
		}
	}

	/** Whether the stairs of the house start or land on a column beside a room that is open to them. */
	private boolean stair(int i, int storey) {
		byte r = in.stairs.role[i];
		if (r == 0 || in.stairs.kind == Stairs.Kind.DOGLEG && r != Stairs.LANDING) {
			return false;
		}
		for (int f : in.stairs.steps(storey)) {
			for (int d = 0; d < 4; d++) {
				if (f == i || f + p.step[d] == i) {
					return true;
				}
			}
		}
		return false;
	}

	/** A choice among {@code of} for this room; every call asks a new question. */
	int pick(int of) {
		return (int) Math.floorMod(CityHash.mix(p.seed * 31 + s.id * 7919L + ++salt * 104729L), of);
	}

	/** The same for the whole dwelling, so that its rooms go together. */
	int taste(int question, int of) {
		return (int) Math.floorMod(CityHash.mix(p.seed * 17 + s.unit * 6007L + question * 15485863L), of);
	}

	boolean free(int i) {
		return use[i] == 1 && !keep[i];
	}

	/** Whether one can stand on a column of the room. */
	boolean clear(int i) {
		return i >= 0 && i < use.length && use[i] == 1;
	}

	/** How many columns are still free. */
	int left() {
		int n = 0;
		for (int i : s.cells) {
			n += use[i] == 1 ? 1 : 0;
		}
		return n;
	}

	/** Whether a window is in the wall on a side of a column, high enough to stand something low under it. */
	boolean window(int i, int side) {
		byte o = in.openings[s.storey][i + p.step[side]];
		return o == Layout.WINDOW || o == Layout.BLOCKS;
	}

	/** Whether the wall on a side of a column is whole up to a height: 1 for a piece that stays under a window, 2 and more for a tall one. */
	boolean wall(int i, int side, int high) {
		int n = i + p.step[side];
		if (p.kind[n] == Plot.WALL) {
			byte o = in.openings[s.storey][n];
			return o == Layout.NOTHING || o == Layout.SHUTTER && high > 0 || high <= 1 && (o == Layout.WINDOW || o == Layout.BLOCKS);
		}
		return p.kind[n] == Plot.ROOM && in.rooms[s.storey][n] == -1;
	}

	/** How many of the two sides of a column, seen facing a way, are walls: a corner is worth more than the middle of a wall. */
	int corner(int i, int facing) {
		return (use[i + p.step[facing + 1 & 3]] == 0 ? 1 : 0) + (use[i + p.step[facing + 3 & 3]] == 0 ? 1 : 0);
	}

	/** Whether something already stands beside a column, seen facing a way. */
	boolean beside(int i, int facing) {
		return use[i + p.step[facing + 1 & 3]] > 1 || use[i + p.step[facing + 3 & 3]] > 1;
	}

	/** How far a column is from where one comes in. */
	int away(int i) {
		int door = s.entry >= 0 ? s.entry : s.cells[0];
		return Math.abs(i % p.w - door % p.w) + Math.abs(i / p.w - door / p.w);
	}

	/** Whether light comes in beside a column. */
	boolean lit(int i) {
		for (int d = 0; d < 4; d++) {
			byte o = in.openings[s.storey][i + p.step[d]];
			if (o != Layout.NOTHING && o != Layout.DOOR && o != Layout.SHUTTER) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ putting things down

	/** The columns on the floor that a piece takes at a cell facing a way. */
	private int[] base(int[][] parts, int cell, int facing) {
		int n = 0;
		for (int[] part : parts) {
			n += part[1] == 0 ? 1 : 0;
		}
		int[] out = new int[n];
		n = 0;
		for (int[] part : parts) {
			if (part[1] == 0) {
				out[n++] = cell + part[0] * p.step[facing + 1 & 3] + part[2] * p.step[facing];
			}
		}
		return out;
	}

	private static int high(int[][] parts) {
		int high = 1;
		for (int[] part : parts) {
			high = Math.max(high, part[1] + 1);
		}
		return high;
	}

	/** Whether a piece fits at a place: free columns, the height, the wall behind it where it wants one. */
	boolean fits(String id, int cell, int facing, boolean wall) {
		int[][] parts = PARTS.getOrDefault(id, ONE);
		return fits(parts, high(parts), cell, facing, wall);
	}

	private boolean fits(int[][] parts, int high, int cell, int facing, boolean wall) {
		if (high > rows) {
			return false;
		}
		int side = p.step[facing + 1 & 3];
		for (int[] part : parts) {
			if (part[1] == 0) {
				int i = cell + part[0] * side + part[2] * p.step[facing];
				if (i < 0 || i >= use.length || !free(i) || Math.abs(i % p.w - cell % p.w) > 3) {
					return false;
				}
				if (wall && part[2] == 0 && !wall(i, facing + 2 & 3, high)) {
					return false;
				}
				if (high > 1 && (letto[i] || shades(i, facing))) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether something tall at a column would stand right before a window of another wall. */
	private boolean shades(int i, int facing) {
		for (int d = 0; d < 4; d++) {
			byte o = in.openings[s.storey][i + p.step[d]];
			if (o == Layout.WINDOW || o == Layout.LOW_WINDOW || o == Layout.SHOP) {
				return true;
			}
		}
		return false;
	}

	/** Puts a piece where it is worth most; null where it fits nowhere. */
	Piece place(String id, boolean wall, Worth worth) {
		double[] best = new double[8];
		int[] cells = new int[8], ways = new int[8];
		int n = 0;
		int[][] parts = PARTS.getOrDefault(id, ONE);
		int high = high(parts);
		for (int i : s.cells) {
			for (int d = 0; d < 4 && free(i); d++) {
				if (!fits(parts, high, i, d, wall)) {
					continue;
				}
				double w = worth.of(i, d);
				if (w < 0) {
					continue;
				}
				w += CityHash.at(i, d + s.id * 5, salt + 77) % 100 / 160.0;
				int at = n < 8 ? n++ : best[7] < w ? 7 : -1;
				if (at < 0) {
					continue;
				}
				while (at > 0 && best[at - 1] < w) {
					best[at] = best[at - 1];
					cells[at] = cells[at - 1];
					ways[at] = ways[at - 1];
					at--;
				}
				best[at] = w;
				cells[at] = i;
				ways[at] = d;
			}
		}
		salt++;
		for (int k = 0; k < n; k++) {
			Piece piece = put(id, cells[k], ways[k], wall);
			if (piece != null) {
				return piece;
			}
		}
		return null;
	}

	/** Puts a piece at a place, unless it does not fit or it would shut something off. */
	Piece put(String id, int cell, int facing, boolean wall) {
		if (!fits(id, cell, facing, wall)) {
			return null;
		}
		int[][] parts = PARTS.getOrDefault(id, ONE);
		int[] base = base(parts, cell, facing);
		byte high = (byte) (high(parts) > 1 ? 3 : 2);
		for (int i : base) {
			use[i] = high;
		}
		int[] before = before(base, facing);
		if (!open(before)) {
			for (int i : base) {
				use[i] = 1;
			}
			return null;
		}
		reach.add(before);
		write(id, parts, cell, facing, "");
		Piece piece = new Piece(id, cell, facing, base, before);
		pieces.add(piece);
		return piece;
	}

	/** The columns in front of a piece, from which one uses it. */
	private int[] before(int[] base, int facing) {
		int n = 0;
		int[] out = new int[base.length];
		for (int i : base) {
			int f = i + p.step[facing];
			if (use[f] == 1) {
				out[n++] = f;
			}
		}
		return Arrays.copyOf(out, n);
	}

	/** Whether one can still walk from the door to every column that must be reached, and to one of {@code more}. */
	private boolean open(int[] more) {
		if (more.length == 0) {
			return false;
		}
		int start = reach.isEmpty() ? more[0] : reach.getFirst()[0];
		if (use[start] != 1) {
			return false;
		}
		round++;
		int head = 0, tail = 0;
		queue[tail++] = start;
		seen[start] = round;
		while (head < tail) {
			int i = queue[head++];
			for (int d = 0; d < 4; d++) {
				int n = i + p.step[d];
				if (use[n] == 1 && seen[n] != round) {
					seen[n] = round;
					queue[tail++] = n;
				}
			}
		}
		for (int[] any : reach) {
			if (!any(any)) {
				return false;
			}
		}
		return any(more);
	}

	private boolean any(int[] cells) {
		for (int i : cells) {
			if (seen[i] == round) {
				return true;
			}
		}
		return false;
	}

	private void write(String id, int[][] parts, int cell, int facing, String more) {
		for (int k = 0; k < parts.length; k++) {
			int i = cell + parts[k][0] * p.step[facing + 1 & 3] + parts[k][2] * p.step[facing];
			out.set(i, floor + 1 + parts[k][1], MOD + id + "[facing=" + Plot.WAY[facing] + more + (parts.length > 1 ? ",part=" + k : "") + "]");
		}
	}

	/** Writes a piece again with one of its properties: a lamp that is off. */
	void state(Piece piece, String more) {
		write(piece.id, PARTS.getOrDefault(piece.id, ONE), piece.cell, piece.facing, "," + more);
	}

	/** Puts something small where one may walk: a mat, a chair pushed under a table has its own column instead. */
	boolean drop(String id, int cell, int facing) {
		if (use[cell] != 1 || !out.empty(cell, floor + 1)) {
			return false;
		}
		out.set(cell, floor + 1, MOD + id + "[facing=" + Plot.WAY[facing] + "]");
		return true;
	}

	/** Stands something on a piece that is there. */
	boolean on(Piece under, int part, String id, int facing) {
		int cell = under.floor[part];
		if (rows < 2 || !out.empty(cell, floor + 2)) {
			return false;
		}
		out.set(cell, floor + 2, MOD + id + "[facing=" + Plot.WAY[facing] + "]");
		return true;
	}

	// ------------------------------------------------------------------ the walls and the ceiling

	/**
	 * Hangs something on a wall at a row over the floor, where the wall is whole and nothing tall stands before it.
	 *
	 * @return the column before that wall, or -1
	 */
	int hang(String id, int row, Worth worth) {
		if (row > rows) {
			return -1;
		}
		int best = -1, way = 0;
		double most = 0;
		for (int i : s.cells) {
			for (int d = 0; d < 4; d++) {
				int back = d + 2 & 3;
				if (use[i] == 3 || !out.empty(i, floor + row) || !wall(i, back, 2)) {
					continue;
				}
				double w = worth.of(i, d);
				if (w < 0) {
					continue;
				}
				w += CityHash.at(i, d + s.id * 7, salt + 91) % 100 / 100.0;
				if (best < 0 || w > most) {
					best = i;
					way = d;
					most = w;
				}
			}
		}
		salt++;
		if (best >= 0) {
			out.set(best, floor + row, MOD + id + "[facing=" + Plot.WAY[way] + "]");
		}
		return best;
	}

	/** Hangs something at a given wall. */
	boolean hangAt(String id, int cell, int facing, int row) {
		if (row > rows || !out.empty(cell, floor + row) || !wall(cell, facing + 2 & 3, 2)) {
			return false;
		}
		out.set(cell, floor + row, MOD + id + "[facing=" + Plot.WAY[facing] + "]");
		return true;
	}

	/** Hangs something wider than a block on a wall: the blackboard, the board of the investigations, the words of the court. */
	boolean board(String id, int cell, int facing) {
		return board(id, cell, facing, 2);
	}

	boolean board(String id, int cell, int facing, int row) {
		int[][] parts = PARTS.getOrDefault(id, ONE);
		for (int[] part : parts) {
			if (part[1] != 0) {
				throw new IllegalArgumentException(id + " is of more rows: it is hung with quadro");
			}
			int i = cell + part[0] * p.step[facing + 1 & 3];
			if (i < 0 || i >= use.length || use[i] == 0 || use[i] == 3 || rows < row || !out.empty(i, floor + row) || !wall(i, facing + 2 & 3, 2)) {
				return false;
			}
		}
		for (int k = 0; k < parts.length; k++) {
			out.set(cell + parts[k][0] * p.step[facing + 1 & 3], floor + row, MOD + id + "[facing=" + Plot.WAY[facing] + ",part=" + k + "]");
		}
		return true;
	}

	/** Hangs a board of more rows where the wall is whole and nobody has put anything before it: the directory of the wards. */
	boolean quadro(String id, int row, Worth worth) {
		int[][] parts = PARTS.getOrDefault(id, ONE);
		int best = -1, way = 0;
		double most = 0;
		for (int i : s.cells) {
			next:
			for (int d = 0; d < 4; d++) {
				for (int[] part : parts) {
					int c = i + part[0] * p.step[d + 1 & 3], y = row + part[1];
					if (c < 0 || c >= use.length || use[c] == 0 || use[c] == 3 || y > rows || !out.empty(c, floor + y) || !wall(c, d + 2 & 3, 2)) {
						continue next;
					}
				}
				double w = worth.of(i, d);
				if (w >= 0 && (best < 0 || w > most)) {
					best = i;
					way = d;
					most = w;
				}
			}
		}
		if (best < 0) {
			return false;
		}
		for (int k = 0; k < parts.length; k++) {
			int c = best + parts[k][0] * p.step[way + 1 & 3];
			out.set(c, floor + row + parts[k][1], MOD + id + "[facing=" + Plot.WAY[way] + ",part=" + k + "]");
			letto[c] = true;
			letto[c + p.step[way]] = true;
			keep[c] |= row + parts[k][1] < 2; // it comes down to the ground: nothing goes where it is
		}
		return true;
	}

	/** Hangs something under the ceiling over a column. */
	boolean sopra(String id, int cell) {
		if (rows < 3 || !out.empty(cell, floor + rows)) {
			return false;
		}
		out.set(cell, floor + rows, MOD + id + "[facing=north]");
		return true;
	}

	/** A plate two blocks wide over a door of a storey, on the side one comes from: {@code before} is the column before the door, {@code way} the way through it. */
	boolean targa(String id, int storey, int before, int way) {
		int base = p.floors[storey], row = 3, facing = way + 2 & 3;
		if (p.floors[storey + 1] - base <= row) {
			return false;
		}
		for (int side = 1; side >= -1; side -= 2) {
			int first = side > 0 ? before : before - p.step[facing + 1 & 3], second = first + p.step[facing + 1 & 3];
			if (libero(storey, first, way, base + row) && libero(storey, second, way, base + row)) {
				for (int k = 0; k < 2; k++) {
					out.set(k == 0 ? first : second, base + row, MOD + id + "[facing=" + Plot.WAY[facing] + ",part=" + k + "]");
				}
				return true;
			}
		}
		return false;
	}

	private boolean libero(int storey, int i, int way, int y) {
		int wall = i + p.step[way];
		return i >= 0 && i < use.length && p.kind[i] == Plot.ROOM && in.rooms[storey][i] > 0 && out.empty(i, y) && p.kind[wall] == Plot.ROOM && in.rooms[storey][wall] < 0;
	}

	/** The same wherever there is room for it. */
	boolean board(String id) {
		for (int turn = 0, first = pick(4); turn < 4; turn++) {
			for (int i : s.cells) {
				if (board(id, i, first + turn & 3)) {
					return true;
				}
			}
		}
		return false;
	}

	/** Hangs something from the ceiling in a free column of a corner. */
	boolean ceiling(String id) {
		int best = -1, most = -1;
		for (int i : s.cells) {
			int walls = 0;
			for (int d = 0; d < 4; d++) {
				walls += use[i + p.step[d]] == 0 ? 1 : 0;
			}
			if (!keep[i] && out.empty(i, floor + rows) && out.empty(i, floor + rows - 1) && walls > most) {
				most = walls;
				best = i;
			}
		}
		if (best < 0 || rows < 3) {
			return false;
		}
		out.set(best, floor + rows, MOD + id + "[facing=" + Plot.WAY[pick(4)] + "]");
		return true;
	}

	// ------------------------------------------------------------------ what goes together

	/**
	 * A table with its chairs round it, in the middle of what is free.
	 *
	 * @return the table, or null where there is no room for it and for one chair at least
	 */
	Piece table(String id, String chair, int chairs) {
		int[][] parts = PARTS.getOrDefault(id, ONE);
		Piece table = place(id, false, (i, d) -> {
			if (parts.length == 1 && d != 0) {
				return -1;
			}
			int seats = 0, open = 0;
			for (int c : base(parts, i, d)) {
				for (int w = 0; w < 4; w++) {
					int n = c + p.step[w];
					seats += free(n) ? 1 : 0;
					open += use[n] == 1 ? 1 : 0;
				}
			}
			return seats < 2 ? -1 : seats * 2 + open * 0.5 - (lit(i) ? 1 : 0);
		});
		if (table == null) {
			return null;
		}
		int put = 0;
		for (int turn = 0; turn < 4 && put < chairs; turn++) {
			int d = turn * 2 % 4 + turn / 2; // one opposite the other first
			for (int c : table.floor) {
				int at = c + p.step[d];
				if (put < chairs && use[at] == 1 && !keep[at] && chair(chair, at, d + 2 & 3)) {
					put++;
				}
			}
		}
		return table;
	}

	/** A chair at a place, turned to a way, unless it shuts the room. */
	boolean chair(String id, int cell, int facing) {
		if (!free(cell)) {
			return false;
		}
		use[cell] = 2;
		// one sits down from behind it or from its sides
		int[] round = new int[4];
		int n = 0;
		for (int d = 0; d < 4; d++) {
			if (use[cell + p.step[d]] == 1) {
				round[n++] = cell + p.step[d];
			}
		}
		round = Arrays.copyOf(round, n);
		if (!open(round)) {
			use[cell] = 1;
			return false;
		}
		reach.add(round);
		write(id, ONE, cell, facing, "");
		pieces.add(new Piece(id, cell, facing, new int[] {cell}, round));
		return true;
	}

	/** A chair before a piece that is used sitting down: the way to the one is from then on the way to the other. */
	boolean seated(Piece at, String chair) {
		reach.remove(at.before);
		if (chair(chair, at.cell + p.step[at.facing], at.facing + 2 & 3)) {
			return true;
		}
		reach.add(at.before);
		return false;
	}

	/**
	 * Little tables in rows, two chairs each, one opposite the other, and a way to walk between the rows: as many as are wanted
	 * with room to spare, or as many as fit.
	 *
	 * @return the tables; their chairs follow them in {@link #pieces}
	 */
	List<Piece> rows(String table, String chair, int most) {
		int way = 0, along = 3, across = 2, first = 0, worth = 0;
		for (int loose = 0; loose < 3; loose++) {
			int u = loose == 2 ? 4 : 3, v = loose == 0 ? 2 : 3;
			for (int k = 0; k < 2 * u * v; k++) {
				int n = 0;
				for (int i : s.cells) {
					n += row(i, k / (u * v), u, v, k % (u * v)) ? 1 : 0;
				}
				int w = Math.min(n, most) * 4 + loose;
				if (w > worth) {
					worth = w;
					way = k / (u * v);
					along = u;
					across = v;
					first = k % (u * v);
				}
			}
		}
		List<Piece> out = new ArrayList<>();
		if (worth < 4) {
			return out;
		}
		for (int i : s.cells) {
			if (out.size() >= most || !row(i, way, along, across, first)) {
				continue;
			}
			int d = way == 0 ? 1 : 2;
			Piece piece = put(table, i, 0, false);
			if (piece == null) {
				continue;
			}
			out.add(piece);
			// one comes to the table by its chairs
			reach.remove(piece.before);
			if (!(chair(chair, i + p.step[d], d + 2 & 3) | chair(chair, i - p.step[d], d))) {
				reach.add(piece.before);
			}
		}
		return out;
	}

	/**
	 * Shelves back to back in rows across a large shop: two wide, seven long, with aisles of two between them and one all round.
	 * The rows run along the longer side.
	 */
	void racks(String shelf, int most) {
		int x0 = p.w, x1 = 0, z0 = p.h, z1 = 0;
		for (int i : s.cells) {
			x0 = Math.min(x0, i % p.w);
			x1 = Math.max(x1, i % p.w);
			z0 = Math.min(z0, i / p.w);
			z1 = Math.max(z1, i / p.w);
		}
		boolean east = x1 - x0 >= z1 - z0;
		int put = 0;
		for (int i : s.cells) {
			int u = east ? i % p.w - x0 : i / p.w - z0, v = east ? i / p.w - z0 : i % p.w - x0;
			if (put >= most || u % 9 < 2 || v % 4 < 2) {
				continue;
			}
			int d = v % 4 == 2 ? east ? 0 : 3 : east ? 2 : 1, pair = i - p.step[d];
			if (free(i) && free(i + p.step[d]) && (free(pair) || use[pair] > 1)) {
				put += put(shelf, i, d, false) != null ? 1 : 0;
			}
		}
	}

	/** Whether a table of the rows stands at a column, with a chair on each side along the row. */
	private boolean row(int i, int way, int along, int across, int first) {
		int u = way == 0 ? i % p.w : i / p.w, v = way == 0 ? i / p.w : i % p.w, step = p.step[way == 0 ? 1 : 2];
		return (u + first % along) % along == 0 && (v + first / along) % across == 0 && free(i) && free(i - step) && free(i + step);
	}

	/**
	 * The place of a counter: goods on the wall, whoever sells between them and the counter, the customers before it, and a way
	 * round one end. Along a side wall rather than across the shop.
	 *
	 * @return the first column of the counter, the way it looks, how many columns, or null where the shop is too small
	 */
	int[] counter(int least, int most) {
		int[] best = null;
		double worth = 0;
		int in = s.entry >= 0 ? inward(s.entry) : -1;
		for (int d = 0; d < 4; d++) {
			int right = p.step[d + 1 & 3], ahead = p.step[d];
			for (int i : s.cells) {
				for (int n = most; n >= least; n--) {
					boolean fits = true;
					for (int k = 0; k < n && fits; k++) {
						fits = served(i + k * right, d);
					}
					if (!fits) {
						continue;
					}
					// the way behind it: at one end the counter leaves a column free
					boolean round = passable(i - right) && passable(i - right - ahead) && passable(i - right + ahead)
							|| passable(i + n * right) && passable(i + n * right - ahead) && passable(i + n * right + ahead);
					if (!round) {
						continue;
					}
					double w = n * 4 + (in >= 0 && d % 2 != in % 2 ? 3 : 0) + (in >= 0 && d == (in + 2 & 3) ? 1.5 : 0) + CityHash.at(i, d, salt) % 100 / 200.0;
					for (int k = 0; k < n; k++) {
						w -= away(i + k * right) < 2 ? 3 : 0;
					}
					if (best == null || w > worth) {
						worth = w;
						best = new int[] {i, d, n};
					}
					break;
				}
			}
		}
		salt++;
		return best;
	}

	private boolean served(int i, int d) {
		int back = i - 2 * p.step[d], lane = i - p.step[d], front = i + p.step[d];
		return inside(back) && free(back) && wall(back, d + 2 & 3, 2) && free(lane) && free(i) && use[front] == 1;
	}

	private boolean inside(int i) {
		return i >= 0 && i < use.length;
	}

	private boolean passable(int i) {
		return inside(i) && use[i] == 1;
	}

	/** The way one walks in through the door beside a column. */
	private int inward(int i) {
		for (int d = 0; d < 4; d++) {
			byte o = in.openings[s.storey][i + p.step[d]];
			if (o == Layout.DOOR || o == Layout.ARCH) {
				return d + 2 & 3;
			}
		}
		return -1;
	}

	/** Keeps a column free for good: the place of whoever sells. */
	void hold(int i) {
		keep[i] = true;
		reach.add(new int[] {i});
	}

	/** The longest stretches of wall along which low things can stand side by side: the first column, the way they face, how many. */
	int[] run(int least, int most) {
		int[] best = null;
		double worth = 0;
		for (int d = 0; d < 4; d++) {
			int right = p.step[d + 1 & 3], back = d + 2 & 3;
			for (int i : s.cells) {
				if (!bench(i, d) || bench(i - right, d)) {
					continue;
				}
				int n = 0;
				while (bench(i + n * right, d)) {
					n++;
				}
				for (int from = 0; from + least <= n; from++) {
					int wide = Math.min(most, n - from);
					double w = wide * 3 + (from == 0 ? corner(i, d) : 0) + (from + wide == n ? 1 : 0);
					for (int k = 0; k < wide; k++) {
						w += window(i + (from + k) * right, back) ? 2.5 : 0;
						w -= away(i + (from + k) * right) < 2 ? 1.5 : 0;
					}
					if (best == null || w > worth) {
						worth = w;
						best = new int[] {i + from * right, d, wide};
					}
				}
			}
		}
		return best;
	}

	/** Whether something low can stand at a column with its back to the wall, and one before it. */
	private boolean bench(int i, int facing) {
		return use[i] == 1 && !keep[i] && wall(i, facing + 2 & 3, 1) && use[i + p.step[facing]] == 1;
	}
}
