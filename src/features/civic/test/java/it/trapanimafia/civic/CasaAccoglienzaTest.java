package it.trapanimafia.civic;

import it.trapanimafia.civic.CasaAccoglienza.Casa;
import it.trapanimafia.core.ModLang;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The home given back (phase 21 [CI-44]). */
class CasaAccoglienzaTest {
	@Test
	void theTownChoosesThenItIsFurnishedThenItIsLivedIn() {
		Casa c = Casa.NIENTE;
		assertEquals(0, c.passa(CasaAccoglienza.COMINCIA - 1).fase());
		c = c.passa(CasaAccoglienza.COMINCIA);
		assertEquals(1, c.fase());
		Casa asked = new Casa(1, c.dal(), 0, 0, Map.of("a", 2, "b", 2, "c", 1));
		assertEquals(1, asked.passa(c.dal() + 1).fase(), "there are some days to answer");
		Casa works = asked.passa(c.dal() + CasaAccoglienza.RISPOSTE);
		assertEquals(2, works.fase());
		assertEquals(2, works.che(), "what most have asked for");
		assertEquals(0, new Casa(1, 20, 0, 0, Map.of()).passa(40).che(), "nobody has answered: a family");
		assertEquals(2, works.passa(works.dal() + 3).fase());
		assertEquals(3, new Casa(2, 30, 2, CasaAccoglienza.SCATOLE, Map.of()).passa(31).fase());
		assertEquals(3, works.passa(works.dal() + CasaAccoglienza.ENTRO).fase(), "it opens even if nobody of the players has come");
	}

	@Test
	void everythingIsWritten() {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			for (int k = 0; k < 3; k++) {
				for (String key : new String[] {"scelta." + k, "sms.scelta." + k, "sms.aperta." + k, "vive." + k + ".0", "vive." + k + ".1"}) {
					assertNotEquals("trapani_mafia.casa_accoglienza." + key, ModLang.text(language, "trapani_mafia.casa_accoglienza." + key));
				}
			}
			for (int k = 0; k < 5; k++) {
				assertNotEquals("trapani_mafia.casa_accoglienza.scatola." + k, ModLang.text(language, "trapani_mafia.casa_accoglienza.scatola." + k));
			}
		}
	}
}
