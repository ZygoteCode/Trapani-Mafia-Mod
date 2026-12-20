package it.trapanimafia.usi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Personal goals that come true: each dream knows what it needs, and those in the player's hands have their lines in the three languages. */
class SogniTest {
	@Test
	void eachDreamKnowsWhatItNeeds() {
		int inHands = 0;
		for (int dream = 0; dream < it.trapanimafia.dialogue.Sogni.DREAMS; dream++) {
			Sogni.Serve s = Sogni.serve(dream);
			if (s != Sogni.Serve.NESSUNO) {
				inHands++;
				for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
					String done = it.trapanimafia.core.ModLang.text(lang, "trapani_mafia.sogni.fatto." + dream);
					assertTrue(!done.startsWith("trapani_mafia."), "no line for the dream " + dream + " in " + lang);
				}
			}
		}
		assertEquals(7, inHands, "seven dreams are in the player's hands");
		assertEquals(Sogni.Serve.SOLDI, Sogni.serve(0));
		assertEquals(Sogni.Serve.CITTA, Sogni.serve(6));
		assertEquals(Sogni.Serve.NESSUNO, Sogni.serve(2), "the Granata in serie B is in nobody's hands");
	}
}
