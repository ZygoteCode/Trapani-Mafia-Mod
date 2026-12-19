package it.trapanimafia.world.gen;

import it.trapanimafia.world.ChiomaBlock;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.city.TreeKind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The trees of Trapani by species (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-13; catalogue VE-01..VE-12), built block
 * by block from the foot of the trunk, in absolute heights, so a crown stays whole over a slope. Every choice comes
 * from a hash of the position: each chunk builds its own share of a tree that crosses its border and the shares meet.
 * Used for the trees of OpenStreetMap and for those of parks, gardens, groves and cemeteries.
 */
final class Trees {
	/** Writes the tree, block by block, where nothing stands yet and only inside the chunk being built. */
	interface Placer {
		void put(int x, int y, int z, BlockState state);
	}

	private static final BlockState PALE_LOG = Blocks.PALE_OAK_LOG.defaultBlockState();
	private static final BlockState PALE_WOOD = Blocks.PALE_OAK_WOOD.defaultBlockState();
	private static final BlockState PALE_FENCE = Blocks.PALE_OAK_FENCE.defaultBlockState();
	private static final BlockState OLIVE_LOG = Blocks.DARK_OAK_LOG.defaultBlockState();
	private static final BlockState PINE_LOG = Blocks.SPRUCE_LOG.defaultBlockState();
	private static final BlockState GARDEN_LOG = Blocks.OAK_LOG.defaultBlockState();

	private Trees() {
	}

	/** The height in blocks: the one OSM gives, or the usual one of the kind, varied by a sixth either way. */
	static int height(TreeKind kind, int heightDm, int hash) {
		int h = heightDm > 0 ? Math.round(heightDm / 10f) : kind.metres;
		h = h * (85 + Math.floorMod(hash, 31)) / 100;
		return Math.max(kind == TreeKind.PALMA_NANA ? 1 : 2, Math.min(28, h));
	}

	/**
	 * Builds a tree of {@code kind} whose trunk rises from the ground block (x, ground, z); no part of it reaches
	 * farther than {@code maxRadius} blocks from the trunk.
	 */
	static void build(TreeKind kind, int x, int ground, int z, int height, int maxRadius, Placer p) {
		switch (kind) {
			case ERITRINA -> broad(x, ground, z, height, maxRadius, trunk(), leaves(Verde.FOGLIE_ERITRINA), 0.45, 0.62, 3, p);
			case FICUS_GRANDE -> greatFicus(x, ground, z, height, maxRadius, p);
			case FICUS -> rowFicus(x, ground, z, height, maxRadius, p);
			case FICUS_TONDO -> roundFicus(x, ground, z, height, maxRadius, p);
			case LATIFOGLIA -> broad(x, ground, z, height, maxRadius, trunk(), leaves(Verde.FOGLIE_FICUS), 0.35, 0.8, 2, p);
			case AGRUMI -> broad(x, ground, z, height, Math.min(maxRadius, 2), GARDEN_LOG, leaves(Verde.FOGLIE_AGRUMI), 0.5, 0.9, 0, p);
			case WASHINGTONIA -> palm(x, ground, z, height, 2, maxRadius, Verde.TRONCO_WASHINGTONIA, Verde.CHIOMA_WASHINGTONIA, Chiome.WASHINGTONIA, p);
			case PHOENIX_CANARIENSIS -> palm(x, ground, z, height, 3, maxRadius, Verde.TRONCO_CANARIE, Verde.CHIOMA_CANARIE, Chiome.CANARIE, p);
			case PALMA_NANA -> p.put(x, ground + 1, z, Verde.PALMA_NANA.part(0, Direction.from2DDataValue(CityHash.at(x, z, 73) % 4)));
			case PHOENIX_DACTYLIFERA -> palm(x, ground, z, height, 3, maxRadius, Verde.TRONCO_DATTERO, Verde.CHIOMA_DATTERO, Chiome.DATTERO, p);
			case OLIVO -> olive(x, ground, z, height, maxRadius, p);
			case PINO -> stonePine(x, ground, z, height, maxRadius, p);
			case OLEANDRO -> shrub(x, ground, z, height, leaves(Verde.FOGLIE_OLEANDRO), p);
			case ARAUCARIA -> araucaria(x, ground, z, height, maxRadius, p);
			case CIPRESSO -> cypress(x, ground, z, height, p);
			case CONIFERA -> conifer(x, ground, z, height, maxRadius, p);
		}
	}

