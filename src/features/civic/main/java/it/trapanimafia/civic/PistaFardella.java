package it.trapanimafia.civic;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.RigaBlock;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.signals.Righe;
import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * The cycle lane of Via Fardella on the streets that are already there (phase 19 [UL-46]): when the traffic plan wants it, or no longer does, the paint of
 * each piece of the avenue that is loaded is laid again as the city would be built with it, or without; only the paint changes, and only on bare asphalt.
 * A few chunks a second.
 */
final class PistaFardella {
	private static final int EACH = 4;
	private static final LongOpenHashSet DONE = new LongOpenHashSet();
	private static Object chunksOf;
	private static long[] chunks = {};
	private static boolean painted;

	private PistaFardella() {
	}

	static void forget() {
		DONE.clear();
		chunksOf = null;
	}

	/** The chunks the avenue goes through, by the way. Pure. */
	static long[] chunks(CityData data) {
		LongLinkedOpenHashSet out = new LongLinkedOpenHashSet();
		for (int r = 0; r < data.roads().size(); r++) {
			if (!Righe.cycleLane(data, r)) {
				continue;
			}
			Polyline2 l = data.roads().get(r).line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				for (double t = 0; t <= len; t += 4) {
					double f = len < 1e-6 ? 0 : t / len;
					for (int side = -6; side <= 6; side += 6) {
						int x = (int) Math.floor(ax + ux * f - uz / Math.max(len, 1e-6) * side), z = (int) Math.floor(az + uz * f + ux / Math.max(len, 1e-6) * side);
						out.add((long) (x >> 4) << 32 | (z >> 4) & 0xFFFFFFFFL);
					}
				}
			}
		}
		return out.toLongArray();
	}

	static void tick(ServerLevel city) {
		CityRepository.Loaded loaded = CityRepository.get();
		if (loaded == null) {
			return;
		}
		if (chunksOf != loaded.data()) {
			chunksOf = loaded.data();
			chunks = chunks(loaded.data());
			DONE.clear();
		}
		if (painted != Righe.cycle) {
			painted = Righe.cycle;
			DONE.clear();
		}
		int left = EACH;
		for (long key : chunks) {
			int cx = (int) (key >> 32), cz = (int) key;
			if (city.getChunkSource().getChunkNow(cx, cz) == null) {
				DONE.remove(key); // whoever comes back finds it as it was saved: to be looked at again
			} else if (left > 0 && DONE.add(key)) {
				left--;
				lay(loaded, cx, cz, painted, city::getBlockState, (pos, state) -> city.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
			}
		}
	}

	/** Lays the paint of a chunk again, with the cycle lane or without: what the other way has and this has not is taken off, the rest is put where the asphalt is bare. */
	static void lay(CityRepository.Loaded loaded, int cx, int cz, boolean lane, Function<BlockPos, BlockState> get, BiConsumer<BlockPos, BlockState> set) {
		int x0 = cx << 4, z0 = cz << 4;
		Collection<Righe.Piece> want = Righe.in(loaded.data(), loaded.index(), x0, z0, x0 + 15, z0 + 15, lane), other = Righe.in(loaded.data(), loaded.index(), x0, z0, x0 + 15, z0 + 15, !lane);
		Set<Righe.Piece> same = new HashSet<>(other);
		Set<Long> there = new HashSet<>();
		for (Righe.Piece p : want) {
			there.add((long) p.x() << 32 | p.z() & 0xFFFFFFFFL);
			if (same.contains(p)) {
				continue;
			}
			BlockPos at = new BlockPos(p.x(), CityTerrain.streetY(p.x(), p.z()) + 1, p.z());
			BlockState now = get.apply(at), paint = Materiali.painted(p);
			if (now != paint && (now.isAir() || now.getBlock() instanceof RigaBlock) && Materiali.asphalted(get.apply(at.below()))) {
				set.accept(at, paint);
			}
		}
		for (Righe.Piece p : other) {
			if (!there.contains((long) p.x() << 32 | p.z() & 0xFFFFFFFFL)) {
				BlockPos at = new BlockPos(p.x(), CityTerrain.streetY(p.x(), p.z()) + 1, p.z());
				if (get.apply(at).getBlock() instanceof RigaBlock) {
					set.accept(at, Blocks.AIR.defaultBlockState());
				}
			}
		}
	}
}
