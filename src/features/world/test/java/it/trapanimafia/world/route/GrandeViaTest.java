package it.trapanimafia.world.route;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Guida;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The navigator from town to town (phase 20 [PV-38]): from Trapani to every comune along the roads, with things to do that follow one another, round what is closed. */
class GrandeViaTest {
	private static GrandeVia.Lunga from(String a, String b) {
		Mappa.Confini f = Mappa.get().confini(Comuni.of(a).istat()), t = Mappa.get().confini(Comuni.of(b).istat());
		return GrandeVia.of(f.x(), f.z(), t.x(), t.z(), true);
	}

	@Test
	void fromTrapaniToEveryTown() {
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			GrandeVia.Lunga way = from("trapani", c.id());
			if (c.isola()) {
				assertNull(way, "no road goes to " + c.nome());
				continue;
			}
			assertNotNull(way, c.nome());
			Mappa.Confini t = Mappa.get().confini(c.istat()), f = Mappa.get().confini(Comuni.of("trapani").istat());
			double crow = Math.hypot(t.x() - f.x(), t.z() - f.z());
			assertTrue(way.path().metres() > crow && way.path().metres() < crow * 2.4 + 3_000, c.nome() + ": " + way.path().metres() + " m, as the crow flies " + crow);
			assertEquals(way.path().metres(), Directions.along(way.path())[way.path().size() - 1], 1, "the length adds up");
			int n = way.path().size();
			assertTrue(Math.hypot(way.path().x()[n - 1] - t.x(), way.path().z()[n - 1] - t.z()) < 60, "it gets to " + c.nome());
			// one point after the other, without jumps longer than a stretch of motorway
			for (int i = 1; i < n; i++) {
				assertTrue(Math.hypot(way.path().x()[i] - way.path().x()[i - 1], way.path().z()[i] - way.path().z()[i - 1]) < 4_000, "a jump towards " + c.nome());
			}
			List<Directions.Step> steps = way.steps();
			assertEquals(Directions.Turn.START, steps.getFirst().turn());
			assertTrue(steps.getLast().turn().arrival());
			for (int i = 1; i < steps.size(); i++) {
				assertTrue(steps.get(i).at() >= steps.get(i - 1).at() - 0.5, "in order towards " + c.nome());
				assertFalse(steps.get(i).turn() == Directions.Turn.START || i < steps.size() - 1 && steps.get(i).turn().arrival(), "one sets off and arrives once");
			}
			assertTrue(steps.size() < 90, c.nome() + ": " + steps.size() + " things to do are too many");
		}
		GrandeVia.Lunga salemi = from("trapani", "salemi");
		salemi.steps().forEach(s -> System.out.printf("%6.1f km  %-13s %s%n", s.at() / 1000, s.turn(), s.way().name()));
	}

	@Test
	void roundWhatIsClosed() {
		GrandeVia.Lunga open = from("trapani", "alcamo");
		Mappa.Confini f = Mappa.get().confini(Comuni.of("trapani").istat()), t = Mappa.get().confini(Comuni.of("alcamo").istat());
		int road = Mappa.get().via(f.x(), f.z(), t.x(), t.z(), Set.of()).strade().stream().max(java.util.Comparator.comparingInt(s -> Mappa.get().strade.get(s).metri())).orElseThrow();
		try {
			GrandeVia.closed = () -> Set.of(road);
			GrandeVia.Lunga round = from("trapani", "alcamo");
			assertTrue(round.path().metres() != open.path().metres(), "another way when the motorway is closed");
		} finally {
			GrandeVia.closed = Set::of;
		}
	}

	@Test
	void theGuideKnowsTheTowns() {
		CityRepository.Loaded city = CityRepository.get();
		Guida.Found f = Guida.search(city, "gibell", 0, 0, "it_it", k -> k, 5).getFirst();
		assertEquals("Gibellina", f.name());
		assertEquals("Marsala", Guida.paese("marsala").name());
		assertEquals("Marausa Lido", Guida.paese("marausa lido").name());
		assertNull(Guida.paese("Atlantide"));
	}
}
