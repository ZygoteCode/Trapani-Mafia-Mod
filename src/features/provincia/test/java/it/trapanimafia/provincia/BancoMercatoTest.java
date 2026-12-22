package it.trapanimafia.provincia;

import it.trapanimafia.economy.shop.ShopCatalog;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What things are worth at the markets of the towns (phase 20 [PV-24]). */
class BancoMercatoTest {
	@Test
	void whatComesFromFarIsWorthMore() {
		String capers = "trapani_mafia:capperi", oil = "trapani_mafia:olio_nuovo";
		long worth = ShopCatalog.valore(capers);
		assertTrue(BancoMercato.prezzo(capers, "salemi", 0) > worth * 1.5, "the capers of the island at Salemi");
		assertTrue(BancoMercato.prezzo(oil, "partanna", 0) < ShopCatalog.valore(oil), "nobody pays for oil where they make it");
		assertTrue(BancoMercato.prezzo(oil, "erice", 0) > BancoMercato.prezzo(oil, "partanna", 0));
		assertEquals(0, BancoMercato.prezzo("minecraft:diamond", "salemi", 0));
		// the hundredth is worth less than the first, but never nothing
		assertTrue(BancoMercato.prezzo(capers, "salemi", 60) < BancoMercato.prezzo(capers, "salemi", 0) * 0.6);
		assertTrue(BancoMercato.prezzo(capers, "salemi", 500) > worth * 0.8);
	}

	@Test
	void aMorningPaysTheMorning() {
		for (String town : new String[] {"salemi", "marsala", "erice", "san_vito_lo_capo"}) {
			var goods = BancoMercato.conviene(town, 3);
			assertEquals(3, goods.size());
			long gain = 0;
			for (String item : goods) {
				assertFalse(ShopCatalog.tipici(town).stream().anyMatch(o -> o.itemId().equals(item)));
				for (int n = 0; n < 16; n++) {
					gain += BancoMercato.prezzo(item, town, n) - ShopCatalog.valore(item);
				}
			}
			System.out.println("  " + town + ": " + goods + ", guadagno " + gain / 100.0 + " euro meno il posto");
			assertTrue(gain > BancoMercato.POSTO && gain < 30_000, town + " " + gain);
		}
	}
}
