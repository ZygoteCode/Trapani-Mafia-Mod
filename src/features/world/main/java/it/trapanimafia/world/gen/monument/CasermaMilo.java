package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.Spianate;
import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The headquarters of the fire brigade in contrada Milo (phase 26 [VF-1, VF-39, VF-40, VF-42]), on its outline in OpenStreetMap, with the training tower the map has in the middle of it and the gymnasium where it has the gymnasium. What
 * is behind the walls nobody publishes: the rooms are invented, those a station has. To the east, on the yard, the eight doors of the garage; between it and the hall of the north wing the way in; the operations room by the garage; over
 * the offices the rooms where one sleeps, and the pole to come down by; the workshop to the north, the changing rooms and the gymnasium to the south.
 */
final class CasermaMilo extends Monument {
	static final long OSM = Spianate.CASERMA_MILO;
	private static final String CEMENTO = "trapani_mafia:cemento_vista", ROSSO = "trapani_mafia:lamiera_rossa", GUAINA = "trapani_mafia:terrazza_guaina", GRES = "trapani_mafia:pavimento_gres", BATTUTO = "trapani_mafia:pavimento_cemento",
			PARQUET = "minecraft:birch_planks", LUCE = "trapani_mafia:solaio_lampada", TETTO = "trapani_mafia:solaio", GRANIGLIA = "trapani_mafia:pavimento_graniglia", PIASTRELLE = "trapani_mafia:pavimento_ceramica",
			LUCERNARIO = "minecraft:light_gray_stained_glass", LAMPADA = "minecraft:sea_lantern";
	/** The slab of the first floor, the roof of what is high and of what is low. */
	private static final int PIANO = 4, ALTO = 8, BASSO = 5;
	/** The first and the last row of each door of the garage, that open to the east. */
	private static final int[][] PORTE = {{813, 817}, {819, 823}, {825, 829}, {831, 835}, {841, 845}, {847, 851}, {853, 857}, {859, 863}};
	/** Those of the workshop, to the north. */
	private static final int[][] OFFICINA = {{5698, 5702}, {5706, 5710}};
	/** The training tower: its columns, its floors. */
	private static final int TX0 = 5688, TX1 = 5696, TZ0 = 831, TZ1 = 839, CIMA = 16;

	/** What is inside its walls: {x0, z0, x1, z1}, on the ground and over the first slab. */
	private static final int[][] TERRA = {
			{5698, 813, 5714, 838}, {5698, 839, 5713, 865}, {5696, 843, 5697, 865}, // the garage
			{5691, 807, 5710, 811}, // the way in
			{5658, 811, 5696, 813}, {5681, 814, 5683, 858}, // the corridors
			{5685, 815, 5696, 829}, // the operations room
			{5658, 815, 5666, 826}, {5668, 815, 5674, 826}, {5676, 815, 5679, 826}, // who commands, the desk of the prevention, the stairs
			{5658, 828, 5679, 838}, {5658, 840, 5667, 847}, {5669, 840, 5679, 847}, // where one eats, the kitchen, the washing
			{5685, 831, 5686, 847}, {5688, 840, 5696, 840}, // a store, the way to the tower
			{5658, 850, 5679, 858}, {5649, 861, 5683, 880}, // the changing rooms, the gymnasium
			{5663, 785, 5680, 804}, {5682, 785, 5694, 804}, {5696, 786, 5715, 804}, // the store, the bottles of air, the workshop
			{5718, 787, 5737, 806}}; // the hall
	private static final int[][] PRIMO = {
			{5658, 811, 5688, 813}, {5681, 814, 5683, 847}, {5658, 815, 5666, 826}, {5668, 815, 5674, 826}, {5676, 815, 5679, 826}, {5658, 828, 5667, 838}, {5669, 828, 5679, 838}, {5658, 840, 5679, 847}, {5685, 815, 5696, 829}, {5685, 831, 5686, 847}};
	/** The ways through the walls: {x, z}, on the ground and over the slab. With a third number the leaf looks that way: 0 north, 1 east, 2 south, 3 west. */
	private static final int[][] PASSI_TERRA = {{5711, 809}, {5711, 810}, {5700, 806}, {5700, 805, 0}, {5704, 812, 2}, {5662, 814, 2}, {5671, 814, 2}, {5676, 814}, {5677, 814}, {5678, 814}, {5679, 814}, {5684, 818, 1}, {5680, 833, 3},
			{5662, 839, 2}, {5680, 843, 3}, {5684, 836, 1}, {5680, 854, 3}, {5682, 859, 2}, {5682, 860}, {5697, 822, 1}, {5687, 840, 1}, {5697, 840, 1}, {5692, 841, 2}, {5681, 795, 3}, {5695, 795, 1}, {5727, 807, 2}, {5728, 807, 2}};
	private static final int[][] PASSI_PRIMO = {{5676, 814}, {5677, 814}, {5678, 814}, {5679, 814}, {5662, 814, 2}, {5671, 814, 2}, {5680, 833, 3}, {5662, 827}, {5668, 833, 3}, {5680, 843, 3}, {5684, 818, 1}, {5684, 836, 1}, {5697, 822}, {5697, 823}};

