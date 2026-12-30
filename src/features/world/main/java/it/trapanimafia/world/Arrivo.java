package it.trapanimafia.world;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Whoever is carried far away gets there when the place does (phase 33). A town nobody has seen yet takes some seconds to be made: the game used to wait for it with everybody in it. Now the pieces of
 * world about the place are asked for first, when the journey begins ({@link #prepara}), and one is set down there as soon as they are ready ({@link #quando}). Server thread.
 */
public final class Arrivo {
	/** How many pieces of world about the place must be there, on each side. */
	private static final int INTORNO = 2;

	private Arrivo() {
	}

	/** Somebody will be there soon: the map of the place is read, and the pieces of world begin to be made. */
	public static CompletableFuture<?> prepara(ServerLevel level, double x, double z) {
		if (level.dimension() == TrapaniWorld.LEVEL) {
			CityRepository.intorno((int) Math.floor(x), (int) Math.floor(z));
		}
		return level.getChunkSource().addTicketAndLoadWithRadius(TicketType.PORTAL, ChunkPos.containing(BlockPos.containing(x, 0, z)), INTORNO);
	}

	/**
	 * Whether the piece of world of a column is there, to be looked at without waiting. Of one that is still on its way the game says that it is loaded, too, and then keeps everybody waiting for it.
	 */
	public static boolean ce(Level level, int x, int z) {
		return level instanceof ServerLevel server ? server.getChunkSource().getChunkNow(x >> 4, z >> 4) != null : level.hasChunk(x >> 4, z >> 4);
	}

	public static boolean ce(Level level, BlockPos at) {
		return ce(level, at.getX(), at.getZ());
	}

	/** The same for all the columns from (x0, z0) to (x1, z1). */
	public static boolean ce(Level level, int x0, int z0, int x1, int z1) {
		for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
			for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) {
				if (!ce(level, cx << 4, cz << 4)) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether what is about a player, so many blocks each way, is there to be looked at: they may have come from elsewhere a moment ago. */
	public static boolean intorno(ServerPlayer p, int reach) {
		return ce(p.level(), p.getBlockX() - reach, p.getBlockZ() - reach, p.getBlockX() + reach, p.getBlockZ() + reach);
	}

	/** Whether somebody plays within some blocks of a place: the ground of a town far away is not to be read for nobody. */
	public static boolean qualcuno(ServerLevel level, double x, double z, double reach) {
		return level.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < reach);
	}

	private static boolean pronto(ServerLevel level, double x, double z) {
		int r = INTORNO * 16, bx = (int) Math.floor(x), bz = (int) Math.floor(z);
		return ce(level, bx - r, bz - r, bx + r, bz + r);
	}

	/** What is to be done with a player at a place, once the place is there: at once if it is. Who has left the game in the meantime is not looked for. */
	public static void quando(ServerPlayer p, ServerLevel level, double x, double z, Consumer<ServerPlayer> then) {
		if (pronto(level, x, z)) {
			then.accept(p);
			return;
		}
		UUID who = p.getUUID();
		p.sendOverlayMessage(Component.translatable("trapani_mafia.world.arrivo").withStyle(ChatFormatting.GRAY));
		prepara(level, x, z).whenCompleteAsync((done, error) -> {
			ServerPlayer now = level.getServer().getPlayerList().getPlayer(who);
			if (now != null) {
				then.accept(now);
			}
		}, level.getServer());
	}
}
