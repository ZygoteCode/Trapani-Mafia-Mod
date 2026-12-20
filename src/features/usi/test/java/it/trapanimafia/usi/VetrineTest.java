package it.trapanimafia.usi;

import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.gen.interior.Trade;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The windows of the shops show what the economy sells, all of it, and no more than there is. */
class VetrineTest {
	/** The world comes before the economy and has a list of its own: the two must say the same. */
	@Test
	void theWorldKnowsWhoSells() {
		for (PoiKind kind : PoiKind.values()) {
			assertEquals(ShopCatalog.sells(kind), Trade.sells(kind), kind.name());
		}
	}

	@Test
	void theShelvesEmptyWithTheStock() {
		assertEquals(3, Scaffale.shown(30, 30));
		assertEquals(3, Scaffale.shown(21, 30));
		assertEquals(2, Scaffale.shown(15, 30));
		assertEquals(1, Scaffale.shown(1, 30));
		assertEquals(0, Scaffale.shown(0, 30));
		assertEquals(3, Scaffale.shown(2, 2), "a dealer has two cars, and shows them");
	}

	/** A front with enough windows shows everything on the list. */
	@Test
	void everythingIsInTheWindows() {
		for (PoiKind kind : PoiKind.values()) {
			int n = ShopCatalog.offers(kind).size();
			Set<Integer> seen = new HashSet<>();
			for (int place = 0; n > 0 && place < (n + 1) / 2; place++) {
				seen.add(Scaffale.thing(place, 0, n));
				seen.add(Scaffale.thing(place, 1, n));
			}
			assertEquals(n, seen.size(), kind.name());
		}
	}

	@Test
	void aNewDayFillsThemAgain() {
		List<ShopCatalog.Offer> offers = ShopCatalog.offers(PoiKind.PASTRY);
		ShopStock stock = new ShopStock();
		assertArrayEquals(offers.stream().mapToInt(ShopCatalog.Offer::dailyStock).toArray(), Vetrine.left(offers, stock.peek(7), 3), "nobody has bought yet");
		ShopStock.Shop shop = stock.open(7, offers, 3);
		shop.stock.put(offers.getFirst().itemId(), 0);
		assertEquals(0, Vetrine.left(offers, shop, 3)[0]);
		assertTrue(Vetrine.left(offers, shop, 4)[0] > 0, "the morning after they are full");
	}

	@Test
	void theShopkeepersCardIsCleanAndShort() {
		assertEquals("Pane caldo alle sette", Vetrine.clean("  Pane   caldo\talle sette "), "one space between words");
		assertEquals("Chiuso per lutto", Vetrine.clean("§cChiuso §lper lutto"), "no colours");
		assertEquals("", Vetrine.clean(null));
		assertEquals("", Vetrine.clean("   "), "an empty card takes it away");
		String long_ = Vetrine.clean("Si accettano buoni pasto e si fa credito agli amici del quartiere tutti i giorni");
		assertTrue(long_.length() <= Merce.CAPTION, long_);
		assertTrue(long_.startsWith("Si accettano buoni pasto"));
	}
}
