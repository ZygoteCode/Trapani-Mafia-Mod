package it.trapanimafia.forze;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;

/**
 * The orange thing one learns to aim with (phase 28 [FA-23]): one holds the button to look through it, lets go to shoot, and it marks a sheet of paper. It does nothing anywhere else and to nobody: it is given at a bench and taken back
 * there, and whoever finds one in their pockets finds it gone.
 */
public final class FucileScuola extends Item {
	/** How long one has to look before it may go off, in ticks. */
	public static final int RESPIRO = 14;

	public FucileScuola(Properties properties) {
		super(properties);
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BOW;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity who) {
		return 1_200;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		who.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity who, int left) {
		if (who instanceof ServerPlayer p) {
			if (InCorso.di(p) instanceof AlBersaglio range) {
				range.lascia(getUseDuration(stack, who) - left);
			} else {
				p.sendOverlayMessage(Component.translatable(AlBersaglio.T + "non_qui").withStyle(ChatFormatting.GRAY));
			}
		}
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
		if (who instanceof ServerPlayer p && p.tickCount % 10 == 0 && !(InCorso.di(p) instanceof AlBersaglio) && !p.isCreative()) {
			stack.setCount(0);
		}
	}
}
