package it.trapanimafia.provincia;

import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who rides the kite on the lagoon [SO 6]. */
class KiteTest {
	private static boolean mare(double x, double z) {
		CityRepository.Loaded data = CityRepository.at((int) x, (int) z);
		return data != null && data.data().inRegion((int) Math.floor(x), (int) Math.floor(z)) && !data.data().landMask().isLand((int) Math.floor(x), (int) Math.floor(z));
	}

	/** {@code TRAPANI_KITE=1}: looks for the water of the lagoon where there is room for all of them, not far from the shore. */
	@Test
	void where() {
		if (System.getenv("TRAPANI_KITE") == null) {
			return;
		}
		List<String> out = new ArrayList<>();
		double w = Math.sqrt(0.5);
		for (int x = -5000; x < -3500; x += 30) {
			for (int z = 13300; z < 15600; z += 30) {
				if (!mare(x, z)) {
					continue;
				}
				int wet = 0, all = 0;
				for (double a = -Kite.REACH - 6; a <= Kite.REACH + 6; a += 10) {
					for (double b = -Kite.LANE * 5; b <= Kite.LANE * 5; b += 10) {
						all++;
						wet += mare(x + a * w + b * w, z - a * w + b * w) ? 1 : 0;
					}
				}
				if (wet < all) {
					continue;
				}
				double shore = 9999;
				for (int d = 70; d < 260 && shore > 9000; d += 10) {
					for (int q = 0; q < 16; q++) {
						double px = x + d * Math.cos(q * Math.PI / 8), pz = z + d * Math.sin(q * Math.PI / 8);
						if (!mare(px, pz)) {
							shore = d;
						}
					}
				}
				if (shore < 9000) {
					out.add(String.format(java.util.Locale.ROOT, "%05.0f %05.0f %d,%d", shore, Math.hypot(x + 3930, z - 14370), x, z));
				}
			}
		}
		out.stream().sorted().limit(24).forEach(s -> System.out.println("  KITE " + s));
	}

	@Test
	void onTheWaterAndNeverALeap() throws Exception {
		int jumps = 0;
		for (int k = 0; k < Kite.QUANTI; k++) {
			Kite.Posa last = null;
			for (double t = 0; t < 240; t += 0.05) {
				Kite.Posa p = Kite.posa(k, t);
				if (last != null) {
					double step = Math.hypot(p.x() - last.x(), p.z() - last.z());
					assertTrue(step < 1.1, k + " at " + t + ": " + step);
					double sail = Math.sqrt(Math.pow(p.vela()[0] - last.vela()[0], 2) + Math.pow(p.vela()[1] - last.vela()[1], 2) + Math.pow(p.vela()[2] - last.vela()[2], 2));
					assertTrue(sail < 7, "the sail of " + k + " at " + t + ": " + sail);
				}
				jumps += last != null && last.y() < 65 && p.y() >= 65 ? 1 : 0;
				if (Math.floorMod((int) (t * 20), 40) == 0) {
					assertTrue(mare(p.x(), p.z()), "on dry land: " + k + " at " + p.x() + "," + p.z());
				}
				last = p;
			}
		}
		System.out.println("  salti in quattro minuti: " + jumps);
		// for the picture
		StringBuilder s = new StringBuilder("[");
		for (int k = 0; k < Kite.QUANTI; k++) {
			for (Kite.Faccia f : Kite.disegno(k, 63.4)) {
				s.append(s.length() > 1 ? "," : "").append("[").append(f.colore()).append(",").append(java.util.Arrays.toString(f.normale())).append(",").append(java.util.Arrays.deepToString(f.punti())).append("]");
			}
		}
		Files.createDirectories(Path.of("build/anteprime-gente"));
		Files.writeString(Path.of("build/anteprime-gente/kite.json"), s.append("]").toString());
	}
}
