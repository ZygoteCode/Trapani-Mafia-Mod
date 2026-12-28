package it.trapanimafia.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The slope of the streets (phase 32-bis [NC2-13]): where a street climbs the generator lays its paving in pieces a quarter of a block high, and here the top of each piece leans on its four corners, so
 * that one goes up a plane and not a flight of small steps. A corner is as high as the pavings round it on the average, but only of those that can be reached on foot one from the other: the wall that
 * holds a terrace stays a wall, a kerb a kerb. Who draws the street, who walks on it and the wheels ask here. The blocks of the world are what they were.
 */
public final class Pendio {
	/** Where the streets are drawn and felt as slopes: nowhere, in a street of the slope of Erice, everywhere. */
	private static volatile it.trapanimafia.world.gen.Linea.Dove dove = it.trapanimafia.world.gen.Linea.Dove.PROVA;
	/** The street of the trial. */
	public static final int[] PROVA = {3770, -70, 3860, 90};
	/** The highest step between two pavings that are one street. */
	private static final double PASSO = 0.5626;
	/** The step between two pieces of a slope, where the street climbs so fast that half a block would be too much. */
	private static final double QUARTO = 0.3126;
	private static final int NIENTE = 0, BASSA = 1, INTERA = 2, PEZZO = 3;
	private static Set<Block> lastre;

	private Pendio() {
	}

	public static void dove(it.trapanimafia.world.gen.Linea.Dove where) {
		dove = where;
	}

	public static it.trapanimafia.world.gen.Linea.Dove dove() {
		return dove;
	}

	private static boolean qui(int x, int z) {
		return dove == it.trapanimafia.world.gen.Linea.Dove.TUTTO || dove != it.trapanimafia.world.gen.Linea.Dove.NO && x >= PROVA[0] && z >= PROVA[1] && x < PROVA[2] && z < PROVA[3];
	}

	private static boolean lastra(BlockState s) {
		Set<Block> all = lastre;
		if (all == null) {
			lastre = all = Set.of(Materiali.LASTRE_GRIGIE_LASTRA, Materiali.BASOLE_LASTRA, Materiali.ASFALTO_LASTRA, Materiali.MARCIAPIEDE_LASTRA, Materiali.MARCIAPIEDE_ROSSO_LASTRA, Materiali.AUTOBLOCCANTI_LASTRA,
					Materiali.LASTRE_BANCHINA_LASTRA, Materiali.BATTUTO_LASTRA);
		}
		return s.getBlock() instanceof SlabBlock && s.getValue(SlabBlock.TYPE) == SlabType.BOTTOM && all.contains(s.getBlock());
	}

	/** What a block is of a street: nothing, a carriageway between its pavements, a paving as high as its block, a piece of a slope. The cobbles of Erice go up by steps, as they do. */
	private static int genere(BlockState s) {
		if (s.getBlock() instanceof StradaBlock) {
			return s.is(Materiali.CIOTTOLI) || s.is(Materiali.RIQUADRI_ERICE) ? NIENTE : StradaBlock.slope(s) ? PEZZO : StradaBlock.low(s) ? BASSA : INTERA;
		}
		return lastra(s) ? PEZZO : NIENTE;
	}

	/** How high a paving is where it lies flat, in blocks. */
	public static double alto(BlockState s) {
		return s.getBlock() instanceof SlabBlock ? s.getValue(SlabBlock.TYPE) == SlabType.BOTTOM ? 0.5 : 1 : StradaBlock.high(s);
	}

	/** Whether a block is a paving that may lean. */
	public static boolean puo(BlockState s) {
		return genere(s) != NIENTE;
	}

	/** Whether a block lies flat on the paving, and leans with it: the paint. */
	public static boolean steso(BlockState s) {
		return s.getBlock() instanceof RigaBlock;
	}

	/** The pavings of nine columns about a block: how high they are and of which kind; nothing where there is none within {@code reach} blocks up or down. */
	private static final class Intorno {
		final double[] cima = new double[9];
		final int[] genere = new int[9];
		boolean pezzi;

