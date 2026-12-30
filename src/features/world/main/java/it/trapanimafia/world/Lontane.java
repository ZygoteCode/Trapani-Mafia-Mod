package it.trapanimafia.world;

import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CaseViste;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.CityFeatures.Tree;
import it.trapanimafia.world.city.TreeKind;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Palette;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The houses of a town as one sees them from beyond the pieces of world the game keeps (phase 33): a box for each front, as wide and as high as the house it stands for, with the colour
 * its plaster has; the streets between them, and the trees along these. From Erice, from the salt pans, from the sea there was a plain the colour of sand where Trapani is.
 * {@link Panorama} draws them among its hills, far ones first.
 * <p>
 * Worked out once for each piece of the map, aside. Pure.
 */
final class Lontane {
	private static final Derivato<Lontane> KEPT = new Derivato<>(Lontane::new);
	private static final String COLOURS = "/data/trapani_mafia/city/colori_lontani.json";
	private static final int PLASTER = 0xD9CDB6, TERRACE = 0xA9A59C;
	/** At most so many fronts on a side of a block of houses: the others would be thinner than one can tell. From what depth a block has houses back to back, in blocks. */
	private static final int FRONTS = 12;
	private static final double TWO_ROWS = 7;
	/** The streets in pieces so long, in decimetres; their colours: the asphalt, and the paving of those on foot. */
	private static final double PIECE = 500;
	private static final int ASPHALT = 0x74777A, PAVING = 0xB3AA9A;
	private static volatile Map<String, Integer> colours;

	/** The streets: from (x0, z0) to (x1, z1), half as wide as this, how high at the two ends, the colour. */
	final int streets;
	final double[] sx0, sz0, sx1, sz1, half, sy0, sy1;
	final int[] paved;
	/** The trees: the middle of the crown, the ground, how tall, half as wide as this, the colour. */
	final int trees;
	final float[] tx, tz, ty, tall, crown;
	final int[] leaves;
	final int n;
	/** The middle; the two half sides, {x, z} each; the ground at the door and the edge of the roof, as heights of the world. */
	final double[] x, z, ax, az, bx, bz, foot, top;
	final int[] wall, roof;
	final byte[] floors;
	/** Which have a roof of tiles, and not a terrace with its parapet. */
	final boolean[] tiled;

	static Lontane of(CityRepository.Loaded city) {
		return KEPT.of(city.data(), city.index());
	}

