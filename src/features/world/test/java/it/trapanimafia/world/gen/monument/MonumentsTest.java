package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.Landmark;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The monuments built by hand (TF-19) on their real outlines. Each is also written block by block to
 * build/monumenti/&lt;name&gt;.csv (x, y, z, state), from which tools/preview_monumenti.py draws it without the game.
 */
class MonumentsTest {
	private static final Map<String, List<String>> BLOCKS = new TreeMap<>();
	private static final Map<String, Integer> TOP = new TreeMap<>();
	private static CityData data;
	private static List<Monument> monuments;

	@BeforeAll
	static void build() throws Exception {
		try (InputStream in = MonumentsTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in, "bundled city data missing");
			data = CityDataIO.read(in);
		}
		monuments = Monument.all(data);
		Path dir = Path.of("build/monumenti");
		Files.createDirectories(dir);
		Column c = new Column();
		List<String> levels = new ArrayList<>();
		for (Monument m : monuments) {
			if (m.onCrag()) {
				// its level over the sea: the preview draws the crag round it
				levels.add(m.name() + ";" + (m.level(data, null) - it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y));
			}
			List<String> rows = new ArrayList<>();
			int top = 0;
			for (int z = m.minZ(); z <= m.maxZ(); z++) {
				for (int x = m.minX(); x <= m.maxX(); x++) {
					m.plan(x, z, c);
					for (int y = Column.MIN; y < Column.MAX; y++) {
						if (c.solid(y)) {
							rows.add(x + ";" + y + ";" + z + ";" + c.get(y));
							top = Math.max(top, y);
						}
					}
				}
			}
			BLOCKS.put(m.name(), rows);
			TOP.put(m.name(), top);
			Files.write(dir.resolve(m.name() + ".csv"), rows);
			Files.write(dir.resolve("livelli.csv"), levels);
			System.out.println("monumento " + m.name() + ": " + rows.size() + " blocks, " + top + " high, door " + m.entrance()[0] + "," + m.entrance()[1]);
		}
	}

	private static Monument monument(Landmark l) {
		return monuments.stream().filter(m -> m.landmark() == l).findFirst().orElseThrow(() -> new AssertionError(l + " is missing"));
	}

	private static long count(Landmark l, String text) {
		return BLOCKS.get(monument(l).name()).stream().filter(r -> r.contains(text)).count();
	}

	private static int top(Landmark l) {
		return TOP.get(monument(l).name());
	}

	@Test
	void theSportsHall() {
		List<String> rows = BLOCKS.get("palasport");
		assertNotNull(rows, "the PalaIlio");
		assertEquals(27, TOP.get("palasport"), "the masts stand over everything");
		assertEquals(12, rows.stream().filter(r -> r.contains(";27;") && r.contains("acciaio_bianco")).count(), "twelve masts");
		assertEquals(2, rows.stream().filter(r -> r.contains("canestro") && r.contains("part=0")).count(), "two baskets");
		assertEquals(8, rows.stream().filter(r -> r.contains("canestro")).count(), "of four blocks each");
		long seats = rows.stream().filter(r -> r.contains("seggiolino_")).count(), green = rows.stream().filter(r -> r.contains("lamiera_verde")).count();
		System.out.println("palasport: " + seats + " seats by two, " + green + " blocks of green roof");
		assertTrue(seats > 600, "seats on the steps: " + seats);
		assertTrue(green > 3000, "the roof: " + green);
	}

	private static long parts(String name, String piece) {
		return BLOCKS.get(name).stream().filter(r -> r.contains("trapani_mafia:" + piece + "[")).count();
	}

	/** The places seen in the photographs: as many openings as the pictures have, every piece whole. */
	@Test
	void theStationThePalacesAndGaribaldi() {
		// eleven arches on the square and two on each end, the rest towards the tracks and along the wing
		long west = BLOCKS.get("stazione").stream().filter(r -> r.contains("arco_stazione") && r.contains("facing=west")).count();
		assertEquals(11 * 10, west, "eleven arches of ten blocks on the square");
		assertEquals(2 * 10, parts("stazione", "arco_stazione_aperto"), "one goes through from the square to the tracks");
		assertEquals(4, parts("stazione", "orologio_stazione"), "the clock");
		assertEquals(parts("stazione", "finestra_stazione"), parts("stazione", "arco_stazione") + parts("stazione", "arco_stazione_aperto"), "a window over each arch");
		for (String n : List.of("palazzo_grand_hotel", "palazzo_governo")) {
			boolean hotel = parts(n, "finestra_hotel") > 0;
			assertEquals(hotel ? 2 * 8 * 10 : 0, parts(n, "finestra_hotel"), "eight balconies on two floors");
			assertEquals(hotel ? 0 : 9 * 18, parts(n, "finestra_governo"), "nine windows under their pediments");
			assertEquals(hotel ? 0 : 21, parts(n, "portone_governo"), "the great door");
		}
		assertEquals(3, parts("garibaldi", "statua_garibaldi"));
		assertEquals(4, parts("garibaldi", "piedistallo_garibaldi"));
		assertEquals(5, parts("garibaldi", "leone_bronzo"), "the lion is whole");
		assertEquals(2, parts("fontanalucatelli", "sirena_lucatelli"));
		assertEquals(10, TOP.get("vele"), "the points of the tents");
		System.out.println("station " + BLOCKS.get("stazione").size() + " blocks, terminal " + BLOCKS.get("terminal").size() + ", casina " + BLOCKS.get("casina").size());
	}

	@Test
	void theNewsstandsAndTheKiosk() {
		List<String> stands = BLOCKS.keySet().stream().filter(n -> n.startsWith("edicola_giornali") || n.startsWith("chiosco_")).toList();
		System.out.println("stands: " + stands);
		assertTrue(stands.size() >= 4, "the newsstands OSM has by themselves, and a kiosk: " + stands);
		for (String n : stands) {
			assertEquals(18, BLOCKS.get(n).stream().filter(r -> r.contains("part=")).count(), n + " is whole");
		}
	}

	@Test
	void everyMonumentStandsUnderTheSkyOfItsColumn() {
		assertTrue(monuments.size() >= 7, "monuments: " + BLOCKS.keySet());
		TOP.forEach((name, top) -> assertTrue(top >= 1 && top < Column.MAX - 1, name + " is " + top + " high"));
	}

	/** The importer gives the lot of the building this door: from outside, two blocks high and more, one walks in. */
	@Test
	void theMainDoorOpensFromOutside() {
		Column c = new Column();
		for (Monument m : monuments) {
			int[] e = m.entrance();
			if (m.index() < 0) {
				assertTrue(!m.covers(e[0], e[1]), m.name() + " takes its level from the ground beside it");
				continue;
			}
			assertTrue(m.covers(e[0], e[1]) || m.afloat(), m.name() + ": the door is on its ground");
			for (int y = 1; y <= 2; y++) {
				String s = m.plan(e[0], e[1], c).get(y);
				assertTrue(s == null || s.equals(Column.AIR) || s.contains("_door[") || s.contains("_aperto[") || wicket(s, y), m.name() + ": the door is closed by " + s);
			}
			boolean free = false;
			for (int[] d : new int[][] {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}) {
				m.plan(e[0] + d[0], e[1] + d[1], c);
				free |= !m.covers(e[0] + d[0], e[1] + d[1]) && (!c.solid(1) || m.afloat()) && !c.solid(2);
			}
			assertTrue(free, m.name() + ": nothing free before the door at " + e[0] + "," + e[1]);
		}
	}

	/** Whether one goes through that cell of a great door: its wicket is cut in the piece, and the shape of the cell leaves the room of a person. */
	private static boolean wicket(String state, int y) {
		var m = java.util.regex.Pattern.compile("trapani_mafia:([a-z_]+)\\[.*part=([0-9]+)").matcher(state);
		if (!m.find()) {
			return false;
		}
		try (var in = new java.io.InputStreamReader(MonumentsTest.class.getResourceAsStream("/data/trapani_mafia/arredi/interni.json"), java.nio.charset.StandardCharsets.UTF_8)) {
			for (var e : com.google.gson.JsonParser.parseReader(in).getAsJsonObject().getAsJsonArray("pieces")) {
				if (e.getAsJsonObject().get("id").getAsString().equals(m.group(1))) {
					var box = e.getAsJsonObject().getAsJsonArray("boxes").get(Integer.parseInt(m.group(2))).getAsJsonArray();
					return y == 1 ? box.get(4).getAsDouble() <= 2 : box.get(1).getAsDouble() >= 14.5;
				}
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		return false;
	}

	/** Whatever the plan writes is written the same in every chunk, and what carries a name of the game has no typing mistake. */
	@Test
	void theBlocksAreWrittenAsBlockStates() {
		for (Map.Entry<String, List<String>> e : BLOCKS.entrySet()) {
			for (String row : e.getValue()) {
				String state = row.split(";", 4)[3];
				assertTrue(state.matches("(minecraft|trapani_mafia):[a-z_]+(_[0-9])?(\\[[a-z_]+=[a-z0-9_]+(,[a-z_]+=[a-z0-9_]+)*])?"), e.getKey() + ": " + state);
			}
		}
	}

	/** Every block the plans name exists in the game, with the properties and the values they give it; the pieces of the mod have their files. */
	@Test
	void everyBlockNamedExists() throws Exception {
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		java.util.Set<String> states = new java.util.TreeSet<>();
		BLOCKS.values().forEach(rows -> rows.forEach(r -> states.add(r.split(";", 4)[3])));
		List<String> wrong = new ArrayList<>();
		for (String state : states) {
			if (state.startsWith("minecraft:")) {
				try {
					net.minecraft.commands.arguments.blocks.BlockStateParser.parseForBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK, state, false);
				} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
					wrong.add(state + ": " + e.getMessage());
				}
				continue;
			}
			String name = state.split("\\[")[0].split(":")[1];
			try (InputStream in = MonumentsTest.class.getResourceAsStream("/assets/trapani_mafia/blockstates/" + name + ".json")) {
				if (in == null) {
					wrong.add(state + ": no block state file");
				} else if (state.contains("[")) {
					// the variant with the same properties, whatever their order
					String json = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
					java.util.Set<String> wanted = java.util.Set.of(state.substring(state.indexOf('[') + 1, state.length() - 1).split(","));
					boolean found = java.util.regex.Pattern.compile("\"([a-z_]+=[^\"]+)\"").matcher(json).results()
							.anyMatch(v -> java.util.Set.of(v.group(1).split(",")).containsAll(wanted));
					// the leaves have one look for all their states, the low walls are put together from pieces
					if (!found && !name.startsWith("foglie_") && !json.contains("\"multipart\"")) {
						wrong.add(state + ": no such variant");
					}
				}
			}
		}
		System.out.println("block states in the plans: " + states.size());
		assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
	}

	@Test
	void theSenatorioHasItsDialsStatuesAndEagle() {
		assertEquals(9, count(Landmark.PALAZZO_SENATORIO, "quadrante_data"), "the dial of the date");
		assertEquals(9, count(Landmark.PALAZZO_SENATORIO, "quadrante_ore"), "the dial of the hours");
		assertEquals(6, count(Landmark.PALAZZO_SENATORIO, "statua_nicchia"), "three statues of two parts");
		assertEquals(1, count(Landmark.PALAZZO_SENATORIO, "aquila_pietra"), "the eagle");
		assertTrue(count(Landmark.PALAZZO_SENATORIO, "dark_oak_door") == 6, "the great door");
	}

	@Test
	void theClockTowerHasTheSunTheMoonTheBellAndTheOpenArch() {
		assertEquals(9, count(Landmark.TORRE_OROLOGIO, "quadrante_sole"));
		assertEquals(9, count(Landmark.TORRE_OROLOGIO, "quadrante_luna"));
		assertEquals(1, count(Landmark.TORRE_OROLOGIO, "minecraft:bell"));
		// through the Porta Oscura, from the Corso to the lane behind: three blocks of air all the way
		Monument tower = monument(Landmark.TORRE_OROLOGIO);
		Column c = new Column();
		for (double t = 0; t <= 1; t += 0.05) {
			int x = (int) Math.floor(-319.9 + t * 7.5), z = (int) Math.floor(244.5 + t * 1.9);
			tower.plan(x, z, c);
			assertTrue(!c.solid(1) && !c.solid(2) && !c.solid(3), "the archway at " + x + "," + z);
		}
	}

	@Test
	void theCathedralHasItsDomeBellsAndDoors() {
		assertTrue(count(Landmark.CATTEDRALE_SAN_LORENZO, "maiolica_verde") >= 150, "the majolica of the domes");
		assertEquals(1, count(Landmark.CATTEDRALE_SAN_LORENZO, "minecraft:bell"), "the bell");
		assertTrue(count(Landmark.CATTEDRALE_SAN_LORENZO, "dark_oak_door") >= 10, "its three doors");
		assertTrue(top(Landmark.CATTEDRALE_SAN_LORENZO) >= 32, "the lantern of the dome: " + top(Landmark.CATTEDRALE_SAN_LORENZO));
	}

	@Test
	void theColombaiaIsATowerOfThirtyTwoMetresWhereOsmHasItAndTwoCourtyards() {
		assertTrue(top(Landmark.COLOMBAIA) >= 31 && top(Landmark.COLOMBAIA) <= 34, "the tower and its turret: " + top(Landmark.COLOMBAIA));
		assertTrue(count(Landmark.COLOMBAIA, "ciottoli") >= 500, "the paving of the two courtyards: " + count(Landmark.COLOMBAIA, "ciottoli"));
		Monument m = monument(Landmark.COLOMBAIA);
		Column c = new Column();
		assertTrue(m.plan(-1555, 638, c).solid(28) && m.plan(-1555, 652, c).solid(28), "the tower stands on its own outline");
		assertEquals(1, m.also().length, "the tower of OSM belongs to the castle");
		// four ladders up to the terraces and the one of the tower
		long feet = BLOCKS.get(m.name()).stream().filter(r -> r.contains(";1;") && r.contains("ladder")).count();
		assertTrue(feet >= 4, "ladders: " + feet);
	}

	@Test
	void theOtherChurchesHaveWhatMakesThemKnown() {
		assertTrue(count(Landmark.CHIESA_PURGATORIO, "statua_nicchia") >= 16, "the statues of the Purgatorio");
		assertTrue(count(Landmark.CHIESA_PURGATORIO, "maiolica_verde") >= 40, "its dome");
		assertEquals(4, count(Landmark.CHIESA_COLLEGIO_GESUITI, "statua_nicchia"), "the two figures of the Collegio");
		assertEquals(9, count(Landmark.SANTUARIO_ANNUNZIATA, "rosone"), "the rose window of the Annunziata");
		assertTrue(count(Landmark.SANTUARIO_ANNUNZIATA, "minecraft:bell") >= 2 && top(Landmark.SANTUARIO_ANNUNZIATA) >= 41, "its bell tower");
	}

	/** The tops of the plans against what the laser measured (MASE, 2008-13): the highest point of each, aerials and finials aside. */
	@Test
	void theMonumentsAreAsHighAsTheLaserSaysTheyAre() {
		Map<Landmark, Double> measured = new java.util.EnumMap<>(Landmark.class);
		measured.put(Landmark.PALAZZO_GIUDECCA, 11.8);
		measured.put(Landmark.PALAZZO_SENATORIO, 23.5);
		measured.put(Landmark.TORRE_OROLOGIO, 23.0);
		measured.put(Landmark.CHIESA_SAN_FRANCESCO, 38.5);
		measured.put(Landmark.SANTUARIO_ANNUNZIATA, 42.5);
		measured.put(Landmark.CHIESA_COLLEGIO_GESUITI, 29.8);
		measured.put(Landmark.COLOMBAIA, 32.8);
		List<String> wrong = new ArrayList<>();
		measured.forEach((landmark, metres) -> {
			if (Math.abs(top(landmark) - metres) > 2.5) {
				wrong.add(landmark + ": " + top(landmark) + " blocks for " + metres + " metres");
			}
		});
		assertTrue(wrong.isEmpty(), wrong.toString());
	}

	private static Monument named(String name) {
		return monuments.stream().filter(m -> m.name().equals(name)).findFirst().orElseThrow(() -> new AssertionError(name + " is missing"));
	}

	private static long count(String name, String text) {
		return BLOCKS.get(name).stream().filter(r -> r.contains(text)).count();
	}

	/** Erice (TF-23): the castles on their crag, the Duomo with its tower, the gates and what is left of the towers of the walls. */
	@Test
	void theMonumentsOfEriceStandOnTheMountain() {
		assertTrue(TOP.get("torribalio") >= 28 && TOP.get("torribalio") <= 32, "the five-sided tower: " + TOP.get("torribalio"));
		assertTrue(TOP.get("castellovenere") >= 12 && TOP.get("castellovenere") <= 15, "the battlements of the Castello di Venere: " + TOP.get("castellovenere"));
		assertEquals(10, monuments.stream().filter(m -> m instanceof TorreMura).count(), "the towers of the walls");
		assertEquals(4, monuments.stream().filter(m -> m instanceof PortaErice).count(), "the gates");
		assertEquals(9, count("duomoerice", "rosone"), "the rose of the Duomo");
		assertEquals(2, count("portacarmine", "statua_nicchia"), "the figure in the niche of Porta Carmine");
		for (Monument m : monuments) {
			if (m.onCrag() && !(m instanceof Bastione) && !(m instanceof Pilone)) { // the bastions of the sea walls stand on the rocks of the shore, the pylons climb from the town
				assertTrue(m.level(data, null) > 600, m.name() + " is on the mountain");
			}
		}
	}

	/** The salt pans (TF-22): seven mills with their wheel on the shaft, one way in and a ladder up, and the one of the museum over its roofs. */
	@Test
	void theMillsHaveTheirWheelTheirDoorAndTheirLadder() {
		List<Monument> mills = monuments.stream().filter(m -> m instanceof Mulino).toList();
		assertEquals(7, mills.size(), "the mills of OSM");
		Column c = new Column();
		for (Monument m : mills) {
			assertEquals(1, count(m.name(), "pale_mulino"), m.name() + ": its wheel");
			assertEquals(2, count(m.name(), "spruce_door"), m.name() + ": its door");
			assertTrue(count(m.name(), "ladder") >= 4, m.name() + ": its ladder");
			assertTrue(TOP.get(m.name()) >= 14 && TOP.get(m.name()) <= 16, m.name() + " is " + TOP.get(m.name()) + " high");
			// nothing in the way of the sails, seven blocks and a quarter round the shaft, a block before its face
			int[] hub = null;
			for (String row : BLOCKS.get(m.name())) {
				String[] p = row.split(";", 4);
				if (p[3].contains("pale_mulino")) {
					hub = new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
				}
			}
			for (int dz = -7; dz <= 7; dz++) {
				m.plan(hub[0] - 1, hub[2] + dz, c);
				for (int dy = -7; dy <= 7; dy++) {
					assertTrue(Math.hypot(dy, dz) > 7.4 || !c.solid(hub[1] + dy), m.name() + ": a sail hits " + c.get(hub[1] + dy));
				}
			}
		}
		Monument museum = named("museosale");
		assertEquals(1, count("museosale", "pale_mulino"), "the mill of the museum");
		assertTrue(count("museosale", "coppi_vecchi") > 250, "its roofs");
		for (int dz = -7; dz <= 7; dz++) {
			int[] hub = BLOCKS.get("museosale").stream().filter(r -> r.contains("pale_mulino")).findFirst().map(r -> r.split(";", 4))
					.map(p -> new int[] {Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])}).orElseThrow();
			museum.plan(hub[0] - 1, hub[2] + dz, c);
			for (int dy = -7; dy <= 7; dy++) {
				assertTrue(Math.hypot(dy, dz) > 7.4 || !c.solid(hub[1] + dy), "a sail hits the roof: " + c.get(hub[1] + dy));
			}
		}
	}

	/** The hundred and ten steps of the bell tower of Erice: from the door to the terrace one climbs half a block at a time. */
	@Test
	void theStairOfTheBellTowerGoesUpToTheTerrace() {
		Monument tower = named("torrefederico");
		Column c = new Column();
		int steps = 0, cx = tower.entrance()[0] - 4, cz = tower.entrance()[1];
		for (int dz = -2; dz <= 2; dz++) {
			for (int dx = -2; dx <= 2; dx++) {
				tower.plan(cx + dx, cz + dz, c);
				for (int y = 1; y < 32; y++) {
					if (c.solid(y) && c.get(y).contains("_scala") && c.get(y).contains("half=bottom")) {
						steps++;
						assertTrue(!c.solid(y + 1) && !c.solid(y + 2), "room over the step at " + dx + "," + y + "," + dz);
					}
				}
			}
		}
		assertTrue(steps >= 27 && steps <= 29, "steps of a block each, 28 metres up: " + steps);
	}

	/** Through the gates of Erice a street goes on: nothing in the way, as high as a lorry. */
	@Test
	void theGatesOfEriceAreOpen() {
		Column c = new Column();
		for (Monument m : monuments) {
			if (!(m instanceof PortaErice)) {
				continue;
			}
			int[] e = m.entrance();
			boolean turned = m.name().equals("portacastellammare");
			for (int k = -4; k <= 4; k++) {
				for (int s = -1; s <= 1; s++) {
					m.plan(e[0] + (turned ? s : k), e[1] + (turned ? k : s), c);
					assertTrue(!c.solid(1) && !c.solid(2) && !c.solid(3), m.name() + " is closed " + k + " blocks from its middle");
				}
			}
		}
	}
}
