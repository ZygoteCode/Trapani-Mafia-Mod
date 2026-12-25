package it.trapanimafia.economy.shop;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent stock and till of every shop, keyed by the shop's OSM reference. Stock refills lazily
 * once per game day when the shop is visited (no background ticking).
 */
public final class ShopStock {
	public static final class Shop {
		public static final Codec<Shop> CODEC = RecordCodecBuilder.create(i -> i.group(
				Codec.LONG.fieldOf("day").forGetter(s -> s.day),
				Codec.unboundedMap(Codec.STRING, Codec.INT).fieldOf("stock").forGetter(s -> s.stock),
				Codec.LONG.optionalFieldOf("till", 0L).forGetter(s -> s.till),
				Codec.LONG.optionalFieldOf("sold", 0L).forGetter(s -> s.sold)
		).apply(i, Shop::new));

		public long day;
		public final Map<String, Integer> stock;
		public long till;
		public long sold;

		Shop(long day, Map<String, Integer> stock, long till, long sold) {
			this.day = day;
			this.stock = new HashMap<>(stock);
			this.till = till;
			this.sold = sold;
		}
	}

	public static final Codec<ShopStock> CODEC = Codec.unboundedMap(Codec.STRING, Shop.CODEC)
			.xmap(ShopStock::new, s -> s.shops);

	private final Map<String, Shop> shops;

	public ShopStock(Map<String, Shop> shops) {
		this.shops = new HashMap<>(shops);
	}

	public ShopStock() {
		this(Map.of());
	}

	/**
	 * How much of the daily stock a shop gets on a day, from 0 to 1: all of it but for the shops of the players whose morning supply was not signed for
	 * (phase 19 [UL-12], the Forniture of the events): {@code (shop reference, day) -> share}.
	 */
	public static volatile java.util.function.ToDoubleBiFunction<Long, Long> refill = (shop, day) -> 1.0;

	/** What a thing costs in a place, one being the usual: the shops of a town follow who sells there a lot and cheap (phase 25 [IT-53]). */
	@FunctionalInterface
	public interface Zona {
		double prezzo(String itemId, int x, int z, long day);
	}

	public static volatile Zona zona = (item, x, z, day) -> 1;

	/** The shop with stock refilled for {@code day} if a new day started since the last visit. */
	public Shop open(long poiRef, List<ShopCatalog.Offer> offers, long day) {
		Shop shop = shops.computeIfAbsent(Long.toString(poiRef), k -> new Shop(Long.MIN_VALUE, Map.of(), 0, 0));
		if (shop.day != day) {
			shop.day = day;
			for (ShopCatalog.Offer o : offers) {
				shop.stock.put(o.itemId(), (int) Math.round(o.dailyStock() * Math.clamp(refill.applyAsDouble(poiRef, day), 0.0, 1.0)));
			}
		}
		return shop;
	}

	/** The state of a shop without refilling it (null if nobody ever bought there). */
	public Shop peek(long poiRef) {
		return shops.get(Long.toString(poiRef));
	}

	public int size() {
		return shops.size();
	}
}
