package it.trapanimafia.civic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The white list and the fortnightly report of the DIA. */
class WhiteListDiaTest {
	@Test
	void onlyCleanFirmsEnterTheList() {
		assertTrue(WhiteList.admitted("", 0));
		assertFalse(WhiteList.admitted("coppola_storta", 0), "a member of an organisation");
		assertFalse(WhiteList.admitted("", 1), "a conviction");
	}

	@Test
	void theReportComesEveryFourteenDays() {
		int due = 0;
		for (long day = 0; day < 56; day++) {
			due += RelazioneDia.due(day) ? 1 : 0;
		}
		assertEquals(4, due);
		assertTrue(RelazioneDia.due(6) && RelazioneDia.due(20) && !RelazioneDia.due(7));
	}
}
