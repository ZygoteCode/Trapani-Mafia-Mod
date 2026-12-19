package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The mod's own translation tables, read from the merged lang files of the build. */
class ModLangTest {
	@Test
	void formatsLikeMinecraft() {
		assertEquals("a e b", ModLang.format("%s e %s", "a", "b"));
		assertEquals("b a", ModLang.format("%2$s %1$s", "a", "b"));
		assertEquals("30% di 7", ModLang.format("30%% di %s", 7));
		assertEquals("manca: ", ModLang.format("manca: %s"), "a missing argument leaves an empty string");
		assertEquals("%d resta", ModLang.format("%d resta", 1), "an unknown conversion stays as written");
		assertEquals("Ccà a ", ModLang.format("Ccà a %s", (Object) null), "a null argument leaves an empty string");
	}

	@Test
	void mapsClientLanguagesToTheModsLanguages() {
		assertEquals(ModLang.SICILIAN, ModLang.code("scn_it"));
		assertEquals(ModLang.ITALIAN, ModLang.code("it_it"));
		assertEquals(ModLang.ENGLISH, ModLang.code("en_us"));
		assertEquals(ModLang.ENGLISH, ModLang.code("en_gb"));
		assertEquals(ModLang.ENGLISH, ModLang.code("de_de"), "the mod has no German: Minecraft shows English for its keys");
		assertEquals(ModLang.ENGLISH, ModLang.code((String) null));
	}

	@Test
	void readsTheThreeTables() {
		assertEquals("Missaggi", ModLang.raw(ModLang.SICILIAN, "trapani_mafia.phone.app.messages"));
		assertEquals("Messaggi", ModLang.raw(ModLang.ITALIAN, "trapani_mafia.phone.app.messages"));
		assertNotEquals(ModLang.raw(ModLang.ITALIAN, "trapani_mafia.phone.app.messages"), ModLang.raw(ModLang.ENGLISH, "trapani_mafia.phone.app.messages"));
		assertEquals(null, ModLang.raw(ModLang.ITALIAN, "trapani_mafia.no.such.key"));
		assertTrue(ModLang.known("trapani_mafia.phone.app.news"));
		assertFalse(ModLang.known("gui.done"), "Minecraft's own keys are not the mod's");
	}

	@Test
	void keysKeptInItalianStayItalianInSicilian() {
		// the build gives the Sicilian table every Italian key; Memoria and legal formulas are not translated on purpose
		for (String key : new String[]{"trapani_mafia.memoria.intro", "trapani_mafia.justice.hearing.question", "trapani_mafia.crime.estorsione",
				"trapani_mafia.taxi.driver.where"}) {
			assertEquals(ModLang.raw(ModLang.ITALIAN, key), ModLang.raw(ModLang.SICILIAN, key), key);
			assertFalse(ModLang.sicilianDiffers(key), key);
		}
		assertTrue(ModLang.sicilianDiffers("trapani_mafia.phone.app.news"));
	}

	@Test
	void writesAKeyWithArgumentsInEachLanguage() {
		String it = ModLang.text(ModLang.ITALIAN, "trapani_mafia.sms.case.press", "Via Fardella");
		String scn = ModLang.text(ModLang.SICILIAN, "trapani_mafia.sms.case.press", "Via Fardella");
		assertTrue(it.startsWith("C'è una storia da seguire: Via Fardella."), it);
		assertTrue(scn.startsWith("C'è na storia di siquitari: Via Fardella."), scn);
		assertEquals("trapani_mafia.no.such.key", ModLang.text(ModLang.SICILIAN, "trapani_mafia.no.such.key"));
	}
}
