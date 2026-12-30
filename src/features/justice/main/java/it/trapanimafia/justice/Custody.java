package it.trapanimafia.justice;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/**
 * Detention: the player serves the sentence in a cell of a small detention block built (once, on demand) in
 * the open countryside south-east of the generated city, far from anything the players build. During the
 * detention the game mode is Adventure (no breaking or placing); the previous mode is restored at release,
 * which happens in front of the real Casa Circondariale of Trapani. Time counts only while the player is online.
 */
final class Custody {
	/** Where the cells are when the map has no prison. */
	static final int ORIGIN_X = 14_000;
	static final int ORIGIN_Z = 9_000;
	/** How far under the street the cells of the real prison are: there they are in nobody's way. Until 30 December 2026 they stood at {@link #ORIGIN_X}, which was empty land and has become the country of the province. */
	private static final int DEEP = 26;
	static final int CELLS = 8;
	private static final int SPACING = 9;

	private Custody() {
	}

	/** Who is at the registration office of the prison now, and until when (game ticks). */
	static final java.util.Map<java.util.UUID, Long> MATRICOLA = new java.util.concurrent.ConcurrentHashMap<>();
	static final int MATRICOLA_TICKS = 200;

	static BlockPos center(int cell) {
		Poi prison = Places.nearest(PoiKind.PRISON, 0, 0);
		if (prison == null) {
			int x = ORIGIN_X + Math.floorMod(cell, CELLS) * SPACING;
			return new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, ORIGIN_Z), ORIGIN_Z);
		}
		// four and four, below the building
		int n = Math.floorMod(cell, CELLS), x = prison.blockX() + (n % 4 * 2 - 3) * SPACING / 2, z = prison.blockZ() + (n / 4 * 2 - 1) * SPACING / 2;
		return new BlockPos(x, Math.max(-50, it.trapanimafia.world.CityTerrain.terrainY(prison.blockX(), prison.blockZ()) - DEEP), z);
	}

	static void detain(ServerPlayer p, int seconds) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		if (city == null || seconds <= 0) {
			return;
		}
		int cell = Math.floorMod(p.getUUID().hashCode(), CELLS);
		ensureCell(city, cell);
		JusticeData d = JusticeFeature.data(p);
		String mode = d.detained() && !d.savedMode().isEmpty() ? d.savedMode() : p.gameMode().name();
		JusticeFeature.save(p, d.withDetention(seconds, mode, cell));
		p.setGameMode(GameType.ADVENTURE);
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.detained", seconds / 60, seconds % 60).withStyle(ChatFormatting.RED));
		// the transfer (phase 16): the last stretch on foot with two officers, the gate of the real Casa circondariale and the registration office, then the cell
		Poi prison = Places.nearest(PoiKind.PRISON, 0, 0);
		if (prison == null) {
			putInCell(p, city, cell);
			return;
		}
		BlockPos gate = Places.arrival(city, prison.blockX(), prison.blockZ());
		if (!Traduzione.inizia(p, city, prison.blockX(), prison.blockZ(), gate)) {
			matricola(p, city, gate);
		}
	}

	/** At the gate: the registration office for ten seconds, then the cell. */
	static void matricola(ServerPlayer p, ServerLevel city, BlockPos gate) {
		p.teleportTo(city, gate.getX() + 0.5, gate.getY(), gate.getZ() + 0.5, Set.of(), p.getYRot(), 0f, true);
		MATRICOLA.put(p.getUUID(), city.getGameTime() + MATRICOLA_TICKS);
		p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.matricola").withStyle(ChatFormatting.GRAY));
		java.util.UUID id = p.getUUID();
		it.trapanimafia.core.TrapaniScheduler.later(MATRICOLA_TICKS, server -> {
			MATRICOLA.remove(id);
			ServerPlayer again = server.getPlayerList().getPlayer(id);
			ServerLevel level = TrapaniWorld.level(server);
			if (again != null && level != null && JusticeFeature.data(again).detained()) {
				ensureCell(level, JusticeFeature.data(again).cell());
				putInCell(again, level, JusticeFeature.data(again).cell());
				again.sendSystemMessage(Component.translatable("trapani_mafia.carcere.in_cella").withStyle(ChatFormatting.GRAY));
			}
		});
	}

	/** Once per second for a detained player: counts down, keeps them inside, releases at the end. */
	static void tick(ServerPlayer p) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		JusticeData d = JusticeFeature.data(p);
		if (city == null || !d.detained()) {
			return;
		}
		BlockPos c = center(d.cell());
		if (MATRICOLA.containsKey(p.getUUID()) || Traduzione.inCammino(p.getUUID())) {
			return; // still on the way, or at the registration office: the time of the sentence starts in the cell
		}
		if (p.level() != city || p.distanceToSqr(c.getX() + 0.5, c.getY(), c.getZ() + 0.5) > 3.5 * 3.5 + 4) {
			ensureCell(city, d.cell());
			putInCell(p, city, d.cell());
		}
		if (p.gameMode() != GameType.ADVENTURE) {
			p.setGameMode(GameType.ADVENTURE);
		}
		int left = d.detentionLeft() - 1;
		if (left <= 0) {
			release(p);
		} else {
			JusticeFeature.save(p, d.withDetentionLeft(left));
			Rieducazione.second(p, left);
		}
	}

	static void release(ServerPlayer p) {
		ServerLevel city = TrapaniWorld.level(p.level().getServer());
		JusticeData d = JusticeFeature.data(p);
		GameType mode = GameType.SURVIVAL;
		try {
			if (!d.savedMode().isEmpty()) {
				mode = GameType.valueOf(d.savedMode());
			}
		} catch (IllegalArgumentException e) {
			TrapaniMafiaMod.LOGGER.warn("Modalità di gioco salvata non valida: {}", d.savedMode());
		}
		JusticeFeature.save(p, d.released());
		Rieducazione.released(p);
		p.setGameMode(mode);
		BlockPos gate = null;
		if (city != null) {
			Poi prison = Places.nearest(PoiKind.PRISON, 0, 0);
			if (prison == null) {
				prison = Places.nearest(PoiKind.POLICE, 0, 0);
			}
			if (prison != null) {
				BlockPos out = Places.arrival(city, prison.blockX(), prison.blockZ());
				gate = out;
				p.teleportTo(city, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, Set.of(), p.getYRot(), 0f, true);
			}
		}
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.released").withStyle(ChatFormatting.GREEN));
		if (InIstituto.visite != null) {
			InIstituto.visite.uscita(p, gate);
		}
	}

	private static void putInCell(ServerPlayer p, ServerLevel city, int cell) {
		BlockPos c = center(cell);
		p.teleportTo(city, c.getX() + 0.5, c.getY(), c.getZ() + 0.5, Set.of(), 180f, 0f, true);
	}

	/** Builds the cell the first time it is needed (a deepslate tile marks a finished cell). */
	static void ensureCell(ServerLevel city, int cell) {
		BlockPos c = center(cell);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk(((c.getX() + dx * 4) >> 4), ((c.getZ() + dz * 4) >> 4));
			}
		}
		if (city.getBlockState(c.below()).is(Blocks.POLISHED_DEEPSLATE)) {
			Rieducazione.furnish(city, c);
			return;
		}
		BlockState wall = Blocks.STONE_BRICKS.defaultBlockState();
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				boolean outerRing = Math.max(Math.abs(dx), Math.abs(dz)) == 4;
				boolean border = Math.max(Math.abs(dx), Math.abs(dz)) == 3;
				// foundation and floor
				set(city, c.offset(dx, -2, dz), Blocks.STONE.defaultBlockState());
				set(city, c.offset(dx, -1, dz), outerRing ? Blocks.STONE_BRICKS.defaultBlockState()
						: dx == 0 && dz == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : Blocks.SMOOTH_STONE.defaultBlockState());
				for (int y = 0; y <= 4; y++) {
					BlockState s;
					if (outerRing) {
						s = Blocks.AIR.defaultBlockState();
					} else if (y == 4) {
						s = dx == 0 && dz == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : wall;
					} else if (border) {
						boolean window = dz == -3 && dx == 0 && (y == 1 || y == 2); // on the shaft that brings the air down
						boolean gate = dz == 3 && dx == 0 && (y == 0 || y == 1);
						s = window || gate ? Blocks.IRON_BARS.defaultBlockState() : wall;
					} else {
						s = Blocks.AIR.defaultBlockState();
					}
					set(city, c.offset(dx, y, dz), s);
				}
			}
		}
		// a bench, a mat to sleep on, a washbasin
		set(city, c.offset(-2, 0, -2), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
		set(city, c.offset(-1, 0, -2), Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
		set(city, c.offset(2, 0, 1), Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState());
		set(city, c.offset(2, 0, 2), Blocks.CARPET.pick(net.minecraft.world.item.DyeColor.WHITE).defaultBlockState());
		set(city, c.offset(2, 0, -2), Blocks.CAULDRON.defaultBlockState());
		Rieducazione.furnish(city, c);
		TrapaniMafiaMod.LOGGER.info("Cella {} della Casa Circondariale (sezione di gioco) costruita a {}", cell, c);
	}

	private static void set(ServerLevel level, BlockPos pos, BlockState state) {
		level.setBlock(pos, state, Block.UPDATE_ALL);
	}
}
