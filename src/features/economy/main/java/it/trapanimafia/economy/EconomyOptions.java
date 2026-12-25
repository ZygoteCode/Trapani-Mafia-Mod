package it.trapanimafia.economy;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.economy.shop.Conto;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.economy.shop.Trattare;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.live.Fair;
import it.trapanimafia.world.live.Marineria;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Conversation options of the economy: buy from shopkeepers at work, offer a coffee. */
final class EconomyOptions implements DialogueOptions.Provider {
	private static final long COFFEE = 120;
	/** Who is in the middle of the contest of the coffee, with whom (entity id) and at which round. */
	private static final Map<UUID, int[]> CONTEST = new HashMap<>();
	/** player -> npc entity id of the shop counter they are browsing */
	private final Map<UUID, Integer> browsing = new HashMap<>();
	/** How the bargaining of a player stands at a stall, on a day (phase 22 [CO-45]); who has asked to have things written down (phase 22 [CO-46]). */
	private record Trattativa(long ref, long day, Trattare.Stato stato) {
	}

	private final Map<UUID, Trattativa> trattative = new HashMap<>();
	private final java.util.Set<UUID> segna = new java.util.HashSet<>();

	private Trattare.Stato tratta(ServerPlayer p, Counter shop, long day) {
		Trattativa t = trattative.get(p.getUUID());
		return shop.kind() == null && t != null && t.ref == shop.ref() && t.day == day ? t.stato : Trattare.Stato.NUOVO;
	}

	/** What a player pays: the price of the shop, less what they have obtained by haggling. */
	private long prezzo(ServerPlayer p, Counter shop, ShopCatalog.Offer o, long day) {
		long price = price(shop, o, day);
		int off = tratta(p, shop, day).sconto();
		return off == 0 ? price : Math.max(5, Math.round(price * (100 - off) / 500.0) * 5);
	}

	/** What one says besides «this one, please»: a little less, write it down, here is what I owe. */
	private void altro(ServerPlayer player, CittadinoEntity npc, Resident r, Counter shop, long day, List<Option> out) {
		if (shop.kind() == null) {
			Trattare.Stato now = tratta(player, shop, day);
			if (now.sconto() != 0) {
				out.add(new Option("tratta_detto", Component.translatable(now.sconto() > 0 ? "trapani_mafia.tratta.ottenuto" : "trapani_mafia.tratta.offeso", Math.abs(now.sconto())), 880));
			}
			if (!now.chiuso()) {
				for (Trattare.Modo m : Trattare.Modo.values()) {
					out.add(new Option("tratta:" + m.name(), Component.translatable("trapani_mafia.tratta." + m.key()), 881 + m.ordinal()));
				}
			}
			return;
		}
		if (!Conto.segna(shop.kind())) {
			return;
		}
		Conto owed = Conti.di(player, shop.ref());
		if (owed != null) {
			out.add(new Option("conto_salda", Component.translatable("trapani_mafia.conto.salda", Money.format(owed.cents())), 890));
		}
		if (Conto.limite(r.relation(player.getUUID()).affinity) > 0) {
			out.add(new Option("conto_segna", Component.translatable(segna.contains(player.getUUID()) ? "trapani_mafia.conto.pago" : "trapani_mafia.conto.segna"), 891));
		}
	}

	/** The place of the map somebody works in: of the city, or of a town of the province. */
	private static Poi workplace(Resident r) {
		return Luoghi.di(r.work().poiRef(), r.work().x(), r.work().z());
	}

	/** Where one buys from somebody: a shop of the map, or a stall; its own till and its own goods. */
	record Counter(long ref, List<ShopCatalog.Offer> offers, String name, it.trapanimafia.world.city.CityEnums.PoiKind kind, int x, int z) {
	}

	List<ShopCatalog.Offer> offers(CittadinoEntity npc, Resident r) {
		Counter shop = counter(npc, r);
		return shop == null ? List.of() : shop.offers();
	}

