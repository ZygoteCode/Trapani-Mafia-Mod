package it.trapanimafia.economy.shop;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Honest souvenirs (phase 16 [NC-98]): the crafts and the salt of Trapani, never the mafia as a thing to take home. */
class SouvenirTest {
	@Test
	void honestSouvenirs() {
		List<ShopCatalog.Offer> gifts = ShopCatalog.offers(PoiKind.GIFT, 0L, 0L);
		assertTrue(gifts.size() >= 4, "a shop of souvenirs: " + gifts);
		for (ShopCatalog.Offer o : gifts) {
			// the path of the id: the namespace of the mod is not what the souvenir is
			String id = o.itemId().substring(o.itemId().indexOf(':') + 1).toLowerCase(Locale.ROOT);
			for (String never : new String[] {"mafia", "padrino", "boss", "lupara", "pizzino", "coppola"}) {
				assertFalse(id.contains(never), "a souvenir that sells the mafia: " + id);
			}
		}
		assertTrue(gifts.stream().anyMatch(o -> o.itemId().endsWith("ciondolo_corallo")), "the coral of Trapani");
	}
}
