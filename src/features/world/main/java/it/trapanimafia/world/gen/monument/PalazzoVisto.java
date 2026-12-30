package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * Palaces drawn opening by opening from their photographs: the old Grand Hotel on Piazza Garibaldi, yellow stone, eight axes, two noble
 * floors of balconies under gables like shells, the attic with its scrolls; the Palazzo del Governo on Viale Regina Margherita, two
 * storeys of white ashlar with the great door in the middle, and over them red brick between white pilasters, under pediments; the
 * custom house on the harbour, barred arches in the ashlar, brown shutters in the red brick, and a middle part all of stone with its
 * name and the arms on top; the pale palace on the corner of Viale Regina Elena, yellow panels between tall pilasters. The main front is
 * straight, where OSM has it slanting on the blocks; the other sides are plain, with their floors and rooms behind.
 */
final class PalazzoVisto extends Palazzo {
	/** A storey of the front: the first of its rows, how many they are, what opens there. */
	private record Ordine(int y, int rows, String piece) {
	}

	private enum Disegno {
		GRAND_HOTEL(105521072L, "Palazzo del Grand Hotel", "south", 339, -488, -455, 2, new int[] {-486, -482, -478, -474, -470, -466, -462, -458}, new int[] {-470, 339}, TUFO,
				new Storeys(new int[] {5, 9, 14, 20}, TUFO, TUFO, 2, LISCIA), new Ordine(1, 5, "arco_hotel"), new Ordine(6, 4, "finestra_hotel_bassa"), new Ordine(10, 5, "finestra_hotel"),
				new Ordine(15, 5, "finestra_hotel")),
		GOVERNO(-14917016L, "Palazzo del Governo", "north", -61, 122, 168, 3, new int[] {124, 129, 134, 139, 144, 149, 154, 159, 164}, new int[] {124, -31}, "trapani_mafia:klinker",
				new Storeys(new int[] {5, 11, 17, 21}, "trapani_mafia:klinker", "trapani_mafia:bugnato_liscio", 10, LISCIA), new Ordine(1, 5, "grata_governo"), new Ordine(6, 5, "finestra_governo_bassa"),
				new Ordine(12, 6, "finestra_governo"), new Ordine(18, 3, "finestrella_governo")),
		DOGANA(105344024L, "Palazzo della Dogana", "south", 419, -300, -235, 3, new int[] {-299, -295, -291, -287, -283, -279, -275, -271, -267, -263, -259, -255, -251, -247, -243, -239},
				new int[] {-266, 419}, "trapani_mafia:mattoni_rossi", new Storeys(new int[] {6, 14}, CREMA, "trapani_mafia:bugnato_liscio", 5, LISCIA), new Ordine(1, 5, "grata_dogana"),
				new Ordine(7, 7, "finestra_dogana")),
		CHIARO(105137018L, "Palazzo d'angolo su Viale Regina Elena", "south", 338, -526, -493, 3, new int[] {-525, -521, -517, -513, -509, -505, -501, -497}, new int[] {-508, 338},
				"trapani_mafia:intonaco_paglierino", new Storeys(new int[] {6, 12, 16, 21}, "trapani_mafia:intonaco_paglierino", "trapani_mafia:bugnato_liscio", 5, PIETRA), new Ordine(1, 5, "vetrina_chiara"),
				new Ordine(7, 5, "finestra_chiara"), new Ordine(13, 4, "finestra_chiara_alta"), new Ordine(17, 4, "finestra_chiara_alta"));

		final long ref;
		final String title, out;
		/** The row of the front, its two ends, how wide the pieces are and the first column of each. */
		final int plane, from, to, wide;
		final int[] axes, door;
		final String wall;
		final Storeys storeys;
		final Ordine[] orders;

		Disegno(long ref, String title, String out, int plane, int from, int to, int wide, int[] axes, int[] door, String wall, Storeys storeys, Ordine... orders) {
			this.ref = ref;
			this.title = title;
			this.out = out;
			this.plane = plane;
			this.from = from;
			this.to = to;
			this.wide = wide;
			this.axes = axes;
			this.door = door;
			this.wall = wall;
			this.storeys = storeys;
			this.orders = orders;
		}

		/** How many blocks behind the front a row is: 0 the front itself, less than 0 the street. */
		int depth(int z) {
			return out.equals("south") ? plane - z : z - plane;
		}
	}

	/** How deep the part is that the straight front adds to the outline, or takes from it. */
	private static final int NEW = 4;

	private final Disegno d;
	private final Mobilia mobilia = new Mobilia();

