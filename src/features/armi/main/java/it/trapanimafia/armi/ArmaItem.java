package it.trapanimafia.armi;

import it.trapanimafia.armi.Catalogo.Arma;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * One of the three things one may have a licence for (phase 29 [AR-2]). Held with the right button one looks along it; the left button lets one go, and what happens then is for {@link Sparo}. Crouching, the right button takes it out of its
 * case or puts it back, where that may be done. Empty, the right button loads it.
 */
public final class ArmaItem extends Item {
	private final String id;

	public ArmaItem(Properties properties, String id) {
		super(properties);
		this.id = id;
	}

	public Arma arma() {
		return Catalogo.arma(id);
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE; // the models know how it is held: the one of who takes aim is another
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity who) {
		return 72_000;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		if (hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		ItemStack stack = who.getItemInHand(hand);
		Carica c = Carica.di(stack);
		if (who.isShiftKeyDown()) {
			if (who instanceof ServerPlayer p) {
				InMano.custodia(p, stack);
			}
			return InteractionResult.CONSUME;
		}
		if (c.custodia()) {
			if (who instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.mano.in_custodia").withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.FAIL;
		}
		if (c.colpi() <= 0) {
			if (who instanceof ServerPlayer p) {
				InMano.ricarica(p);
			}
			return InteractionResult.CONSUME;
		}
		if (Carica.aspetto(stack) != Carica.PRONTA) {
			return InteractionResult.FAIL; // it is being loaded
		}
		who.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return !Carica.di(stack).custodia();
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13f * Math.clamp(Carica.di(stack).colpi(), 0, arma().colpi()) / arma().colpi());
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xD8B04E;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Carica c = Carica.di(stack);
		lines.accept(Component.translatable("trapani_mafia.armi.dice." + id).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("trapani_mafia.armi.dice.matricola", c.scritta()).withStyle(ChatFormatting.DARK_GRAY));
		if (c.daPulire()) {
			lines.accept(Component.translatable("trapani_mafia.armi.dice.da_pulire").withStyle(ChatFormatting.YELLOW));
		}
		lines.accept(Component.translatable(c.custodia() ? "trapani_mafia.armi.dice.custodia" : "trapani_mafia.armi.dice.colpi", c.colpi(), arma().colpi()).withStyle(c.custodia() ? ChatFormatting.DARK_GREEN : ChatFormatting.GOLD));
	}
}
