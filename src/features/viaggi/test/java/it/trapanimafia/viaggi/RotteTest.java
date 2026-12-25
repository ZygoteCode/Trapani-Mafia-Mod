package it.trapanimafia.viaggi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Fermate.Mezzo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** From town to town (phase 20 [PV-6, PV-8, PV-9]): every comune has a stop on a real street and a way back, the runs keep their times, the coach has streets to come in by. */
class RotteTest {
	/** A Tuesday of spring without strikes. */
	private static final long DAY = 8;

	@Test
	void everyTownHasAStopAndAWayHome() {
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			List<Fermate.Fermata> stops = Fermate.all().stream().filter(f -> f.comune().equals(c.id())).toList();
			assertFalse(stops.isEmpty(), "a stop in " + c.nome());
			boolean out = false, home = false;
			for (Fermate.Fermata f : stops) {
				List<Rotte.Luogo> here = Rotte.qui(f.x() + 0.5, f.z() + 0.5);
				assertTrue(here.contains(new Rotte.Luogo(c.id(), f.mezzo())), "one is at the stop of " + c.nome());
				home |= Rotte.prossima(here, Rotte.TRAPANI, DAY, 7) != null;
				out |= Rotte.prossima(List.of(new Rotte.Luogo(Rotte.TRAPANI, f.mezzo())), c.id(), DAY, 7) != null;
			}
			assertTrue(out && home, "there and back from " + c.nome() + ": " + out + " " + home);
		}
		assertTrue(Rotte.qui(4000, -4000).isEmpty(), "in the middle of nowhere there is no stop");
	}

	@Test
	void theRunsKeepTheirTimes() {
		Rotte.Luogo terminal = new Rotte.Luogo(Rotte.TRAPANI, Mezzo.CORRIERA), salemi = new Rotte.Luogo("salemi", Mezzo.CORRIERA);
		for (Rotte.Corsa c : Rotte.corse(terminal, "salemi", DAY)) {
			assertEquals(59, c.minuti(), "an hour to Salemi");
			assertEquals("C5", c.codice());
		}
		for (Rotte.Corsa c : Rotte.corse(salemi, "vita", DAY)) {
			assertTrue(c.minuti() > 5 && c.minuti() < 20 && c.prezzo() < 300, "from Salemi to Vita it is near: " + c);
		}
		assertTrue(Rotte.corse(salemi, "marsala", DAY).isEmpty(), "no line goes from Salemi to Marsala");
		Rotte.Prossima p = Rotte.prossima(List.of(terminal), "salemi", DAY, 23);
		assertEquals(DAY + 1, p.day(), "after the last run one waits for the morning");
		assertNull(Rotte.prossima(List.of(salemi), "marettimo", DAY, 8));
		// by train: Mazara and back in the day
		Rotte.Luogo mazara = new Rotte.Luogo("mazara_del_vallo", Mezzo.TRENO);
		assertFalse(Rotte.corse(new Rotte.Luogo(Rotte.TRAPANI, Mezzo.TRENO), "mazara_del_vallo", DAY).isEmpty());
		assertTrue(Rotte.corse(mazara, Rotte.TRAPANI, DAY).stream().anyMatch(c -> c.parte() > 14 * 60), "a train home in the afternoon");
		assertEquals(23, Rotte.corse(mazara, "castelvetrano", DAY).getFirst().minuti() - 7, 8);
		// the night ferry gets there in the morning
		Rotte.Corsa night = Rotte.corse(new Rotte.Luogo(Rotte.TRAPANI, Mezzo.NAVE), "pantelleria", DAY).getFirst();
		assertEquals("6:30", Corriere.ora(night.arriva()));
		assertTrue(Rotte.mete(List.of(new Rotte.Luogo("favignana", Mezzo.NAVE)), DAY).containsAll(List.of("levanzo", "marettimo", "trapani")));
	}

	/** By Milo (phase 20 [PV-8]): no train while the line is shut, three a day when it is open; one gets off on the platform. */
	@Test
	void theTrainsByMilo() {
		Rotte.Luogo station = new Rotte.Luogo(Rotte.TRAPANI, Mezzo.TRENO), alcamo = new Rotte.Luogo("alcamo", Mezzo.TRENO);
		assertTrue(Rotte.corse(station, "alcamo", DAY).isEmpty(), "shut");
		it.trapanimafia.world.live.treno.TreniMilo.aperta = day -> true;
		try {
			assertEquals(3, Rotte.corse(station, "alcamo", DAY).size());
			assertEquals(52, Rotte.corse(station, "alcamo", DAY).getFirst().minuti());
			assertEquals(15, Rotte.corse(alcamo, "calatafimi_segesta", DAY).getFirst().minuti());
			assertEquals(3, Rotte.corse(alcamo, Rotte.TRAPANI, DAY).size());
			assertTrue(Rotte.corse(alcamo, "marsala", DAY).isEmpty(), "one changes at Trapani");
		} finally {
			it.trapanimafia.world.live.treno.TreniMilo.aperta = day -> false;
		}
		for (Fermate.Fermata f : Fermate.all()) {
			if (f.mezzo() == Mezzo.TRENO) {
				CityRepository.Loaded city = CityRepository.at(f.x(), f.z());
				assertTrue(CityTerrain.land(city, f.x(), f.z()), f.nome());
				if (f.comune().equals("calatafimi_segesta") || f.comune().equals("alcamo")) {
					assertFalse(CityTerrain.built(city.data(), city.index(), f.x(), f.z()), f.nome());
				}
			}
		}
	}

	@Test
	void theStopsStandOnTheStreets() {
		for (Fermate.Fermata f : Fermate.all()) {
			CityRepository.Loaded city = CityRepository.at(f.x(), f.z());
			assertNotNull(city, f.comune());
			if (f.mezzo() != Mezzo.CORRIERA) {
				continue;
			}
			for (int b : city.index().buildings(f.x() - 1, f.z() - 1, f.x() + 1, f.z() + 1)) {
				Building house = city.data().buildings().get(b);
				assertFalse(house.shape().containsBlock(f.x(), f.z()), "the stop of " + f.comune() + " is inside a house");
			}
			double[] s = f.ferma();
			assertTrue(Math.hypot(s[0] - f.x(), s[1] - f.z()) < s[4] / 2 + 4, "the coach of " + f.comune() + " stands by the stop");
			assertTrue(onAStreet(city, s[0], s[1]) < 2, "the coach of " + f.comune() + " stands on a street");
			assertTrue(Math.abs(CityTerrain.streetY(f.x(), f.z()) - CityTerrain.streetY((int) Math.floor(s[0]), (int) Math.floor(s[1]))) <= 2, "one step from the street to the stop in " + f.comune());
			assertFalse(f.giri().isEmpty(), "no line stops at " + f.comune());
			f.giri().forEach((line, g) -> {
				for (List<double[]> way : List.of(g.arriva(), g.prosegue(), g.torna(), g.rientra())) {
					assertTrue(way.size() >= 2, f.comune() + " " + line);
				}
				assertTrue(Math.hypot(g.arriva().getLast()[0] - s[0], g.arriva().getLast()[1] - s[1]) < 2, line + " comes in to the stop of " + f.comune());
				assertTrue(Math.hypot(g.torna().getLast()[0] - s[0], g.torna().getLast()[1] - s[1]) < 2, line + " comes back to the stop of " + f.comune());
				assertTrue(Math.hypot(g.prosegue().getFirst()[0] - s[0], g.prosegue().getFirst()[1] - s[1]) < 2, line + " goes on from the stop of " + f.comune());
				double length = 0;
				for (int i = 1; i < g.arriva().size(); i++) {
					double[] a = g.arriva().get(i - 1), b = g.arriva().get(i);
					double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
					length += d;
					CityRepository.Loaded there = CityRepository.at((int) ((a[0] + b[0]) / 2), (int) ((a[1] + b[1]) / 2));
					assertTrue(onAStreet(there, (a[0] + b[0]) / 2, (a[1] + b[1]) / 2) < 3, line + " off the streets of " + f.comune());
				}
				assertTrue(length > 200 && length < 700, line + " comes into " + f.comune() + " by " + length + " blocks");
			});
		}
	}

	private static double onAStreet(CityRepository.Loaded city, double x, double z) {
		double best = 99;
		for (int r : city.index().roads((int) x - 12, (int) z - 12, (int) x + 12, (int) z + 12)) {
			Road road = city.data().roads().get(r);
			if (road.kind().carriesCars()) {
				best = Math.min(best, road.line().distance(x * 10, z * 10) / 10);
			}
		}
		return best;
	}

	@Test
	void theCoachesOfATown() {
		Fermate.Fermata vita = Fermate.of("vita", Mezzo.CORRIERA), salemi = Fermate.of("salemi", Mezzo.CORRIERA);
		List<CorriereInPaese.Passaggio> all = CorriereInPaese.passaggi(vita, DAY);
		assertEquals(8, all.size(), "four there and four back");
		assertTrue(all.stream().filter(CorriereInPaese.Passaggio::andata).allMatch(p -> p.verso().equals("salemi")));
		assertTrue(all.stream().filter(p -> !p.andata()).allMatch(p -> p.verso().equals(Rotte.TRAPANI)));
		assertTrue(CorriereInPaese.passaggi(salemi, DAY).stream().filter(CorriereInPaese.Passaggio::andata).allMatch(p -> p.verso().isEmpty()), "Salemi is where the line ends");
		List<double[]> tail = CorriereInPaese.tail(vita.giri().get("C5").arriva(), 80);
		double length = 0;
		for (int i = 1; i < tail.size(); i++) {
			length += Math.hypot(tail.get(i)[0] - tail.get(i - 1)[0], tail.get(i)[1] - tail.get(i - 1)[1]);
		}
		assertEquals(80, length, 1);
	}
}
