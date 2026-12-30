package it.trapanimafia.justice;

import it.trapanimafia.economy.EconomyService;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The sentence that looks towards re-education (phase 13 [34]): in the cell a lectern with the books of the library and a loom of the workshop. Who reads
 * takes part in the education programme and earns the early release once in a detention (a sixth of what is left); who works is paid a little and every
 * session takes a few seconds off, up to ten sessions; on the visiting days a message from outside. Nothing heroic and nothing grim: time that is used.
 */
final class Rieducazione {
	static final int WORK_CENTS = 200, WORK_SESSIONS = 10, WORK_SECONDS = 6, WORK_COOLDOWN = 30, VISIT_EVERY = 180;

	/** What a detained player has done in this detention. */
	record Done(boolean read, int worked, long lastWork) {
	}

	private static final Map<UUID, Done> DONE = new HashMap<>();
	/** The same, for when one closes the game in a cell and comes back: how many sessions, and a hundred more if they have been to the library. */
	private static final it.trapanimafia.core.Oggi FATTO = new it.trapanimafia.core.Oggi("carcere_lavoro");

	private Rieducazione() {
	}

	static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer p) || level.isClientSide() || !JusticeFeature.data(p).detained()) {
				return InteractionResult.PASS;
			}
			var state = level.getBlockState(hit.getBlockPos());
			if (state.is(Blocks.LECTERN)) {
				read(p);
				return InteractionResult.SUCCESS;
			}
			if (state.is(Blocks.LOOM)) {
				work(p, level.getGameTime());
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	/** The library and the workshop in a cell, also in the cells built before they existed. */
	static void furnish(ServerLevel city, BlockPos c) {
		if (!city.getBlockState(c.offset(-2, 0, 1)).is(Blocks.LECTERN)) {
			city.setBlock(c.offset(-2, 0, 1), Blocks.LECTERN.defaultBlockState(), Block.UPDATE_ALL);
		}
		if (!city.getBlockState(c.offset(1, 0, -2)).is(Blocks.LOOM)) {
			city.setBlock(c.offset(1, 0, -2), Blocks.LOOM.defaultBlockState(), Block.UPDATE_ALL);
		}
	}

	/** Seconds taken off by the early release: a sixth of what is left. */
	static int early(int left) {
		return left / 6;
	}

	private static Done done(ServerPlayer p) {
		long kept = FATTO.getOrDefault(p.getUUID(), 0);
		return DONE.getOrDefault(p.getUUID(), new Done(kept >= 100, (int) (kept % 100), Long.MIN_VALUE));
	}

	private static void segna(ServerPlayer p, Done d) {
		DONE.put(p.getUUID(), d);
		FATTO.put(p.getUUID(), d.worked() + (d.read() ? 100 : 0));
	}

	private static void read(ServerPlayer p) {
		Done d = done(p);
		JusticeData j = JusticeFeature.data(p);
		if (d.read()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.biblioteca.ancora").withStyle(ChatFormatting.GRAY));
			return;
		}
		int off = early(j.detentionLeft());
		JusticeFeature.save(p, j.withDetentionLeft(Math.max(1, j.detentionLeft() - off)));
		segna(p, new Done(true, d.worked(), d.lastWork()));
		p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.biblioteca", off).withStyle(ChatFormatting.GREEN));
	}

	private static void work(ServerPlayer p, long now) {
		Done d = done(p);
		if (d.worked() >= WORK_SESSIONS) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.lavoro.basta").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (d.lastWork() != Long.MIN_VALUE && now - d.lastWork() < WORK_COOLDOWN * 20L) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.lavoro.pausa").withStyle(ChatFormatting.GRAY));
			return;
		}
		JusticeData j = JusticeFeature.data(p);
		JusticeFeature.save(p, j.withDetentionLeft(Math.max(1, j.detentionLeft() - WORK_SECONDS)));
		segna(p, new Done(d.read(), d.worked() + 1, now));
		EconomyService.earn(p, WORK_CENTS, true, "trapani_mafia.ledger.lavoro_carcere", "trapani_mafia.controparte.carcere");
		p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.lavoro", d.worked() + 1, WORK_SESSIONS).withStyle(ChatFormatting.GREEN));
	}

	/** Once a second while detained: the visiting days. */
	static void second(ServerPlayer p, int left) {
		InIstituto.Visite who = InIstituto.visite;
		if (who != null) {
			who.secondo(p, left);
			return;
		}
		if (left > 0 && left % VISIT_EVERY == 0) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.carcere.colloquio").withStyle(ChatFormatting.AQUA));
		}
	}

	static void released(ServerPlayer p) {
		DONE.remove(p.getUUID());
		FATTO.put(p.getUUID(), 0);
	}
}
