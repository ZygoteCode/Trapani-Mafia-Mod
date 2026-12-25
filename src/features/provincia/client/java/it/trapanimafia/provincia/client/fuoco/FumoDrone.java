package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/** The smoke of the fires as the drone sees it from above (phase 26 [VF-48]): puffs that come off the cells that burn, grow and go with the wind, like those of {@link FuocoClient}, fewer. Pure. */
final class FumoDrone {
	private static final int SBUFFI = 54, VITA = 420;

	private FumoDrone() {
	}

	/** A fire: its corner, the cells that burn, how many they are, the wind. */
	record Focolaio(int x0, int z0, int[] vive, double wx, double wz) {
	}

	static List<VistaDrone.Sbuffo> sbuffi(List<Incendio> fires, double time) {
		return di(fires.stream().map(f -> {
			int[] live = java.util.stream.IntStream.range(0, f.state.length).filter(i -> f.state[i] == Incendio.ACCESA).toArray();
			return new Focolaio(f.x0, f.z0, live, f.wx(), f.wz());
		}).toList(), time);
	}

	static List<VistaDrone.Sbuffo> di(List<Focolaio> fires, double time) {
		List<VistaDrone.Sbuffo> out = new ArrayList<>();
		for (Focolaio f : fires) {
			if (f.vive.length == 0) {
				continue;
			}
			double strong = Math.clamp(f.vive.length / 170.0, 0.12, 1);
			for (int k = 0; k < SBUFFI; k++) {
				double at = time + k * (double) VITA / SBUFFI, age = at % VITA / VITA;
				int h = CityHash.at(k, (int) (at / VITA), 0x5A0), from = f.vive[(int) ((long) (h & 0xFFFF) % Math.min(9, f.vive.length) * f.vive.length / Math.min(9, f.vive.length))];
				double x = f.x0 + (from % Incendio.SIDE + 0.5) * Incendio.CELL, z = f.z0 + (from / Incendio.SIDE + 0.5) * Incendio.CELL;
				double up = Math.pow(age, 0.8) * (40 + 150 * strong), lean = up * 0.95 * age + 6 * age;
				out.add(new VistaDrone.Sbuffo(x + f.wx * lean + Math.sin(age * 9 + k) * (2 + 8 * age), CityTerrain.terrainY((int) x, (int) z) + 5 + up, z + f.wz * lean + Math.cos(age * 8 + k) * (2 + 8 * age), 4 + age * (13 + 26 * strong),
						(int) (84 + 96 * age + (h >> 14 & 15)), Math.min(1, age * 9) * Math.pow(1 - age, 1.1) * (0.5 + 0.3 * strong)));
			}
		}
		return out;
	}
}