	Counter counter(CittadinoEntity npc, Resident r) {
		String load = EconomyFeature.PEDDLERS.get(r.id());
		if (load != null) {
			return new Counter(Long.MIN_VALUE / 2 + r.identity().index(), ShopCatalog.stall(load), Component.translatable("trapani_mafia.economy.peddler").getString(), null, npc.getBlockX(), npc.getBlockZ());
		}
		if (r.activity != Activity.WORK) {
			return null;
		}
		Fair.Stall stall = r.onDuty ? Fair.stall(r.targetX, r.targetZ) : null;
		if (stall != null) {
			double dx = npc.getX() - r.targetX - 0.5, dz = npc.getZ() - r.targetZ - 0.5;
			return dx * dx + dz * dz <= 16 ? new Counter(stall.ref(), ShopCatalog.stall(stall.goods()), Component.translatable("trapani_mafia.economy.stall").getString(), null, npc.getBlockX(), npc.getBlockZ()) : null;
		}
		Poi shop = r.onDuty ? null : openShop(npc, r);
		return shop == null ? null : new Counter(shop.osmRef(), ShopCatalog.offers(shop.kind(), shop.osmRef(), RoutinePlanner.day(npc.level().getOverworldClockTime())),
				r.work().placeName().isEmpty() ? Component.translatable(r.profession().key()).getString() : r.work().placeName(), shop.kind(), npc.getBlockX(), npc.getBlockZ());
	}

