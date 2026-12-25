package it.trapanimafia.provincia;

import it.trapanimafia.factions.Faction;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Those who belong to a group, in the towns: a few, anywhere, of any group: no town is ever paired with one [phase 12]. */
class AffiliatiTest {
	@Test
	void anyGroupAnywhere() {
		int[][] towns = {{40200, 5200}, {-7000, 23300}, {5500, 40000}};
		for (int[] at : towns) {
			Map<Faction, Integer> n = new EnumMap<>(Faction.class);
			int all = 0, grown = 0;
			for (Paesani.Gente g : Paesani.around(at[0], at[1], 42)) {
				for (Resident r : g.census().residents()) {
					grown++;
					Faction f = Affiliati.di(r);
					if (f != null) {
						n.merge(f, 1, Integer::sum);
						all++;
					}
				}
			}
			System.out.println("  attorno a " + at[0] + "," + at[1] + ": " + all + " su " + grown + " " + n);
			assertTrue(all < grown / 200, "a few: " + all + " of " + grown);
			int most = n.values().stream().mapToInt(Integer::intValue).max().orElse(0);
			assertTrue(all < 12 || most < all * 0.62, "of no group more than of the others: " + n);
		}
	}
}
