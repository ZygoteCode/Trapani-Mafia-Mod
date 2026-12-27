package it.trapanimafia.armi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;

/** Room for some people to stand near a point (phase 29 [AR-25, AR-27]): in the open, off the road, all on one level, a step from each other. */
public final class Largo {
	/** Whether somebody could stand on a column as the world is now. */
	public interface Libera {
		boolean di(int x, int y, int z);
	}

	private Largo() {
	}

	/** The world as it is: nothing in the way of the feet nor of the head. False where it has not been read yet. */
	public static Libera mondo(ServerLevel city) {
		return (x, y, z) -> {
			if (city.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) {
				return false;
			}
			BlockPos at = new BlockPos(x, y, z);
			return city.getBlockState(at).getCollisionShape(city, at).isEmpty() && city.getBlockState(at.above()).getCollisionShape(city, at.above()).isEmpty();
		};
	}

	/**
	 * The places, as x, y, z and the way each looks (0 north, 1 east, 2 south, 3 west), towards the middle of them; fewer than asked for where there is no room. The two columns round the point itself stay free: it may be a door.
	 *
	 * @param reach how far from the point one looks for the first of them
	 */
	public static List<int[]> di(int px, int pz, int many, int reach, Libera world) {
		CityRepository.Loaded l = CityRepository.at(px, pz);
		List<int[]> out = new ArrayList<>();
		if (l == null) {
			return out;
		}
		List<int[]> near = new ArrayList<>();
		for (int dx = -reach; dx <= reach; dx++) {
			for (int dz = -reach; dz <= reach; dz++) {
				if (dx * dx + dz * dz <= reach * reach && dx * dx + dz * dz >= 5) {
					near.add(new int[] {px + dx, pz + dz});
				}
			}
		}
		near.sort(java.util.Comparator.comparingInt((int[] a) -> (a[0] - px) * (a[0] - px) + (a[1] - pz) * (a[1] - pz)).thenComparingInt(a -> a[0]).thenComparingInt(a -> a[1]));
		for (int[] first : near) {
			if (!buona(l, first[0], first[1], world)) {
				continue;
			}
			out.clear();
			int y0 = CityTerrain.standY(first[0], first[1]);
			out.add(new int[] {first[0], y0, first[1], 0});
			for (int r = 2; r <= 5 && out.size() < many; r++) {
				for (int k = 0; k < 12 && out.size() < many; k++) {
					int x = first[0] + (int) Math.round(r * Math.cos(k * Math.PI / 6)), z = first[1] + (int) Math.round(r * Math.sin(k * Math.PI / 6));
					if (Math.hypot(x - px, z - pz) > 1.6 && out.stream().allMatch(o -> Math.hypot(o[0] - x, o[2] - z) >= 1.9) && Math.abs(CityTerrain.standY(x, z) - y0) <= 1 && buona(l, x, z, world)) {
						out.add(new int[] {x, CityTerrain.standY(x, z), z, 0});
					}
				}
			}
			if (out.size() >= many) {
				break;
			}
		}
		double mx = out.stream().mapToInt(o -> o[0]).average().orElse(0), mz = out.stream().mapToInt(o -> o[2]).average().orElse(0);
		out.forEach(o -> o[3] = verso(mx - o[0], mz - o[2]));
		return out;
	}

	/** Before the door of a place of the map, in the open: {x, z, the quarter it looks to}. A palace says where its gate is, and one goes some steps out; the others have a leaf in a wall. */
	public static int[] soglia(CityRepository.Loaded l, it.trapanimafia.world.city.CityFeatures.Poi p) {
		for (it.trapanimafia.world.gen.monument.Monument m : it.trapanimafia.world.gen.monument.Monument.all(l.data())) {
			if (p.building() < 0 && m.covers(p.blockX(), p.blockZ())) {
				int[] gate = m.entrance();
				double dx = gate[0] - p.blockX(), dz = gate[1] - p.blockZ(), n = Math.max(1, Math.hypot(dx, dz));
				return new int[] {gate[0] + (int) Math.round(dx / n * 4), gate[1] + (int) Math.round(dz / n * 4), verso(dx, dz)};
			}
		}
		int[] out = it.trapanimafia.world.guide.Guida.door(l, p);
		if (p.building() >= 0) {
			var lot = it.trapanimafia.world.gen.Houses.nearestDoor(l.data().buildings().get(p.building()), p.blockX(), p.blockZ());
			if (lot != null) {
				return new int[] {out[0], out[1], verso(out[0] - lot.doorX(), out[1] - lot.doorZ())};
			}
		}
		return new int[] {out[0], out[1], 2};
	}

	/** The quarter of the wind of a way: 0 north, 1 east, 2 south, 3 west. */
	public static int verso(double dx, double dz) {
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	private static boolean buona(CityRepository.Loaded l, int x, int z, Libera world) {
		if (!l.data().landMask().isLand(x, z) || CityTerrain.built(l.data(), l.index(), x, z)) {
			return false;
		}
		for (int w : l.index().roads(x - 2, z - 2, x + 2, z + 2)) {
			var way = l.data().roads().get(w);
			if (way.kind().carriesCars() && way.line().distance(x * 10 + 5, z * 10 + 5) < way.widthDm() / 2.0 + 4) {
				return false;
			}
		}
		return world.di(x, CityTerrain.standY(x, z), z);
	}
}
