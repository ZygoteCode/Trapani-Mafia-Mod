package it.trapanimafia.realestate;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.List;

/**
 * One digs only in the blocks of the players (phase 16 [NC-82]): in the city, in survival, a player breaks what players placed, what stands in their own
 * lots (or in those whose keys they have) and what grows (plants, leaves, crops); the walls of Trapani, its streets and its palaces stay as the data made
 * them. The blocks placed by players are written in their chunk. Off with {@code gameplay.protectCity = false}.
 */
final class CityGuard {
	private CityGuard() {
	}

	static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!(player instanceof ServerPlayer sp) || level.dimension() != TrapaniWorld.LEVEL || !(player.getItemInHand(hand).getItem() instanceof BlockItem item)) {
				return InteractionResult.PASS;
			}
			BlockPos clicked = hit.getBlockPos();
			BlockPos target = level.getBlockState(clicked).canBeReplaced() ? clicked : clicked.relative(hit.getDirection());
			Block block = item.getBlock();
			ServerLevel city = (ServerLevel) level;
			BlockState before = city.getBlockState(target);
			// after the placing has happened (or not): write it down if the block is there
			sp.level().getServer().execute(() -> {
				if (city.getBlockState(target).is(block)) {
					mark(city, target, true);
					it.trapanimafia.world.Rifinitura.mano(city, target, before);
				}
			});
			return InteractionResult.PASS;
		});
		PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> {
			if (!(player instanceof ServerPlayer sp) || level.dimension() != TrapaniWorld.LEVEL || !TrapaniConfig.get().gameplay.protectCity) {
				return true;
			}
			if (sp.isCreative() && TrapaniCommands.ADMIN.test(sp.createCommandSourceStack()) || grows(state) || placed((ServerLevel) level, pos) || ownLot(sp, pos)) {
				return true;
			}
			sp.sendOverlayMessage(Component.translatable("trapani_mafia.citta.protetta").withStyle(ChatFormatting.GRAY));
			return false;
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level instanceof ServerLevel city) {
				mark(city, pos, false);
				it.trapanimafia.world.Rifinitura.mano(city, pos, state);
			}
		});
	}

	/** What grows may be picked: plants, flowers, leaves, crops, grass. */
	static boolean grows(BlockState s) {
		return s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.CROPS) || s.is(BlockTags.SAPLINGS) || s.canBeReplaced();
	}

	private static boolean ownLot(ServerPlayer p, BlockPos pos) {
		PropertyRegistry.Ownership o = RealEstateService.lotOwnerAt(p.level().getServer(), pos.getX(), pos.getZ());
		return o != null && (o.ownedBy(p.getUUID()) || Ospiti.hasKeys(p.level().getServer(), o.owner(), p.getUUID()));
	}

	private static boolean placed(ServerLevel level, BlockPos pos) {
		List<Long> l = level.getChunkAt(pos).getAttached(RealEstateFeature.PLACED);
		return l != null && l.contains(pos.asLong());
	}

	private static void mark(ServerLevel level, BlockPos pos, boolean placed) {
		LevelChunk chunk = level.getChunkAt(pos);
		List<Long> l = chunk.getAttached(RealEstateFeature.PLACED);
		if (placed == (l != null && l.contains(pos.asLong()))) {
			return;
		}
		List<Long> next = l == null ? new ArrayList<>() : new ArrayList<>(l);
		if (placed) {
			next.add(pos.asLong());
		} else {
			next.remove(pos.asLong());
		}
		chunk.setAttached(RealEstateFeature.PLACED, next.isEmpty() ? null : List.copyOf(next));
		chunk.markUnsaved();
	}
}