	private final Mobilia terra = new Mobilia(), primo = new Mobilia();
	private final Map<Long, int[]> passi = new HashMap<>(), sopra = new HashMap<>();
	private final int torre;

	CasermaMilo(List<Building> buildings, int index) {
		super(buildings, index);
		int tower = -1;
		for (int b = 0; b < buildings.size() && tower < 0; b++) {
			tower = buildings.get(b).osmRef() == Spianate.TORRE_MILO ? b : -1;
		}
		torre = tower;
		for (int[] p : PASSI_TERRA) {
			passi.put(key(p[0], p[1]), p);
		}
		for (int[] p : PASSI_PRIMO) {
			sopra.put(key(p[0], p[1]), p);
		}
		arreda();
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	@Override
	public String name() {
		return "caserma_milo";
	}

	@Override
	public String title() {
		return "Vigili del fuoco, comando di Trapani";
	}

	@Override
	public int[] entrance() {
		return new int[] {5711, 809};
	}

	@Override
	public Plaque plaque() {
		return new Plaque(5712, 2, 811, "east");
	}

	@Override
	public int margin() {
		return 30;
	}

	@Override
	public int[] also() {
		return torre < 0 ? new int[0] : new int[] {torre};
	}

	private static boolean torre(int x, int z) {
		return x >= TX0 && x <= TX1 && z >= TZ0 && z <= TZ1;
	}

	@Override
	public boolean covers(int x, int z) {
		// the light well between the two wings is roofed over: it is part of the way in
		return inside(x, z) || torre(x, z) || x >= 5691 && x <= 5696 && z >= 806 && z <= 811;
	}

	private static boolean in(int[][] rooms, int x, int z) {
		for (int[] r : rooms) {
			if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) {
				return true;
			}
		}
		return false;
	}

	private boolean sua(int x, int z) {
		return covers(x, z);
	}

	/** The side of a wall that looks out, or null inside. */
	private String fuori(int x, int z) {
		return !sua(x + 1, z) ? "east" : !sua(x, z - 1) ? "north" : !sua(x, z + 1) ? "south" : !sua(x - 1, z) ? "west" : null;
	}

	/** Which part of it a column is: 0 the garage, 1 the offices with their first floor, 2 the way in, 3 the north wing, 4 the hall, 5 the changing rooms, 6 the gymnasium. */
	private static int parte(int x, int z) {
		if (z <= 805) {
			return x >= 5717 ? 4 : 3;
		}
		if (x >= 5712 && z <= 807) {
			return 4;
		}
		if (z >= 859) {
			return x >= 5690 ? 0 : 6;
		}
		if (z >= 849 && x < 5690) {
			return 5;
		}
		if (x >= 5690 && z <= 811) {
			return 2;
		}
		return x >= 5697 || z >= 842 && x >= 5690 ? 0 : 1;
	}

	private static int tetto(int part) {
		return switch (part) {
			case 2, 5 -> BASSO;
			default -> ALTO;
		};
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (torre(x, z)) {
			castello(x, z, c);
			return;
		}
		if (!sua(x, z)) {
			piazzale(x, z, c);
			return;
		}
		int part = parte(x, z), roof = tetto(part);
		String out = fuori(x, z);
		boolean room = out == null && in(TERRA, x, z); // what looks out is always a wall
		c.own().set(0, pavimento(part, x, z));
		if (room) {
			c.clear(1, roof - 1);
		} else {
			muro(x, z, part, roof, out, c);
		}
		if (part == 1) {
			piano(x, z, room, out, c);
		}
		copri(x, z, part, roof, out, room, c);
		int[] way = passi.get(key(x, z));
		if (way != null) {
			varco(way, 1, c);
		}
		terra.column(x, z, c);
		primo.column(x, z, c);
	}

