package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The bar of the seasons, the sweets of the calendar, the hours of the street food (phase 11 [5, 17]). */
class ShopCatalogTest {
	private static boolean has(List<ShopCatalog.Offer> offers, String item) {
		return offers.stream().anyMatch(o -> o.itemId().equals("trapani_mafia:" + item));
	}

	@Test
	void summerAndWinterAtTheBar() {
		long summer = CityCalendar.CYCLE + 15, winter = CityCalendar.CYCLE + 26, spring = CityCalendar.CYCLE + 8;
		assertTrue(has(ShopCatalog.offers(PoiKind.BAR, 1, summer), "brioche"));
		assertFalse(has(ShopCatalog.offers(PoiKind.BAR, 1, summer), "cornetto"));
		assertTrue(has(ShopCatalog.offers(PoiKind.BAR, 1, winter), "cornetto"));
		assertFalse(has(ShopCatalog.offers(PoiKind.BAR, 1, spring), "brioche"));
		assertTrue(has(ShopCatalog.offers(PoiKind.PASTRY, 1, CityCalendar.CYCLE + CityCalendar.MORTI_DAY), "pupo_zucchero"));
		assertTrue(has(ShopCatalog.offers(PoiKind.PASTRY, 1, CityCalendar.CYCLE + CityCalendar.MORTI_DAY - 1), "frutta_martorana"));
		assertFalse(has(ShopCatalog.offers(PoiKind.PASTRY, 1, spring), "pupo_zucchero"));
		assertTrue(has(ShopCatalog.offers(PoiKind.PASTRY, 1, winter), "buccellato"));
		assertTrue(ShopCatalog.offers(PoiKind.POLICE, 1, summer).isEmpty(), "no catalogue, no seasons");
	}

	@Test
	void theScursuneraIsToBeFound() {
		int found = 0;
		for (long ref = 1; ref <= 900; ref++) {
			found += ShopCatalog.scursunera(ref * 7919) ? 1 : 0;
		}
		assertTrue(found > 60 && found < 140, "about one bar in nine: " + found);
	}

	@Test
	void theStreetFoodHasItsHours() {
		assertTrue(ShopCatalog.servedAt("trapani_mafia:brioche", 7.5));
		assertFalse(ShopCatalog.servedAt("trapani_mafia:brioche", 17));
		assertFalse(ShopCatalog.servedAt("trapani_mafia:arancina", 8));
		assertTrue(ShopCatalog.servedAt("trapani_mafia:arancina", 12.5));
		assertFalse(ShopCatalog.servedAt("trapani_mafia:rianata", 12));
		assertTrue(ShopCatalog.servedAt("trapani_mafia:rianata", 19));
		assertTrue(ShopCatalog.servedAt("trapani_mafia:caffe", 3));
	}

	/** The street food of phase 16: the cuoppo of panelle at the friggitorie from late morning, the caldo freddo at the ice-cream shops in summer only. */
	@org.junit.jupiter.api.Test
	void streetFood() {
		org.junit.jupiter.api.Assertions.assertTrue(ShopCatalog.offers(it.trapanimafia.world.city.CityEnums.PoiKind.FAST_FOOD).stream().anyMatch(o -> o.itemId().equals("trapani_mafia:cuoppu_panelle")));
		org.junit.jupiter.api.Assertions.assertFalse(ShopCatalog.servedAt("trapani_mafia:cuoppu_panelle", 9));
		org.junit.jupiter.api.Assertions.assertTrue(ShopCatalog.servedAt("trapani_mafia:cuoppu_panelle", 12));
		boolean summer = false, winter = false;
		for (long day = 0; day < 28; day++) {
			boolean has = ShopCatalog.offers(it.trapanimafia.world.city.CityEnums.PoiKind.ICE_CREAM, 7L, day).stream().anyMatch(o -> o.itemId().equals("trapani_mafia:caldo_freddo"));
			org.junit.jupiter.api.Assertions.assertEquals(it.trapanimafia.core.DailyEvents.summer(day), has, "day " + day);
			summer |= has;
			winter |= !has;
		}
		org.junit.jupiter.api.Assertions.assertTrue(summer && winter);
	}
}
