package it.trapanimafia.provincia.client.fuoco;

import it.trapanimafia.provincia.fuoco.Fuochi;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.world.Colture;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.color.block.BlockTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The ground a fire has gone over (phase 20 [PV-15], phase 26 [VF-6, VF-16]): the grass, the bushes, the leaves and the bare earth take the colour of the ashes, then the pale green
 * of what grows again, for two weeks. Only a colour laid on what is there: not a block is touched. The edge is ragged, a cell is four blocks.
 */
public final class Bruciato {
	private static final int CINDER = 0x1D1A17, ASH = 0x4A453F, SPROUT = 0x86B84E;

	/** A piece of burnt country, as it was last told. */
	private record Terra(int x0, int z0, long day, byte[] cells) {
	}

	/** Read by the threads that build the chunks: never changed, only replaced. */
	private static volatile Terra[] terre = {};
	private static final Map<Integer, Terra> KNOWN = new HashMap<>();
	private static volatile long today;

	private Bruciato() {
	}

	static void register() {
		tinge(BlockTintSources.grassBlock(), Blocks.GRASS_BLOCK);
		tinge(BlockTintSources.grass(), Blocks.SHORT_GRASS, Blocks.FERN, Blocks.BUSH);
		tinge(BlockTintSources.doubleTallGrass(), Blocks.TALL_GRASS, Blocks.LARGE_FERN);
		tinge(BlockTintSources.foliage(), Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES, Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.VINE, Blocks.MANGROVE_LEAVES);
		tinge(BlockTintSources.dryFoliage(), Blocks.LEAF_LITTER);
		// what the mod grows is painted as it is: white where nothing has burnt
		tinge(BlockTintSources.constant(0xFFFFFFFF), Blocks.SHORT_DRY_GRASS, Blocks.TALL_DRY_GRASS, Blocks.POPPY, Blocks.DANDELION, Blocks.OXEYE_DAISY, Blocks.ALLIUM, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.SPRUCE_LOG);
		tinge(BlockTintSources.constant(0xFFFFFFFF), Colture.LENTISCO, Colture.TIMO, Colture.EUFORBIA, Colture.AGAVE, Colture.FICODINDIA, Colture.GRANO, Colture.SULLA, Colture.CANNA, Colture.TERRA_ROSSA, Colture.TERRA_BRUNA,
				Verde.PALMA_NANA, it.trapanimafia.world.Materiali.TRONCO_SOTTILE, Verde.FOGLIE_FICUS, Verde.FOGLIE_OLIVO, Verde.FOGLIE_PINO, Verde.FOGLIE_AGRUMI, Verde.FOGLIE_OLEANDRO);
	}

