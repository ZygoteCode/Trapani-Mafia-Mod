package it.trapanimafia.residents.gen;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The people of the census, quarter by quarter: as old, as busy and as many as the figures of the town say. */
class QuartiereTest {
	private static Census census;

	@BeforeAll
	static void people() {
		census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
	}

	private static boolean working(Resident r) {
		return r.profession().works();
	}

	private static double share(List<Resident> all, java.util.function.Predicate<Resident> who) {
		return all.isEmpty() ? 0 : 100.0 * all.stream().filter(who).count() / all.size();
	}

	@Test
	void thePlacesAreWhereTheyAre() {
		assertEquals(Quartiere.CENTRO, Quartiere.at(-472, 178)); // the cathedral
		assertEquals(Quartiere.CENTRO, Quartiere.at(-1500, -100));
		assertEquals(Quartiere.SAN_PIETRO, Quartiere.at(64, 325));
		assertEquals(Quartiere.BORGO, Quartiere.at(1087, -178));
		assertEquals(Quartiere.CAPPUCCINELLI, Quartiere.at(1796, -1200));
		assertEquals(Quartiere.ANNUNZIATA, Quartiere.at(2524, -85));
		assertEquals(Quartiere.FONTANELLE_SUD, Quartiere.at(3108, 772));
		assertEquals(Quartiere.VILLA_ROSINA, Quartiere.at(3777, 1371));
		assertEquals(Quartiere.XITTA, Quartiere.at(2998, 2403));
		assertEquals(Quartiere.CONTRADE, Quartiere.at(9500, 3200));
		for (Quartiere q : Quartiere.values()) {
			assertEquals(100, java.util.Arrays.stream(q.households).sum(), q + ": the households");
			assertEquals(100, q.trades.values().stream().mapToInt(Integer::intValue).sum(), q + ": the trades");
		}
	}

	@Test
	void asManyWorkAsTheFiguresSay() {
		List<Resident> able = new ArrayList<>(census.residents());
		able.removeIf(r -> r.identity().age() < 15 || r.identity().age() > 64);
		List<Resident> women = new ArrayList<>(able);
		women.removeIf(r -> !r.identity().female());
		double all = share(able, QuartiereTest::working), hers = share(women, QuartiereTest::working), looking = share(able, r -> r.profession() == Profession.DISOCCUPATO);
		Set<Long> places = new HashSet<>();
		int wanted = 0;
		for (Resident r : census.residents()) {
			if (working(r) && r.work().poiRef() != 0) {
				places.add(r.work().poiRef());
			}
		}
		for (Poi p : CityRepository.get().data().pois()) {
			wanted += (p.flags() & CityEnums.FLAG_IN_COMUNE) != 0 && Profession.forPoi(p.kind()) != null ? 1 : 0;
		}
		System.out.printf("censimento: %d persone, occupati %.1f%% (donne %.1f%%), in cerca %.1f%%, luoghi di lavoro con qualcuno %d di %d%n", census.residents().size(), all, hers, looking, places.size(), wanted);
		assertTrue(Math.abs(all - 46) < 4, "at work: " + all);
		assertTrue(Math.abs(hers - 34) < 5, "women at work: " + hers);
		assertTrue(places.size() > wanted * 0.8, "places with somebody: " + places.size() + " of " + wanted);
	}

	@Test
	void everyQuarterHasItsPeople() {
		Map<Quartiere, List<Resident>> by = new EnumMap<>(Quartiere.class);
		for (Resident r : census.residents()) {
			by.computeIfAbsent(Quartiere.at(r.home().doorX(), r.home().doorZ()), k -> new ArrayList<>()).add(r);
		}
		for (Map.Entry<Quartiere, List<Resident>> e : by.entrySet()) {
			List<Resident> able = new ArrayList<>(e.getValue());
			able.removeIf(r -> r.identity().age() < 15 || r.identity().age() > 64);
			System.out.printf("%-16s %4d persone, oltre 65 anni %2.0f%%, sotto i 18 %2.0f%%, occupati %2.0f%%%n", e.getKey(), e.getValue().size(), share(e.getValue(), r -> r.identity().age() >= 65), share(e.getValue(), r -> r.identity().age() < 18),
					share(able, QuartiereTest::working));
		}
		assertTrue(by.keySet().size() >= 11, "quarters with people: " + by.keySet());
		assertTrue(share(by.get(Quartiere.CENTRO), r -> r.identity().age() >= 65) > 1.5 * share(by.get(Quartiere.VILLA_ROSINA), r -> r.identity().age() >= 65), "the old town is older");
	}
}