	/** The light bark of the trees of the streets, as thick as a trunk (registered after this class may be read). */
	private static BlockState trunk() {
		return it.trapanimafia.world.Materiali.TRONCO_SOTTILE.defaultBlockState();
	}

	private static BlockState leaves(Block block) {
		return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	private static boolean chance(int x, int y, int z, int salt, double p) {
		return CityHash.at(x * 31 + y, z * 17 - y, salt) % 1000 < p * 1000;
	}

	private static void column(int x, int z, int from, int to, BlockState state, Placer p) {
		for (int y = from; y <= to; y++) {
			p.put(x, y, z, state);
		}
	}

	/** A line of wood from one point to another (branches, limbs, leaning trunks). */
	private static void limb(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state, Placer p) {
		int n = Math.max(Math.abs(x1 - x0), Math.max(Math.abs(y1 - y0), Math.abs(z1 - z0)));
		for (int s = 0; s <= n; s++) {
			double f = n == 0 ? 0 : (double) s / n;
			p.put((int) Math.round(x0 + (x1 - x0) * f), (int) Math.round(y0 + (y1 - y0) * f), (int) Math.round(z0 + (z1 - z0) * f), state);
		}
	}

	/**
	 * A broad crown on a trunk: an ellipsoid of leaves, flattened, as wide as {@code spread} of the height, filled with
	 * {@code density}; {@code limbs} branches run from the top of the trunk into it.
	 */
	private static void broad(int x, int g, int z, int h, int maxRadius, BlockState log, BlockState leaves, double spread, double density,
							  int limbs, Placer p) {
		int trunk = Math.max(1, (int) Math.round(h * 0.45));
		int r = Math.max(1, Math.min(maxRadius, (int) Math.round(h * spread)));
		int crown = Math.max(2, h - trunk + 1);
		column(x, z, g + 1, g + trunk + 1, log, p);
		int seed = CityHash.at(x, z, 71);
		for (int k = 0; k < limbs; k++) {
			double a = Math.toRadians(seed % 360 + k * 360.0 / limbs);
			int ex = x + (int) Math.round(Math.cos(a) * r * 0.55), ez = z + (int) Math.round(Math.sin(a) * r * 0.55);
			limb(x, g + trunk, z, ex, g + trunk + Math.max(1, crown / 3), ez, log, p);
		}
		double cy = crown * 0.45;
		for (int oy = 0; oy <= crown; oy++) {
			double v = (oy - cy) / Math.max(1.0, crown - cy);
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					double d = (ox * ox + oz * oz) / (double) (r * r) + v * v;
					if (d > 1.0 || !chance(x + ox, g + trunk + oy, z + oz, 5, d > 0.7 ? density * 0.75 : density)) {
						continue;
					}
					p.put(x + ox, g + trunk + oy, z + oz, leaves);
				}
			}
		}
	}

	/**
	 * The ficus of the avenues (VE-03), as in the photographs of Via Fardella: pruned every year to a flat hedge two metres and a half
	 * over the street, on a short light trunk that forks; the crown of each touches the next.
	 */
	private static void rowFicus(int x, int g, int z, int h, int maxRadius, Placer p) {
		int seed = CityHash.at(x, z, 76), top = g + Math.clamp(h, 5, 6) + (seed >> 4) % 2, r = Math.min(maxRadius, 3);
		column(x, z, g + 1, g + 3, trunk(), p);
		int fx = (seed & 1) == 0 ? 1 : -1, fz = (seed & 2) == 0 ? 1 : -1;
		limb(x, g + 3, z, x + fx, g + 4, z, trunk(), p);
		limb(x, g + 3, z, x, g + 4, z + fz, trunk(), p);
		limb(x, g + 3, z, x - fx, g + 5, z - fz, trunk(), p);
		BlockState leaves = leaves(Verde.FOGLIE_FICUS);
		for (int y = g + 3; y <= top; y++) {
			int wide = y == g + 3 || y == top ? r - 1 : r;
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					int d = ox * ox + oz * oz;
					if (d <= wide * wide + 1 && chance(x + ox, y, z + oz, 5, y == g + 3 ? 0.8 : d > wide * wide - 2 ? 0.85 : 0.97)) {
						p.put(x + ox, y, z + oz, leaves);
					}
				}
			}
		}
	}

	/** A ficus of the squares, left to grow: from two metres up the trunk forks into three or four limbs that hold a dome of leaves, wide and dense. */
	private static void roundFicus(int x, int g, int z, int h, int maxRadius, Placer p) {
		int seed = CityHash.at(x, z, 77), fork = g + 2 + seed % 2, r = Math.max(2, Math.min(Math.min(maxRadius, 4), (int) Math.round(h * 0.45)));
		column(x, z, g + 1, fork, trunk(), p);
		int limbs = 3 + (seed >> 3) % 2;
		for (int k = 0; k < limbs; k++) {
			double a = Math.toRadians(seed % 90 + k * 360.0 / limbs);
			limb(x, fork, z, x + (int) Math.round(Math.cos(a) * r * 0.5), fork + 2, z + (int) Math.round(Math.sin(a) * r * 0.5), trunk(), p);
		}
		BlockState leaves = leaves(Verde.FOGLIE_FICUS);
		double low = fork + 1, top = g + h, middle = low + (top - low) * 0.4;
		for (int y = (int) low; y <= top; y++) {
			double v = y < middle ? (middle - y) / (middle - low + 0.8) : (y - middle) / (top - middle + 0.5);
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					double d = (ox * ox + oz * oz) / ((r + 0.3) * (r + 0.3)) + v * v;
					if (d <= 1 && chance(x + ox, y, z + oz, 5, d > 0.75 ? 0.82 : 0.96)) {
						p.put(x + ox, y, z + oz, leaves);
					}
				}
			}
		}
	}

	/** The great ficus of the Villa Margherita: two-block trunk, buttresses, limbs, a vast dome and aerial roots (VE-02). */
	private static void greatFicus(int x, int g, int z, int h, int maxRadius, Placer p) {
		int trunk = Math.max(3, (int) Math.round(h * 0.38));
		int r = Math.max(4, Math.min(maxRadius, (int) Math.round(h * 0.8)));
		for (int dz = 0; dz <= 1; dz++) {
			for (int dx = 0; dx <= 1; dx++) {
				column(x + dx, z + dz, g + 1, g + trunk, PALE_WOOD, p);
			}
		}
		int seed = CityHash.at(x, z, 72);
		// buttresses: fins of wood that run out from the foot and sink into the ground
		for (int k = 0; k < 6; k++) {
			double a = Math.toRadians(seed % 60 + k * 60);
			for (int s = 1; s <= 4; s++) {
				int bx = x + (int) Math.round(Math.cos(a) * (s + 0.5)), bz = z + (int) Math.round(Math.sin(a) * (s + 0.5));
				column(bx, bz, g + 1, g + Math.max(1, 3 - s), PALE_WOOD, p);
			}
		}
		// limbs, almost level, into the crown
		for (int k = 0; k < 8; k++) {
			double a = Math.toRadians(seed % 45 + k * 45);
			limb(x, g + trunk, z, x + (int) Math.round(Math.cos(a) * r * 0.7), g + trunk + 2, z + (int) Math.round(Math.sin(a) * r * 0.7), PALE_LOG, p);
		}
		int crown = Math.max(4, h - trunk);
		for (int oy = 0; oy <= crown; oy++) {
			double v = oy / (double) crown;
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					double d = (ox * ox + oz * oz) / (double) (r * r) + v * v * 1.15;
					if (d <= 1.0 && chance(x + ox, g + trunk + oy, z + oz, 6, d > 0.8 ? 0.7 : 0.93)) {
						p.put(x + ox, g + trunk + oy, z + oz, leaves(Verde.FOGLIE_FICUS));
					}
				}
			}
		}
		// aerial roots hanging from the underside of the crown; some reach the ground and become pillars
		for (int k = 0; k < r * 3; k++) {
			int hx = x + Math.floorMod(CityHash.at(x, z, 100 + k), 2 * r - 1) - (r - 1);
			int hz = z + Math.floorMod(CityHash.at(x, z, 200 + k), 2 * r - 1) - (r - 1);
			if ((hx - x) * (hx - x) + (hz - z) * (hz - z) < 9 || (hx - x) * (hx - x) + (hz - z) * (hz - z) > (r - 1) * (r - 1)) {
				continue;
			}
			boolean pillar = CityHash.at(hx, hz, 7) % 5 == 0;
			int from = pillar ? g + 1 : g + trunk - 1 - CityHash.at(hx, hz, 8) % 3;
			column(hx, hz, from, g + trunk - 1, pillar ? PALE_LOG : PALE_FENCE, p);
		}
	}

	private static final int[][] EIGHT = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};

	/**
	 * A palm (VE-04 to VE-06): its slim trunk and, on the top of it, the crown of fronds, one of its four ways round. The height is that
	 * of the tips of the highest fronds, {@code above} the trunk.
	 */
	private static void palm(int x, int g, int z, int h, int above, int maxRadius, Block trunk, ChiomaBlock crown, int[][] parts, Placer p) {
		int top = g + Math.max(2, h - above);
		column(x, z, g + 1, top, trunk.defaultBlockState(), p);
		Direction facing = Direction.from2DDataValue(CityHash.at(x, z, 73) % 4);
		for (int k = 0; k < parts.length; k++) {
			int[] o = Chiome.turned(parts[k], facing);
			if (Math.max(Math.abs(o[0]), Math.abs(o[2])) < maxRadius) {
				p.put(x + o[0], top + 1 + o[1], z + o[2], crown.part(k, facing));
			}
		}
	}

	/** The olive: a short gnarled trunk that forks, a rounded silver crown (VE-07). */
	private static void olive(int x, int g, int z, int h, int maxRadius, Placer p) {
		int seed = CityHash.at(x, z, 74);
		int fx = (seed & 1) == 0 ? 1 : -1, fz = (seed & 2) == 0 ? 1 : 0;
		column(x, z, g + 1, g + 2, OLIVE_LOG, p);
		limb(x, g + 2, z, x + fx, g + 3, z + fz, OLIVE_LOG, p);
		limb(x, g + 2, z, x - fx, g + 3, z - fz + (fz == 0 ? 1 : 0), OLIVE_LOG, p);
		int r = Math.max(1, Math.min(maxRadius, h / 2));
		BlockState silver = leaves(Verde.FOGLIE_OLIVO);
		for (int oy = 3; oy <= Math.max(4, h); oy++) {
			double v = (oy - (h + 3) / 2.0) / Math.max(1.0, (h - 3) / 2.0 + 0.5);
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					double d = (ox * ox + oz * oz) / (double) (r * r) + v * v;
					if (d <= 1.05 && chance(x + ox, g + oy, z + oz, 10, 0.72)) {
						p.put(x + ox, g + oy, z + oz, silver);
					}
				}
			}
		}
	}

	/** The stone pine: a tall bare trunk, a little leaning, under a flat umbrella of needles (VE-08). */
	private static void stonePine(int x, int g, int z, int h, int maxRadius, Placer p) {
		int seed = CityHash.at(x, z, 75);
		int lx = (seed & 1) == 0 ? 1 : -1, lz = (seed & 2) == 0 ? 1 : -1;
		int trunk = Math.max(3, h - 3);
		limb(x, g + 1, z, x, g + trunk / 2, z, PINE_LOG, p);
		limb(x, g + trunk / 2, z, x + lx, g + trunk, z + lz, PINE_LOG, p);
		int cx = x + lx, cz = z + lz, cy = g + trunk + 1;
		int r = Math.max(2, Math.min(maxRadius, (int) Math.round(h * 0.42)));
		for (int k = 0; k < 4; k++) {
			double a = Math.toRadians(seed % 90 + k * 90);
			limb(cx, cy - 1, cz, cx + (int) Math.round(Math.cos(a) * r * 0.5), cy, cz + (int) Math.round(Math.sin(a) * r * 0.5), PINE_LOG, p);
		}
		BlockState needles = leaves(Verde.FOGLIE_PINO);
		for (int layer = 0; layer < 3; layer++) {
			int lr = r - layer;
			for (int oz = -lr; oz <= lr; oz++) {
				for (int ox = -lr; ox <= lr; ox++) {
					if (ox * ox + oz * oz <= lr * lr + 1 && chance(cx + ox, cy + layer, cz + oz, 11, layer == 2 ? 0.6 : 0.88)) {
						p.put(cx + ox, cy + layer, cz + oz, needles);
					}
				}
			}
		}
	}

	/** A shrub of leaves and flowers (the oleander, VE-09). */
	private static void shrub(int x, int g, int z, int h, BlockState leaves, Placer p) {
		int height = Math.max(2, Math.min(4, h));
		for (int oy = 1; oy <= height; oy++) {
			int r = oy == height ? 1 : 2;
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					if (ox * ox + oz * oz <= r * r && chance(x + ox, g + oy, z + oz, 12, oy == 1 ? 0.6 : 0.8)) {
						p.put(x + ox, g + oy, z + oz, leaves);
					}
				}
			}
		}
	}

	/** The araucaria: a straight trunk with whorls of branches, shorter towards the top (VE-11). */
	private static void araucaria(int x, int g, int z, int h, int maxRadius, Placer p) {
		int top = g + Math.max(6, h);
		column(x, z, g + 1, top, PINE_LOG, p);
		BlockState needles = leaves(Verde.FOGLIE_PINO);
		int r0 = Math.max(2, Math.min(maxRadius, h / 4));
		for (int y = g + 4; y <= top; y += 2) {
			int r = Math.max(1, (int) Math.round(r0 * (top - y) / (double) (top - g - 4)));
			for (int[] d : EIGHT) {
				for (int s = 1; s <= (d[0] != 0 && d[1] != 0 ? Math.max(1, r * 2 / 3) : r); s++) {
					p.put(x + d[0] * s, y - (s == r && r > 1 ? 1 : 0), z + d[1] * s, needles);
				}
			}
		}
		p.put(x, top + 1, z, needles);
	}

	/** The cypress of the cemeteries: a narrow dark column. */
	private static void cypress(int x, int g, int z, int h, Placer p) {
		int top = g + Math.max(4, h);
		column(x, z, g + 1, top - 1, PINE_LOG, p);
		BlockState needles = leaves(Verde.FOGLIE_PINO);
		for (int y = g + 2; y <= top; y++) {
			boolean narrow = y >= top - 1 || y == g + 2;
			for (int[] d : EIGHT) {
				if (narrow && d[0] != 0 && d[1] != 0) {
					continue;
				}
				if (d[0] != 0 && d[1] != 0 && !chance(x + d[0], y, z + d[1], 13, 0.5)) {
					continue;
				}
				p.put(x + d[0], y, z + d[1], needles);
			}
		}
		p.put(x, top, z, needles);
		p.put(x, top + 1, z, needles);
	}

	/** A conifer of unknown species: a cone of needles. */
	private static void conifer(int x, int g, int z, int h, int maxRadius, Placer p) {
		int top = g + Math.max(4, h);
		column(x, z, g + 1, top - 1, PINE_LOG, p);
		BlockState needles = leaves(Verde.FOGLIE_PINO);
		int r0 = Math.max(1, Math.min(maxRadius, h / 3));
		for (int y = g + 3; y <= top; y++) {
			int r = (int) Math.round(r0 * (top - y) / (double) Math.max(1, top - g - 3));
			for (int oz = -r; oz <= r; oz++) {
				for (int ox = -r; ox <= r; ox++) {
					if (ox * ox + oz * oz <= r * r + 1 && chance(x + ox, y, z + oz, 14, 0.85)) {
						p.put(x + ox, y, z + oz, needles);
					}
				}
			}
		}
		p.put(x, top, z, needles);
	}
}
