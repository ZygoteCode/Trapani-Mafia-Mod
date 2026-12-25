package it.trapanimafia.events.porto;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The load taken to the island (phase 19 [UL-42]): every island has a shop for every load, that one can walk to from its quay. */
class ConsegnaIsolaTest {
	@Test
	void everyIslandHasAShop() throws Exception {
		GameBlocks.containers();
		for (String island : TurnoCamion.ISOLE) {
			Fermate.Fermata quay = Fermate.of(island.toLowerCase(Locale.ROOT), Fermate.Mezzo.NAVE);
			assertNotNull(quay, island);
			CityRepository.Loaded data = CityRepository.at(quay.x(), quay.z());
			for (String load : TurnoCamion.CARICHI) {
				Poi shop = ConsegnaIsola.negozio(island, load);
				assertNotNull(shop, load + " for " + island);
				int[] door = CityLocator.porta(data, shop.blockX(), shop.blockZ());
				double d = Math.hypot(door[0] - quay.x(), door[1] - quay.z());
				System.out.println("isola: " + island + " " + load + " -> " + shop.kind() + " " + data.data().string(shop.name()) + " a " + Math.round(d) + " blocchi");
				assertTrue(d < 1_650 && CityTerrain.land(data, door[0], door[1]), island + ", " + load + ": " + d);
			}
		}
	}
}
