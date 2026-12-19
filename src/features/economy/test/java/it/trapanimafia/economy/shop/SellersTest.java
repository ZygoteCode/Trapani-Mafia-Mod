package it.trapanimafia.economy.shop;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where things are sold, for the shopping list of the recipes. */
class SellersTest {
	@Test
	void semolaAtTheShops() {
		assertTrue(!ShopCatalog.sellersOf("trapani_mafia:semola").isEmpty(), "somewhere sells semola");
		assertTrue(ShopCatalog.sellersOf("trapani_mafia:basilico").contains(PoiKind.GREENGROCER), "basil at the greengrocer");
		assertTrue(ShopCatalog.sellersOf("trapani_mafia:nothing_like_this").isEmpty());
	}
}
