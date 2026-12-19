package it.trapanimafia.civic;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AntiracketTest {
	private static Antiracket.Case open(int id) {
		return new Antiracket.Case(id, 1000L + id, "00000000-0000-0000-0000-00000000000" + (id % 10), "Via Torrearsa",
				"trapani_mafia.poi.bakery", 30, 30 + Antiracket.HEARING_AFTER, 1, List.of(), false, "");
	}

	@Test
	void supportCountsOncePerKeyAndTheOutcomeCloses() {
		Antiracket.Case c = open(1);
		assertTrue(c.open());
		Antiracket.Case s = c.supported("p:30:acquisto").supported("p:30:visita");
		assertEquals(3, s.support(), "the association plus a purchase and a visit");
		assertTrue(s.support() >= Antiracket.SUPPORT_NEEDED);
		Antiracket.Case done = s.closed("confermata", true);
		assertFalse(done.open());
		assertTrue(done.escorted());
	}

	@Test
	void theRegisterKeepsTheLastTwentyReportsAndNumbersThem() {
		Antiracket.Data d = Antiracket.Data.EMPTY;
		for (int i = 0; i < 25; i++) {
			d = d.with(open(d.next()));
		}
		assertEquals(20, d.cases().size());
		assertEquals(26, d.next());
		assertEquals(6, d.cases().getFirst().id(), "the oldest ones go");
		Antiracket.Data updated = d.with(d.cases().getLast().closed("ritirata", false));
		assertEquals(20, updated.cases().size(), "an update replaces the case");
		assertEquals("ritirata", updated.cases().getLast().outcome());
	}

	@Test
	void theRegisterIsSavedAndReadBack() {
		Antiracket.Data d = Antiracket.Data.EMPTY.with(open(1).supported("p:30:acquisto")).with(open(2).closed("confermata", true));
		var json = Antiracket.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		Antiracket.Data back = Antiracket.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(d, back);
	}

	@Test
	void whoStaysIsEscortedForACycle() {
		Antiracket.Case stays = open(2).closed("confermata", true);
		assertTrue(Scorta.escorted(stays, stays.hearing()));
		assertTrue(Scorta.escorted(stays, stays.hearing() + 10));
		assertFalse(Scorta.escorted(stays, stays.hearing() + it.trapanimafia.core.CityCalendar.CYCLE), "a cycle, then the escort ends");
		assertFalse(Scorta.escorted(stays.protectedUntil(99), stays.hearing()), "who left is not escorted at the shop");
		assertFalse(Scorta.escorted(open(3).closed("ritirata", false), 20), "a withdrawn report has no witness");
	}

	@Test
	void whoTestifiedLeavesOneTimeInThree() {
		int leave = 0;
		for (int id = 1; id <= 30; id++) {
			if (Protezione.needed(open(id))) {
				leave++;
			}
		}
		assertEquals(10, leave);
		Antiracket.Case away = open(4).closed("confermata", true).protectedUntil(40);
		Antiracket.Data d = Antiracket.Data.EMPTY.with(away).with(away.supported("p:31:visita"));
		var json = Antiracket.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		Antiracket.Data back = Antiracket.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
		assertEquals(40, back.cases().getFirst().protectedUntil(), "the day of the return is kept, also through changes of the case");
		assertEquals(Long.MIN_VALUE, open(5).protectedUntil(), "an old register without the field reads as nobody away");
	}
}