	private Poi openShop(CittadinoEntity npc, Resident r) {
		if (!r.work().hasPlace()) {
			return null;
		}
		Poi poi = workplace(r);
		if (poi == null || !ShopCatalog.sells(poi.kind())) {
			return null;
		}
		double dx = npc.getX() - poi.blockX(), dz = npc.getZ() - poi.blockZ();
		return dx * dx + dz * dz <= 24 * 24 ? poi : null;
	}

	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident r, List<Option> out) {
		Counter shop = counter(npc, r);
		Integer session = browsing.get(player.getUUID());
		if (shop != null && session != null && session == npc.getId()) {
			long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
			ShopStock.Shop state = EconomyFeature.shops(player.level().getServer()).open(shop.ref(), shop.offers(), day);
			int order = 1;
			double hour = RoutinePlanner.hour(npc.level().getOverworldClockTime());
			for (ShopCatalog.Offer o : shop.offers()) {
				if (!ShopCatalog.servedAt(o.itemId(), hour)) {
					continue; // the arancine come out of the fryer at eleven, the rianata in the evening
				}
				Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(o.itemId()));
				int left = ShopCatalog.available(shop.kind(), o.itemId(), state.stock.getOrDefault(o.itemId(), 0), o.dailyStock(), hour);
				out.add(new Option("compra:" + o.itemId(), Component.translatable("trapani_mafia.economy.option.item",
						new ItemStack(item).getHoverName(), Money.format(prezzo(player, shop, o, day)), left), order++));
			}
			altro(player, npc, r, shop, day, out);
			out.add(new Option("negozio_fine", Component.translatable("trapani_mafia.economy.option.done"), 900));
			return;
		}
		if (shop != null) {
			out.add(new Option("negozio", Component.translatable("trapani_mafia.economy.option.shop"), 5));
		}
		long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
		Resident.Relation rel = r.relation(player.getUUID());
		int[] contest = CONTEST.get(player.getUUID());
		if (contest != null && contest[0] == npc.getId()) {
			// the contest of who pays the coffee: one insists, the other insists more
			out.add(new Option("caffe_insisto", Component.translatable(contest[1] == 1 ? "trapani_mafia.economy.option.coffee_insist" : "trapani_mafia.economy.option.coffee_insist_more"), 38));
			out.add(new Option("caffe_accetto", Component.translatable("trapani_mafia.economy.option.coffee_accept"), 39));
			return;
		}
		if (!rel.memories.contains("caffe:" + day) && r.identity().age() >= 14) {
			out.add(new Option("offri_caffe", Component.translatable("trapani_mafia.economy.option.coffee", Money.format(COFFEE)), 40));
		}
	}

	/** Whether a counter takes part in the sales: clothes, shoes, presents. */
	static boolean saldi(Counter shop) {
		return shop.kind() == PoiKind.CLOTHES || shop.kind() == PoiKind.SHOES || shop.kind() == PoiKind.GIFT;
	}

	static long price(Counter shop, ShopCatalog.Offer o, long day) {
		long price = o.priceCents() * TrapaniConfig.get().economy.priceMultiplierPercent / 100;
		if (saldi(shop)) { // the discount is counted on the lowest price of the last thirty days, which here is always the same (phase 22 [CO-21])
			price = Math.round(price * (100 - it.trapanimafia.world.live.Lavagnette.sconto(shop.ref(), day)) / 1000.0) * 10;
		}
		double here = ShopStock.zona.prezzo(o.itemId(), shop.x(), shop.z(), day);
		if (here != 1) {
			price = Math.max(5, Math.round(price * here / 5) * 5);
		}
		// the fish follows the sea; to the ten cents, as it is written on the cards
		return Marineria.fish(o.itemId()) ? Math.round(price * Marineria.price(day) / 1000.0) * 10 : price;
	}

	@Override
	public Reply handle(ServerPlayer player, CittadinoEntity npc, Resident r, String id) {
		if (id.startsWith("tratta") || id.startsWith("conto_")) {
			return patti(player, npc, r, id);
		}
		if (id.equals("negozio")) {
			browsing.put(player.getUUID(), npc.getId());
			return Reply.of(line(npc, r, player, "shop_offer"));
		}
		if (id.equals("negozio_fine")) {
			browsing.remove(player.getUUID());
			return Reply.of(line(npc, r, player, "thanks"));
		}
		if (id.startsWith("compra:")) {
			return Reply.of(buy(player, npc, r, id.substring("compra:".length()), player.getInventory()::add));
		}
		if (id.equals("offri_caffe") || id.equals("caffe_insisto")) {
			Resident.Relation rel = r.relation(player.getUUID());
			int[] contest = CONTEST.get(player.getUUID());
			int round = contest != null && contest[0] == npc.getId() ? contest[1] + 1 : 0;
			// a friend does not let you pay at once: they protest, twice, and give in at the third
			if (rel.affinity >= 15 && round < 2) {
				CONTEST.put(player.getUUID(), new int[] {npc.getId(), round + 1});
				return Reply.of(line(npc, r, player, round == 0 ? "caffe_offro_io" : "caffe_mancu_pi_sonnu"));
			}
			CONTEST.remove(player.getUUID());
			if (!EconomyService.pay(player, COFFEE, "trapani_mafia.ledger.coffee", r.fullName())) {
				return Reply.of(line(npc, r, player, "shop_broke"));
			}
			long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
			rel.remember("caffe:" + day);
			rel.changeAffinity(round >= 2 ? 6 : 4);
			rel.changeTrust(1);
			ResidentsFeature.markDirty();
			return Reply.of(line(npc, r, player, round >= 2 ? "caffe_prossima_tocca_a_mia" : "thanks"));
		}
		if (id.equals("caffe_accetto")) {
			// the friend pays: a coffee for the player, and next time it is the player's turn
			CONTEST.remove(player.getUUID());
			long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
			Resident.Relation rel = r.relation(player.getUUID());
			rel.remember("caffe:" + day);
			rel.changeAffinity(2);
			ResidentsFeature.markDirty();
			ItemStack coffee = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("trapani_mafia:caffe")));
			if (!player.getInventory().add(coffee)) {
				player.drop(coffee, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
			return Reply.of(line(npc, r, player, "caffe_offerto_da_loro"));
		}
		return null;
	}

	/** The bargaining and the exercise book. */
	private Reply patti(ServerPlayer player, CittadinoEntity npc, Resident r, String id) {
		Counter shop = counter(npc, r);
		if (shop == null) {
			return Reply.of(line(npc, r, player, "shop_closed"));
		}
		long clock = npc.level().getOverworldClockTime(), day = RoutinePlanner.day(clock);
		Resident.Relation rel = r.relation(player.getUUID());
		if (id.startsWith("tratta:")) {
			for (Trattare.Modo m : Trattare.Modo.values()) {
				if (id.equals("tratta:" + m.name())) {
					Trattare.Stato was = tratta(player, shop, day), now = Trattare.chiede(was, m, shop.ref(), day, RoutinePlanner.hour(clock), rel.affinity);
					trattative.put(player.getUUID(), new Trattativa(shop.ref(), day, now));
					npc.gesture(now.sconto() > was.sconto() ? it.trapanimafia.residents.model.Gesto.STRETTA_DI_MANO : it.trapanimafia.residents.model.Gesto.NZU);
					if (now.sconto() < 0 && was.sconto() >= 0) {
						rel.changeAffinity(-2);
					}
					return Reply.of(line(npc, r, player, now.sconto() > was.sconto() ? "tratta_si" : now.sconto() < 0 ? "tratta_offeso" : "tratta_no"));
				}
			}
		}
		if (id.equals("conto_segna")) {
			if (!segna.remove(player.getUUID())) {
				segna.add(player.getUUID());
				return Reply.of(line(npc, r, player, "conto_quaderno"));
			}
			return Reply.of(line(npc, r, player, "shop_offer"));
		}
		Conto owed = id.equals("conto_salda") ? Conti.di(player, shop.ref()) : null;
		if (owed != null) {
			if (!EconomyService.pay(player, owed.cents(), "trapani_mafia.ledger.conto", shop.name())) {
				return Reply.of(line(npc, r, player, "shop_broke"));
			}
			Conti.salva(player, shop.ref(), null);
			rel.changeTrust(1);
			rel.changeAffinity(1);
			ResidentsFeature.markDirty();
			return Reply.of(line(npc, r, player, "conto_saldato"));
		}
		return Reply.of(line(npc, r, player, "shop_offer"));
	}

	Spoken buy(ServerPlayer player, CittadinoEntity npc, Resident r, String itemId, java.util.function.Consumer<ItemStack> handover) {
		Counter shop = counter(npc, r);
		if (shop == null) {
			browsing.remove(player.getUUID());
			return line(npc, r, player, "shop_closed");
		}
		ShopCatalog.Offer offer = shop.offers().stream().filter(o -> o.itemId().equals(itemId)).findFirst().orElse(null);
		if (offer == null) {
			return line(npc, r, player, "shop_offer");
		}
		long day = RoutinePlanner.day(npc.level().getOverworldClockTime());
		ShopStock stock = EconomyFeature.shops(player.level().getServer());
		ShopStock.Shop state = stock.open(shop.ref(), shop.offers(), day);
		int left = state.stock.getOrDefault(itemId, 0);
		double hour = RoutinePlanner.hour(npc.level().getOverworldClockTime());
		if (ShopCatalog.available(shop.kind(), itemId, left, offer.dailyStock(), hour) <= 0) {
			// the bread: still in the oven, not yet come with the round, or bought by the town
			boolean bread = it.trapanimafia.economy.shop.Forno.BREAD.contains(itemId) && shop.kind() != null;
			return line(npc, r, player, !bread ? "shop_empty" : !it.trapanimafia.economy.shop.Forno.ready(shop.kind(), hour)
					? (it.trapanimafia.economy.shop.Forno.oven(shop.kind()) ? "pane_in_forno" : "pane_arriva") : "pane_finito");
		}
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId));
		ItemStack stack = new ItemStack(item);
		if (!fits(player.getInventory(), stack)) {
			return line(npc, r, player, "shop_hands_full");
		}
		long price = prezzo(player, shop, offer, day);
		boolean written = shop.kind() != null && Conto.segna(shop.kind()) && segna.contains(player.getUUID());
		if (written) { // on the exercise book, for who is known: no interest, and one day it is to be paid
			Conto owed = Conti.di(player, shop.ref());
			if (!Conto.puo(owed, price, r.relation(player.getUUID()).affinity, day)) {
				return line(npc, r, player, "conto_basta");
			}
			Conti.salva(player, shop.ref(), Conto.aggiunge(owed, shop.ref(), shop.name(), price, day));
		} else if (!EconomyService.pay(player, price, "trapani_mafia.ledger.purchase", stack.getHoverName().getString() + " — " + shop.name())) {
			return line(npc, r, player, "shop_broke");
		}
		handover.accept(stack);
		npc.gesture(it.trapanimafia.residents.model.Gesto.SERVE);
		state.stock.put(itemId, left - 1);
		state.till += price;
		state.sold++;
		EconomyFeature.markShopsDirty(player.level().getServer());
		it.trapanimafia.core.TrapaniEvents.PURCHASE_MADE.invoker().onPurchase(player, shop.ref(), price);
		Resident.Relation rel = r.relation(player.getUUID());
		if (!rel.memories.contains("cliente:" + day)) {
			rel.remember("cliente:" + day);
			rel.changeAffinity(1);
			ResidentsFeature.markDirty();
		}
		return line(npc, r, player, "shop_thanks");
	}

	private static boolean fits(Inventory inv, ItemStack stack) {
		for (int i = 0; i < 36; i++) {
			ItemStack s = inv.getItem(i);
			if (s.isEmpty() || (ItemStack.isSameItemSameComponents(s, stack) && s.getCount() < s.getMaxStackSize())) {
				return true;
			}
		}
		return false;
	}

	private static Spoken line(CittadinoEntity npc, Resident r, ServerPlayer player, String topic) {
		return EconomyFeature.speak(npc, r, player, topic);
	}
}
