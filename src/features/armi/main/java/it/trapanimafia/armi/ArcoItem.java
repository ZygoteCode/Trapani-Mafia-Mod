package it.trapanimafia.armi;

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

/** The bow of the workshop in the hand (phase 29 [AR-46]): one holds to draw it and lets go. It is taken from the rack and stays in the room: outside it is gone. */
final class ArcoItem extends Item {
	private static final int A_LUNGO = 72_000;

	ArcoItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.BOW;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity who) {
		return A_LUNGO;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		if (who instanceof ServerPlayer p && !Sala.pronto(p)) {
			return InteractionResult.FAIL;
		}
		who.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity who, int left) {
		if (who instanceof ServerPlayer p) {
			Sala.scocca(p, getUseDuration(stack, who) - left);
		}
		return true;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
		if (who instanceof ServerPlayer p && p.tickCount % 10 == 0 && !p.isCreative() && !Sala.tira(p)) {
			stack.setCount(0);
		}
	}
}
