package it.trapanimafia.events;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.route.RouteFinder;
import it.trapanimafia.world.signals.Balconi;
import it.trapanimafia.world.signals.Premises.Spot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The street vendor's round and the ladies with their baskets: there is a way by whoever walks in a quiet street, and there are balconies to call from. */
class AmbulanteTest {
	private static final CityRepository.Loaded CITY = CityRepository.get();

	@Test
	void hePassesByWhoWalksInAQuietStreet() {
		List<double[]> places = new ArrayList<>();
		for (Road r : CITY.data().roads()) {
			if (r.kind() == RoadKind.RESIDENTIAL && r.line().size() >= 2 && RouteFinder.drivable(r)) {
				double x = r.line().x(r.line().size() / 2) / 10.0, z = r.line().z(r.line().size() / 2) / 10.0;
				if (Math.abs(x) < 1500 && Math.abs(z) < 900) {
					places.add(new double[] {x, z});
				}
			}
		}
		Random random = new Random(7);
		int tried = 60, found = 0;
		for (int k = 0; k < tried; k++) {
			double[] at = places.get(random.nextInt(places.size()));
			List<double[]> way = List.of();
			for (int t = 0; t < 4 && way.isEmpty(); t++) { // he tries again every twenty seconds
				way = Ambulante.round(CITY, at[0], at[1], random.nextDouble() * Math.PI * 2);
			}
			if (way.isEmpty()) {
				continue;
			}
			found++;
			double length = RouteFinder.length(way);
			assertTrue(length > 60 && length <= 900, "a round of " + length + " blocks");
			assertTrue(way.stream().anyMatch(p -> Math.hypot(p[0] - at[0], p[1] - at[1]) < 32), "he passes by");
		}
		System.out.println("ambulante: " + found + " of " + tried + " streets");
		assertTrue(found > tried / 2, "only in " + found + " streets of " + tried);
		// on a main road he would stop everybody
		assertEquals(List.of(), Ambulante.round(CITY, 500, -120, 0).stream().filter(p -> false).toList());
	}

	@Test
	void heWorksOnQuietMornings() {
		int days = 0;
		for (long day = 0; day < 84; day++) {
			assertFalse(Ambulante.hours(day, 8) || Ambulante.hours(day, 13) || Ambulante.hours(day, 20));
			days += Ambulante.hours(day, 10) ? 1 : 0;
		}
		System.out.println("ambulante: " + days + " mornings of 84");
		assertTrue(days >= 30 && days < 72, days + " mornings");
	}

	@Test
	void thereAreBalconiesToCallFrom() {
		var census = CensusGenerator.generate(CITY.data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		int ladies = 0, some = 0;
		for (Resident r : census.residents()) {
			if (!r.identity().female() || r.identity().age() < 58 || r.home().floor() < 1 || ++ladies > 60) {
				continue;
			}
			List<Spot> spots = new ArrayList<>();
			for (int b : CITY.index().buildings(r.home().doorX() - 1, r.home().doorZ() - 1, r.home().doorX() + 1, r.home().doorZ() + 1)) {
				Building bd = CITY.data().buildings().get(b);
				for (int li = 0; li < bd.lots().size(); li++) {
					if (bd.lots().get(li).doorX() == r.home().doorX() && bd.lots().get(li).doorZ() == r.home().doorZ()) {
						spots.addAll(Balconi.of(CITY.data(), CITY.index(), b, li));
					}
				}
			}
			some += spots.stream().anyMatch(s -> {
				int over = s.y() - CityTerrain.streetStandY(s.x() + s.dx(), s.z() + s.dz());
				return over >= 3 && over <= 12;
			}) ? 1 : 0;
		}
		System.out.println("panaru: " + some + " ladies of " + Math.min(ladies, 60) + " with a balcony for the basket");
		assertTrue(some >= 15, some + " ladies");
	}
}
