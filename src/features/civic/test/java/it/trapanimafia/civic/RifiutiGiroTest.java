package it.trapanimafia.civic;

import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The round of the truck: by every bin given, in order, along the streets, not too long. */
class RifiutiGiroTest {
	@Test
	void byEveryBin() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, 2000);
		int rounds = 0;
		for (int start = 0; start < census.size() && rounds < 6; start += 331) {
			Resident first = census.residents().get(start);
			List<Long> bins = new ArrayList<>();
			for (Resident r : census.residents()) {
				if (r.home() != null && Math.hypot(r.home().doorX() - first.home().doorX(), r.home().doorZ() - first.home().doorZ()) < 40 && bins.size() < Rifiuti.ROUND) {
					long door = BlockPos.asLong(r.home().doorX() + 1, 65, r.home().doorZ() + 1);
					if (!bins.contains(door)) {
						bins.add(door);
					}
				}
			}
			Rifiuti.Giro g = Rifiuti.plan(CityRepository.get(), bins, first.home().doorX() + 20, first.home().doorZ() + 20);
			if (g == null) {
				continue;
			}
			rounds++;
			assertNotNull(g.path);
			assertTrue(g.length() > 10 && g.length() <= 1200, "length " + g.length());
			int taken = 0;
			for (int k = 0; k < g.stops.length; k++) {
				assertTrue(k == 0 || g.stops[k] >= g.stops[k - 1], "the stops in order");
				assertTrue(g.stops[k] <= g.length());
				taken += g.bins.get(k).size();
			}
			assertTrue(taken >= bins.size() - 2, "almost every bin has its stop: " + taken + " of " + bins.size());
		}
		assertTrue(rounds >= 3, "rounds worked out: " + rounds);
	}
}