	private static String pavimento(int part, int x, int z) {
		return switch (part) {
			case 0, 3 -> BATTUTO;
			case 6 -> PARQUET;
			case 5 -> PIASTRELLE;
			case 4 -> GRANIGLIA;
			default -> z >= 828 && z <= 847 && x <= 5679 ? PIASTRELLE : GRES;
		};
	}

	/** A wall: concrete at the corners and at every fourth block, plaster between, the windows two by two; the doors of the garage and of the workshop. */
	private void muro(int x, int z, int part, int roof, String out, Column c) {
		if (out == null) {
			c.fill(1, roof - 1, BIANCO);
			if (part == 1 && x == 5684 && z >= 820 && z <= 828) {
				c.fill(2, 3, "minecraft:glass"); // one sees the operations room from the corridor
			}
			return;
		}
		if (part == 0 && out.equals("east") || part == 3 && out.equals("north") && x >= 5696) {
			for (int[] p : part == 0 ? PORTE : OFFICINA) {
				int at = part == 0 ? z : x;
				if (at >= p[0] && at <= p[1]) {
					// open: a truck does not wait for a door
					c.clear(1, 4).set(5, CEMENTO).fill(6, roof - 1, ROSSO);
					if (at == p[0] || at == p[1]) {
						String facing = part == 0 ? at == p[0] ? "east" : "west" : at == p[0] ? "north" : "south";
						for (int k = 0; k < 4; k++) {
							c.set(1 + k, "trapani_mafia:anta_rimessa[facing=" + facing + ",part=" + k + "]");
						}
					}
					return;
				}
			}
			c.fill(1, roof - 1, CEMENTO);
			return;
		}
		boolean corner = !((sua(x - 1, z) && sua(x + 1, z)) || (sua(x, z - 1) && sua(x, z + 1)));
		int along = Math.floorMod(out.equals("east") || out.equals("west") ? z : x, 5);
		if (corner || along == 0) {
			c.fill(1, roof - 1, CEMENTO);
			return;
		}
		c.set(1, CEMENTO).fill(2, roof - 1, BIANCO);
		boolean light = along == 2 || along == 3;
		if (part == 4 && light) {
			c.fill(2, 6, "minecraft:glass");
		} else if (part == 6 && light || part == 3 && light) {
			c.fill(4, 6, "minecraft:glass"); // high: nobody looks in, the light comes down
		} else if (light) {
			finestra(c, 2, out);
			if (part == 1) {
				finestra(c, PIANO + 2, out);
			}
		}
		c.set(roof - 1, part == 1 || part == 4 ? ROSSO : c.get(roof - 1));
	}

	private static void finestra(Column c, int y, String out) {
		for (int k = 0; k < 2; k++) {
			c.set(y + k, "trapani_mafia:finestra_moderna_grigia[facing=" + out + ",open=false,lit=false,part=" + k + "]");
		}
	}

	/** Over the offices: the slab with its lamps, the rooms, the well of the stairs. */
	private void piano(int x, int z, boolean room, String out, Column c) {
		boolean above = out == null && in(PRIMO, x, z), well = x <= 5677 && x >= 5676 && z >= 815 && z <= 821;
		if (x >= 5690 && z < 814) {
			above = false;
		}
		if (well) {
			c.clear(1, ALTO - 1);
			if (z >= 818) { // four steps, going south
				c.fill(0, z - 818, CEMENTO).set(z - 817, stairs("trapani_mafia:graniglia", "south", false));
			}
			return;
		}
		if (room || above || out == null) {
			c.set(PIANO, room && Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 0 ? LUCE : TETTO);
		}
		if (above) {
			if (c.get(PIANO).equals(LUCE) && (c.get(PIANO - 1) == null || c.get(PIANO - 1).equals(AIR))) {
				c.set(PIANO - 1, NEON);
			}
			c.set(PIANO, z >= 840 || x >= 5681 || z <= 813 ? GRES : GRANIGLIA).clear(PIANO + 1, ALTO - 1);
			if (x == 5678 && z >= 816 && z <= 821) {
				c.set(PIANO + 1, "minecraft:glass_pane[north=true,south=true]");
			}
		} else if (out == null) {
			c.fill(PIANO + 1, ALTO - 1, BIANCO);
		}
		int[] way = sopra.get(key(x, z));
		if (way != null) {
			varco(way, PIANO + 1, c);
		}
	}

