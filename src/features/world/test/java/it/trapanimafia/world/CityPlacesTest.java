package it.trapanimafia.world;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CityPlacesTest {
	private static CityRepository.Loaded city;

	@BeforeAll
	static void load() throws Exception {
		CityData data;
		try (InputStream in = CityPlacesTest.class.getResourceAsStream("/data/trapani_mafia/city/trapani_city.tpcd")) {
			assertNotNull(in);
			data = CityDataIO.read(in);
		}
		city = new CityRepository.Loaded(data, new CityIndex(data));
	}

	@Test
	void namesAreMatchedForgivingly() {
		assertEquals("via dell ancora", CityPlaces.norm(" Via dell'Àncora "));
		assertEquals("Via Giovanbattista Fardella", CityPlaces.best(city, CityPlaces.names(city, "via"), "giovanbattista fardella"));
		assertEquals("Corso Vittorio Emanuele", CityPlaces.best(city, CityPlaces.names(city, "via"), "corso vittorio emanuele"));
		assertEquals("Piazza Vittorio Emanuele", CityPlaces.best(city, CityPlaces.names(city, "piazza"), "vittorio emanuele"));
	}

	@Test
	void aStreetWithAHouseNumberLeadsToThatDoor() {
		CityPlaces.Target t = CityPlaces.street(city, "Fardella, 159");
		assertNotNull(t);
		assertEquals("Via Giovanbattista Fardella 159", t.label());
		assertEquals("", t.note(), "the exact number exists");
		CityPlaces.Target far = CityPlaces.street(city, "via giovanbattista fardella 99999");
		assertNotNull(far);
		assertEquals("nearest", far.note(), "a number that does not exist: the nearest one");
		CityPlaces.Target corso = CityPlaces.street(city, "corso vittorio emanuele");
		int[] mid = city.streetMidpoint("Corso Vittorio Emanuele");
		assertTrue(Math.hypot(corso.x() - mid[0], corso.z() - mid[1]) < 400, "the Corso of Trapani");
	}

	@Test
	void squaresAndNeighbourhoodsAreFound() {
		CityPlaces.Target square = CityPlaces.square(city, "Piazza Vittorio Emanuele");
		assertNotNull(square);
		assertTrue(CityPlaces.names(city, "quartiere").size() >= 5, "neighbourhoods, hamlets and towns: " + CityPlaces.names(city, "quartiere"));
		String first = CityPlaces.names(city, "quartiere").getFirst();
		assertNotNull(CityPlaces.quarter(city, first));
		assertTrue(CityPlaces.suggest(city, "via", "fardel", 10).stream().anyMatch(n -> n.contains("Fardella")));
	}

	@Test
	void theHudDescribesStreetsAndMonuments() {
		int[] mid = city.streetMidpoint("Corso Vittorio Emanuele");
		CityPlaces.Here here = CityPlaces.describe(city, mid[0] + 0.5, mid[1] + 0.5);
		assertEquals("Corso Vittorio Emanuele", here.street());
		assertTrue(here.inComune(), "the Corso is in the comune of Trapani");
		int[] cathedral = CityLocator.landmarkCentroid(city, Landmark.CATTEDRALE_SAN_LORENZO);
		CityPlaces.Here inside = CityPlaces.describe(city, cathedral[0] + 0.5, cathedral[1] + 0.5);
		assertEquals("trapani_mafia.landmark.cattedrale_san_lorenzo", inside.kindKey());
		assertTrue(inside.levels() > 0 || inside.height() > 0, "the monument's size");
		// in the street in front of Via Giovanbattista Fardella 159, looking at the door: that building
		CityPlaces.Target door = CityPlaces.street(city, "Fardella 159");
		for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			if (CityLocator.buildingAt(city, door.x() + d[0], door.z() + d[1]) < 0) {
				CityPlaces.Here facing = CityPlaces.describe(city, door.x() + d[0] + 0.5, door.z() + d[1] + 0.5, -d[0], -d[1]);
				assertTrue(facing.kindKey() != null && !facing.kindKey().startsWith("trapani_mafia.area."), "the building in front: " + facing.kindKey());
				break;
			}
		}
	}

	@Test
	void everyKindOfPlaceHasANameInItalianAndEnglish() throws Exception {
		for (String locale : new String[]{"it_it", "en_us"}) {
			JsonObject lang;
			try (InputStream in = CityPlacesTest.class.getResourceAsStream("/assets/trapani_mafia/lang/" + locale + ".json")) {
				assertNotNull(in, locale);
				lang = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			}
			for (PoiKind k : PoiKind.values()) {
				assertTrue(lang.has("trapani_mafia.poi." + k.name().toLowerCase()), locale + " poi " + k);
			}
			for (BuildingKind k : BuildingKind.values()) {
				assertTrue(lang.has("trapani_mafia.buildingkind." + k.name().toLowerCase()), locale + " building " + k);
			}
			for (AreaKind k : AreaKind.values()) {
				assertTrue(lang.has("trapani_mafia.area." + k.name().toLowerCase()), locale + " area " + k);
			}
		}
	}
}
