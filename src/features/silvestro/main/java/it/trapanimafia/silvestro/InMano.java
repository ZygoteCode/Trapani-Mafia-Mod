package it.trapanimafia.silvestro;

import com.mojang.serialization.Codec;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.sanita.SaluteServer;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What burns in the hand (phase 31 [CB-7, CB-30]): one lights it, holds it away, and then the wire is still hot. Whoever puts it in a pocket, lit or just out, burns their fingers: a little, and it tells them what to do. Server thread.
 */
final class InMano {
	private static final String T = "trapani_mafia.silvestro.mano.";
	/** When it was lit; on the wire, when it went out. */
	static DataComponentType<Long> ACCESO;
	/** For how long the wire is hot, in ticks. */
	static final int CALDO = 20 * 30;

	private InMano() {
	}

	static void register() {
		ACCESO = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, TrapaniIds.id("botto_acceso"), DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).ignoreSwapAnimation().build());
	}

	/** How long one of them burns, in ticks. */
	static int dura(Prodotto p) {
		return Accensione.miccia(p) + Regia.dura(p);
	}

	/** Lights one of those in the hand; the others go back into the pocket. */
	static boolean accende(ServerPlayer p, InteractionHand hand, ItemStack stack, Prodotto what) {
		if (stack.has(ACCESO)) {
			p.sendOverlayMessage(Component.translatable(T + "accesa").withStyle(ChatFormatting.GRAY));
			return false;
		}
		Regole.Perche why = Posa.puo(p, what, p.position());
		if (why != Regole.Perche.SI) {
			Posa.dice(p, what, why);
			return false;
		}
		ItemStack one = stack.copyWithCount(1), rest = stack.copyWithCount(stack.getCount() - 1);
		one.set(ACCESO, p.level().getGameTime());
		p.setItemInHand(hand, one);
		if (!rest.isEmpty() && !p.getInventory().add(rest)) {
			p.drop(rest, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		Botti.acceso(p, what, p.position());
		return true;
	}

	private static void cambia(ServerPlayer p, ItemStack stack, ItemStack other) {
		Inventory all = p.getInventory();
		for (int k = 0; k < all.getContainerSize(); k++) {
			if (all.getItem(k) == stack) {
				all.setItem(k, other);
				return;
			}
		}
	}

	/** Every tick that it is lit. {@code slot} is null when it is not in a hand. */
	static void brucia(ServerPlayer p, ItemStack stack, Prodotto what, EquipmentSlot slot) {
		long since = p.level().getGameTime() - stack.getOrDefault(ACCESO, 0L);
		boolean held = slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND;
		if (held && since >= 0 && since < dura(what)) {
			return;
		}
		ItemStack wire = new ItemStack(SilvestroFeature.FILO);
		wire.set(ACCESO, p.level().getGameTime());
		if (!held) {
			cambia(p, stack, ItemStack.EMPTY);
			scotta(p, "tasca");
			return;
		}
		cambia(p, stack, wire);
		p.sendOverlayMessage(Component.translatable(T + "spenta").withStyle(ChatFormatting.YELLOW));
	}

	/** The wire: in the hand it cools down, in the pocket it does not get the time to. */
	static void fredda(ServerPlayer p, ItemStack wire, EquipmentSlot slot) {
		long since = p.level().getGameTime() - wire.getOrDefault(ACCESO, 0L);
		if (since < 0 || since >= CALDO) {
			cambia(p, wire, ItemStack.EMPTY);
			p.sendOverlayMessage(Component.translatable(T + "fredda").withStyle(ChatFormatting.GRAY));
		} else if (slot == null) {
			cambia(p, wire, ItemStack.EMPTY);
			scotta(p, "tasca");
		}
	}

	/** Into a bucket, a fountain, the sea. */
	static boolean nellAcqua(ServerPlayer p, ItemStack wire, BlockPos at) {
		ServerLevel city = p.level();
		BlockState there = city.getBlockState(at);
		if (!there.is(Blocks.WATER_CAULDRON) && !city.getFluidState(at).is(FluidTags.WATER)) {
			p.sendOverlayMessage(Component.translatable(T + "acqua").withStyle(ChatFormatting.YELLOW));
			return false;
		}
		wire.shrink(1);
		city.playSound(null, at, SilvestroSuoni.FILO, SoundSource.PLAYERS, 0.7f, 1f);
		p.sendOverlayMessage(Component.translatable(T + "bene").withStyle(ChatFormatting.GREEN));
		return true;
	}

	/** A finger one should have kept away: it hurts, it passes, and one is told what to do. */
	static void scotta(ServerPlayer p, String how) {
		p.level().playSound(null, p.blockPosition(), SilvestroSuoni.FILO, SoundSource.PLAYERS, 0.5f, 1.3f);
		p.hurtServer(p.level(), p.damageSources().hotFloor(), 1);
		p.sendSystemMessage(Component.translatable(T + "scotta." + how).withStyle(ChatFormatting.GOLD));
		SaluteServer.ammala(p, "scottatura");
		Botti.scottato(p);
	}
}