	private Lontane(CityData data, CityIndex index) {
		List<double[]> boxes = new ArrayList<>();
		List<int[]> looks = new ArrayList<>();
		for (int i = 0; i < data.buildings().size(); i++) {
			Building b = data.buildings().get(i);
			if (b.height() < 2 || b.lots().isEmpty()) {
				continue;
			}
			double[] box = box(b.shape().ringX(0), b.shape().ringZ(0));
			int ground = CityTerrain.lotY(data, index, i, 0) + 1;
			boolean mountain = data.city() && House.onTheMountain(ground - 1);
			// the houses of a block stand along its two long sides, each where its own middle is
			double along = Math.hypot(box[2], box[3]), deep = Math.hypot(box[4], box[5]);
			int rows = b.lots().size() >= 4 && deep >= TWO_ROWS ? 2 : 1;
			for (int row = 0; row < rows; row++) {
				List<double[]> of = new ArrayList<>(); // {where along, which lot}
				for (int lot = 0; lot < b.lots().size(); lot++) {
					double dx = b.lots().get(lot).seedXDm() / 10.0 - box[0], dz = b.lots().get(lot).seedZDm() / 10.0 - box[1];
					if (rows == 1 || (dx * box[4] + dz * box[5] < 0) == (row == 0)) {
						of.add(new double[] {Math.clamp((dx * box[2] + dz * box[3]) / Math.max(0.01, along * along), -1, 1), lot});
					}
				}
				if (of.isEmpty()) {
					of.add(new double[] {0, 0});
				}
				of.sort(java.util.Comparator.comparingDouble(o -> o[0]));
				int every = (of.size() + FRONTS - 1) / FRONTS;
				double from = -1, across = rows == 1 ? 0 : row == 0 ? -0.5 : 0.5, share = rows == 1 ? 1 : 0.5;
				for (int k = 0; k < of.size(); k += every) {
					double to = k + every >= of.size() ? 1 : Math.max(from, (of.get(k + every - 1)[0] + of.get(k + every)[0]) / 2), t = (from + to) / 2, wide = (to - from) / 2;
					from = to;
					if (wide * along < 0.6) {
						continue;
					}
					int lot = (int) of.get(k)[1], high = b.lotHeight(lot);
					boolean tiled = !House.flat(b, high, mountain);
					Palette p = mountain ? Palette.erice(b, b.lots().get(lot).style()) : Palette.of(b, CaseViste.style(b, lot), b.lotEpoch(lot), lot);
					boxes.add(new double[] {box[0] + box[2] * t + box[4] * across, box[1] + box[3] * t + box[5] * across, box[2] * wide, box[3] * wide, box[4] * share, box[5] * share, ground - 2,
							ground + high + (tiled ? 2 : 0)});
					looks.add(new int[] {colour(p.wall(), PLASTER), colour(tiled ? p.tiles() : p.roof(), TERRACE) | (tiled ? 1 << 24 : 0), Math.clamp(b.lotLevels(lot), 1, 20)});
				}
			}
		}
		List<double[]> ways = new ArrayList<>();
		for (Road r : data.roads()) {
			if (!r.kind().carriesCars() && r.kind() != RoadKind.PEDESTRIAN || r.kind() == RoadKind.TRACK || r.hasFlag(CityEnums.FLAG_TUNNEL) || r.layer() < 0) {
				continue;
			}
			for (int s = 1; s < r.line().size(); s++) {
				double x0 = r.line().x(s - 1), z0 = r.line().z(s - 1), dx = r.line().x(s) - x0, dz = r.line().z(s) - z0;
				int pieces = Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) / PIECE));
				for (int k = 0; k < pieces; k++) {
					double ax0 = (x0 + dx * k / pieces) / 10, az0 = (z0 + dz * k / pieces) / 10, ax1 = (x0 + dx * (k + 1) / pieces) / 10, az1 = (z0 + dz * (k + 1) / pieces) / 10;
					ways.add(new double[] {ax0, az0, ax1, az1, StreetLevels.halfWidthDm(r) / 10, CityTerrain.terrainAt(ax0, az0) + 1.1, CityTerrain.terrainAt(ax1, az1) + 1.1, r.kind() == RoadKind.PEDESTRIAN ? PAVING : ASPHALT});
				}
			}
		}
		streets = ways.size();
		sx0 = new double[streets];
		sz0 = new double[streets];
		sx1 = new double[streets];
		sz1 = new double[streets];
		half = new double[streets];
		sy0 = new double[streets];
		sy1 = new double[streets];
		paved = new int[streets];
		for (int k = 0; k < streets; k++) {
			double[] w = ways.get(k);
			sx0[k] = w[0];
			sz0[k] = w[1];
			sx1[k] = w[2];
			sz1[k] = w[3];
			half[k] = w[4];
			sy0[k] = w[5];
			sy1[k] = w[6];
			paved[k] = (int) w[7];
		}
		trees = data.trees().size();
		tx = new float[trees];
		tz = new float[trees];
		ty = new float[trees];
		tall = new float[trees];
		crown = new float[trees];
		leaves = new int[trees];
		for (int k = 0; k < trees; k++) {
			Tree t = data.trees().get(k);
			TreeKind kind = t.species() < 0 ? TreeKind.of("Ficus") : TreeKind.of(data.string(t.species()));
			tx[k] = t.xDm() / 10f;
			tz[k] = t.zDm() / 10f;
			ty[k] = CityTerrain.terrainAt(tx[k], tz[k]) + 1;
			tall[k] = t.heightDm() > 0 ? Math.clamp(t.heightDm() / 10f, 3, 22) : kind == null ? 7 : kind.metres;
			crown[k] = Math.clamp(tall[k] * 0.32f, 1.4f, 4.5f);
			leaves[k] = Panorama.lit(0x54703F, 0.86 + 0.28 * (CityHash.at(k, trees, 0x7EE) % 100) / 100.0);
		}
		n = boxes.size();
		x = new double[n];
		z = new double[n];
		ax = new double[n];
		az = new double[n];
		bx = new double[n];
		bz = new double[n];
		foot = new double[n];
		top = new double[n];
		wall = new int[n];
		roof = new int[n];
		floors = new byte[n];
		tiled = new boolean[n];
		for (int k = 0; k < n; k++) {
			double[] b = boxes.get(k);
			x[k] = b[0];
			z[k] = b[1];
			ax[k] = b[2];
			az[k] = b[3];
			bx[k] = b[4];
			bz[k] = b[5];
			foot[k] = b[6];
			top[k] = b[7];
			int[] l = looks.get(k);
			// no two plasters of the same tin are the same after a few summers
			double tone = 0.94 + 0.1 * (CityHash.at(k, n, 0x10A7) % 100) / 100.0;
			wall[k] = Panorama.lit(l[0], tone);
			roof[k] = Panorama.lit(l[1] & 0xFFFFFF, tone);
			tiled[k] = l[1] >>> 24 != 0;
			floors[k] = (byte) l[2];
		}
	}

	/** The smallest rectangle round a ring of points in decimetres: {middle x, z, half of the longer side x, z, half of the other x, z}, in blocks. */
	static double[] box(int[] px, int[] pz) {
		double[] best = null;
		double least = Double.MAX_VALUE;
		int n = px.length;
		for (int i = 0; i < n; i++) {
			int j = (i + 1) % n;
			double dx = px[j] - px[i], dz = pz[j] - pz[i], len = Math.hypot(dx, dz);
			if (len < 5) {
				continue;
			}
			dx /= len;
			dz /= len;
			double u0 = Double.MAX_VALUE, u1 = -Double.MAX_VALUE, v0 = Double.MAX_VALUE, v1 = -Double.MAX_VALUE;
			for (int k = 0; k < n; k++) {
				double u = px[k] * dx + pz[k] * dz, v = -px[k] * dz + pz[k] * dx;
				u0 = Math.min(u0, u);
				u1 = Math.max(u1, u);
				v0 = Math.min(v0, v);
				v1 = Math.max(v1, v);
			}
			double area = (u1 - u0) * (v1 - v0);
			if (area < least) {
				least = area;
				double u = (u0 + u1) / 2, v = (v0 + v1) / 2, hu = (u1 - u0) / 20, hv = (v1 - v0) / 20;
				double[] along = {dx * hu, dz * hu}, across = {-dz * hv, dx * hv};
				boolean turned = hv > hu;
				best = new double[] {(u * dx - v * dz) / 10, (u * dz + v * dx) / 10, turned ? across[0] : along[0], turned ? across[1] : along[1], turned ? along[0] : across[0], turned ? along[1] : across[1]};
			}
		}
		return best != null ? best : new double[] {px[0] / 10.0, pz[0] / 10.0, 0.5, 0, 0, 0.5};
	}

	private static int colour(BlockState state, int or) {
		return colours().getOrDefault(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), or);
	}

	/** The colour each material has on the whole (tools/gen_colori_lontani.py). */
	static Map<String, Integer> colours() {
		Map<String, Integer> all = colours;
		if (all == null) {
			Map<String, Integer> read = new HashMap<>();
			try (InputStream in = Lontane.class.getResourceAsStream(COLOURS)) {
				if (in != null) {
					JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().entrySet().forEach(e -> read.put(e.getKey(), Integer.parseInt(e.getValue().getAsString(), 16)));
				}
			} catch (IOException e) {
				it.trapanimafia.TrapaniMafiaMod.LOGGER.warn("The colours of the far houses cannot be read: {}", e.getMessage());
			}
			colours = all = Map.copyOf(read);
		}
		return all;
	}
}
