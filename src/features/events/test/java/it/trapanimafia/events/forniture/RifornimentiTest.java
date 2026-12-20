package it.trapanimafia.events.forniture;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The morning supplies of phase 19 [UL-12]: who brings what, on which days and at which hour, and what an unsigned note costs. */
class RifornimentiTest {
	@Test
	void everyShopThatSellsWhatItDoesNotMakeIsSupplied() {
		for (PoiKind k : new PoiKind[] {PoiKind.BAR, PoiKind.GREENGROCER, PoiKind.FISHMONGER, PoiKind.BUTCHER, PoiKind.SUPERMARKET, PoiKind.NEWSAGENT, PoiKind.TOBACCO}) {
			assertNotNull(Rifornimenti.of(k), k.name());
		}
		assertNull(Rifornimenti.of(PoiKind.BAKERY), "the baker bakes");
		assertNull(Rifornimenti.of(PoiKind.PASTRY), "the pastry shop makes its own");
		for (PoiKind k : PoiKind.values()) {
			Rifornimenti.Fornitura f = Rifornimenti.of(k);
			if (f != null) {
				assertTrue(f.from() >= 5 && f.to() <= 10 && f.from() < f.to(), "in the morning: " + k);
				assertTrue(f.days() != 0, "on some day: " + k);
			}
		}
	}

	@Test
	void theDaysAndTheHours() {
		assertTrue(Rifornimenti.now(PoiKind.GREENGROCER, 0, 7.5), "the fruit at seven");
		assertFalse(Rifornimenti.now(PoiKind.GREENGROCER, 0, 9), "not later");
		assertFalse(Rifornimenti.now(PoiKind.GREENGROCER, 6, 7.5), "not on Sunday");
		assertTrue(Rifornimenti.now(PoiKind.BUTCHER, 1, 7.5) && Rifornimenti.now(PoiKind.BUTCHER, 4, 7.5), "the meat on Tuesday and Friday");
		assertFalse(Rifornimenti.now(PoiKind.BUTCHER, 2, 7.5));
		assertTrue(Rifornimenti.now(PoiKind.NEWSAGENT, 6, 6), "the newspapers on Sunday too");
		assertTrue(Rifornimenti.now(PoiKind.TOBACCO, 3, 9.5) && !Rifornimenti.now(PoiKind.TOBACCO, 2, 9.5), "the tobacconist on Thursday");
		assertTrue(Rifornimenti.tolerated(9) && !Rifornimenti.tolerated(9.6), "the vigili close an eye until half past nine");
	}

	@Test
	void anUnsignedNote() {
		assertEquals(1.0, Rifornimenti.share(true, true));
		assertEquals(0.5, Rifornimenti.share(true, false), "the fresh goods lose half");
		assertTrue(Rifornimenti.share(false, false) > Rifornimenti.share(true, false) && Rifornimenti.share(false, false) < 1);
	}
}