	private static void varco(int[] way, int y, Column c) {
		c.clear(y, y + 1);
		if (way.length > 2) {
			String facing = new String[] {"north", "east", "south", "west"}[way[2]];
			String leaf = "trapani_mafia:porta_" + (way[0] >= 5700 || way[1] == 841 ? "alluminio" : "interna_noce") + "[facing=" + facing + ",hinge=left,open=false,half=";
			c.set(y, leaf + "lower]").set(y + 1, leaf + "upper]");
		}
	}

	private void copri(int x, int z, int part, int roof, String out, boolean room, Column c) {
		boolean lamp = Math.floorMod(x, 6) == 1 && Math.floorMod(z, 6) == 1;
		boolean sky = part == 2 && x >= 5692 && x <= 5695 && z >= 807 && z <= 810 || part == 0 && Math.floorMod(x, 8) == 4 && Math.floorMod(z, 6) == 3 || part == 6 && Math.floorMod(x, 7) == 3 && Math.floorMod(z, 5) < 3;
		if (sky && room) {
			c.set(roof, LUCERNARIO);
		} else {
			c.set(roof, out != null ? CEMENTO : room && lamp ? part == 1 || part == 2 || part == 5 ? LUCE : LAMPADA : TETTO).set(roof + 1, out != null ? "trapani_mafia:copertina" : "trapani_mafia:terrazza_guaina_lastra[type=bottom]");
		}
		// on the roofs: rows of solar panels, what cools the operations room
		if (out == null && part == 1 && x >= 5660 && x <= 5679 && z >= 816 && z <= 844 && Math.floorMod(z, 4) < 2 && Math.floorMod(x, 11) != 0) {
			c.set(roof + 1, "trapani_mafia:pannello_solare");
		} else if (out == null && part == 1 && x >= 5688 && x <= 5694 && Math.floorMod(x, 3) == 0 && z == 820) {
			c.set(roof + 1, "trapani_mafia:condizionatore[facing=south]");
		}
		// the beams of what is wide
		if (room && (part == 0 && Math.floorMod(z, 6) == 0 || part == 6 && Math.floorMod(x, 7) == 0 || part == 3 && x >= 5696 && Math.floorMod(x, 6) == 0 || part == 4 && Math.floorMod(z, 5) == 1)) {
			c.set(roof - 1, "trapani_mafia:acciaio_blu");
		}
	}

	/** The training tower: four floors of bare concrete with holes for windows, a ladder inside, the last floor over the roofs. */
	private void castello(int x, int z, Column c) {
		boolean wx = x == TX0 || x == TX1, wz = z == TZ0 || z == TZ1, wall = wx || wz, pier = wx && wz;
		c.own().set(0, BATTUTO).clear(1, CIMA + 2);
		for (int y = PIANO; y <= CIMA; y += PIANO) {
			boolean hole = x == TX0 + 1 && z == TZ0 + 1;
			c.set(y, hole ? AIR : wall ? CEMENTO : "trapani_mafia:cemento_facciata");
			if (!wall) {
				continue;
			}
			c.fill(y - 3, y - 1, CEMENTO);
			boolean middle = wx ? z >= 834 && z <= 836 : x >= 5691 && x <= 5693;
			// under the roofs only the south side opens, where the ladders are put up against it
			if (!pier && middle && (y > ALTO || z == TZ1)) {
				c.clear(y - 2, y - 1).set(y - 3, z == TZ1 && y == PIANO ? AIR : CEMENTO);
			}
		}
		if (x == TX0 + 1 && z == TZ0 + 1) {
			c.fill(1, CIMA, "minecraft:ladder[facing=south]");
		}
		if (wall) {
			c.set(CIMA + 1, pier ? ROSSO : "minecraft:iron_bars[north=" + (wx && z > TZ0) + ",south=" + (wx && z < TZ1) + ",west=" + (wz && x > TX0) + ",east=" + (wz && x < TX1) + "]");
		} else if (x == 5692 && z == 835) {
			c.set(CIMA + 1, CEMENTO).set(CIMA + 2, LAMPADA);
		}
	}

