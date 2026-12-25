package it.trapanimafia.world.gen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The small ports of the province (phase 20 [PV-37]): Mazara with its trawlers along the canal, Marsala, Castellammare, San Vito, the islands, down to the landing of
 * Bonagia (data/trapani_mafia/provincia/porti.json). In a port the ground by the water is a quay, with its kerb, its bollards and, where there are fishermen, their
 * nets; along the quays lie the trawlers, that one can go aboard of, and the gozzi. Where each lies follows from the coast. Pure functions of the dataset.
 */
public final class Porti {
	/**
	 * A port.
	 *
	 * @param pescherecci how many trawlers lie there at most
	 * @param gozzi       of a hundred places for a small boat along its quays, how many have one
	 * @param reti        whether the fishermen leave their gear on the quays
	 * @param pontili     whether its narrow piers are floating pontoons
	 */
	public record Porto(String id, String nome, String comune, int x, int z, int raggio, int pescherecci, int gozzi, boolean reti, boolean pontili) {
	}

	/** Where a boat lies: its middle, the way its bow looks (the yaw of the game), which of its colours. */
	public record Ormeggio(double x, double z, float yaw, int livrea) {
	}

	/** What lies along the quays of a dataset: the trawlers, the gozzi, the columns under the deck of the trawlers. */
	public record Barche(List<Ormeggio> pescherecci, List<Ormeggio> gozzi, Set<Long> ponti) {
	}

	/** A trawler: half its length and half its width, how far its side is from the quay; the same of a gozzo. Its deck, from the bow to the stern and from side to side. */
	public static final double HALF_LONG = 12.2, HALF_WIDE = 3.3;
	private static final double FENDERS = 0.7, GOZZO_LONG = 2.7, GOZZO_WIDE = 1.0;
	/** How many colours the trawlers have. */
	public static final int LIVREE = 4;
	/** No boat lies so near to where the hydrofoils and the ferries come in. */
	private static final double FERRY = 30;

	private static final List<Porto> ALL;

	static {
		List<Porto> out = new ArrayList<>();
		try (var in = Porti.class.getResourceAsStream("/data/trapani_mafia/provincia/porti.json")) {
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(java.util.Objects.requireNonNull(in, "porti.json"), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("porti")) {
				JsonObject o = e.getAsJsonObject();
				out.add(new Porto(o.get("id").getAsString(), o.get("nome").getAsString(), o.get("comune").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("raggio").getAsInt(),
						o.get("pescherecci").getAsInt(), o.get("gozzi").getAsInt(), o.get("reti").getAsBoolean(), o.get("pontili").getAsBoolean()));
			}
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: provincia/porti.json", e);
		}
		ALL = List.copyOf(out);
	}

	private static final Derivato<Barche> KEPT = new Derivato<>(Porti::moor);

	private Porti() {
	}

	public static List<Porto> all() {
		return ALL;
	}

	/** The port a column is in, or null. */
	public static Porto at(int x, int z) {
		for (Porto p : ALL) {
			long dx = x - p.x, dz = z - p.z;
			if (dx * dx + dz * dz < (long) p.raggio * p.raggio) {
				return p;
			}
		}
		return null;
	}

