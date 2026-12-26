package it.trapanimafia.armi;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/** The cleaning set (phase 29 [AR-12]): a brush, a cloth, a little oil. In one hand, with what is to be cleaned in the other, in its case or empty: a few seconds, and it is as it was. Eight times. */
public final class KitItem extends Item {
	private static final int DURA = 60;

	public KitItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BRUSH;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity who) {
		return DURA;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		ItemStack other = who.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		String why = !(other.getItem() instanceof ArmaItem) ? "quale" : Carica.di(other).colpi() > 0 ? "scarica" : Carica.di(other).sporco() == 0 ? "pulita" : null;
		if (why != null) {
			if (who instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.kit." + why).withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.FAIL;
		}
		who.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(Level level, LivingEntity who, ItemStack stack, int left) {
		if (left % 12 == 6) {
			level.playSound(null, who.blockPosition(), SoundEvents.BRUSH_GENERIC, SoundSource.PLAYERS, 0.5f, 1.2f);
		}
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity who) {
		if (who instanceof ServerPlayer p) {
			InteractionHand hand = p.getUsedItemHand();
			ItemStack gun = p.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
			if (gun.getItem() instanceof ArmaItem) {
				gun.set(Carica.DATO, Carica.di(gun).pulita());
				stack.hurtAndBreak(1, p, hand);
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.kit.fatto").withStyle(ChatFormatting.GREEN));
			}
		}
		return stack;
	}
}
