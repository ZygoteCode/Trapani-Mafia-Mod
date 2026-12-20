package it.trapanimafia.food;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The cuoppo of panelle (phase 16 [NC-51]): the paper cone of chickpea fritters that one eats walking, a panella at a time, with no stop; six of them,
 * and while one is in town the friggitoria seems to fill it again, a panella a minute. The bar of the item says how many are left.
 */
public final class CuoppuItem extends Item {
	/** Panelle in a full cone; ticks for one more to come back. */
	public static final int PORTIONS = 6, REFILL = 1200;

	public CuoppuItem(Properties properties) {
		super(properties);
	}

	/** How many panelle are left in a cone. */
	public static int left(ItemStack stack) {
		return PORTIONS - stack.getDamageValue();
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (left(stack) <= 0) {
			if (!level.isClientSide()) {
				player.sendOverlayMessage(Component.translatable("trapani_mafia.cuoppu.vuoto").withStyle(ChatFormatting.GRAY));
			}
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			// one panella, eaten walking: no stop, a little food
			player.getFoodData().eat(3, 0.4f);
			level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.6f, 1.1f + level.getRandom().nextFloat() * 0.2f);
			stack.setDamageValue(stack.getDamageValue() + 1);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, EquipmentSlot slot) {
		if (stack.getDamageValue() > 0 && level.getGameTime() % REFILL == 0) {
			stack.setDamageValue(stack.getDamageValue() - 1);
		}
	}
}
