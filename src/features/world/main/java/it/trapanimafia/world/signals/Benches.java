package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.gen.SeaWalls;

import java.util.ArrayList;
import java.util.List;

/**
 * Benches at the real benches of OpenStreetMap ({@code amenity=bench}): two seats side by side facing the nearest
 * street or footpath, with an armrest at each end, never inside a building or on the carriageway. Pure function of
 * the dataset (unit-tested in {@code BenchesTest}); the generator builds them and the citizens sit on them.
 */
public final class Benches {
	/**
	 * What a citizen can sit on (tag {@code trapani_mafia:sedute}): the stairs of the first benches and the bench of
	 * the Villa of the furniture.
	 */
	public static final net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> SEATS = net.minecraft.tags.TagKey.create(
			net.minecraft.core.registries.Registries.BLOCK, it.trapanimafia.core.TrapaniIds.id("sedute"));

	/** True if a citizen can sit on this block. */
	public static boolean seat(net.minecraft.world.level.block.state.BlockState state) {
		return state.is(SEATS);
	}

	/** How far a bench looks for the street it faces, in blocks. */
	static final double LOOK = 20;

	/**
	 * A bench: seat cells A and B (side by side), the direction the sitters face as a unit vector (fx, fz: one of the
	 * two is zero), the OpenStreetMap reference of the bench, and whether it is one of those of stone on the sea walls (E-07).
	 */
	public record Bench(long ref, int ax, int az, int bx, int bz, int fx, int fz, boolean stone) {
		public int axisX() {
			return bx - ax;
		}

		public int axisZ() {
			return bz - az;
		}

		public int seatX(int seat) {
			return seat == 0 ? ax : bx;
		}

		public int seatZ(int seat) {
			return seat == 0 ? az : bz;
		}

		/** Minecraft yaw of someone sitting on the bench. */
		public float yaw() {
			return (float) Math.toDegrees(Math.atan2(-fx, fz));
		}
	}

	private static volatile CityData cachedFor;
	private static volatile List<Bench> cached = List.of();

	private Benches() {
	}

	public static List<Bench> of(CityData data, CityIndex index) {
		if (cachedFor != data) {
			synchronized (Benches.class) {
				if (cachedFor != data) {
					cached = List.copyOf(plan(data, index));
					cachedFor = data;
				}
			}
		}
		return cached;
	}

	public static List<Bench> plan(CityData data, CityIndex index) {
		List<Bench> out = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.BENCH) {
				Bench b = place(data, index, p);
				if (b != null) {
					out.add(b);
				}
			}
		}
		return out;
	}

	/** The bench nearest to (x, z) within {@code max} blocks, or null. */
	public static Bench nearest(List<Bench> benches, double x, double z, double max) {
		Bench best = null;
		double bestD = max * max;
		for (Bench b : benches) {
			double d = (b.ax() + 0.5 - x) * (b.ax() + 0.5 - x) + (b.az() + 0.5 - z) * (b.az() + 0.5 - z);
			if (d < bestD) {
				bestD = d;
				best = b;
			}
		}
		return best;
	}

	private static Bench place(CityData data, CityIndex index, Poi p) {
		int x = p.blockX(), z = p.blockZ();
		// on the promenade of a rampart (the Mura di Tramontana) the benches look at the sea
		int[] f = SeaWalls.towardsSea(data, index, SeaWalls.of(data, index), x + 0.5, z + 0.5);
		boolean sea = f != null;
		if (f == null) {
			f = facing(data, index, x + 0.5, z + 0.5);
		}
		int fx = f[0], fz = f[1];
		// the seats run across the facing direction
		int ux = fz != 0 ? 1 : 0, uz = fx != 0 ? 1 : 0;
		for (int r = 0; r <= 2; r++) {
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
						continue;
					}
					int cx = x + dx, cz = z + dz;
					if (free(data, index, cx - ux, cz - uz) && free(data, index, cx, cz) && free(data, index, cx + ux, cz + uz)
							&& free(data, index, cx + 2 * ux, cz + 2 * uz)) {
						return new Bench(p.osmRef(), cx, cz, cx + ux, cz + uz, fx, fz, sea);
					}
				}
			}
		}
		return null;
	}

	private static boolean free(CityData data, CityIndex index, int x, int z) {
		return !BusStops.insideBuilding(data, index, x, z) && BusStops.offCarriageway(data, index, x + 0.5, z + 0.5)
				&& !byBarrier(data, index, x + 0.5, z + 0.5);
	}

	/**
	 * True next to a wall, a city wall, a fence or a hedge, which the generator builds solid. The top of a rampart
	 * (the Mura di Tramontana) is a promenade at street level: there only the parapet on the sea side and the rocks
	 * below count, and the landward half of the wall is free.
	 */
	static boolean byBarrier(CityData data, CityIndex index, double x, double z) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		SeaWalls.Plan sea = SeaWalls.of(data, index);
		for (int i : index.barriers(bx - 3, bz - 3, bx + 3, bz + 3)) {
			var b = data.barriers().get(i);
			if (b.line().size() < 2) {
				continue;
			}
			if (sea.rampart(i)) {
				double s = SeaWalls.seaward(data, sea, new int[]{i}, x, z);
				if (!Double.isNaN(s) && s > 0) {
					return true;
				}
			} else if (SignalPlan.distanceSq(b.line(), x, z) < 1.6 * 1.6) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Cardinal unit vector from (x, z) towards the nearest street or path within {@link #LOOK} blocks. A bench standing
	 * on the path itself faces across it; with no path around it faces south.
	 */
	static int[] facing(CityData data, CityIndex index, double x, double z) {
		Road best = null;
		double bestD = LOOK * LOOK;
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		for (int ri : index.roads(bx - (int) LOOK, bz - (int) LOOK, bx + (int) LOOK, bz + (int) LOOK)) {
			Road r = data.roads().get(ri);
			if (r.layer() != 0 || r.kind() == RoadKind.PIER || r.line().size() < 2) {
				continue;
			}
			double d = SignalPlan.distanceSq(r.line(), x, z);
			if (d < bestD) {
				bestD = d;
				best = r;
			}
		}
		if (best == null) {
			return new int[]{0, 1};
		}
		double[] q = BusStops.nearestPoint(best, x, z);
		double dx = q[0] - x, dz = q[1] - z;
		if (dx * dx + dz * dz < 1.0) {
			// on the path: face across it, perpendicular to the nearest segment
			var l = best.line();
			int i = 1;
			double seg = Double.MAX_VALUE;
			for (int k = 1; k < l.size(); k++) {
				double mx = (l.x(k - 1) + l.x(k)) / 20.0, mz = (l.z(k - 1) + l.z(k)) / 20.0;
				double d = (mx - x) * (mx - x) + (mz - z) * (mz - z);
				if (d < seg) {
					seg = d;
					i = k;
				}
			}
			double sx = (l.x(i) - l.x(i - 1)) / 10.0, sz = (l.z(i) - l.z(i - 1)) / 10.0;
			dx = -sz;
			dz = sx;
		}
		if (Math.abs(dx) < 1e-9 && Math.abs(dz) < 1e-9) {
			return new int[]{0, 1};
		}
		return Math.abs(dx) >= Math.abs(dz) ? new int[]{dx > 0 ? 1 : -1, 0} : new int[]{0, dz > 0 ? 1 : -1};
	}
}
