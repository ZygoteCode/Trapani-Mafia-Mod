package it.trapanimafia.economy;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import it.trapanimafia.core.TrapaniCommands;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * A safe exchange between players (phase 16 [NC-49]): who sells holds the thing in hand and names the price, who buys sees the thing and the price and
 * accepts with a click within a minute; then the money and the thing move together, or nothing moves. Face to face: within sixteen blocks.
 */
final class Vendita {
	static final double NEAR = 16;
	static final long WAIT = 1200;

	/** An offer: what (a copy of the stack), for how much, when. */
	record Offerta(UUID seller, ItemStack what, long cents, long at) {
	}

	private static final Map<UUID, Offerta> OFFERS = new HashMap<>();

	private Vendita() {
	}

	static void register() {
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("vendi")
				.then(Commands.argument("giocatore", EntityArgument.player()).then(Commands.argument("euro", DoubleArgumentType.doubleArg(0.01, 1_000_000)).executes(c -> {
					offer(c.getSource().getPlayerOrException(), EntityArgument.getPlayer(c, "giocatore"), Math.round(DoubleArgumentType.getDouble(c, "euro") * 100));
					return 1;
				})))
				.then(Commands.literal("accetta").then(Commands.argument("chi", StringArgumentType.word()).executes(c -> {
					accept(c.getSource().getPlayerOrException(), StringArgumentType.getString(c, "chi"));
					return 1;
				})))));
	}

	/** Whether an offer still holds: the same thing still in the seller's hand, in time. */
	static boolean holds(Offerta o, ItemStack inHand, long now) {
		return now - o.at() <= WAIT && ItemStack.isSameItemSameComponents(o.what(), inHand) && inHand.getCount() >= o.what().getCount();
	}

	static void offer(ServerPlayer seller, ServerPlayer buyer, long cents) {
		ItemStack hand = seller.getItemInHand(InteractionHand.MAIN_HAND);
		if (seller == buyer || hand.isEmpty()) {
			seller.sendSystemMessage(Component.translatable("trapani_mafia.vendita.niente").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (seller.level() != buyer.level() || seller.distanceTo(buyer) > NEAR) {
			seller.sendSystemMessage(Component.translatable("trapani_mafia.vendita.lontano", buyer.getName()).withStyle(ChatFormatting.GRAY));
			return;
		}
		Offerta o = new Offerta(seller.getUUID(), hand.copy(), cents, seller.level().getGameTime());
		OFFERS.put(buyer.getUUID(), o);
		buyer.sendSystemMessage(Component.translatable("trapani_mafia.vendita.offerta", seller.getName(), hand.getCount(), hand.getHoverName(), Money.format(cents))
				.append(" ")
				.append(Component.translatable("trapani_mafia.vendita.compra").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
						.withClickEvent(new ClickEvent.RunCommand("/trapani vendi accetta " + seller.getGameProfile().name()))
						.withHoverEvent(new HoverEvent.ShowItem(net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(hand))))));
		seller.sendSystemMessage(Component.translatable("trapani_mafia.vendita.proposta", buyer.getName()).withStyle(ChatFormatting.GRAY));
		// the same offer as a window with its buttons (phase 16 [NC-101]): one click, once
		String who = seller.getGameProfile().name();
		it.trapanimafia.core.Scelte.chiedi(buyer, Component.translatable("trapani_mafia.vendita.finestra"),
				Component.translatable("trapani_mafia.vendita.offerta", seller.getName(), hand.getCount(), hand.getHoverName(), Money.format(cents)),
				java.util.List.of(new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.vendita.compra"), b -> accept(b, who)),
						new it.trapanimafia.core.Scelte.Opzione(Component.translatable("trapani_mafia.scelta.no"), b -> OFFERS.remove(b.getUUID()))));
	}

	static void accept(ServerPlayer buyer, String who) {
		Offerta o = OFFERS.get(buyer.getUUID());
		ServerPlayer seller = buyer.level().getServer().getPlayerList().getPlayerByName(who);
		if (o == null || seller == null || !o.seller().equals(seller.getUUID())) {
			buyer.sendSystemMessage(Component.translatable("trapani_mafia.vendita.scaduta").withStyle(ChatFormatting.GRAY));
			return;
		}
		ItemStack hand = seller.getItemInHand(InteractionHand.MAIN_HAND);
		if (!holds(o, hand, buyer.level().getGameTime()) || seller.level() != buyer.level() || seller.distanceTo(buyer) > NEAR) {
			OFFERS.remove(buyer.getUUID());
			buyer.sendSystemMessage(Component.translatable("trapani_mafia.vendita.scaduta").withStyle(ChatFormatting.GRAY));
			return;
		}
		if (!EconomyService.transfer(buyer, seller, o.cents(), "trapani_mafia.ledger.vendita")) {
			buyer.sendSystemMessage(Component.translatable("trapani_mafia.vendita.soldi", Money.format(o.cents())).withStyle(ChatFormatting.RED));
			return;
		}
		OFFERS.remove(buyer.getUUID());
		ItemStack moved = hand.split(o.what().getCount());
		if (!buyer.getInventory().add(moved)) {
			buyer.drop(moved, false, net.minecraft.util.Prediction.SERVER_ONLY);
		}
		for (ServerPlayer p : new ServerPlayer[] {buyer, seller}) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.vendita.fatta", o.what().getCount(), o.what().getHoverName(), Money.format(o.cents()))
					.withStyle(ChatFormatting.GREEN));
		}
	}
}
