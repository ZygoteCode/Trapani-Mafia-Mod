package it.trapanimafia.world.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.Stagioni;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * The seasons as this player sees them ({@link Stagioni}): which leaves are drawn in the place of others, and the colour of the grass. When the calendar turns to another colour the land is drawn anew a
 * few columns at a time, the nearest first, and only where there is grass or a tree: no stutter, no flash.
 */
public final class StagioniClient {
	/** How many columns of the land are drawn anew in a tick. */
	private static final int COLUMNS = 5;

	private static volatile Map<Block, Block> foglie = Map.of();
	/** How green the grass is, or less than 0 where there are no seasons: other worlds, the menu. */
	private static volatile double verde = -1;
	private static final Deque<long[]> TO_DRAW = new ArrayDeque<>();

	private StagioniClient() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(StagioniClient::tick);
	}

	/** Other blocks drawn in the place of some, by whoever has something to show that changes with the hour: the televisions (phase 16 [NC3-130]). */
	private static volatile Map<BlockState, BlockState> altri = Map.of();
	private static java.util.function.Predicate<BlockState> cambiati;

	/** From now on these are drawn in the place of those: the land round the player is drawn anew where there are some. */
	public static void alPosto(Map<BlockState, BlockState> instead) {
		Map<BlockState, BlockState> before = altri;
		if (instead.equals(before)) {
			return;
		}
		java.util.Set<BlockState> touched = new java.util.HashSet<>(instead.keySet());
		touched.addAll(before.keySet());
		altri = Map.copyOf(instead);
		cambiati = touched::contains;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			for (long[] at : around(mc, 5)) {
				if (mc.level.getChunk((int) at[0], (int) at[1], ChunkStatus.FULL, false) instanceof LevelChunk chunk) {
					LevelChunkSection[] sections = chunk.getSections();
					for (int k = 0; k < sections.length; k++) {
						if (!sections[k].hasOnlyAir() && sections[k].maybeHas(cambiati)) {
							int y = mc.level.getSectionYFromSectionIndex(k);
							mc.level.setSectionRangeDirty((int) at[0], y, (int) at[1], (int) at[0], y, (int) at[1]);
						}
					}
				}
			}
		}
	}

	/** A block as it is drawn in the ground, for {@code mixin.ZolleMixin}: called from the threads that build the land. */
	public static BlockState mostra(BlockState state) {
		Map<BlockState, BlockState> other = altri;
		if (!other.isEmpty()) {
			BlockState shown = other.get(state);
			if (shown != null) {
				return shown;
			}
		}
		Map<Block, Block> now = foglie;
		return now.isEmpty() || !(state.getBlock() instanceof LeavesBlock) ? state : Stagioni.mostra(state, now);
	}

	/** The colour of the grass, for {@code mixin.ErbaMixin}. */
	public static int erba(int colour) {
		double now = verde;
		return now < 0 ? colour : Stagioni.erba(colour, now);
	}

	private static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		if (level == null || mc.player == null || level.dimension() != TrapaniWorld.LEVEL) {
			if (verde >= 0) {
				verde = -1;
				foglie = Map.of();
				TO_DRAW.clear();
			}
			return;
		}
		long day = CityCalendar.day(level.getOverworldClockTime());
		double green = Stagioni.verde(day);
		Map<Block, Block> leaves = Stagioni.foglie(Tempo.mese(day));
		if (green != verde || !leaves.equals(foglie)) {
			boolean first = verde < 0;
			verde = green;
			foglie = leaves;
			level.clearTintCaches();
			TO_DRAW.clear();
			// just come in: what has been drawn already is little, and it is redone as well
			TO_DRAW.addAll(around(mc, first ? 4 : mc.options.getEffectiveRenderDistance() + 1));
		}
		for (int k = 0; k < COLUMNS && !TO_DRAW.isEmpty(); k++) {
			long[] at = TO_DRAW.poll();
			draw(level, (int) at[0], (int) at[1]);
		}
	}

	private static List<long[]> around(Minecraft mc, int far) {
		int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
		List<long[]> out = new ArrayList<>();
		for (int dz = -far; dz <= far; dz++) {
			for (int dx = -far; dx <= far; dx++) {
				out.add(new long[] {cx + dx, cz + dz, dx * dx + dz * dz});
			}
		}
		out.sort(Comparator.comparingLong(a -> a[2]));
		return out;
	}

	private static void draw(ClientLevel level, int cx, int cz) {
		if (!(level.getChunk(cx, cz, ChunkStatus.FULL, false) instanceof LevelChunk chunk)) {
			return;
		}
		LevelChunkSection[] sections = chunk.getSections();
		for (int k = 0; k < sections.length; k++) {
			if (!sections[k].hasOnlyAir() && sections[k].maybeHas(StagioniClient::changes)) {
				int y = level.getSectionYFromSectionIndex(k);
				level.setSectionRangeDirty(cx, y, cz, cx, y, cz);
			}
		}
	}

	private static boolean changes(BlockState state) {
		return state.getBlock() instanceof LeavesBlock || state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
	}
}
