package it.trapanimafia.justice;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where one is taken, and where one is tried, in the towns of the province (phase 12 [AE 10], [SO 13]). */
class PlacesTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void everyTownItsStationEveryDistrictItsCourt() {
		int near = 0;
		for (int[] at : new int[][] {{5547, 40773}, {-7673, 24208}, {24699, 22769}, {39744, 5202}, {-54599, 130303}, {32382, -500}}) {
			Poi station = Places.nearest(PoiKind.POLICE, at[0], at[1]);
			assertNotNull(station);
			near += Math.hypot(station.blockX() - at[0], station.blockZ() - at[1]) < 6_000 ? 1 : 0;
		}
		assertTrue(near >= 5, "the station is in the town, or in the next one: " + near);
		Poi marsala = Places.nearest(PoiKind.COURTHOUSE, 5547, 40773);
		assertEquals("marsala", Comuni.at(marsala.blockX(), marsala.blockZ()).id());
		assertEquals("Palazzo di Giustizia", Places.name(marsala));
		Poi trapani = Places.nearest(PoiKind.COURTHOUSE, 39744, 5202); // Alcamo
		assertEquals("trapani", Comuni.at(trapani.blockX(), trapani.blockZ()).id());
		assertEquals("Marsala", Places.pace(5547, 40773));
		assertEquals("Castelvetrano", Places.pace(23562, 38800));
		assertEquals("Trapani", Places.pace(0, 0));
	}
}