	/** The yard: a low wall with its railing along the road, open where the trucks go out; the stone for the fallen; the sign over the doors. */
	private void piazzale(int x, int z, Column c) {
		if (x == 5716 && z >= 826 && z <= 830) {
			c.set(6, "trapani_mafia:insegna_caserma[facing=east,part=" + (z - 826) + "]");
		}
		if (x == 5740 && z >= 808 && z <= 870) {
			if (z >= 818 && z <= 834) {
				return;
			}
			boolean post = z == 817 || z == 835 || Math.floorMod(z, 6) == 0;
			c.set(1, CEMENTO).set(2, post ? CEMENTO : "minecraft:iron_bars[north=true,south=true]");
			if (z == 817 || z == 835) {
				c.set(3, "trapani_mafia:cemento_vista_lastra[type=bottom]");
			}
		}
		if (z == 809 && (x == 5733 || x == 5734)) {
			for (int y = 0; y < 3; y++) {
				c.set(1 + y, "trapani_mafia:stele_caduti[facing=south,part=" + (y * 2 + (5734 - x)) + "]");
			}
		}
		if (z == 809 && (x == 5731 || x == 5736)) {
			c.set(1, "trapani_mafia:fioriera[facing=south]");
		}
	}

	// ------------------------------------------------------------------ what is inside

	/** A piece two cells deep: its second row is towards who uses it. */
	private static void letto(Mobilia m, int x, int y, int z, String facing) {
		int dx = facing.equals("east") ? 1 : facing.equals("west") ? -1 : 0, dz = facing.equals("south") ? 1 : facing.equals("north") ? -1 : 0;
		for (int k = 0; k < 4; k++) {
			m.block(x + dx * (k & 1), y + k / 2, z + dz * (k & 1), "trapani_mafia:letto_castello[facing=" + facing + ",part=" + k + "]");
		}
	}

