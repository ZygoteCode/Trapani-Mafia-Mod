package it.trapanimafia.events;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who comes along for an evening out: at most two, of the age of who goes out, never the friend twice; and every line written. */
class ComitivaTest {
	@Test
	void whoComesAlong() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2500);
		int asked = 0, withCompany = 0;
		for (Resident r : census.residents()) {
			if (!Comitiva.goesOut(r) || asked >= 120) {
				continue;
			}
			asked++;
			List<Resident> along = Comitiva.companions(census, r, 5);
			assertTrue(along.size() <= Comitiva.FRIENDS);
			assertEquals(along.size(), new HashSet<>(along).size(), "each once");
			for (Resident o : along) {
				assertTrue(o != r && Comitiva.goesOut(o), o.fullName());
			}
			assertEquals(along, Comitiva.companions(census, r, 5), "the same on the same evening");
			withCompany += along.isEmpty() ? 0 : 1;
		}
		assertTrue(withCompany > asked / 2, "most find company: " + withCompany + " of " + asked);
	}

	@Test
	void everyLineWritten() throws Exception {
		for (String lang : new String[] {"it_it", "en_us", "scn_it"}) {
			String text = Files.readString(Path.of("src", "features", "events", "main", "lang", lang + ".json"), StandardCharsets.UTF_8);
			for (int k = 0; k < Comitiva.LINES; k++) {
				assertTrue(text.contains("\"trapani_mafia.comitiva.battuta." + k + "\""), lang + " " + k);
			}
		}
	}
}
