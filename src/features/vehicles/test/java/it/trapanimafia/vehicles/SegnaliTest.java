package it.trapanimafia.vehicles;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.signals.SignalPlan;
import it.trapanimafia.world.signals.SignalPlan.Signal;
import it.trapanimafia.world.signals.StreetThings;
import it.trapanimafia.world.signals.StreetThings.Obbligo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The signs the traffic keeps and the green who walks waits for (leftovers of the seventh phase, [UL-15]). */
class SegnaliTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	/** The sign that counts is the one just ahead, on one's own street, for one's own way. */
	@Test
	void ofWhomIsTheSign() {
		Obbligo stop = new Obbligo(0, 0, 0, 1, true), other = new Obbligo(12, 0, 0, 1, false);
		List<Obbligo> near = List.of(other, stop);
		assertEquals(stop, Segnali.davanti(near, 0.5, -4, 0, 1));
		assertNull(Segnali.davanti(near, 0.5, -9, 0, 1), "still far");
		assertNull(Segnali.davanti(near, 0.5, 3, 0, 1), "already past");
		assertNull(Segnali.davanti(near, 0.5, 4, 0, -1), "who comes the other way");
		assertNull(Segnali.davanti(near, -4, 0, 1, 0), "who passes on the other street");
		assertEquals(other, Segnali.davanti(near, 12, -4, 0, 1));
	}

	/** Every sign of the map asks something of somebody, at the end of a street. */
	@Test
	void theSignsOfTheCity() {
		CityRepository.Loaded city = CityRepository.get();
		Set<Obbligo> all = new HashSet<>();
		for (StreetThings.Thing t : StreetThings.plan(city.data(), city.index())) {
			if (t.piece().equals("cartello_stop") || t.piece().equals("cartello_precedenza")) {
				List<Obbligo> near = StreetThings.obblighi(city.data(), city.index(), t.x(), t.z());
				assertTrue(near.stream().anyMatch(o -> o.stop() == t.piece().equals("cartello_stop") && Math.hypot(o.x() - t.x(), o.z() - t.z()) < 12), t.toString());
				all.addAll(near);
			}
		}
		System.out.println("  segnali della citta': " + all.size() + ", di cui stop " + all.stream().filter(Obbligo::stop).count());
		assertTrue(all.size() > 10, "" + all.size());
		all.forEach(o -> assertEquals(1, Math.hypot(o.hx(), o.hz()), 0.01));
	}

	/** One waits while the cars pass, not when one walks along them; when they stop one crosses, unless they are about to start again. */
	@Test
	void theLittleGreenMan() {
		// a street that goes north and south; one crosses it going east
		Signal s = new Signal(0, 0, 0, 1, 3, 0, 1, 0, 0, 0, 1, true);
		int waits = 0, goes = 0;
		for (int t = 0; t < SignalPlan.CYCLE; t++) {
			boolean stop = Pedoni.attende(List.of(s), -4, 1, 1, 0, t);
			assertTrue(stop || SignalPlan.lamp(s, t) == SignalPlan.Lamp.RED, "never before the cars at the green");
			assertFalse(Pedoni.attende(List.of(s), -4, 1, 0, 1, t), "along the street one walks");
			assertFalse(Pedoni.attende(List.of(s), -40, 1, 1, 0, t), "far from the light");
			waits += stop ? 1 : 0;
			goes += stop ? 0 : 1;
		}
		assertTrue(goes >= 12 && waits >= 20, goes + " " + waits);
		CityRepository.Loaded city = CityRepository.get();
		for (Signal real : SignalPlan.of(city.data(), city.index())) { // by every light of the city there is a moment to cross
			int free = 0;
			for (int t = 0; t < SignalPlan.CYCLE * 2; t++) {
				free += Pedoni.attende(List.of(real), real.x() + 0.5 - real.axisZ() * 5, real.z() + 0.5 + real.axisX() * 5, real.axisZ(), -real.axisX(), t) ? 0 : 1;
			}
			assertTrue(free >= 20, real + ": " + free);
		}
	}
}
