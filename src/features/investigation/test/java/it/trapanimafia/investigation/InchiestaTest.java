package it.trapanimafia.investigation;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The inquiry in instalments: nothing to print without the record and two confirmations; the lawsuit makes the next one wait. */
class InchiestaTest {
	@Test
	void twoConfirmationsAndTheRecord() {
		Inchiesta.Data d = new Inchiesta.Data(1, 0, false, List.of(), Long.MIN_VALUE, Long.MIN_VALUE, false, false);
		assertTrue(d.active());
		assertFalse(d.ready());
		d = d.confirmedBy("a").confirmedBy("a");
		assertEquals(1, d.sources().size(), "the same source counts once");
		d = d.confirmedBy("b");
		assertFalse(d.ready(), "two confirmations, but no record yet");
		d = d.withRecord();
		assertTrue(d.ready());
		Inchiesta.Data printed = d.printed(30);
		assertEquals(1, printed.out());
		assertFalse(printed.ready(), "the next instalment starts from nothing");
	}

	@Test
	void theLawsuitMakesTheNextWait() {
		Inchiesta.Data d = new Inchiesta.Data(0, 2, true, List.of("a", "b"), 30, Long.MIN_VALUE, false, false).sued(36);
		assertTrue(d.waiting(31));
		assertFalse(d.waiting(36));
		assertTrue(d.defended(33).lawyer());
	}

	@Test
	void threeInstalmentsAndItIsOver() {
		Inchiesta.Data d = new Inchiesta.Data(2, 3, false, List.of(), 40, Long.MIN_VALUE, false, false);
		assertFalse(d.active());
		assertEquals(Inchiesta.INSTALMENTS, Inchiesta.SOURCES.size(), "who confirms, for each instalment");
	}

	@Test
	void sourcesConfirmWhenTheyTrust() {
		assertTrue(Inchiesta.confirms(20, 0));
		assertTrue(Inchiesta.confirms(0, 10));
		assertFalse(Inchiesta.confirms(19, 9));
	}

	@Test
	void theFileIsKept() {
		Inchiesta.Data d = new Inchiesta.Data(3, 1, true, List.of("x"), 12, 18, true, true);
		var json = Inchiesta.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Inchiesta.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}
}
