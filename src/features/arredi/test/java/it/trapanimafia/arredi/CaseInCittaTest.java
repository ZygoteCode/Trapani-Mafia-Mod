package it.trapanimafia.arredi;

import it.trapanimafia.realestate.compra.Agenzie;
import it.trapanimafia.realestate.uso.CentroStorico;
import it.trapanimafia.realestate.uso.StanzaTripla;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.live.Pieces;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the homes put on the real streets of the city (phase 21): the windows of the agencies, the key safes of the old town, the door of the room promised to three. */
class CaseInCittaTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void theAgenciesHaveTheirWindow() {
		List<Fronte> at = Agenzie.Elenco.cerca(CityRepository.get());
		assertEquals(Agenzie.Elenco.TUTTE.size(), at.size());
		Set<String> ids = new HashSet<>();
		for (int n = 0; n < at.size(); n++) {
			Fronte f = at.get(n);
			ids.add(f.id());
			boolean up = new CaseEuroTest.Quartiere(f.ingresso().x(), f.ingresso().z(), 12).town.raise(Agenzie.Elenco.vetrina(n, f));
			System.out.println("AGENZIA " + Agenzie.Elenco.TUTTE.get(n).nome() + ": " + f.via() + " a " + f.ingresso().x() + "," + f.ingresso().z() + " verso " + f.verso() + (f.bottega() ? " bottega" : "") + " vetrina " + up);
			assertTrue(up, Agenzie.Elenco.TUTTE.get(n).nome());
		}
		assertEquals(at.size(), ids.size());
	}

	@Test
	void theKeySafesOfTheOldTown() {
		int all = 0, up = 0, less = 0;
		for (int x = -1_024; x < 160; x += 128) {
			for (int z = -256; z < 512; z += 128) {
				for (Fronte f : CentroStorico.Quartiere.fronti(CityRepository.get(), x, z, 128)) {
					all++;
					less += CentroStorico.Quartiere.cassetta(f.seme(), true) ? 1 : 0;
					if (all % 7 == 0) {
						up += new CaseEuroTest.Quartiere(f.ingresso().x(), f.ingresso().z(), 8).town.raise(f.allestisce("prova", 1, (at, y) -> new Pieces().add("cassetta_chiavi", at.x(), y + 1, at.z(), f.verso()))) ? 1 : 0;
					}
				}
			}
		}
		System.out.println("CASSETTE nel centro: " + all + ", con la regola " + less + "; appese " + up + " su " + all / 7);
		assertTrue(all > 60 && all < 700, "" + all);
		assertTrue(less < all * 0.75);
		assertTrue(up >= all / 7 * 0.7, up + " of " + all / 7);
	}

	/** The door of the home given back is found, and its boxes find room beside it ([CI-44]). */
	@Test
	void theHomeGivenBack() throws Exception {
		Class<?> casa = Class.forName("it.trapanimafia.civic.CasaAccoglienza");
		var m = casa.getDeclaredMethod("cerca", CityRepository.Loaded.class);
		m.setAccessible(true);
		Fronte f = (Fronte) m.invoke(null, CityRepository.get());
		assertNotNull(f);
		System.out.println("CASA restituita a " + f.ingresso().x() + "," + f.ingresso().z());
		for (String piece : List.of("pila_scatoloni", "vaso_gerani")) {
			assertTrue(new CaseEuroTest.Quartiere(f.ingresso().x(), f.ingresso().z(), 10).town.raise(f.allestisce("prova", 1, (at, y) -> new Pieces().add(piece, at.x(), y, at.z(), f.verso()))), piece);
		}
	}

	@Test
	void theDoorOfTheRoomForThree() {
		int days = 0;
		for (long day = 0; day < 28 * 6; day++) {
			if (StanzaTripla.Quando.succede(day)) {
				days++;
				if (days % 4 == 0) {
					assertNotNull(StanzaTripla.Quando.dove(CityRepository.get(), day), "day " + day);
				}
			}
		}
		System.out.println("STANZA per tre: " + days + " giorni su 168");
		assertTrue(days >= 10 && days <= 36, "" + days);
	}
}
