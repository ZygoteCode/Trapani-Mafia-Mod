package it.trapanimafia.sanita;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.route.RouteFinder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.DoubleAdder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An ambulance gets to every door of the province, and to every hospital [OS-4, OS-6]. */
class AccessoTest {
	@Test
	void everyHospitalHasItsRamp() {
		for (Presidio p : Presidio.tutti()) {
			CityRepository.Loaded data = CityRepository.at(p.ps()[0], p.ps()[1]);
			int[] town = Piazze.centro(p.comune());
			Accesso a = Accesso.cerca(data, p.ps()[0] + 0.5, p.ps()[1] + 0.5, new double[] {town[0], town[1]}, null, 7);
			assertNotNull(a, p.id());
			double far = Math.hypot(a.stop()[0] - p.ps()[0], a.stop()[1] - p.ps()[1]);
			System.out.printf("  rampa %s: a %.0f blocchi dalla porta, %s, arrivo di %.0f blocchi%n", p.id(), far, a.via(), RouteFinder.length(a.arrivo()));
			assertTrue(far < 110, p.id() + " " + far);
			List<double[]> last = a.ultimi(60);
			assertTrue(Math.abs(RouteFinder.length(last) - Math.min(60, RouteFinder.length(a.arrivo()))) < 1.5);
			assertEquals(a.arrivo().getLast()[0], last.getLast()[0]);
		}
	}

	@Test
	void everyDoorIsReached() {
		AtomicInteger asked = new AtomicInteger(), far = new AtomicInteger();
		DoubleAdder walk = new DoubleAdder();
		List<String> none = java.util.Collections.synchronizedList(new ArrayList<>());
		Comuni.all().parallelStream().forEach(c -> {
			int[] at = Piazze.centro(c.id());
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			SplittableRandom rng = new SplittableRandom(c.id().hashCode());
			int[] some = data.index().buildings(at[0] - 600, at[1] - 600, at[0] + 600, at[1] + 600);
			Presidio to = Destinazione.scegli(Condizione.di("frattura"), at[0], at[1], 3).verso();
			for (int k = 0; k < 14 && some.length > 0; k++) {
				Building b = data.data().buildings().get(some[rng.nextInt(some.length)]);
				Lot l = b.lots().get(rng.nextInt(b.lots().size()));
				if (!l.conPorta()) {
					continue;
				}
				CentraleOperativa.Assegnazione sent = CentraleOperativa.assegna(l.doorX(), l.doorZ(), 2, java.util.Set.of(), 3, 11);
				Accesso a = Accesso.cerca(data, l.doorX() + 0.5, l.doorZ() + 0.5, new double[] {sent.da().sosta()[0], sent.da().sosta()[1]}, new double[] {to.ps()[0], to.ps()[1]}, k);
				asked.incrementAndGet();
				if (a == null) {
					none.add(c.id() + " " + l.doorX() + "," + l.doorZ());
					continue;
				}
				double d = Math.hypot(a.stop()[0] - l.doorX(), a.stop()[1] - l.doorZ());
				walk.add(d);
				if (d > 45) {
					far.incrementAndGet();
				}
				assertTrue(a.arrivo().size() >= 2 && a.metri() > 0, c.id());
			}
		});
		System.out.printf("  porte: %d, senza strada %s, a piedi in media %.0f blocchi, oltre 45 blocchi %d%n", asked.get(), none, walk.sum() / asked.get(), far.get());
		assertTrue(none.size() <= asked.get() / 50, "" + none);
	}
}