		Intorno(BlockGetter level, int x, int y, int z, BlockState own, int reach) {
			BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
			for (int i = 0; i < 9; i++) {
				int cx = x + i % 3 - 1, cz = z + i / 3 - 1;
				for (int up = reach; up >= -reach && genere[i] == NIENTE; up--) {
					BlockState s = i == 4 && up == 0 ? own : i == 4 ? null : level.getBlockState(p.set(cx, y + up, cz));
					int k = s == null ? NIENTE : Pendio.genere(s);
					if (k != NIENTE) {
						genere[i] = k;
						cima[i] = y + up + alto(s);
						pezzi |= k == PEZZO;
					}
				}
			}
			// a slab from which one goes up is half of a step; anywhere else it is a doorstep, a bench, a table
			for (int i = 0; i < 9; i++) {
				if (genere[i] == PEZZO && cima[i] - Math.floor(cima[i]) == 0.5 && (i == 4 ? lastra(own) : lastra(level.getBlockState(p.set(x + i % 3 - 1, (int) Math.floor(cima[i]), z + i / 3 - 1))))
						&& !mezzo(level, x + i % 3 - 1, (int) Math.floor(cima[i]), z + i / 3 - 1, true)) {
					genere[i] = NIENTE;
				}
			}
		}

		private boolean unite(int a, int b, double step) {
			return genere[a] != NIENTE && genere[b] != NIENTE && genere[a] + genere[b] != BASSA + INTERA && Math.abs(cima[a] - cima[b]) <= step;
		}

		/** How high the corner of the middle column is towards {@code dx}, {@code dz} (-1 or 1). */
		double angolo(int dx, int dz) {
			double wide = media(4 + dx, 4 + dz * 3, 4 + dx + dz * 3, PASSO);
			return Double.isNaN(wide) ? media(4 + dx, 4 + dz * 3, 4 + dx + dz * 3, QUARTO) : wide;
		}

		/** The mean height of the pavings round a corner that are one street with the middle one; not a number if one of them would be moved by more than half a block: they all find the same. */
		private double media(int b, int c, int d, double step) {
			boolean inB = unite(4, b, step), inC = unite(4, c, step), inD = inB && unite(b, d, step) || inC && unite(c, d, step);
			inB |= inD && unite(b, d, step);
			inC |= inD && unite(c, d, step);
			double mean = (cima[4] + (inB ? cima[b] : 0) + (inC ? cima[c] : 0) + (inD ? cima[d] : 0)) / (1 + (inB ? 1 : 0) + (inC ? 1 : 0) + (inD ? 1 : 0));
			boolean far = Math.abs(cima[4] - mean) > 0.501 || inB && Math.abs(cima[b] - mean) > 0.501 || inC && Math.abs(cima[c] - mean) > 0.501 || inD && Math.abs(cima[d] - mean) > 0.501;
			return far && step > QUARTO ? Double.NaN : mean;
		}
	}

	/** Whether the half slab in a cell is half of a step: from it one goes up to another paving, or it goes on from one that is. */
	private static boolean mezzo(BlockGetter level, int x, int y, int z, boolean beside) {
		BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
		for (int k = 0; k < 4; k++) {
			int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
			for (int up = 1; up >= -1; up--) {
				BlockState s = level.getBlockState(p.set(nx, y + up, nz));
				if (genere(s) != NIENTE) {
					double by = up + alto(s) - 0.5;
					if (by > 0.2 && by <= PASSO || by == 0 && beside && lastra(s) && mezzo(level, nx, y, nz, false)) {
						return true;
					}
					break;
				}
			}
		}
		return false;
	}

	/**
	 * How high the four corners of a paving are (x0z0, x1z0, x0z1, x1z1), in blocks above its cell; null where it lies flat, or is no paving.
	 */
	public static float[] angoli(BlockGetter level, int x, int y, int z, BlockState state) {
		int kind = qui(x, z) ? genere(state) : NIENTE;
		if (kind == NIENTE || kind != PEZZO && genere(level.getBlockState(new BlockPos(x, y + 1, z))) == PEZZO) {
			return null; // or the ground a piece of slope lies on
		}
		Intorno near = new Intorno(level, x, y, z, state, 1);
		if (!near.pezzi || near.genere[4] == NIENTE) {
			return null;
		}
		near = new Intorno(level, x, y, z, state, 2); // round a corner a slope may go down three steps, and all its pavings must say the same
		float[] out = new float[4];
		double own = alto(state), most = 0;
		for (int k = 0; k < 4; k++) {
			double h = near.angolo((k & 1) * 2 - 1, (k >> 1) * 2 - 1) - y;
			most = Math.max(most, Math.abs(h - own));
			out[k] = (float) h;
		}
		return most < 1 / 64.0 ? null : out;
	}

