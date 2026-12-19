package it.trapanimafia.economy.shop;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** No fresh fish at the fishmonger on the days the boats stay ashore; fish on the other days. */
class FilieraTest {
	@Test
	void freshFishOnlyWhenTheBoatsGoOut() {
		int ashore = 0, out = 0;
		for (long day = 0; day < 56; day++) {
			long fish = ShopCatalog.offers(PoiKind.FISHMONGER, 7L, day).stream()
					.filter(o -> ShopCatalog.FRESH_FISH.contains(o.itemId())).mapToLong(ShopCatalog.Offer::dailyStock).sum();
			if (ShopCatalog.noCatch(day)) {
				assertEquals(0, fish, "day " + day + ": the boats stayed ashore");
				ashore++;
			} else {
				assertTrue(fish > 0, "day " + day + ": fresh fish");
				out++;
			}
		}
		assertTrue(out > ashore, "the boats go out most days: " + out + " / " + ashore);
	}
}
