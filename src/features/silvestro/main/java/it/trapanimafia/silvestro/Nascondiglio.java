package it.trapanimafia.silvestro;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.OpenGround.Where;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

/** Where a dog hides that has run away from the bangs (phase 31 [CB-33]): a corner between two walls, some streets from home, that one can always walk to. Pure on the map. */
final class Nascondiglio {
	/** Not nearer home than this and not farther. */
	static final int DA = 34, A = 105;
	/** So many columns one must be able to walk on from there: no yard that is shut on all sides. */
	static final int LARGO = 140;
	private static final int[][] LATI = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

	private Nascondiglio() {
	}

	private static boolean libera(CityData data, CityIndex index, int x, int z) {
		return OpenGround.free(data, index, x, z, Where.PEOPLE);
	}

	/** How many walls a column has about it. */
	static int muri(CityData data, CityIndex index, int x, int z) {
		int out = 0;
		for (int[] d : LATI) {
			out += CityTerrain.built(data, index, x + d[0], z + d[1]) ? 1 : 0;
		}
		return out;
	}

	/** Whether one gets out of there on foot: enough open columns joined to it, the roads too, no step higher than one. */
	static boolean raggiunge(CityData data, CityIndex index, int x, int z) {
		Deque<int[]> next = new ArrayDeque<>(List.of(new int[] {x, z}));
		Set<Long> seen = new HashSet<>(Set.of((long) x << 32 | z & 0xFFFFFFFFL));
		while (!next.isEmpty() && seen.size() < LARGO) {
			int[] at = next.poll();
			for (int[] d : LATI) {
				int nx = at[0] + d[0], nz = at[1] + d[1];
				if (CityTerrain.land(data, nx, nz) && !CityTerrain.built(data, index, nx, nz) && Math.abs(CityTerrain.standY(nx, nz) - CityTerrain.standY(at[0], at[1])) <= 1 && seen.add((long) nx << 32 | nz & 0xFFFFFFFFL)) {
					next.add(new int[] {nx, nz});
				}
			}
		}
		return seen.size() >= LARGO;
	}

	/** The place, as x and z, for a dog that lives at a door; at the worst a step from it. */
	static int[] cerca(CityData data, CityIndex index, int doorX, int doorZ, long seed) {
		SplittableRandom r = new SplittableRandom(seed);
		List<int[]> second = new ArrayList<>();
		for (int k = 0; k < 900; k++) {
			double a = r.nextDouble() * Math.PI * 2, far = DA + (A - DA) * Math.sqrt(r.nextDouble());
			int x = doorX + (int) Math.round(Math.cos(a) * far), z = doorZ + (int) Math.round(Math.sin(a) * far);
			for (int step = 0; step < 6 && muri(data, index, x, z) == 0; step++) { // on to the nearest wall that way
				x += (int) Math.signum(Math.cos(a));
				z += (int) Math.signum(Math.sin(a));
			}
			int walls = muri(data, index, x, z);
			if (walls == 0 || !libera(data, index, x, z) || !raggiunge(data, index, x, z)) {
				continue;
			}
			if (walls >= 2) {
				return new int[] {x, z};
			}
			second.add(new int[] {x, z});
		}
		if (!second.isEmpty()) {
			return second.getFirst();
		}
		int[] out = CityTerrain.doorSide(data, index, doorX, doorZ);
		return out == null ? new int[] {doorX, doorZ} : new int[] {out[0], out[1]};
	}
}