	private PalazzoVisto(List<Building> buildings, int index, Disegno d) {
		super(buildings, index);
		this.d = d;
		if (d == Disegno.CHIARO) { // an office, behind the shop window with the door
			mobilia.desk(-506, 335, "south").desk(-511, 335, "south").put("schedario", -509, 334, "south").put("schedario", -508, 334, "south");
		}
	}

	@Override
	public List<int[]> posts() {
		return mobilia.posts();
	}

	@Override
	public List<int[]> guests() {
		return mobilia.guests();
	}

	static PalazzoVisto of(List<Building> buildings, int index) {
		for (Disegno d : Disegno.values()) {
			if (buildings.get(index).osmRef() == d.ref) {
				return new PalazzoVisto(buildings, index, d);
			}
		}
		return null;
	}

	@Override
	protected String shutters() {
		return d == Disegno.CHIARO ? "verde" : "marrone";
	}

	@Override
	public String name() {
		return "palazzo_" + d.name().toLowerCase(java.util.Locale.ROOT);
	}

	@Override
	public String title() {
		return d.title;
	}

	/** The Palazzo del Governo houses the Prefettura: its plaque says so (phase 13 [9]); the others have none. */
	@Override
	public String plaqueText() {
		return d == Disegno.GOVERNO ? "Prefettura di Trapani Ufficio Territoriale del Governo" : title();
	}

	/** On the wall beside the portal on Piazza Vittorio Veneto, on the right of whoever comes in, at the height of the eyes. */
	@Override
	public Plaque plaque() {
		return d == Disegno.GOVERNO ? new Plaque(143, 2, -62, "north") : null;
	}

	@Override
	public int[] entrance() {
		return d.door.clone();
	}

	@Override
	public boolean covers(int x, int z) {
		int depth = d.depth(z);
		return depth >= 0 && (inside(x, z) || depth < NEW && x >= d.from && x <= d.to);
	}

	@Override
	public boolean keepsDoor(int x, int z) {
		return d == Disegno.GRAND_HOTEL || d == Disegno.GOVERNO || d.depth(z) > NEW || x < d.from || x > d.to;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int depth = d.depth(z);
		boolean across = x >= d.from && x <= d.to;
		if (depth == 0 && across) {
			front(x, c);
		} else if (depth < 0) {
			if (d == Disegno.CHIARO && depth == -1 && across && Math.floorMod(x - d.from, 4) == 0) {
				c.set(6, stairs("trapani_mafia:marmo", "north", true)).set(7, pilaster("base")).fill(8, 15, pilaster("fusto")).set(16, pilaster("capitello"));
			}
			if (depth == -1 && across) {
				c.set(d.storeys.top(), d == Disegno.DOGANA || d == Disegno.CHIARO ? stairs("trapani_mafia:marmo", opposite(d.out), true) : mould(opposite(d.out)));
			}
			return;
		} else if (depth < NEW && across) {
			behind(x, c);
		} else if (inside(x, z)) {
			storeys(x, z, d.storeys, c);
		} else {
			return;
		}
		if (x == d.door[0] + (d == Disegno.GRAND_HOTEL ? 1 : 0) && z == d.door[1] || x == d.door[0] && z == d.door[1]) {
			door(x, c);
		}
		mobilia.column(x, z, c);
	}

	/** Whether a column is of the middle part of the custom house, all of stone: from the pilaster on its left to the one on its right. */
	private static boolean middle(int x) {
		return x >= -280 && x <= -256;
	}

	/** The custom house between and over its openings: ashlar below, bricks between pilasters on the two wings, stone in the middle, the attic with the name between the arms. */
	private void customHouse(int x, int k, Column c) {
		int top = d.storeys.top();
		boolean middle = middle(x), pilaster = x == d.from || x == -280 || x == -256 || x >= d.to - 1;
		for (int y = 7; y < top; y++) {
			c.set(y, pilaster ? PIETRA : middle ? d.storeys.base() : d.wall);
		}
		c.set(6, PIETRA);
		if (k >= 0) {
			int dx = d.wide - 1 - k, axis = x - k;
			piece(c, 1, 5, axis == -267 ? "portone_dogana" : "grata_dogana", dx);
			piece(c, 7, 7, middle ? "finestra_dogana_bianca" : "finestra_dogana", dx);
		}
		c.set(top, PIETRA).set(top + 1, PIETRA).set(top + 2, middle ? PIETRA : cap());
		if (middle) {
			c.set(top + 3, cap());
			if (x >= -270 && x <= -267) {
				c.set(top + 2, "trapani_mafia:scritta_dogana[facing=south,part=" + (-267 - x) + "]");
			}
			int arms = x <= -277 ? -279 : x >= -259 ? -259 : 0;
			if (arms != 0 && x >= arms && x <= arms + 2) {
				piece(c, top + 3, 3, "stemma_dogana", arms + 2 - x);
			}
		}
	}

