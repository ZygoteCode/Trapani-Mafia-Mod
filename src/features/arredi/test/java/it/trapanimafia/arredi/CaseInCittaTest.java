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

	/** What is behind the shutters nobody has a name for (phase 22 [CO-49]): some shops are open, a few are to let, and where one opens its windows take the place of the shutter. */
	@Test
	void theShuttersThatGoUp() {
		int fronts = 0, open = 0, let = 0, up = 0, refused = 0;
		for (int[] at : new int[][] {{400, -300}, {0, 0}, {-500, 50}}) {
			for (int gx = 0; gx < 384; gx += 128) {
				List<Fronte> all = it.trapanimafia.realestate.bottega.Serrande.vetrine(CityRepository.get(), at[0] + gx, at[1], 128);
				fronts += all.size();
				CaseEuroTest.Quartiere there = null;
				for (var s : it.trapanimafia.realestate.bottega.Serrande.cose(all, 2)) {
					if (s.id().endsWith("/affittasi")) {
						let++;
					}
					if (!s.id().contains("/aperta/") || s.from() > 10 || s.to() < 11) {
						continue;
					}
					open++;
					if (open % 3 == 0) { // one in three is looked at closely
						there = new CaseEuroTest.Quartiere(s.x(), s.z(), 10);
						if (there.town.raise(s)) {
							up++;
						} else {
							refused++;
						}
					}
				}
			}
		}
		System.out.println("SERRANDE " + fronts + " botteghe senza nome, " + open + " aperte alle undici, " + let + " da affittare; guardate " + (up + refused) + ", salite " + up);
		assertTrue(open > fronts / 2 && let > 0 && let < fronts / 4, open + " " + let + " of " + fronts);
		assertTrue(refused <= up / 6, "their windows take the place of the shutter: " + refused);
	}

	/** The places of the evening (phase 22 [CO-5, CO-12...CO-17, CO-26]): each is found, and its things find their room. */
	@Test
	void theEveningHasItsPlaces() {
		Set<String> taken = new HashSet<>();
		it.trapanimafia.usi.quartiere.Negozio.cerca(CityRepository.get()).forEach(f -> taken.add(f.id()));
		var places = it.trapanimafia.usi.sera.Posti.cerca(CityRepository.get(), taken);
		long saturday = 12;
		while (it.trapanimafia.core.CityCalendar.weekday(saturday) != 5 || !it.trapanimafia.usi.sera.Posti.estate(saturday) || it.trapanimafia.core.CityCalendar.quiet(saturday)) {
			saturday++;
		}
		int up = 0, all = 0;
		System.out.println("SERA sabato d'estate: giorno " + saturday);
		for (var p : places) {
			var town = new CaseEuroTest.Quartiere(p.x(), p.z(), 26).town;
			StringBuilder how = new StringBuilder();
			for (var s : it.trapanimafia.usi.sera.Posti.cose(CityRepository.get(), p, saturday, Set.of(), false)) {
				if (s.to() < 23.7) {
					continue; // what is left of the night before has the same place
				}
				boolean there = town.raise(s);
				all++;
				up += there ? 1 : 0;
				how.append(' ').append(s.id().substring(s.id().lastIndexOf('/') + 1)).append(there ? '+' : '-');
			}
			System.out.println("SERA " + p.id() + " " + p.nome() + " a " + p.x() + "," + p.z() + " verso " + p.verso() + ":" + how);
		}
		assertEquals(3, places.stream().filter(p -> p.tipo() == it.trapanimafia.usi.sera.Posti.Tipo.PUB).count());
		assertTrue(places.stream().filter(p -> p.tipo() == it.trapanimafia.usi.sera.Posti.Tipo.FORNO).count() >= 3);
		assertTrue(up >= all * 0.8, up + " of " + all);
	}

	/** The shops of the quarter (phase 22): each in a shop without a name, with its sign and its things beside the door. */
	@Test
	void theShopsOfTheQuarter() {
		var shops = it.trapanimafia.usi.quartiere.Negozio.tutti();
		List<Fronte> at = it.trapanimafia.usi.quartiere.Negozio.cerca(CityRepository.get());
		int up = 0, all = 0;
		for (int k = 0; k < at.size(); k++) {
			Fronte f = at.get(k);
			var town = new CaseEuroTest.Quartiere(f.ingresso().x(), f.ingresso().z(), 12).town;
			StringBuilder how = new StringBuilder();
			for (var s : shops.get(k).cose(f, 2)) {
				if (s.from() > 10) {
					continue; // the afternoon has the place of the morning
				}
				boolean there = town.raise(s);
				all++;
				up += there ? 1 : 0;
				how.append(there ? '+' : '-');
			}
			System.out.println("BOTTEGA " + shops.get(k).id() + ": " + f.via() + " a " + f.ingresso().x() + "," + f.ingresso().z() + " verso " + f.verso() + " " + how);
		}
		assertEquals(shops.size(), at.stream().map(Fronte::id).distinct().count());
		assertTrue(up >= all - 2, up + " of " + all);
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
