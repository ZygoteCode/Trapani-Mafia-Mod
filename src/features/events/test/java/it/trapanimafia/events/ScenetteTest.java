package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every line of every scene has its words. */
class ScenetteTest {
	@Test
	void everyLineWritten() throws Exception {
		String it = Files.readString(Path.of("src", "features", "events", "main", "lang", "it_it.json"), StandardCharsets.UTF_8);
		for (int s = 0; s < Scenette.SCENES; s++) {
			for (int l = 0; l < Scenette.LINES; l++) {
				assertTrue(it.contains("\"trapani_mafia.scenette." + s + "." + l + "\""), "scene " + s + " line " + l);
			}
		}
	}

	/** The scenes for three voices: six lines in the three languages, everybody speaks, nobody twice in a row. */
	@Test
	void threeVoices() throws Exception {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			String text = Files.readString(Path.of("src", "features", "events", "main", "lang", lang + ".json"), StandardCharsets.UTF_8);
			for (int s = 0; s < Scenette.VOICES.length; s++) {
				for (int l = 0; l < Scenette.TRIO_LINES; l++) {
					assertTrue(text.contains("\"trapani_mafia.scenette3." + s + "." + l + "\""), lang + ": scene " + s + " line " + l);
				}
			}
		}
		for (int s = 0; s < Scenette.VOICES.length; s++) {
			String v = Scenette.VOICES[s];
			assertEquals(Scenette.TRIO_LINES, v.length());
			assertTrue(v.contains("A") && v.contains("B") && v.contains("C"), "everybody speaks: " + v);
			assertEquals('A', Scenette.voice(s, 0), "who started it speaks first");
			for (int l = 1; l < v.length(); l++) {
				assertNotEquals(v.charAt(l - 1), v.charAt(l), "nobody twice in a row: " + v);
			}
		}
	}

	/** The scenes of the moment: four lines in the three languages, each one when it fits, never by being a man or a woman. */
	@Test
	void scenesOfTheMoment() throws Exception {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			String text = Files.readString(Path.of("src", "features", "events", "main", "lang", lang + ".json"), StandardCharsets.UTF_8);
			for (String name : Scenette.SITUAZIONI) {
				for (int l = 0; l < Scenette.LINES; l++) {
					assertTrue(text.contains("\"trapani_mafia.scenette." + name + "." + l + "\""), lang + ": " + name + " line " + l);
				}
			}
		}
		it.trapanimafia.residents.model.Census census = it.trapanimafia.residents.gen.CensusGenerator.generate(it.trapanimafia.world.CityRepository.get().data(),
				it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 1500);
		it.trapanimafia.residents.model.Resident old = null, older = null, young = null, younger = null;
		for (it.trapanimafia.residents.model.Resident r : census.residents()) {
			int age = r.identity().age();
			if (age >= 70 && old == null) {
				old = r;
			} else if (age >= 70 && older == null) {
				older = r;
			} else if (age >= 17 && age <= 23 && young == null) {
				young = r;
			} else if (age >= 17 && age <= 23 && younger == null) {
				younger = r;
			}
		}
		java.util.Set<String> seen = new java.util.HashSet<>();
		for (long day = 0; day < 400; day++) {
			for (double hour : new double[] {8, 15, 21}) {
				java.util.List<String> fit = Scenette.situations(old, older, day, hour, false);
				seen.addAll(fit);
				seen.addAll(Scenette.situations(young, younger, day, hour, day % 5 == 0));
				assertTrue(!fit.contains("giovani"), "the young talk of the young");
				assertTrue(fit.contains("vecchi"), "the old remember");
				assertTrue(hour < 12 || !fit.contains("pesce"), "the fish in the morning");
				assertTrue(it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE == fit.contains("maestrale"), "the maestrale when it blows");
			}
		}
		assertTrue(seen.containsAll(Scenette.SITUAZIONI), "every scene has its moment: " + seen);
	}
}
