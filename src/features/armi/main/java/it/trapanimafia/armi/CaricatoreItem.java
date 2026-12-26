package it.trapanimafia.armi;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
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

/** The magazine of the two things for paper targets (phase 29 [AR-7]): one keeps the button down and they go in from the box, one at a time, each with its click. */
public final class CaricatoreItem extends Item {
	/** How many ticks each takes. */
	private static final int UNO = 8;

	public CaricatoreItem(Properties properties) {
		super(properties);
	}

	@Override
	public ItemUseAnimation getUseAnimation(ItemStack stack) {
		return ItemUseAnimation.NONE;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity who) {
		return 72_000;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		ItemStack stack = who.getItemInHand(hand);
		if (Carica.conta(stack) >= Catalogo.CARICATORE) {
			return InteractionResult.PASS;
		}
		if (InMano.scatola(who, "scatola_tiro").isEmpty()) {
			if (who instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.armi.mano.senza_scatola").withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.FAIL;
		}
		who.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public void onUseTick(Level level, LivingEntity who, ItemStack stack, int left) {
		int gone = getUseDuration(stack, who) - left;
		if (!(who instanceof ServerPlayer p) || gone == 0 || gone % UNO != 0) {
			return;
		}
		ItemStack box = InMano.scatola(p, "scatola_tiro");
		int n = Carica.conta(stack);
		if (n >= Catalogo.CARICATORE || box.isEmpty()) {
			p.releaseUsingItem();
			return;
		}
		ScatolaItem.prende(box, 1);
		stack.set(Carica.CONTA, n + 1);
		level.playSound(null, p.blockPosition(), ArmiSuoni.INFILA, SoundSource.PLAYERS, 0.35f, 1.35f + 0.05f * n);
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13f * Math.min(Carica.conta(stack), Catalogo.CARICATORE) / Catalogo.CARICATORE);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xD8B04E;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		lines.accept(Component.translatable("trapani_mafia.armi.dice.caricatore", Carica.conta(stack), Catalogo.CARICATORE).withStyle(ChatFormatting.GRAY));
	}
}