	/** How much the paving under something that lies flat on it leans at its corners, over what it would be; null where it is flat. */
	public static float[] scarti(BlockGetter level, int x, int y, int z) {
		BlockState under = level.getBlockState(new BlockPos(x, y - 1, z));
		float[] c = angoli(level, x, y - 1, z, under);
		if (c != null) {
			for (int k = 0; k < 4; k++) {
				c[k] -= (float) alto(under);
			}
		}
		return c;
	}

	/** Whether the paving beside a block, as high as it, leans so that the side of the block comes to light over it. */
	public static boolean scopre(BlockGetter level, int x, int y, int z, net.minecraft.core.Direction side) {
		if (side == null || side.getAxis().isVertical() || !qui(x, z)) {
			return false;
		}
		BlockPos at = new BlockPos(x + side.getStepX(), y, z + side.getStepZ());
		BlockState s = level.getBlockState(at);
		float[] c = genere(s) == INTERA ? angoli(level, at.getX(), y, at.getZ(), s) : null;
		return c != null && Math.min(Math.min(c[0], c[1]), Math.min(c[2], c[3])) < 0.999f;
	}

	/** The height at a point of a cell, between those of its corners. */
	public static float tra(float[] corners, float x, float z) {
		return (corners[0] * (1 - x) + corners[1] * x) * (1 - z) + (corners[2] * (1 - x) + corners[3] * x) * z;
	}

	/** The height of the paving under a point, above the cell of the block that is there; the block's own where it lies flat. */
	public static double sotto(BlockGetter level, double x, int y, double z, BlockState state) {
		int bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		float[] c = level instanceof Level l && !CityTerrain.intorno(l, bx, bz, 3) ? null : angoli(level, bx, y, bz, state);
		return c == null ? alto(state) : tra(c, (float) (x - bx), (float) (z - bz));
	}

	// ------------------------------------------------------------------ under the feet

	private static final Map<Integer, VoxelShape> FORME = new ConcurrentHashMap<>();

	/** What one walks on: strips a quarter of a block wide, each as high as the slope in its middle; {@code own} where the street is flat. */
	static VoxelShape urto(BlockGetter level, BlockPos pos, BlockState state, VoxelShape own) {
		if (!(level instanceof Level l) || l.dimension() != TrapaniWorld.LEVEL || !CityTerrain.intorno(l, pos.getX(), pos.getZ(), 3)) {
			return own;
		}
		float[] c = angoli(level, pos.getX(), pos.getY(), pos.getZ(), state);
		return c == null ? own : forma(c);
	}

	/** The shape under a paving whose corners are so high; what is over the cell is left out, for the game does not look for it there. */
	static VoxelShape forma(float[] c) {
		int key = 0;
		int[] q = new int[4];
		for (int k = 0; k < 4; k++) {
			q[k] = Math.clamp(Math.round(c[k] * 32), 0, 40);
			key = key * 41 + q[k];
		}
		return FORME.computeIfAbsent(key, k -> {
			boolean alongX = q[0] == q[2] && q[1] == q[3], alongZ = q[0] == q[1] && q[2] == q[3];
			float[] h = {q[0] / 32f, q[1] / 32f, q[2] / 32f, q[3] / 32f};
			VoxelShape all = Shapes.empty();
			int nx = alongZ ? 1 : 4, nz = alongX ? 1 : 4;
			for (int j = 0; j < nz; j++) {
				for (int i = 0; i < nx; i++) {
					double high = Math.min(1, tra(h, (i + 0.5f) / nx, (j + 0.5f) / nz));
					if (high > 1 / 64.0) {
						all = Shapes.or(all, Shapes.create(i / (double) nx, 0, j / (double) nz, (i + 1) / (double) nx, high, (j + 1) / (double) nz));
					}
				}
			}
			return all;
		});
	}
}
