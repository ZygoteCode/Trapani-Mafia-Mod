package it.trapanimafia.civic;

import com.mojang.serialization.Codec;
import it.trapanimafia.arredi.ArrediInterni;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DelMondo;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * To look after a grave (phase 23 [CC-32]): a hand over the marble to take away the dry leaves, fresh flowers at its foot that stay there for a week. The graves have no names and never will; there is
 * nothing to win, nobody says thank you, and nothing in the game counts it. Server thread.
 */
final class CuraTombe {
	private static final String K = "trapani_mafia.cimitero.";
	/** The flowers that have been left, as "position/day": a week and they are taken away. */
	private static final DelMondo<List<String>> FIORI = new DelMondo<>("fiori_tombe", Codec.STRING.listOf(), List.of());
	static final int FRESCHI = 7, TANTI = 200;

	private CuraTombe() {
	}

	static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || level.dimension() != TrapaniWorld.LEVEL) {
				return InteractionResult.PASS;
			}
			String what = nome(level.getBlockState(hit.getBlockPos()));
			if (!what.startsWith("tomba_") && !what.startsWith("loculo_")) {
				return InteractionResult.PASS;
			}
			ItemStack held = p.getItemInHand(hand);
			if (held.isEmpty()) {
				p.level().playSound(null, hit.getBlockPos(), SoundEvents.CROP_BREAK.value(), SoundSource.PLAYERS, 0.35f, 0.6f);
				p.sendOverlayMessage(Component.translatable(K + "mano").withStyle(ChatFormatting.GRAY));
				return InteractionResult.SUCCESS_SERVER;
			}
			if (!fiore(held)) {
				return InteractionResult.PASS; // the votive lamp is put down as any other thing
			}
			return posa(p, p.level(), hit.getBlockPos(), hit.getDirection(), what.startsWith("loculo_"), held) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 200 == 91) {
				toglie(level);
			}
		});
	}

	private static String nome(BlockState s) {
		return BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
	}

	/** Whether something one holds is flowers: a bunch from the florist, or picked. */
	static boolean fiore(ItemStack s) {
		String id = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
		return s.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().is(BlockTags.FLOWERS) || id.contains("fiori") || id.contains("crisantem");
	}

	private static boolean posa(ServerPlayer p, ServerLevel city, BlockPos grave, Direction side, boolean niche, ItemStack flowers) {
		Block vase = ArrediInterni.all().get("fiori_tomba");
		if (vase == null) {
			return false;
		}
		BlockPos at = posto(city, grave, side);
		if (at == null && !niche) {
			p.sendOverlayMessage(Component.translatable(K + "gia_fiori").withStyle(ChatFormatting.GRAY));
			return false;
		}
		flowers.shrink(1);
		city.playSound(null, grave, SoundEvents.CROP_PLANTED.value(), SoundSource.PLAYERS, 0.5f, 0.8f);
		p.sendOverlayMessage(Component.translatable(K + (at == null ? "fiori_loculo" : "fiori")).withStyle(ChatFormatting.GRAY));
		if (at != null) {
			city.setBlock(at, vase.defaultBlockState(), Block.UPDATE_ALL);
			MinecraftServer server = city.getServer();
			List<String> all = new ArrayList<>(FIORI.di(server));
			all.add(at.asLong() + "/" + CityCalendar.day(server.overworld().getOverworldClockTime()));
			while (all.size() > TANTI) {
				all.removeFirst();
			}
			FIORI.salva(server, List.copyOf(all));
		}
		return true;
	}

	/** Where the vase goes: on the ground beside the grave, on the side one is; for the upper niches there is a vase of their own, and nothing is put. */
	private static BlockPos posto(ServerLevel city, BlockPos grave, Direction side) {
		List<Direction> ways = new ArrayList<>(side.getAxis().isHorizontal() ? List.of(side) : List.of());
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (d != side) {
				ways.add(d);
			}
		}
		for (Direction d : ways) {
			BlockPos at = grave.relative(d);
			if (city.getBlockState(at).isAir() && city.getBlockState(at.below()).isFaceSturdy(city, at.below(), Direction.UP)) {
				return at;
			}
		}
		return null;
	}

	/** The flowers of a week ago are taken away, where somebody is about to see it. */
	private static void toglie(ServerLevel city) {
		List<String> all = FIORI.di(city.getServer());
		if (all.isEmpty()) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		List<String> kept = new ArrayList<>();
		for (String one : all) {
			int cut = one.indexOf('/');
			BlockPos at = BlockPos.of(Long.parseLong(one.substring(0, cut)));
			if (day - Long.parseLong(one.substring(cut + 1)) < FRESCHI || city.getChunkSource().getChunkNow(at.getX() >> 4, at.getZ() >> 4) == null) {
				kept.add(one);
			} else if (nome(city.getBlockState(at)).equals("fiori_tomba")) {
				city.removeBlock(at, false);
			}
		}
		if (kept.size() != all.size()) {
			FIORI.salva(city.getServer(), List.copyOf(kept));
		}
	}
}