	private void arreda() {
		// -- the garage: along the wall behind the trucks what one puts on, what one takes
		for (int[] p : PORTE) {
			int x = p[0] < 839 ? 5698 : 5696;
			terra.put("divise_appese", x, 1, p[0], "east", 2, 2).put(p[0] % 4 == 1 ? "rastrelliera_bombole" : "scaffale_manichette", x, 1, p[0] + 3, "east", 2, 2);
		}
		terra.put("gong_caserma", 5698, 3, 818, "east", 1, 1).put("estintore", 5698, 818, "east").put("estintore", 5698, 830, "east");
		// the way down from the floor where one sleeps: a landing by the wall, the pole beside it
		for (int z = 821; z <= 824; z++) {
			terra.block(5698, PIANO, z, "trapani_mafia:cemento_vista_lastra[type=top]");
		}
		for (int y = 1; y <= 7; y++) {
			terra.put("palo_discesa", 5699, y, 822, "east", 1, 1);
		}
		terra.block(5698, PIANO + 1, 821, "minecraft:iron_bars[south=true]").block(5698, PIANO + 1, 824, "minecraft:iron_bars[north=true]");
		// -- the way in: the case of the relics, the bench, who receives
		terra.put("vetrina_storica", 5703, 1, 807, "south", 2, 2).put("panca_attesa", 5707, 1, 807, "south", 2, 1).put("banco_piantone", 5698, 1, 810, "north", 2, 1).put("bandiere_ufficio", 5691, 1, 808, "east", 1, 2)
				.put("defibrillatore", 5709, 2, 807, "south", 1, 1).block(5693, 1, 808, "trapani_mafia:palma_vaso[facing=south,part=0]").block(5693, 2, 808, "trapani_mafia:palma_vaso[facing=south,part=1]").post(5698, 811, "north").waits(5706, 809, "west");
		// -- the operations room: the map on the wall, three desks before it
		terra.put("mappa_operativa", 5689, 1, 829, "north", 4, 3).put("consolle_operativa", 5693, 1, 824, "north", 3, 2).put("consolle_operativa", 5687, 1, 824, "north", 3, 2).put("consolle_operativa", 5690, 1, 819, "north", 3, 2)
				.put("sedia_ufficio", 5694, 822, "south").put("sedia_ufficio", 5688, 822, "south").put("sedia_ufficio", 5691, 817, "south").put("lavagna_scuola", 5685, 2, 829, "north", 2, 1).put("schedario", 5696, 815, "west").put("schedario", 5696, 816, "west")
				.post(5694, 823, "south").post(5688, 823, "south").post(5691, 818, "south");
		// -- who commands, the desk where one brings the papers of the prevention
		terra.put("scrivania_ufficio", 5661, 1, 821, "north", 2, 1).put("sedia_ufficio", 5661, 822, "north").put("sedia_moderna", 5661, 819, "south").put("sedia_moderna", 5663, 819, "south").put("bandiere_ufficio", 5658, 1, 825, "east", 1, 2).put("libreria_noce", 5666, 1, 824, "west", 1, 2)
				.put("quadro_erice", 5662, 2, 826, "north", 1, 1).put("pianta_salotto", 5658, 815, "south");
		terra.put("scrivania_ufficio", 5670, 1, 820, "north", 2, 1).put("sedia_ufficio", 5670, 822, "north").put("schedario", 5668, 825, "north").put("schedario", 5669, 825, "north").put("pila_pratiche", 5672, 825, "north").put("panca_attesa", 5674, 1, 816, "west", 2, 1).post(5670, 822, "north").waits(5670, 817, "south");
		// -- where one eats, the kitchen, the washing
		for (int z = 830; z <= 836; z += 3) {
			for (int x = 5661; x <= 5675; x += 5) {
				terra.put("tavolo_lungo", x, 1, z, "north", 2, 1);
				for (int k = 0; k < 2; k++) {
					terra.put("sedia_moderna", x + k, z - 1, "south").put("sedia_moderna", x + k, z + 1, "north");
				}
			}
		}
		terra.put("televisore", 5658, 2, 833, "east", 1, 1).put("distributore_automatico", 5679, 1, 828, "west", 1, 2);
		for (int k = 0; k < 6; k++) {
			String what = k == 1 ? "lavello" : k == 3 || k == 4 ? "fornelli" : "piano";
			terra.put("cucina_" + what + "_bianca", 5659 + k, 847, "north").put(k == 3 || k == 4 ? "cucina_cappa_bianca" : "cucina_pensile_bianca", 5659 + k, 3, 847, "north", 1, 1);
		}
		terra.put("frigorifero", 5667, 1, 846, "west", 1, 2).put("frigorifero", 5667, 1, 845, "west", 1, 2).put("tavolo_lungo", 5661, 1, 843, "north", 2, 1).put("dispensa", 5658, 1, 841, "east", 1, 2);
		for (int k = 0; k < 4; k++) {
			terra.put("lavatrice", 5670 + k, 847, "north");
		}
		terra.put("scaffale_attrezzi", 5679, 1, 845, "west", 1, 2).put("stendibiancheria", 5674, 842, "north").put("scatoloni", 5685, 846, "east").put("dispensa", 5685, 1, 833, "east", 1, 2);
		// -- the changing rooms
		for (int x = 5658; x <= 5676; x += 2) {
			terra.put("armadietti_vvf", x + 1, 1, 858, "north", 2, 2);
		}
		for (int x = 5662; x <= 5674; x += 4) {
			terra.put("panca_attesa", x, 1, 855, "north", 2, 1);
		}
		for (int x = 5659; x <= 5677; x += 3) {
			terra.put("doccia", x, 1, 850, "south", 1, 2).put("lavabo", x + 1, 850, "south");
		}
		// -- the gymnasium
		for (int x = 5652; x <= 5680; x += 3) {
			terra.put("spalliera_palestra", x + 1, 1, 880, "north", 2, 2);
		}
		for (int z = 866; z <= 874; z += 4) {
			terra.put("tappeto_palestra", 5664, 1, z, "north", 2, 1).put("tappeto_palestra", 5667, 1, z, "north", 2, 1).put("tappeto_palestra", 5670, 1, z, "north", 2, 1);
		}
		terra.put("cyclette", 5650, 864, "east").put("cyclette", 5650, 867, "east").put("cyclette", 5650, 870, "east").put("panca_pesi", 5655, 1, 864, "south", 1, 2).put("sacco_boxe", 5678, 864, "south").put("tavolo_pingpong", 5676, 1, 872, "north", 2, 1);
		// -- the workshop, the bottles, the store
		terra.put("banco_lavoro", 5697, 1, 804, "north", 2, 1).put("banco_lavoro", 5701, 1, 804, "north", 2, 1).put("scaffale_attrezzi", 5715, 1, 802, "west", 1, 2).put("scaffale_attrezzi", 5715, 1, 800, "west", 1, 2).put("pannello_attrezzi", 5699, 3, 804, "north", 1, 1)
				.put("fusto_olio", 5715, 1, 797, "west", 1, 2).put("cassa_legno", 5715, 794, "west").put("cavalletto_vuoto", 5709, 1, 803, "north", 2, 1);
		for (int x = 5684; x <= 5692; x += 3) {
			terra.put("rastrelliera_bombole", x + 1, 1, 804, "north", 2, 2).put("rastrelliera_bombole", x, 1, 785, "south", 2, 2);
		}
		terra.put("banco_lavoro", 5689, 1, 795, "north", 2, 1);
		for (int x = 5664; x <= 5676; x += 4) {
			for (int z = 789; z <= 800; z += 4) {
				terra.put("scaffale_manichette", x + 1, 1, z, "north", 2, 2).put("scaffale_attrezzi", x + 2, 1, z, "north", 1, 2);
			}
		}
		// -- the hall: the platform with the lectern and the flags, the rows of chairs
		for (int z = 792; z <= 801; z++) {
			for (int x = 5718; x <= 5720; x++) {
				terra.block(x, 1, z, "minecraft:spruce_slab[type=bottom]");
			}
		}
		terra.put("leggio_comizio", 5720, 2, 794, "east", 1, 2).put("bandiere_ufficio", 5718, 2, 800, "east", 1, 2).put("scrivania_ufficio", 5719, 2, 796, "east", 2, 1);
		for (int x = 5724; x <= 5735; x += 2) {
			for (int z = 789; z <= 804; z++) {
				if (z < 796 || z > 797) {
					terra.put("sedia_moderna", x, z, "west");
				}
			}
		}
		// -- upstairs: the rooms where one sleeps, the one of the crews by the pole, the one to spend the evening in
		for (int[] room : new int[][] {{5659, 5665, 826, 815}, {5669, 5673, 826, 815}, {5659, 5666, 838, 828}, {5670, 5678, 838, 828}}) {
			for (int x = room[0]; x <= room[1]; x += 2) {
				letto(primo, x, PIANO + 1, room[2], "north");
			}
		}
		primo.put("armadietti_vvf", 5658, PIANO + 1, 816, "east", 2, 2).put("armadietti_vvf", 5668, PIANO + 1, 816, "east", 2, 2).put("armadietti_vvf", 5667, PIANO + 1, 831, "west", 2, 2).put("armadietti_vvf", 5669, PIANO + 1, 829, "east", 2, 2);
		primo.put("divano_grigio", 5660, PIANO + 1, 845, "west", 2, 1).put("divano_grigio", 5662, PIANO + 1, 847, "north", 2, 1).put("tv_tubo", 5658, PIANO + 1, 844, "east", 1, 1).put("calcio_balilla", 5667, PIANO + 1, 843, "north", 2, 1).put("tavolo_carte", 5673, PIANO + 1, 843, "north", 1, 1)
				.put("sedia_moderna", 5673, PIANO + 1, 842, "south", 1, 1).put("sedia_moderna", 5673, PIANO + 1, 844, "north", 1, 1).put("libreria_noce", 5678, PIANO + 1, 847, "north", 1, 2).put("libreria_noce", 5677, PIANO + 1, 847, "north", 1, 2);
		primo.put("divise_appese", 5686, PIANO + 1, 815, "south", 2, 2).put("divise_appese", 5689, PIANO + 1, 815, "south", 2, 2).put("tavolo_lungo", 5690, PIANO + 1, 822, "north", 2, 1).put("sedia_moderna", 5690, PIANO + 1, 821, "south", 1, 1).put("sedia_moderna", 5691, PIANO + 1, 821, "south", 1, 1)
				.put("sedia_moderna", 5690, PIANO + 1, 823, "north", 1, 1).put("sedia_moderna", 5691, PIANO + 1, 823, "north", 1, 1).put("lavagna_scuola", 5692, PIANO + 2, 829, "north", 2, 1).put("scrivania_noce", 5686, PIANO + 1, 840, "west", 2, 1);
	}

	@Override
	public List<int[]> posts() {
		return terra.posts();
	}

	@Override
	public List<int[]> guests() {
		return terra.guests();
	}
}
