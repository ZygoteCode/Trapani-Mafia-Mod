package it.trapanimafia.usi;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.live.Marineria;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The shop windows on the street with what is really for sale: the generator has written on each whose it is (VetrinaEntity), the client asks for the goods of the shops it sees, a few at a time, and is told
 * again when somebody buys there. What is sold out is not in the window until the next morning.
 */
final class Vetrine {
	/** As far as a window is looked at, in blocks; how many shops one may ask about in a second. */
	private static final int SIGHT = 96, PATIENCE = 24;
	private static Map<Long, Poi> shops;
	private static final Map<UUID, long[]> ASKED = new HashMap<>();

	private Vetrine() {
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Merce.TYPE, Merce.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(Merce.Chiede.TYPE, Merce.Chiede.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Merce.Chiede.TYPE, (ask, context) -> {
			ServerPlayer p = context.player();
			long second = p.level().getGameTime() / 20;
			long[] before = ASKED.computeIfAbsent(p.getUUID(), id -> new long[2]);
			if (before[0] != second) {
				before[0] = second;
				before[1] = 0;
			}
			if (before[1]++ < PATIENCE) {
				tell(p, ask.shop());
			}
		});
		TrapaniEvents.PURCHASE_MADE.register((player, ref, cents) -> {
			Poi shop = shop(ref);
			if (shop == null) {
				return;
			}
			for (ServerPlayer near : player.level().players()) {
				tell(near, ref);
			}
		});
	}

	static void clear() {
		shops = null;
		ASKED.clear();
	}

	private static Poi shop(long ref) {
		CityRepository.Loaded city = CityRepository.get();
		if (shops == null && city != null) {
			shops = new HashMap<>();
			for (Poi poi : city.data().pois()) {
				if (ShopCatalog.sells(poi.kind())) {
					shops.put(poi.osmRef(), poi);
				}
			}
		}
		return shops == null ? null : shops.get(ref);
	}

	/** Tells somebody near enough what a shop has. */
	private static void tell(ServerPlayer p, long ref) {
		Poi shop = shop(ref);
		if (shop == null || p.level() != TrapaniWorld.level(p.level().getServer()) || Math.hypot(p.getX() - shop.blockX(), p.getZ() - shop.blockZ()) > SIGHT) {
			return;
		}
		int percent = TrapaniConfig.get().economy.priceMultiplierPercent;
		if (shop.kind() == PoiKind.FISHMONGER) {
			percent = percent * Marineria.price(RoutinePlanner.day(p.level().getOverworldClockTime())) / 100;
		}
		long clock = p.level().getOverworldClockTime(), day = RoutinePlanner.day(clock);
		ServerPlayNetworking.send(p, new Merce(ref, percent, left(ShopCatalog.offers(shop.kind(), shop.osmRef(), day), EconomyFeature.shops(p.level().getServer()).peek(ref), day,
				shop.kind(), RoutinePlanner.hour(clock))));
	}

	/** How many are left of each thing: all those of the day where nobody has bought yet. */
	static int[] left(List<ShopCatalog.Offer> offers, ShopStock.Shop shop, long day) {
		return left(offers, shop, day, null, 12);
	}

	/** The same at an hour of the day, for a kind of shop: the bread in the window follows the oven, the round and the town that buys it (phase 16). */
	static int[] left(List<ShopCatalog.Offer> offers, ShopStock.Shop shop, long day, PoiKind kind, double hour) {
		int[] left = new int[offers.size()];
		for (int k = 0; k < left.length; k++) {
			ShopCatalog.Offer o = offers.get(k);
			int stock = shop == null || shop.day != day ? o.dailyStock() : Math.max(0, shop.stock.getOrDefault(o.itemId(), 0));
			left[k] = ShopCatalog.available(kind, o.itemId(), stock, o.dailyStock(), hour);
		}
		return left;
	}
}
