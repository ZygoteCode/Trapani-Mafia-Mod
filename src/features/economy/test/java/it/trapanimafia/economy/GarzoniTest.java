package it.trapanimafia.economy;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The round of the bread: the youngest baker of a bakery takes the baskets to the nearest grocer within a walk. */
class GarzoniTest {
	@Test
	void theYoungestBakerTakesTheBreadToTheNearestGrocer() {
		CityRepository.Loaded city = CityRepository.get();
		Census census = CensusGenerator.generate(city.data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		Map<UUID, int[]> rounds = Garzoni.plan(census.residents(), city.data().pois());
		assertTrue(rounds.size() >= 5, "rounds in the morning: " + rounds.size());
		List<Poi> grocers = city.data().pois().stream().filter(p -> p.kind() == PoiKind.SUPERMARKET || p.kind() == PoiKind.CONVENIENCE).toList();
		for (Map.Entry<UUID, int[]> e : rounds.entrySet()) {
			Resident baker = census.get(e.getKey());
			assertEquals(Profession.PANETTIERE, baker.profession());
			Poi oven = city.data().pois().stream().filter(p -> p.osmRef() == baker.work().poiRef()).findFirst().orElseThrow();
			int[] to = e.getValue();
			assertTrue(grocers.stream().anyMatch(g -> g.blockX() == to[0] && g.blockZ() == to[1]), "to a grocer");
			assertTrue(Math.hypot(to[0] - oven.blockX(), to[1] - oven.blockZ()) <= Garzoni.REACH, "within a walk");
			for (Resident other : census.residents()) {
				if (other.alive && other.profession() == Profession.PANETTIERE && other.work().poiRef() == baker.work().poiRef()) {
					assertTrue(other.identity().age() >= baker.identity().age(), "the youngest goes");
				}
			}
		}
	}

	@Test
	void theRoundIsBetweenSevenAndAQuarterToEight() {
		assertTrue(Garzoni.BACK > it.trapanimafia.economy.shop.Forno.ROUND && Garzoni.BACK < it.trapanimafia.economy.shop.Forno.DELIVERED);
	}
}