	private static void tinge(BlockTintSource as, Block... blocks) {
		BlockColorRegistry.register(List.of(new BlockTintSource() {
			@Override
			public int color(BlockState state) {
				return as.color(state);
			}

			@Override
			public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
				return bruciato(as.colorInWorld(state, level, pos), pos.getX(), pos.getZ());
			}

			@Override
			public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
				return bruciato(as.colorAsTerrainParticle(state, level, pos), pos.getX(), pos.getZ());
			}

			@Override
			public Set<net.minecraft.world.level.block.state.properties.Property<?>> relevantProperties() {
				return as.relevantProperties();
			}
		}), blocks);
	}

	/** The colour of something in a column: its own, or what the fire has left of it. */
	private static int bruciato(int colour, int x, int z) {
		for (Terra t : terre) {
			if (x < t.x0 || z < t.z0 || x >= t.x0 + Incendio.EXTENT || z >= t.z0 + Incendio.EXTENT) {
				continue;
			}
			// the edge goes in and out by a couple of blocks
			int h = CityHash.at(x, z, 0xB12), jx = Math.clamp(x - t.x0 + h % 5 - 2, 0, Incendio.EXTENT - 1), jz = Math.clamp(z - t.z0 + (h >> 4) % 5 - 2, 0, Incendio.EXTENT - 1);
			int cell = t.cells[jz / Incendio.CELL * Incendio.SIDE + jx / Incendio.CELL];
			if (cell != Incendio.BRUCIATA && cell != Incendio.ACCESA) {
				continue;
			}
			double age = Math.max(0, today - t.day), light = 0.85 + (h >> 8) % 30 / 100.0;
			int black = scaled(age < 3 ? CINDER : mix(CINDER, ASH, Math.min(1, (age - 3) / 4)), light);
			if (age < 5) {
				return mix(colour, black, 0.94) | 0xFF000000;
			}
			// it grows again: first here and there, then everywhere
			double green = Math.clamp((age - 5) / (Fuochi.GIORNI - 5.0), 0, 1);
			int now = (h >> 12) % 100 < green * 130 ? mix(SPROUT, colour, green) : mix(black, colour, green * 0.6);
			return now | 0xFF000000;
		}
		return colour;
	}

	private static int mix(int a, int b, double k) {
		return ARGB.color((int) (ARGB.red(a) + (ARGB.red(b) - ARGB.red(a)) * k), (int) (ARGB.green(a) + (ARGB.green(b) - ARGB.green(a)) * k), (int) (ARGB.blue(a) + (ARGB.blue(b) - ARGB.blue(a)) * k));
	}

	private static int scaled(int c, double k) {
		return ARGB.color((int) Math.min(255, ARGB.red(c) * k), (int) Math.min(255, ARGB.green(c) * k), (int) Math.min(255, ARGB.blue(c) * k));
	}

	/** The cells of a fire as they are now, or null when there is nothing left of it: the chunks where something has changed are built again. */
	static void detto(ClientLevel level, int id, int x0, int z0, long day, byte[] cells) {
		Terra before = KNOWN.get(id);
		if (cells == null) {
			KNOWN.remove(id);
		} else {
			KNOWN.put(id, new Terra(x0, z0, day, cells));
		}
		terre = KNOWN.values().toArray(new Terra[0]);
		Set<Long> dirty = new HashSet<>();
		int bx = cells == null ? before == null ? 0 : before.x0 : x0, bz = cells == null ? before == null ? 0 : before.z0 : z0;
		for (int i = 0; i < Incendio.SIDE * Incendio.SIDE; i++) {
			if (dark(before == null ? null : before.cells, i) != dark(cells, i)) {
				dirty.add((long) (bx + i % Incendio.SIDE * Incendio.CELL >> 4) << 32 | (bz + i / Incendio.SIDE * Incendio.CELL >> 4) & 0xFFFFFFFFL);
			}
		}
		rifai(level, dirty);
	}

	private static boolean dark(byte[] cells, int i) {
		return cells != null && (cells[i] == Incendio.BRUCIATA || cells[i] == Incendio.ACCESA);
	}

	/** A new day: the black is a little greener everywhere. */
	static void giorno(ClientLevel level, long day) {
		if (day == today) {
			return;
		}
		today = day;
		Set<Long> dirty = new HashSet<>();
		for (Terra t : terre) {
			for (int i = 0; i < t.cells.length; i++) {
				if (dark(t.cells, i)) {
					dirty.add((long) (t.x0 + i % Incendio.SIDE * Incendio.CELL >> 4) << 32 | (t.z0 + i / Incendio.SIDE * Incendio.CELL >> 4) & 0xFFFFFFFFL);
				}
			}
		}
		rifai(level, dirty);
	}

	private static void rifai(ClientLevel level, Set<Long> columns) {
		for (long c : columns) {
			int cx = (int) (c >> 32), cz = (int) c;
			if (!level.hasChunk(cx, cz)) {
				continue;
			}
			int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
			for (int k = 0; k < 9; k++) {
				int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, (cx << 4) + k % 3 * 7, (cz << 4) + k / 3 * 7);
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
			level.setSectionRangeDirty(cx, low - 12 >> 4, cz, cx, high + 1 >> 4, cz);
		}
	}

	static void clear() {
		KNOWN.clear();
		terre = new Terra[0];
	}
}