	public static Barche barche(CityData data, CityIndex index) {
		return KEPT.of(data, index);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Whether a column is under the deck of a trawler. */
	public static boolean ponte(CityData data, CityIndex index, int x, int z) {
		return at(x, z) != null && barche(data, index).ponti.contains(key(x, z));
	}

	/** Whether the fishermen leave their gear on the quay there: all along it in Mazara, on some stretches elsewhere. */
	static boolean reti(int x, int z) {
		Porto p = at(x, z);
		return p != null && p.reti && (p.pescherecci > 20 || CityHash.at(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 0x7E7E) % 100 < 45);
	}

	// ------------------------------------------------------------------ where the boats lie

	private static Barche moor(CityData data, CityIndex index) {
		List<Ormeggio> trawlers = new ArrayList<>(), small = new ArrayList<>();
		for (Porto p : ALL) {
			if (p.x + p.raggio < data.regionMinX() || p.x - p.raggio >= data.regionMaxX() || p.z + p.raggio < data.regionMinZ() || p.z - p.raggio >= data.regionMaxZ()) {
				continue;
			}
			List<double[]> quay = quay(data, index, p);
			List<Poi> ferries = data.pois().stream().filter(q -> q.kind() == PoiKind.FERRY_TERMINAL && Math.hypot(q.blockX() - p.x, q.blockZ() - p.z) < p.raggio + 60).toList();
			int left = own(data, p.x, p.z) ? p.pescherecci : 0; // a port on the edge of two maps has them all on that of its middle
			for (double[] q : quay) {
				if (left <= 0) {
					break;
				}
				Ormeggio o = lie(data, q, HALF_LONG, HALF_WIDE, FENDERS, LIVREE);
				if (o != null && own(data, o.x, o.z) && ferries.stream().noneMatch(f -> Math.hypot(f.blockX() - o.x, f.blockZ() - o.z) < FERRY) && free(o, HALF_LONG, HALF_WIDE, trawlers, HALF_LONG, HALF_WIDE)) {
					trawlers.add(o);
					left--;
				}
			}
			for (double[] q : quay) {
				if (CityHash.at((int) Math.floor(q[0]), (int) Math.floor(q[1]), 0x6022) % 100 >= p.gozzi) {
					continue;
				}
				Ormeggio o = lie(data, q, GOZZO_LONG, GOZZO_WIDE, 0.5, 4);
				if (o != null && ferries.stream().noneMatch(f -> Math.hypot(f.blockX() - o.x, f.blockZ() - o.z) < FERRY * 0.7) && free(o, GOZZO_LONG, GOZZO_WIDE, trawlers, HALF_LONG, HALF_WIDE)
						&& free(o, GOZZO_LONG + 0.8, GOZZO_WIDE, small, GOZZO_LONG, GOZZO_WIDE)) {
					small.add(o);
				}
			}
		}
		Set<Long> decks = new HashSet<>();
		for (Ormeggio o : trawlers) {
			double rad = Math.toRadians(o.yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
			for (int bz = (int) Math.floor(o.z - 13); bz <= o.z + 13; bz++) {
				for (int bx = (int) Math.floor(o.x - 13); bx <= o.x + 13; bx++) {
					double dx = bx + 0.5 - o.x, dz = bz + 0.5 - o.z, along = dx * fx + dz * fz, across = Math.abs(dx * -fz + dz * fx);
					// the bow comes to a point
					double wide = along < 4.2 ? 2.7 : 2.7 * (1 - (along - 4.2) / 7.6);
					if (along > -11.3 && along < 11.4 && across < wide) {
						decks.add(key(bx, bz));
					}
				}
			}
		}
		return new Barche(List.copyOf(trawlers), List.copyOf(small), decks);
	}

	/** The water against the quays of a port, {x, z, nx, nz}: the middle of the column and the way from the land to the water; in an order that jumps about, the same always. */
	private static List<double[]> quay(CityData data, CityIndex index, Porto p) {
		var land = data.landMask();
		List<double[]> out = new ArrayList<>();
		Set<Long> edge = new HashSet<>();
		for (int z = Math.max(p.z - p.raggio, data.regionMinZ() + 14); z < Math.min(p.z + p.raggio, data.regionMaxZ() - 14); z++) {
			for (int x = Math.max(p.x - p.raggio, data.regionMinX() + 14); x < Math.min(p.x + p.raggio, data.regionMaxX() - 14); x++) {
				if (at(x, z) != p || land.isLand(x, z) || !(land.isLand(x - 1, z) || land.isLand(x + 1, z) || land.isLand(x, z - 1) || land.isLand(x, z + 1))) {
					continue;
				}
				double nx = 0, nz = 0;
				int lx = 0, lz = 0, n = 0;
				for (int oz = -5; oz <= 5; oz++) {
					for (int ox = -5; ox <= 5; ox++) {
						if (ox * ox + oz * oz <= 30 && land.isLand(x + ox, z + oz)) {
							double d = Math.max(1, Math.hypot(ox, oz));
							nx -= ox / d;
							nz -= oz / d;
							lx += ox;
							lz += oz;
							n++;
						}
					}
				}
				double l = Math.hypot(nx, nz);
				edge.add(key(x, z));
				if (n == 0 || l < 6 || beach(data, index, x + Math.round((float) lx / n), z + Math.round((float) lz / n))) {
					continue; // a spike of land, a corner between two walls, or sand
				}
				out.add(new double[] {x + 0.5, z + 0.5, nx / l, nz / l});
			}
		}
		// the line of the quay, from the edge ten blocks each way: the steps of the blocks do not turn it
		for (double[] q : out) {
			int x = (int) Math.floor(q[0]), z = (int) Math.floor(q[1]), n = 0;
			double mx = 0, mz = 0, xx = 0, xz = 0, zz = 0;
			for (int oz = -10; oz <= 10; oz++) {
				for (int ox = -10; ox <= 10; ox++) {
					if (edge.contains(key(x + ox, z + oz))) {
						n++;
						mx += ox;
						mz += oz;
						xx += ox * ox;
						xz += ox * oz;
						zz += oz * oz;
					}
				}
			}
			mx /= n;
			mz /= n;
			double turn = 0.5 * Math.atan2(2 * (xz / n - mx * mz), xx / n - mx * mx - zz / n + mz * mz), nx = -Math.sin(turn), nz = Math.cos(turn);
			if (Math.abs(nx * q[2] + nz * q[3]) > 0.8) { // else it is a corner: the way the land lies says more
				double side = Math.signum(nx * q[2] + nz * q[3]);
				q[2] = nx * side;
				q[3] = nz * side;
			}
		}
		out.sort(java.util.Comparator.comparingInt(q -> CityHash.at((int) Math.floor(q[0]), (int) Math.floor(q[1]), 0x6021)));
		return out;
	}

	private static boolean beach(CityData data, CityIndex index, int x, int z) {
		if (index != null) {
			for (int a : index.areas(x - 1, z - 1, x + 1, z + 1)) {
				Area area = data.areas().get(a);
				if ((area.kind() == AreaKind.BEACH || area.kind() == AreaKind.SAND || area.kind() == AreaKind.BARE_ROCK) && area.shape().containsBlock(x, z)) {
					return true;
				}
			}
		}
		return false;
	}

	/** A boat beside a point of the quay, along it: null where the quay turns, or where there is no water enough. */
	private static Ormeggio lie(CityData data, double[] q, double half, double wide, double fenders, int colours) {
		var land = data.landMask();
		double nx = q[2], nz = q[3], tx = -nz, tz = nx, out = wide + fenders - 0.5, cx = q[0] + nx * out, cz = q[1] + nz * out;
		for (double a = -half - 0.6; a <= half + 0.6; a += Math.min(1, half / 3)) {
			for (double c = -wide - 0.2; c <= wide + 1.2; c += Math.min(1.1, wide)) {
				if (land.isLand((int) Math.floor(cx + tx * a + nx * c), (int) Math.floor(cz + tz * a + nz * c))) {
					return null;
				}
			}
		}
		// the quay goes on behind its whole side
		for (double a : new double[] {-half * 0.75, 0, half * 0.75}) {
			double b = -wide - fenders - 1.6;
			if (!land.isLand((int) Math.floor(cx + tx * a + nx * b), (int) Math.floor(cz + tz * a + nz * b))) {
				return null;
			}
		}
		HarbourWorks works = HarbourWorks.of(data);
		for (double a = -half; a <= half; a += 1.2) {
			for (double c = -wide; c <= wide; c += wide) {
				int bx = (int) Math.floor(cx + tx * a + nx * c), bz = (int) Math.floor(cz + tz * a + nz * c);
				if (works.floor(bx, bz) > 0 || works.pile(bx, bz) || works.mole(bx, bz)) {
					return null;
				}
			}
		}
		int h = CityHash.at((int) Math.floor(cx), (int) Math.floor(cz), 0x6023);
		double way = h % 2 == 0 ? 1 : -1;
		return new Ormeggio(cx, cz, (float) Math.toDegrees(Math.atan2(-tx * way, tz * way)), (h >> 3) % colours);
	}

	/** Whether all that is around a trawler is built from this dataset, and not from the one beside it, which reaches as far as here too: a boat lies there once, and its deck is whole. */
	private static boolean own(CityData data, double x, double z) {
		it.trapanimafia.world.CityRepository.Loaded city = it.trapanimafia.world.CityRepository.get();
		boolean town = city != null && city.data() == data;
		int side = it.trapanimafia.world.CityRepository.SIDE, c = Math.floorDiv((data.regionMinX() + data.regionMaxX()) / 2, side), r = Math.floorDiv((data.regionMinZ() + data.regionMaxZ()) / 2, side);
		for (int k = 0; k < 4; k++) {
			int bx = (int) Math.floor(x) + (k % 2 == 0 ? -13 : 13), bz = (int) Math.floor(z) + (k < 2 ? -13 : 13);
			boolean in = city != null && city.data().inRegion(bx, bz);
			if (town ? !in : in || Math.floorDiv(bx, side) != c || Math.floorDiv(bz, side) != r) {
				return false;
			}
		}
		return true;
	}

	/** Whether a boat does not touch any of the others. */
	private static boolean free(Ormeggio o, double half, double wide, List<Ormeggio> others, double theirHalf, double theirWide) {
		double rad = Math.toRadians(o.yaw), fx = -Math.sin(rad), fz = Math.cos(rad);
		for (Ormeggio e : others) {
			if (Math.hypot(e.x - o.x, e.z - o.z) > half + theirHalf + 2) {
				continue;
			}
			double r2 = Math.toRadians(e.yaw), ex = -Math.sin(r2), ez = Math.cos(r2);
			for (double a = -half; a <= half; a += Math.max(0.5, half / 5)) {
				double dx = o.x + fx * a - e.x, dz = o.z + fz * a - e.z, along = Math.abs(dx * ex + dz * ez), across = Math.abs(dx * -ez + dz * ex);
				if (along < theirHalf + wide + 0.8 && across < theirWide + wide + 0.8) {
					return false;
				}
			}
		}
		return true;
	}
}
