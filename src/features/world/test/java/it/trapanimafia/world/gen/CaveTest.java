package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The quarries of all the province up to their edges, and beyond: the ground round them is made for every chunk that touches one (a square with its middle outside stopped the generation, found by walking to every door on 25 December 2026). */
class CaveTest {
	@Test
	void everySquareOfEveryQuarry() {
		int quarries = 0, squares = 0, things = 0;
		for (int r = -14; r <= 14; r++) {
			for (int c = -14; c <= 14; c++) {
				CityRepository.Loaded city = CityRepository.square(c, r);
				if (city == null) {
					continue;
				}
				for (Cave.Cava q : Cave.near(city.data(), Integer.MIN_VALUE / 2, Integer.MIN_VALUE / 2, Integer.MAX_VALUE / 2, Integer.MAX_VALUE / 2)) {
					quarries++;
					int cx0 = Math.floorDiv(q.shape().minX / 10, Cave.LATO) - 2, cx1 = Math.floorDiv(q.shape().maxX / 10, Cave.LATO) + 2;
					int cz0 = Math.floorDiv(q.shape().minZ / 10, Cave.LATO) - 2, cz1 = Math.floorDiv(q.shape().maxZ / 10, Cave.LATO) + 2;
					for (int cz = cz0; cz <= cz1; cz++) {
						for (int cx = cx0; cx <= cx1; cx++) {
							squares++;
							for (Cave.Cosa o : Cave.cose(q, cx, cz)) {
								things++;
								assertTrue(q.shape().containsBlock(o.x(), o.z()), o + " outside its quarry");
							}
							for (int k = 0; k < 4; k++) {
								int x = cx * Cave.LATO + k % 2 * (Cave.LATO - 1), z = cz * Cave.LATO + k / 2 * (Cave.LATO - 1);
								Cave.y(q, x, z);
								Cave.mucchio(q, x, z);
							}
						}
					}
				}
			}
		}
		System.out.println("cave: " + quarries + ", quadrati " + squares + ", cose " + things);
		assertTrue(quarries > 20 && things > 50, quarries + " " + things);
	}
}
