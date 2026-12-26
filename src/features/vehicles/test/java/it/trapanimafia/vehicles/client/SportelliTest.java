package it.trapanimafia.vehicles.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The doors of the vehicles (phase 15): they open for who gets in and out, on their side, and shut again; the bodies have them, hinged where they are cut. */
class SportelliTest {
	private static final Path MESH = Path.of("src/features/vehicles/client/resources/assets/trapani_mafia/meshes");

	@Test
	void theyOpenAndShut() {
		Sportelli s = new Sportelli();
		s.avanza(100, List.of(7), false);
		assertEquals(0, s.quanto(true, 1), "who was already in when one came near opens nothing");
		for (int t = 101; t < 120; t++) {
			s.avanza(t, List.of(7), false);
		}
		s.avanza(120, List.of(7, 9), false); // somebody sits on the right
		s.avanza(121, List.of(7, 9), false);
		assertTrue(s.quanto(false, 1) > 0 && s.quanto(true, 1) == 0, "the right one only");
		int shut = 0, wide = 0;
		for (int t = 122; t < 160; t++) {
			shut += s.avanza(t, List.of(7, 9), false);
			wide += s.quanto(false, 1) > 0.99 ? 1 : 0;
		}
		assertTrue(wide >= 6, "wide open for a moment: " + wide);
		assertEquals(1, shut, "and shut once");
		s.avanza(160, List.of(9), false); // the driver gets out: the left one, though who stays moves up a seat
		s.avanza(161, List.of(9), false);
		assertTrue(s.quanto(true, 1) > 0 && s.quanto(false, 1) == 0);
		s.avanza(400, List.of(3, 4, 5), false);
		assertEquals(0, s.quanto(true, 1), "out of sight for a while: nothing is known");
	}

	@Test
	void theBusOpensOnTheRight() {
		Sportelli s = new Sportelli();
		s.avanza(1, List.of(), true);
		s.avanza(2, List.of(5), true);
		int open = 0;
		for (int t = 3; t < 60; t++) {
			s.avanza(t, List.of(5), true);
			open += s.quanto(false, 1) > 0.5 ? 1 : 0;
			assertEquals(0, s.quanto(true, 1));
		}
		assertTrue(open > 25, "long enough for who is behind: " + open);
	}

	@Test
	void theBodiesHaveThem() throws Exception {
		for (String name : new String[] {"utilitaria", "motocarro", "fuoristrada", "autocarro", "cisterna", "pianale", "autopompa", "autoscala", "autobottepompa", "autogru", "carro_soccorso", "mezzo_aeroportuale", "furgone_vvf", "fuoristrada_vvf", "ambulanza", "automedica"}) {
			Map<String, JsonObject> bones = ossa(name);
			for (String door : new String[] {"sportello_sx", "sportello_dx", "vetri_sportello_sx", "vetri_sportello_dx"}) {
				assertTrue(bones.containsKey(door) && !bones.get(door).getAsJsonArray("facce").isEmpty(), name + " has no " + door);
				double x = bones.get(door).getAsJsonArray("posto").get(0).getAsDouble();
				assertTrue(door.endsWith("sx") ? x > 0 : x < 0, name + ": the left door on the left"); // the game has x the other way round
			}
		}
		for (String[] bus : new String[][] {{"autobus", "anta_a_0", "anta_a_1", "anta_b_2"}, {"minibus", "anta_a_0", "anta_b_1"}, {"corriera", "anta_a_0"}}) {
			Map<String, JsonObject> bones = ossa(bus[0]);
			for (int k = 1; k < bus.length; k++) {
				assertTrue(bones.containsKey(bus[k]) && bones.containsKey("vetri_" + bus[k]), bus[0] + " has no " + bus[k]);
			}
		}
	}

	private static Map<String, JsonObject> ossa(String name) throws Exception {
		Map<String, JsonObject> out = new HashMap<>();
		for (JsonElement e : JsonParser.parseString(Files.readString(MESH.resolve(name + ".json"))).getAsJsonObject().getAsJsonArray("ossa")) {
			out.put(e.getAsJsonObject().get("nome").getAsString(), e.getAsJsonObject());
		}
		return out;
	}
}
