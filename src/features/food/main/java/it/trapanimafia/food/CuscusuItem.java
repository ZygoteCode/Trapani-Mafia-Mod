package it.trapanimafia.food;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The cùscusu of fish (phase 16 [NC-51]): a dish for the table. Who eats it near the others shares it: every player within eight blocks gets a plate too,
 * and the warmth of a meal together.
 */
public final class CuscusuItem extends Item {
	/** How near the table is. */
	public static final double TABLE = 8;

	public CuscusuItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		ItemStack out = super.finishUsingItem(stack, level, entity);
		if (level instanceof ServerLevel city && entity instanceof ServerPlayer host) {
			int shared = 0;
			for (ServerPlayer guest : city.players()) {
				if (guest != host && guest.distanceTo(host) <= TABLE) {
					guest.getFoodData().eat(6, 0.8f);
					guest.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
					guest.sendSystemMessage(Component.translatable("trapani_mafia.cuscusu.ospite", host.getName()).withStyle(ChatFormatting.GOLD));
					shared++;
				}
			}
			if (shared > 0) {
				host.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
				host.sendSystemMessage(Component.translatable("trapani_mafia.cuscusu.tavola", shared).withStyle(ChatFormatting.GOLD));
			}
		}
		return out;
	}
}
