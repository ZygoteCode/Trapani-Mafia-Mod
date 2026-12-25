package it.trapanimafia.world.gen;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.gen.monument.Monument;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Where the wedges that make the askew fronts one plane (TF-6, {@code CityChunkBuilder.cunei}) come down to the street: whoever puts a chair, a bin or a stall by a wall asks here first, and stands a
 * step farther out. From the data alone.
 */
public final class Cunei {
	private static final Derivato<ConcurrentHashMap<Integer, Fronts>> KEPT = new Derivato<>((data, index) -> new ConcurrentHashMap<>());

	private Cunei() {
	}

	/** Whether a wedge stands on the ground of a column. */
	public static boolean qui(CityData data, CityIndex index, int x, int z) {
		for (Fronts.Side side : Fronts.Side.values()) {
			int wx = x - side.dx, wz = z - side.dz;
			for (int b : index.buildings(wx, wz, wx, wz)) {
				if (!data.buildings().get(b).shape().containsBlock(wx, wz) || Monument.ofBuilding(data, b) != null) {
					continue;
				}
				Fronts.Front front = KEPT.of(data).computeIfAbsent(b, k -> Fronts.of(data.buildings().get(k), (px, pz) -> !CityTerrain.built(data, index, px, pz))).at(wx, wz, side);
				if (front == null || front.cuneo(front.column(wx, wz)) == null) {
					continue;
				}
				boolean narrow = false; // in a lane less than four blocks wide they are only over one's head
				for (int far = 1; far <= 3 && !narrow; far++) {
					narrow = CityTerrain.built(data, index, x + side.dx * far, z + side.dz * far);
				}
				if (!narrow) {
					return true;
				}
			}
		}
		return false;
	}
}
