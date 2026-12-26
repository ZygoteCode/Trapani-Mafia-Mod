package it.trapanimafia.world.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.Storeys;
import it.trapanimafia.world.gen.Fronts.Front;
import it.trapanimafia.world.gen.Fronts.Side;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The fronts of the houses and what stands on them (TF-5, TF-6, TF-9): on a wall drawn for the purpose, and on every house of
 * Trapani, whose sheets must name blocks that exist, with their parts all in place.
 */
class FacadesTest {
	private static CityData data;
	private static CityIndex index;

	@BeforeAll
	static void load() throws Exception {
		try (InputStream in = FacadesTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		index = new CityIndex(data);
	}

	private static Building house(int height, int levels, Epoch epoch, int doorX, int doorZ, int[]... corners) {
		int[] xs = new int[corners.length], zs = new int[corners.length];
		for (int i = 0; i < corners.length; i++) {
			xs[i] = corners[i][0] * 10;
			zs[i] = corners[i][1] * 10;
		}
		Lot lot = new Lot(xs[0], zs[0], doorX, doorZ, -1, -1, 0, 7, true, height * 10);
		return new Building(42, CityEnums.BuildingKind.GENERIC, new Polygon2(new int[][] {xs}, new int[][] {zs}), height, levels, CityEnums.RoofShape.FLAT,
				CityEnums.HeightSource.LASER, -1, -1, -1, CityEnums.Landmark.NONE, 0, List.of(lot), epoch);
	}

	/** A house askew: its southern wall goes down a block every three, and is still one front from end to end. */
	@Test
	void aWallThatClimbsTheGridIsOneFront() {
		Building b = house(13, 3, Epoch.BAROQUE, 8, 12, new int[] {0, 0}, new int[] {18, 6}, new int[] {14, 18}, new int[] {-4, 12});
		Fronts fronts = Fronts.of(b, (x, z) -> !b.shape().containsBlock(x, z));
		assertEquals(4, fronts.all.size(), "four walls, four fronts: " + fronts.all.stream().map(f -> {
			StringBuilder s = new StringBuilder(f.side + " " + f.length() + ":");
			for (int c = 0; c < f.length(); c++) {
				s.append(' ').append(f.x(c)).append(',').append(f.z(c));
			}
			return s.toString();
		}).toList());
		Front south = fronts.all.stream().filter(f -> f.side == Side.SOUTH).findFirst().orElseThrow();
		assertTrue(south.length() >= 16 && south.length() <= 18, "as long as the house: " + south.length());
		int flat = 0, bare = 0;
		for (int c = 0; c < south.length(); c++) {
			assertTrue(b.shape().containsBlock(south.x(c), south.z(c)) && !b.shape().containsBlock(south.x(c), south.z(c) + 1), "a wall cell at column " + c);
			assertEquals(c, south.column(south.x(c), south.z(c)));
			assertEquals(south, fronts.at(south.x(c), south.z(c), Side.SOUTH));
			flat += south.flat(c) ? 1 : 0;
			bare += south.bare(c) ? 1 : 0;
		}
		assertTrue(flat >= 3, "the middle of each stretch runs straight: " + flat);
		assertTrue(bare >= 4 && bare <= 8, "one column of each stretch has its flank in the open, and the two ends: " + bare);
	}

	@Test
	void theBaysKeepTheirDistanceAndTheDoor() {
		for (int n = 3; n <= 60; n++) {
			for (int door = -1; door < n; door++) {
				int d = door;
				for (double pitch : new double[] {3.8, 4, 4.3, 5, 6}) {
					int[] bays = Facades.bays(n, door, pitch);
					assertTrue(bays.length > 0, n + " " + door);
					assertTrue(door < 0 || Arrays.stream(bays).anyMatch(c -> c == d), "the door has its bay: " + n + " " + door + " " + Arrays.toString(bays));
					for (int i = 0; i < bays.length; i++) {
						assertTrue(bays[i] >= 0 && bays[i] < n, n + " " + door + ": " + Arrays.toString(bays));
						assertTrue(i == 0 || bays[i] - bays[i - 1] >= 3 || bays.length == 1, n + " " + door + " " + pitch + ": " + Arrays.toString(bays));
					}
				}
			}
		}
		assertArrayEquals(new int[] {2, 5, 8}, Facades.bays(11, 5, 4), "a door in the middle and a window on each side");
	}

	// ------------------------------------------------------------------ the whole city

	/** A named piece and its properties. */
	private record Piece(String id, Map<String, String> is) {
		static Piece of(String text) {
			int at = text.indexOf('[');
			String id = (at < 0 ? text : text.substring(0, at)).replace("trapani_mafia:", "");
			Map<String, String> is = new HashMap<>();
			if (at >= 0) {
				for (String p : text.substring(at + 1, text.length() - 1).split(",")) {
					is.put(p.substring(0, p.indexOf('=')), p.substring(p.indexOf('=') + 1));
				}
			}
			return new Piece(id, is);
		}

		int part() {
			return Integer.parseInt(is.getOrDefault("part", "-1"));
		}
	}

	private static final Map<String, JsonObject> STATES = new HashMap<>();

	/** Whether a piece is a state that exists: a variant of its blockstate with these properties, or a railing with its ends. */
	private static String missing(Piece p) throws IOException {
		if (p.id.startsWith("minecraft:")) {
			return null;
		}
		JsonObject state = STATES.get(p.id);
		if (state == null) {
			for (String feature : List.of("arredi", "world")) {
				Path file = Path.of("src/features/" + feature + "/main/resources/assets/trapani_mafia/blockstates/" + p.id + ".json");
				if (Files.exists(file)) {
					state = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
				}
			}
			if (state == null) {
				return p.id + " has no blockstate";
			}
			STATES.put(p.id, state);
		}
		if (state.has("multipart")) {
			// a wall, plain as its front draws it (what is inside is the plan's to say), or a railing
			return p.is.isEmpty() || p.is.keySet().equals(Set.of("facing", "est", "ovest")) ? null : p + ": a railing has facing, est and ovest";
		}
		for (Map.Entry<String, JsonElement> v : state.getAsJsonObject("variants").entrySet()) {
			Map<String, String> has = new HashMap<>();
			for (String s : v.getKey().isEmpty() ? new String[0] : v.getKey().split(",")) {
				has.put(s.substring(0, s.indexOf('=')), s.substring(s.indexOf('=') + 1));
			}
			if (!p.is.containsKey("lit")) {
				has.remove("lit"); // a window is built dark: the town lights it in the evening (TownLife)
			}
			if (p.is.isEmpty() || has.equals(p.is) || p.id.startsWith("porta_") && has.entrySet().containsAll(p.is.entrySet())) {
				return null;
			}
		}
		return p + ": no such state";
	}

	/** How many columns and rows a piece of several parts takes from its first part. */
	private static int[][] parts(String id) {
		if (id.equals("portone_palazzo")) {
			return new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}, {1, 2}};
		}
		if (id.startsWith("finestra_moderna")) {
			return new int[][] {{0, 0}, {1, 0}};
		}
		if (id.startsWith("portafinestra_moderna")) {
			return new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}};
		}
		if (id.startsWith("portafinestra_stretta")) {
			return new int[][] {{0, 0}, {0, 1}};
		}
		if (id.startsWith("finestra_stretta") || id.equals("finestra_scala")) {
			return new int[][] {{0, 0}};
		}
		if (id.startsWith("portafinestra") || id.startsWith("vetrina_strada") || id.equals("serranda")) {
			return new int[][] {{0, 0}, {0, 1}, {0, 2}};
		}
		return id.startsWith("finestra") ? new int[][] {{0, 0}, {0, 1}} : null;
	}

	@Test
	void everyHouseOfTrapaniHasAFrontThatCanBeBuilt() throws IOException {
		List<String> wrong = new ArrayList<>();
		Map<String, Integer> count = new TreeMap<>();
		Set<String> checked = new HashSet<>();
		int fronts = 0, withDoor = 0, walls = 0, openings = 0, ways = 0;
		long start = System.nanoTime();
		for (int b = 0; b < data.buildings().size(); b++) {
			Building bd = data.buildings().get(b);
			if (!Facades.grammar(bd.kind())) {
				continue;
			}
			Fronts all = Fronts.of(bd, (x, z) -> !CityTerrain.built(data, index, x, z));
			for (Front f : all.all) {
				fronts++;
				Facades.Sheet s = Facades.of(bd, f, b % 7 == 0);
				int[] floors = Storeys.floors(bd.lotLevels(f.lot), bd.lotHeight(f.lot));
				String where = bd.osmRef() + " at " + f.x(0) + "," + f.z(0) + " to the " + f.side;
				boolean way = false;
				for (int c = 0; c < f.length(); c++) {
					for (int layer = 0; layer < 2; layer++) {
						String[] column = layer == 0 ? s.wall[c] : s.out[c];
						for (int y = 0; y < column.length; y++) {
							if (column[y] == null) {
								continue;
							}
							Piece p = Piece.of(column[y]);
							if (checked.add(column[y])) {
								String m = missing(p);
								if (m != null) {
									wrong.add(m);
								}
							}
							count.merge(p.id, 1, Integer::sum);
							way |= f.yard && y == 1 && (p.id.startsWith("porta_") || p.id.equals("minecraft:air"));
							if (layer == 0) {
								walls++;
								if (p.id.startsWith("finestra") || p.id.startsWith("portafinestra") || p.id.startsWith("vetrina_strada")) {
									openings++;
									if (y > s.top - 1 || Arrays.stream(floors).anyMatch(new Off(y)::at) && !p.id.equals("finestra_inferriata")) {
										wrong.add(where + ": " + p.id + " " + p.part() + " across a floor, at " + y + " of " + Arrays.toString(floors));
									}
								}
							}
							// every part has its sisters round it
							int[][] parts = parts(p.id);
							if (parts != null && p.part() >= 0) {
								int way2 = f.side == Side.NORTH || f.side == Side.EAST ? 1 : -1, c0 = c - way2 * parts[p.part()][0], y0 = y - parts[p.part()][1];
								for (int k = 0; k < parts.length; k++) {
									int cc = c0 + way2 * parts[k][0], yy = y0 + parts[k][1];
									String sister = cc < 0 || cc >= f.length() || yy < 0 || yy >= column.length ? null : (layer == 0 ? s.wall : s.out)[cc][yy];
									if (sister == null || !sister.startsWith("trapani_mafia:" + p.id + "[") || Piece.of(sister).part() != k || !f.level(c, cc)) {
										wrong.add(where + ": " + p.id + " at column " + c + ", " + y + " without its part " + k + " but " + sister + (cc >= 0 && cc < f.length() ? "" : ", past the end"));
									}
								}
							}
							// a railing stands on a slab
							if (p.id.startsWith("ringhiera") || p.id.startsWith("parapetto")) {
								if (y == 0 || column[y - 1] == null || !column[y - 1].contains("balcone")) {
									wrong.add(where + ": a railing on nothing at " + c + ", " + y);
								}
							}
						}
					}
				}
				if (f.door >= 0 && !f.yard) {
					withDoor++;
					String door = s.wall[f.door][1];
					boolean open = it.trapanimafia.world.city.Ospedali.di(bd.osmRef()) != null && "minecraft:air".equals(door); // a hospital never shuts
					if (!open && (door == null || !door.startsWith("trapani_mafia:port"))) {
						wrong.add(where + ": no door at its door but " + door);
					}
				}
				ways += way ? 1 : 0;
				if (wrong.size() > 40) {
					break;
				}
			}
		}
		double seconds = (System.nanoTime() - start) / 1e9;
		System.out.printf("facciate: %d fronti, %d con la porta, %d aperture, %d uscite sui cortili, %d stati diversi, %.1f s%n%s%n", fronts, withDoor, openings, ways, checked.size(), seconds, count);
		assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong.subList(0, Math.min(12, wrong.size())));
		assertTrue(withDoor > 30_000, "houses with a door on a front: " + withDoor);
		assertTrue(openings > 400_000, "openings: " + openings);
		assertTrue(ways > 700, "ways out into the courtyards: " + ways);
		for (String piece : List.of("finestra_verde", "portafinestra_verde", "finestra_inferriata", "finestra_moderna_bianca", "portafinestra_moderna_marrone", "finestra_stretta_bianca",
				"lastra_balcone", "ringhiera_panciuta", "ringhiera_dritta", "ringhiera_moderna", "parapetto_muratura", "parapetto_vetro", "soletta_balcone", "portone_palazzo", "lesena",
				"marcapiano", "timpano", "timpano_curvo", "pluviale", "condizionatore", "tenda_sole_verde", "vetrina_strada_ceramiche", "serranda", "bugnato_liscio", "intonaco_scrostato", "porta_noce",
				"porta_verde", "porta_alluminio", "klinker", "piastrelle_facciata")) {
			assertTrue(count.getOrDefault(piece, 0) > 20, piece + " somewhere in the city: " + count.get(piece));
		}
	}

	/** Whether a height is that of a floor, but not the street nor the first block over it. */
	private record Off(int y) {
		boolean at(int floor) {
			return floor > 0 && floor == y;
		}
	}

	/** Half of the walls of the city run a few degrees off the grid: straightened (TF-6), most windows stand in the straight of their wall. */
	@Test
	void mostOpeningsStandInTheStraightOfTheirWall() {
		int flat = 0, sheltered = 0, edge = 0;
		for (int b = 0; b < data.buildings().size(); b += 5) {
			Building bd = data.buildings().get(b);
			if (!Facades.grammar(bd.kind())) {
				continue;
			}
			for (Front f : Fronts.of(bd, (x, z) -> !CityTerrain.built(data, index, x, z)).all) {
				Facades.Sheet s = Facades.of(bd, f, false);
				for (int c = 0; c < f.length(); c++) {
					for (int y = 1; y <= s.top; y++) {
						if (s.wall[c][y] != null && s.wall[c][y].contains("finestra") && s.wall[c][y].contains("part=0")) {
							if (f.flat(c)) {
								flat++;
							} else if (f.bare(c)) {
								edge++;
							} else {
								sheltered++;
							}
						}
					}
				}
			}
		}
		System.out.printf("aperture: %d nel dritto del muro, %d al riparo di un gradino, %d su uno spigolo%n", flat, sheltered, edge);
		assertTrue(flat > (flat + sheltered + edge) * 0.5, "in the straight: " + flat + ", beside a step " + sheltered + ", on an edge " + edge);
		assertTrue(edge < (flat + sheltered + edge) * 0.15, "on an edge: " + edge);
	}

	/** A cornice runs over the palazzi and not over the flats. */
	@Test
	void theCornicesAreWhereTheyBelong() {
		Building palazzo = house(13, 3, Epoch.BAROQUE, 5, 9, new int[] {0, 0}, new int[] {12, 0}, new int[] {12, 10}, new int[] {0, 10});
		Building flats = house(21, 6, Epoch.POSTWAR, 5, 9, new int[] {0, 0}, new int[] {12, 0}, new int[] {12, 10}, new int[] {0, 10});
		assertTrue(Facades.cornice(palazzo, 0));
		assertFalse(Facades.cornice(flats, 0));
	}
}
