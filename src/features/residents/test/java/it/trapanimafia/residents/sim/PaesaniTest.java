package it.trapanimafia.residents.sim;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Mappa;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The people of the towns of the province (phase 20 [PV-2, PV-43]): in their own town, the same every time, at the bar and in the fields at the hours of their trade. */
class PaesaniTest {
	private static long key(Comuni.Profilo town) {
		Mappa.Confini c = Mappa.get().confini(town.istat());
		return CityRepository.get().data().inRegion(c.x(), c.z()) ? Paesani.HINTERLAND : (long) Math.floorDiv(c.x(), CityRepository.SIDE) << 32 | Math.floorDiv(c.z(), CityRepository.SIDE) & 0xFFFFFFFFL;
	}

	@Test
	void everyTownHasItsPeople() {
		Map<Long, Paesani.Gente> made = new HashMap<>();
		Map<String, Integer> living = new HashMap<>();
		Set<UUID> ids = new HashSet<>();
		int all = 0, farmers = 0, placed = 0, astray = 0;
		long slowest = 0;
		for (Comuni.Profilo town : Comuni.all()) {
			long key = key(town);
			if (town.id().equals("trapani") || made.containsKey(key)) {
				continue;
			}
			long t0 = System.nanoTime();
			Paesani.Gente g = Paesani.make(key, 42);
			slowest = Math.max(slowest, (System.nanoTime() - t0) / 1_000_000);
			made.put(key, g);
			for (Resident r : g.census().residents()) {
				all++;
				assertTrue(ids.add(r.id()), "twice the same person");
				Comuni.Profilo home = Comuni.at(r.home().doorX(), r.home().doorZ());
				if (home != null) {
					living.merge(home.id(), 1, Integer::sum);
				}
				if (r.profession() == Profession.CONTADINO) {
					farmers++;
					placed += r.work().hasPlace() ? 1 : 0;
				}
				astray += CityRepository.get().data().inRegion(r.home().doorX(), r.home().doorZ()) == (key == Paesani.HINTERLAND) ? 0 : 1; // a door on the very border
			}
		}
		System.out.println("persone: " + all + " in " + made.size() + " riquadri, " + farmers + " contadini; il più lento " + slowest + " ms; " + living);
		for (Comuni.Profilo town : Comuni.all()) {
			assertTrue(town.id().equals("trapani") || living.getOrDefault(town.id(), 0) >= 40, town.nome() + ": " + living.get(town.id()));
		}
		assertTrue(astray < all / 200, astray + " people live where another census has its own");
		assertTrue(farmers > all / 40 && placed > farmers * 0.95, farmers + " farmers, " + placed + " with a field");
		assertTrue(slowest < 20_000, "making the people of a square takes " + slowest + " ms");
	}

	@Test
	void theSameWorldTheSamePeople() {
		long key = key(Comuni.of("salemi"));
		Paesani.Gente a = Paesani.make(key, 7), b = Paesani.make(key, 7), other = Paesani.make(key, 8);
		assertEquals(a.census().size(), b.census().size());
		for (int i = 0; i < a.census().size(); i++) {
			Resident x = a.census().residents().get(i), y = b.census().residents().get(i);
			assertEquals(x.identity(), y.identity());
			assertEquals(x.home(), y.home());
			assertEquals(x.work(), y.work());
		}
		assertTrue(!a.census().residents().getFirst().id().equals(other.census().residents().getFirst().id()));
	}

	@Test
	void aDayInTown() {
		Paesani.Gente g = Paesani.make(key(Comuni.of("salemi")), 7);
		// Tuesday, spring: at ten the fields and the shops, at seven in the evening the corso and the bar, at three in the night nobody
		for (double hour : new double[] {3, 10, 14, 19}) {
			long clock = Math.round((8 * 24 + hour - 6) * 1000);
			Map<Activity, Integer> doing = new EnumMap<>(Activity.class);
			for (Resident r : g.census().residents()) {
				Activity a = RoutinePlanner.activity(r, clock);
				doing.merge(a, 1, Integer::sum);
				int[] t = RoutinePlanner.target(r, a, g.places(), g.census());
				assertTrue(Math.hypot(t[0] - r.home().doorX(), t[1] - r.home().doorZ()) < 9_000, a + " far from home");
			}
			System.out.println("Salemi alle " + hour + ": " + doing);
			if (hour == 10) {
				assertTrue(doing.getOrDefault(Activity.CAMPI, 0) > 10, "nobody in the fields");
			}
			if (hour == 19) {
				assertTrue(doing.getOrDefault(Activity.PASSEGGIATA, 0) + doing.getOrDefault(Activity.BAR, 0) > g.census().size() / 8, "nobody on the corso");
			}
		}
		assertTrue(!g.places().strollSpots.isEmpty() && !g.places().fields.isEmpty() && !g.places().churches.isEmpty());
	}

	/** In the towns too nobody is a doctor at twenty, and the priests are men who can be. */
	@Test
	void theJobsAreForWhoHasThem() {
		int seen = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			for (Resident r : Paesani.make(key(c), 7).census().residents()) {
				seen++;
				assertTrue(it.trapanimafia.residents.gen.Ruoli.suits(r, r.profession()), c.id() + ": " + r.fullName() + ", " + r.identity().age() + ", " + r.profession());
			}
		}
		System.out.println("mestieri a posto per " + seen + " persone dei paesi");
	}
}
