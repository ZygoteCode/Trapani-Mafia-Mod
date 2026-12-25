package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The help nobody sees, the papers of the office and the listening centre (phase 23 [CC-2, CC-4, CC-14, CC-19]). */
class DiscretoTest {
	/** Some families in every quarter, never a quarter of them alone: about one in eight, more in winter; and it does not last for ever. */
	@Test
	void hardTimesAreEverywhere() {
		CityRepository.Loaded city = CityRepository.get();
		Census people = CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2500);
		Set<Integer> homes = new HashSet<>();
		people.residents().forEach(r -> homes.add(r.home().household()));
		int[] fragile = new int[2];
		int changed = 0, all = 0;
		Map<String, int[]> quarters = new HashMap<>();
		for (int h : homes) {
			List<Resident> home = people.household(h);
			if (home.isEmpty()) {
				continue;
			}
			all++;
			int summer = Fragilita.indice(home, 28 + 15), winter = Fragilita.indice(home, 28 + 1);
			assertTrue(summer >= 0 && summer <= 100);
			fragile[0] += summer >= Fragilita.FRAGILE ? 1 : 0;
			fragile[1] += winter >= Fragilita.FRAGILE ? 1 : 0;
			changed += summer >= Fragilita.FRAGILE != Fragilita.indice(home, 28 * 3 + 15) >= Fragilita.FRAGILE ? 1 : 0;
			String where = Math.floorDiv(home.getFirst().home().doorX(), 500) + "/" + Math.floorDiv(home.getFirst().home().doorZ(), 500);
			int[] q = quarters.computeIfAbsent(where, k -> new int[2]);
			q[0]++;
			q[1] += summer >= Fragilita.FRAGILE ? 1 : 0;
		}
		int worst = 0, none = 0, big = 0;
		for (int[] q : quarters.values()) {
			if (q[0] >= 25) {
				big++;
				worst = Math.max(worst, q[1] * 100 / q[0]);
				none += q[1] == 0 ? 1 : 0;
			}
		}
		System.out.println("  fragilità: " + fragile[0] * 100 / all + "% delle famiglie d'estate, " + fragile[1] * 100 / all + "% d'inverno; il riquadro peggiore " + worst + "%, " + none + " riquadri su " + big + " senza nessuno; cambiano in due cicli " + changed * 100 / all + "%");
		assertTrue(fragile[0] * 100 / all >= 6 && fragile[0] * 100 / all <= 20, "one in eight, more or less: " + fragile[0] * 100 / all);
		assertTrue(fragile[1] > fragile[0], "the winter is harder");
		assertTrue(worst <= 45, "no quarter is «the poor one»: " + worst);
		assertTrue(changed > all / 40, "bad times come and go");
		assertEquals(0, Fragilita.indice(List.of(), 3));
	}

	@Test
	void theJar() {
		Sospeso s = new Sospeso(0, 30);
		for (int k = 0; k < 20; k++) {
			s = s.piu();
		}
		assertEquals(Sospeso.PIENO, s.restano());
		assertEquals(Sospeso.PIENO, s.fino(40, 0).restano(), "where nobody needs it, it stays");
		int before = s.restano();
		for (long d = 31; d < 60; d++) {
			s = s.fino(d, 9);
			assertTrue(s.restano() <= before && s.restano() >= 0 && before - s.restano() <= 3, "from one to three a day");
			before = s.restano();
		}
		assertEquals(0, s.restano());
		assertEquals(s, s.fino(59, 50), "a day is counted once");
	}

	@Test
	void thePapersOfTheOffice() {
		Pratica q = Pratica.nuova("padrino", 7, "San Pietro", Pratica.QUI, 30);
		assertFalse(q.pronta(30, 23));
		assertFalse(q.pronta(31, 8));
		assertTrue(q.pronta(31, 9.5) && q.daDire(31, 9.5));
		assertFalse(q.avvisata().daDire(31, 10), "it is told once");
		assertTrue(q.avvisata().pronta(60, 1), "it waits for who is late");
		assertEquals(33, Pratica.nuova("padrino", 7, "", Pratica.LONTANO, 30).pronta());
		Pratica posted = q.avvisata().spedita(31);
		assertFalse(posted.daDire(32, 12));
		assertTrue(posted.daDire(33, 9), "it gets there");
		assertEquals(0, Pratica.OFFERTE[0], "nothing is an answer");
	}

	/** No way is lost, none is longer than two weeks, and the ceiling holds. */
	@Test
	void theListeningCentre() {
		for (Ascolto.Via v : Ascolto.Via.values()) {
			assertTrue(v.dura() >= 0 && v.dura() <= 14, v + " lasts " + v.dura());
			Ascolto a = new Ascolto(v, 40, 0);
			int steps = 0;
			for (long d = 40; d < 40 + 40 && !a.finito(); d++) {
				if (a.pronto(d) && d % 3 != 0) { // who comes when they can
					a = a.passo(d);
					steps++;
					assertFalse(a.pronto(d) && !a.finito(), "one at a time");
				}
			}
			assertEquals(v.passi, steps, v + " goes to its end");
			assertNotNull(PaginaAscolto.di(new Ascolto(v, 40, 0), true, true, 40));
		}
		assertTrue(Ascolto.basta(0, Ascolto.TETTO) && !Ascolto.basta(1, Ascolto.TETTO) && !Ascolto.basta(0, 0));
		for (long d = 28; d < 56; d++) {
			assertTrue(PaginaAscolto.stagione(d) >= 0 && PaginaAscolto.stagione(d) <= 3);
		}
	}

	/** A door and its church: every parish has one, and a house has none. */
	@Test
	void theDoorsOfTheChurches() {
		CityRepository.Loaded city = CityRepository.get();
		int doors = 0, churches = 0;
		for (var p : city.data().pois()) {
			if (p.kind() != PoiKind.PLACE_OF_WORSHIP || p.building() < 0 || CityPlaces.describe(city, p.blockX(), p.blockZ()) == null) {
				continue;
			}
			var c = Parrocchie.di(city, p);
			var lot = it.trapanimafia.world.gen.Houses.nearestDoor(city.data().buildings().get(p.building()), p.blockX(), p.blockZ());
			if (c.comunita() != it.trapanimafia.world.guide.Messe.Comunita.PARROCCHIA || lot == null) {
				continue;
			}
			churches++;
			var there = Galateo.qui(lot.doorX(), lot.doorZ());
			doors += there != null && there.ref() == c.ref() ? 1 : 0;
		}
		System.out.println("  portoni: " + doors + " chiese su " + churches + " si riconoscono dalla porta");
		assertTrue(doors > churches * 0.9, doors + " of " + churches);
		assertNull(Galateo.qui(0, 0));
		assertTrue(CityCalendar.CYCLE == 28);
	}
}
