package it.trapanimafia.economy;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Economy feature: wallets (cash + bank + ledger), shops with real stock, prices and tills, payments in
 * conversations, ATM withdrawals near real banks/ATMs.
 */
public final class EconomyFeature implements ModInitializer {
	public static final AttachmentType<Wallet> WALLET = AttachmentRegistry.create(TrapaniIds.id("wallet"),
			b -> b.persistent(Wallet.CODEC).copyOnDeath().syncWith(Wallet.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));
	public static final AttachmentType<ShopStock> SHOPS = AttachmentRegistry.create(TrapaniIds.id("shops"),
			b -> b.persistent(ShopStock.CODEC));

	private static final EconomyOptions OPTIONS = new EconomyOptions();

	/** Whether somebody is at a counter now, and sells. */
	public static boolean sells(CittadinoEntity npc) {
		Resident r = npc.resident();
		return r != null && OPTIONS.counter(npc, r) != null;
	}

	/** Whether what somebody sells now has that thing in it. */
	public static boolean sells(CittadinoEntity npc, String itemId) {
		Resident r = npc.resident();
		return r != null && OPTIONS.offers(npc, r).stream().anyMatch(o -> o.itemId().equals(itemId));
	}

	/**
	 * Buys one thing from who sells it, as at the counter: the money, the stock of the shop, the till.
	 *
	 * @param handover what is done with the thing, when it is not given at once
	 * @return what is answered; the thing is handed over only when the answer is "shop_thanks"
	 */
	public static Spoken buy(ServerPlayer player, CittadinoEntity npc, String itemId, java.util.function.Consumer<net.minecraft.world.item.ItemStack> handover) {
		return OPTIONS.buy(player, npc, npc.resident(), itemId, handover);
	}

	@Override
	public void onInitialize() {
		// in the middle of summer the paper reminds the town of the scursunera, which few bars still make (phase 11 [5])
		it.trapanimafia.phone.NewsDesk.addSpecial(day -> it.trapanimafia.core.CityCalendar.cycleDay(day) == 13 ? "trapani_mafia.news.special.scursunera" : null);
		it.trapanimafia.economy.shop.Merci.register();
		it.trapanimafia.economy.shop.Vestiti.register();
		it.trapanimafia.economy.shop.Articoli.register();
		it.trapanimafia.economy.shop.Aspetto.register();
		Regali.register();
		DialogueOptions.register(OPTIONS);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> EconomyService.wallet(handler.player));
		Vendita.register();
		Garzoni.register();
		Conti.register();
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("economia")
				.executes(EconomyFeature::balance)
				.then(Commands.literal("preleva").then(Commands.argument("euro", IntegerArgument.integer(1, 5000))
						.executes(c -> atm(c, false))))
				.then(Commands.literal("versa").then(Commands.argument("euro", IntegerArgument.integer(1, 100000))
						.executes(c -> atm(c, true))))
				.then(Commands.literal("dai").requires(TrapaniCommands.ADMIN)
						.then(Commands.argument("giocatore", EntityArgument.player())
								.then(Commands.argument("euro", IntegerArgument.integer(1, 1_000_000)).executes(EconomyFeature::give))))));
	}

	/** One thing somebody sells now: its price of today, what it costs when there are no sales, how many are left. */
	public record Merce(String item, long cents, long intero, int resto) {
	}

	/** What a shopkeeper sells now, for who looks at it all at once: the fitting room, the window. */
	public static java.util.List<Merce> merce(ServerPlayer player, CittadinoEntity npc) {
		EconomyOptions.Counter shop = npc.resident() == null ? null : OPTIONS.counter(npc, npc.resident());
		if (shop == null) {
			return java.util.List.of();
		}
		long day = it.trapanimafia.core.CityCalendar.day(npc.level().getOverworldClockTime());
		ShopStock.Shop state = shops(player.level().getServer()).open(shop.ref(), shop.offers(), day);
		return shop.offers().stream().map(o -> new Merce(o.itemId(), EconomyOptions.price(shop, o, day), o.priceCents(), state.stock.getOrDefault(o.itemId(), 0))).toList();
	}

	/** Who sells in the street now, and what: the goods of the stalls ({@link ShopCatalog#stall}). */
	public static final java.util.Map<java.util.UUID, String> PEDDLERS = new java.util.concurrent.ConcurrentHashMap<>();

	public static ShopStock shops(MinecraftServer server) {
		ShopStock s = server.overworld().getAttached(SHOPS);
		if (s == null) {
			s = new ShopStock();
			server.overworld().setAttached(SHOPS, s);
		}
		return s;
	}

	public static void markShopsDirty(MinecraftServer server) {
		server.overworld().setAttached(SHOPS, shops(server));
	}

	static Spoken speak(CittadinoEntity npc, Resident r, ServerPlayer player, String topic) {
		return Dialogue.say(npc, r, player, topic, null).orElse(new Spoken("...", "...", "...", "comune"));
	}

	private static int balance(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		Wallet w = EconomyService.wallet(p);
		p.sendSystemMessage(Component.translatable("trapani_mafia.economy.balance", Money.format(w.cash()), Money.format(w.bank()))
				.withStyle(ChatFormatting.GOLD));
		List<Wallet.Transaction> l = w.ledger();
		for (int i = Math.max(0, l.size() - 6); i < l.size(); i++) {
			Wallet.Transaction t = l.get(i);
			p.sendSystemMessage(Component.literal((t.amount() >= 0 ? "+" : "") + Money.format(t.amount()) + "  ")
					.withStyle(t.amount() >= 0 ? ChatFormatting.GREEN : ChatFormatting.RED)
					.append(Component.translatable(t.reason()).withStyle(ChatFormatting.GRAY))
					.append(Component.literal(t.counterparty().isEmpty() ? "" : " · " + t.counterparty()).withStyle(ChatFormatting.DARK_GRAY)));
		}
		return 1;
	}

	/** Cash at the counter: only next to a real bank or ATM of the city data. */
	private static int atm(CommandContext<CommandSourceStack> c, boolean deposit) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		long cents = IntegerArgument.getInteger(c, "euro") * 100L;
		boolean near = !it.trapanimafia.world.guide.Luoghi.vicini(p.getX(), p.getZ(), 17, k -> k == PoiKind.ATM || k == PoiKind.BANK || k == PoiKind.POST_OFFICE).isEmpty();
		if (!near) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.economy.no_atm"));
			return 0;
		}
		if (!EconomyService.move(p, cents, deposit)) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.economy.insufficient"));
			return 0;
		}
		Wallet w = EconomyService.wallet(p);
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.economy.balance", Money.format(w.cash()), Money.format(w.bank())), false);
		return 1;
	}

	private static int give(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer target = EntityArgument.getPlayer(c, "giocatore");
		long cents = IntegerArgument.getInteger(c, "euro") * 100L;
		EconomyService.earn(target, cents, true, "trapani_mafia.ledger.admin", c.getSource().getTextName());
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.economy.given", Money.format(cents), target.getDisplayName()), true);
		return 1;
	}
}