	private static String pilaster(String stretch) {
		return "trapani_mafia:lesena[facing=south,tratto=" + stretch + "]";
	}

	/** The pale palace: shops in the ashlar, two floors of white frames in the yellow, the attic over the great pilasters. */
	private void pale(int x, int k, Column c) {
		int top = d.storeys.top();
		boolean stone = k < 0;
		c.fill(1, 5, d.storeys.base()).fill(6, top - 1, stone ? PIETRA : d.wall).set(6, PIETRA).set(12, PIETRA).set(top, PIETRA).set(top + 1, PIETRA).set(top + 2, cap());
		if (k >= 0) {
			for (Ordine o : d.orders) {
				piece(c, o.y, o.rows, o.piece, d.wide - 1 - k);
			}
		}
	}

	/** The front: its openings in their order, the stone or the pilasters between them, the cornice and what is over it. */
	private void front(int x, Column c) {
		int top = d.storeys.top(), k = -1;
		for (int a : d.axes) {
			k = x >= a && x < a + d.wide ? x - a : k;
		}
		c.own().set(0, LISCIA);
		for (int y = 1; y < top; y++) {
			c.set(y, y <= d.storeys.foot() ? d.storeys.base() : k < 0 ? d == Disegno.GOVERNO ? PIETRA : d.wall : d.wall);
		}
		if (d == Disegno.DOGANA || d == Disegno.CHIARO) {
			if (d == Disegno.DOGANA) {
				customHouse(x, k, c);
			} else {
				pale(x, k, c);
			}
			return;
		}
		if (d == Disegno.GOVERNO) {
			c.set(11, LISCIA);
		}
		c.set(top, LISCIA);
		if (k >= 0) {
			int dx = d.out.equals("south") ? d.wide - 1 - k : k; // the parts go from the right of whoever looks at it
			for (Ordine o : d.orders) {
				piece(c, o.y, o.rows, o.piece, dx);
			}
			if (d == Disegno.GOVERNO && Math.abs(x - 145) <= 1) {
				c.fill(8, 10, d.storeys.base());
				piece(c, 1, 7, "portone_governo", dx);
			}
		}
		double s = Math.abs(x + 0.5 - (d.from + d.to + 1) / 2.0);
		c.set(top + 1, PIETRA).set(top + 2, cap());
		if (d == Disegno.GRAND_HOTEL && s < 5) {
			c.set(top + 2, PIETRA).set(top + 3, cap());
			if (s > 3.6) {
				c.set(top + 2, stairs("minecraft:smooth_sandstone", x + 0.5 < (d.from + d.to + 1) / 2.0 ? "east" : "west", false)).set(top + 3, null);
			}
		}
	}

	private void piece(Column c, int y, int rows, String id, int dx) {
		for (int row = 0; row < rows; row++) {
			c.set(y + row, "trapani_mafia:" + id + "[facing=" + d.out + ",part=" + (d.wide * row + dx) + "]");
		}
	}

	/** The rooms right behind the front, where its line and the outline do not agree: the floors, the walls at the two ends. */
	private void behind(int x, Column c) {
		Storeys s = d.storeys;
		boolean end = x == d.from || x == d.to;
		c.own().set(0, end ? s.base() : "minecraft:polished_andesite");
		for (int y = 1; y < s.top(); y++) {
			c.set(y, end ? y <= s.foot() ? s.base() : s.wall() : AIR);
		}
		for (int floor : s.floors()) {
			c.set(floor, end ? s.course() : floor == s.top() ? "minecraft:smooth_stone" : SOLAIO);
		}
		if (end) {
			c.set(s.top() + 1, cap());
		}
	}

	/** The door one goes in by: two leaves under one of the arches of the Grand Hotel, a single one on the side of the Palazzo del Governo; in the others, the wicket in the middle of their great door. */
	private void door(int x, Column c) {
		if (d == Disegno.GRAND_HOTEL) {
			leaf(c, 1, d.out, x == d.door[0] ? -1 : 1).fill(3, 4, VETRO).set(5, d.wall);
		} else if (d != Disegno.GOVERNO) {
			leaf(c, 1, d.out, 0);
		} else {
			leaf(c, 1, "west", 0).set(3, LISCIA);
		}
	}
}
