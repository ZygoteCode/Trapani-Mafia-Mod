package it.trapanimafia.economy.shop;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The chain of the bread: out of the oven at five, at the grocers at eight, bought by the town in the morning, half on Sunday, the muddica of yesterday. */
class FornoTest {
	private static final String BREAD = "minecraft:bread";

	private static long weekday(int wd) {
		for (long day = 1; ; day++) {
			if (CityCalendar.weekday(day) == wd && !CityCalendar.holiday(day)) {
				return day;
			}
		}
	}

	private static int bread(PoiKind kind, long day) {
		return ShopCatalog.offers(kind, 7L, day).stream().filter(o -> o.itemId().equals(BREAD)).mapToInt(ShopCatalog.Offer::dailyStock).sum();
	}

	@Test
	void theBreadComesOutOfTheOvenAndRunsOut() {
		int daily = bread(PoiKind.BAKERY, weekday(1));
		assertEquals(0, ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 4), "still kneading at four");
		int dawn = ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 5.5), morning = ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 9),
				noon = ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 13), evening = ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 20);
		assertEquals(daily, dawn, "all of it, hot, at dawn");
		assertTrue(dawn > morning && morning > noon && noon > evening, dawn + " > " + morning + " > " + noon + " > " + evening);
		assertTrue(evening > 0 && evening <= daily / 5, "a few loaves for who comes late: " + evening);
	}

	@Test
	void theGrocersHaveItWhenTheRoundHasCome() {
		int daily = bread(PoiKind.SUPERMARKET, weekday(2));
		assertEquals(0, ShopCatalog.available(PoiKind.SUPERMARKET, BREAD, daily, daily, 7.5), "the basket is on the way");
		assertTrue(ShopCatalog.available(PoiKind.SUPERMARKET, BREAD, daily, daily, 8.5) > 0, "here from eight");
		assertTrue(ShopCatalog.available(PoiKind.CONVENIENCE, BREAD, daily, daily, 8.5) > 0);
	}

	@Test
	void whatThePlayersBuyComesOffWhatIsLeft() {
		int daily = 40;
		assertEquals(ShopCatalog.available(PoiKind.BAKERY, BREAD, daily, daily, 10) - 5, ShopCatalog.available(PoiKind.BAKERY, BREAD, daily - 5, daily, 10));
		assertEquals(0, ShopCatalog.available(PoiKind.BAKERY, BREAD, 2, daily, 15), "two left, and the town took them");
	}

	@Test
	void otherThingsAndStallsAreAsTheyWere() {
		assertEquals(7, ShopCatalog.available(PoiKind.BAKERY, "trapani_mafia:rianata", 7, 16, 4));
		assertEquals(9, ShopCatalog.available(null, BREAD, 9, 40, 4), "a stall has its own bread");
		assertEquals(9, ShopCatalog.available(PoiKind.DELI, BREAD, 9, 40, 4));
	}

	@Test
	void halfOnSundayAndTheMuddicaOfYesterday() {
		long sunday = weekday(6), monday = sunday + 1, tuesday = sunday + 2;
		int weekdayBread = bread(PoiKind.BAKERY, tuesday);
		assertEquals((weekdayBread + 1) / 2, bread(PoiKind.BAKERY, sunday), "the ovens bake half on Sunday");
		assertEquals((bread(PoiKind.SUPERMARKET, tuesday) + 1) / 2, bread(PoiKind.SUPERMARKET, sunday));
		int muddicaTuesday = muddica(tuesday), muddicaMonday = muddica(monday);
		assertTrue(muddicaTuesday > 0, "yesterday's bread, toasted");
		assertTrue(muddicaMonday < muddicaTuesday, "after half a Sunday, less muddica: " + muddicaMonday + " / " + muddicaTuesday);
		assertTrue(ShopCatalog.sellersOf(Forno.MUDDICA).contains(PoiKind.BAKERY) && ShopCatalog.sellersOf(Forno.MUDDICA).contains(PoiKind.DELI));
	}

	private static int muddica(long day) {
		return ShopCatalog.offers(PoiKind.BAKERY, 7L, day).stream().filter(o -> o.itemId().equals(Forno.MUDDICA)).mapToInt(ShopCatalog.Offer::dailyStock).sum();
	}
}
