package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * One of the things of the catalogue (phase 31 [CB-1, CB-2, CB-7]): crouching one reads its label; what one holds is lit there, the rest is put on the ground first and lit with a second touch, and nothing is ever thrown at anybody.
 */
public final class BottoItem extends Item {
	private final String id;

	BottoItem(Properties properties, String id) {
		super(properties);
		this.id = id;
	}

	public Prodotto prodotto() {
		return Catalogo.di(id);
	}

	/** Those that are over as soon as one uses them: the little snaps, the confetti. */
	private boolean subito() {
		return prodotto().famiglia() == Famiglia.GRILLI || prodotto().famiglia() == Famiglia.CORIANDOLI;
	}

	@Override
	public InteractionResult useOn(UseOnContext c) {
		Player who = c.getPlayer();
		if (who == null || who.isSecondaryUseActive() || prodotto().mano() || subito()) {
			return InteractionResult.PASS; // it is used in the hand
		}
		if (c.getClickedFace() != Direction.UP) {
			if (who instanceof ServerPlayer p) {
				p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.no.terra").withStyle(ChatFormatting.YELLOW));
			}
			return InteractionResult.FAIL;
		}
		return !(who instanceof ServerPlayer p) ? InteractionResult.SUCCESS : Posa.posa(p, c.getItemInHand(), prodotto(), c.getClickLocation()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
	}

	@Override
	public InteractionResult use(Level level, Player who, InteractionHand hand) {
		if (!(who instanceof ServerPlayer p)) {
			return InteractionResult.SUCCESS;
		}
		ItemStack stack = who.getItemInHand(hand);
		if (who.isSecondaryUseActive()) {
			Libretto.etichetta(p, id);
			return InteractionResult.SUCCESS_SERVER;
		}
		if (prodotto().mano()) {
			return InMano.accende(p, hand, stack, prodotto()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
		}
		if (subito()) {
			return Posa.subito(p, stack, prodotto()) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
		}
		p.sendOverlayMessage(Component.translatable("trapani_mafia.silvestro.no.terra").withStyle(ChatFormatting.YELLOW));
		return InteractionResult.FAIL;
	}

	@Override
	public void inventoryTick(ItemStack stack, ServerLevel level, Entity who, EquipmentSlot slot) {
		if (who instanceof ServerPlayer p && stack.has(InMano.ACCESO)) {
			InMano.brucia(p, stack, prodotto(), slot);
		}
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		Prodotto p = prodotto();
		lines.accept(Component.translatable("trapani_mafia.silvestro.famiglia." + Etichetta.famiglia(p)).withStyle(ChatFormatting.GRAY));
		lines.accept(Component.translatable("trapani_mafia.silvestro.dice.categoria", p.categoria().name(), p.categoria().eta).withStyle(ChatFormatting.DARK_GRAY));
		lines.accept(Component.translatable("trapani_mafia.silvestro.dice.distanza", p.distanza()).withStyle(ChatFormatting.DARK_GRAY));
		if (p.vietato()) {
			lines.accept(Component.translatable("trapani_mafia.silvestro.dice.scoppia").withStyle(ChatFormatting.GOLD));
		}
		lines.accept(Component.translatable("trapani_mafia.silvestro.dice.leggi").withStyle(ChatFormatting.DARK_GRAY));
	}
}
