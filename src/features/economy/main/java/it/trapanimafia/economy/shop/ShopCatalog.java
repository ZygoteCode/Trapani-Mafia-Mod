package it.trapanimafia.economy.shop;

import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What each kind of real shop and each stall of the weekly market sells, at Trapani prices (euro cents) and with a daily stock.
 * Item ids are registry ids, so the economy does not depend on the food feature's classes.
 */
public final class ShopCatalog {
	public record Offer(String itemId, long priceCents, int dailyStock) {
	}

	private static final Map<PoiKind, List<Offer>> OFFERS = new EnumMap<>(PoiKind.class);
	/** By the goods of the stall (Market.Stall): at the market everything costs a little less. */
	private static final Map<String, List<Offer>> STALLS = new HashMap<>();

	static {
		List<Offer> bar = List.of(
				new Offer("trapani_mafia:caffe", 120, 60), new Offer("trapani_mafia:arancina", 250, 24),
				new Offer("trapani_mafia:cannolo", 250, 16), new Offer("trapani_mafia:cassatella", 200, 16),
				new Offer("trapani_mafia:granita_mandorla", 300, 20), new Offer("trapani_mafia:granita_limone", 280, 20), new Offer("trapani_mafia:guantiera", 1400, 6));
		OFFERS.put(PoiKind.BAR, bar);
		OFFERS.put(PoiKind.CAFE, bar);
		OFFERS.put(PoiKind.PUB, List.of(new Offer("trapani_mafia:caffe", 150, 30), new Offer("trapani_mafia:arancina", 300, 12)));
		OFFERS.put(PoiKind.PASTRY, List.of(
				new Offer("trapani_mafia:cannolo", 250, 30), new Offer("trapani_mafia:cassatella", 200, 30),
				new Offer("trapani_mafia:granita_mandorla", 300, 20), new Offer("trapani_mafia:caffe", 120, 30), new Offer("trapani_mafia:guantiera", 1200, 14)));
		OFFERS.put(PoiKind.ICE_CREAM, List.of(
				new Offer("trapani_mafia:granita_mandorla", 300, 40), new Offer("trapani_mafia:granita_limone", 280, 40)));
		OFFERS.put(PoiKind.BAKERY, List.of(
				new Offer("trapani_mafia:pane_cunzato", 500, 16), new Offer("trapani_mafia:rianata", 350, 16),
				new Offer("trapani_mafia:arancina", 250, 12), new Offer("minecraft:bread", 150, Forno.BAKERY_BREAD),
				// what was left of yesterday's bread, toasted (the stock of the day comes from Forno)
				new Offer(Forno.MUDDICA, 150, 2)));
		List<Offer> restaurant = List.of(
				new Offer("trapani_mafia:cuscus_pesce", 1400, 12), new Offer("trapani_mafia:busiate_pesto", 1000, 16),
				new Offer("trapani_mafia:pane_cunzato", 600, 10), new Offer("trapani_mafia:caffe", 150, 30));
		OFFERS.put(PoiKind.RESTAURANT, restaurant);
		OFFERS.put(PoiKind.FAST_FOOD, List.of(new Offer("trapani_mafia:arancina", 250, 30), new Offer("trapani_mafia:pane_cunzato", 500, 12),
				new Offer("trapani_mafia:cuoppu_panelle", 250, 12)));
		OFFERS.put(PoiKind.FISHMONGER, List.of(new Offer("minecraft:cod", 700, 20), new Offer("minecraft:salmon", 900, 12)));
		List<Offer> grocery = List.of(new Offer("minecraft:bread", 150, 30), new Offer("minecraft:apple", 60, 40),
				new Offer("minecraft:carrot", 40, 40), new Offer("trapani_mafia:semola", 180, 30), new Offer("trapani_mafia:busiate", 220, 30), new Offer("trapani_mafia:caffe_macinato", 380, 16),
				new Offer("minecraft:sugar", 60, 40));
		OFFERS.put(PoiKind.SUPERMARKET, grocery);
		OFFERS.put(PoiKind.CONVENIENCE, grocery);
		OFFERS.put(PoiKind.GREENGROCER, List.of(new Offer("minecraft:apple", 60, 40), new Offer("minecraft:carrot", 40, 40),
				new Offer("minecraft:melon_slice", 50, 40), new Offer("trapani_mafia:pomodori", 70, 50), new Offer("trapani_mafia:mandorle", 90, 40), new Offer("trapani_mafia:aglio_nubia", 550, 10), new Offer("trapani_mafia:basilico", 60, 30),
				new Offer("trapani_mafia:melanzane", 90, 40), new Offer("trapani_mafia:zucchine", 70, 40), new Offer("trapani_mafia:lattuga", 80, 30), new Offer("trapani_mafia:fave", 60, 40), new Offer("trapani_mafia:carciofi", 110, 30),
				// what the trees and the open country give (phase 25 [IT-16, IT-21])
				new Offer("trapani_mafia:limoni", 45, 40), new Offer("trapani_mafia:fichi", 80, 20), new Offer("trapani_mafia:melograni", 95, 16), new Offer("trapani_mafia:nespole", 60, 24), new Offer("trapani_mafia:gelsi", 85, 12),
				new Offer("trapani_mafia:mandorle_guscio", 28, 30), new Offer("trapani_mafia:origano", 90, 20), new Offer("trapani_mafia:finocchietto", 60, 20)));
		OFFERS.put(PoiKind.CAR_DEALER, List.of(new Offer("trapani_mafia:chiavi_utilitaria", 350_000, 2),
				new Offer("trapani_mafia:chiavi_motocarro", 180_000, 2), new Offer("trapani_mafia:chiavi_motorino", 90_000, 3)));
		OFFERS.put(PoiKind.BICYCLE, List.of(new Offer("trapani_mafia:chiavi_motorino", 95_000, 2)));
		OFFERS.put(PoiKind.MARKETPLACE, List.of(new Offer("minecraft:cod", 650, 30), new Offer("minecraft:apple", 50, 40)));
		OFFERS.put(PoiKind.DELI, List.of(new Offer("trapani_mafia:pecorino", 450, 20), new Offer("trapani_mafia:olive_condite", 300, 20),
				new Offer("trapani_mafia:aglio_nubia", 600, 10), new Offer("trapani_mafia:sale_trapani", 250, 24), new Offer("trapani_mafia:ricotta", 320, 14), new Offer("trapani_mafia:busiate", 240, 20),
				new Offer(Forno.MUDDICA, 180, 8)));
		OFFERS.put(PoiKind.CLOTHES, List.of(new Offer("trapani_mafia:camicia_lino", 4900, 4), new Offer("trapani_mafia:maglia_righe", 2200, 4), new Offer("trapani_mafia:camicia_sarde", 3500, 4), new Offer("trapani_mafia:giacca_velluto", 8900, 4), new Offer("trapani_mafia:maglione_lana", 5200, 4), new Offer("trapani_mafia:impermeabile", 5900, 4), new Offer("trapani_mafia:camicetta_fiori", 3400, 4),
				new Offer("trapani_mafia:jeans", 4900, 4), new Offer("trapani_mafia:pantaloni_lino", 4500, 4), new Offer("trapani_mafia:pantaloni_velluto", 5500, 4), new Offer("trapani_mafia:gonna_fiori", 3900, 4), new Offer("trapani_mafia:bermuda", 2400, 4),
				new Offer("trapani_mafia:coppola", 3500, 6), new Offer("trapani_mafia:ventaglio", 900, 10)));
		OFFERS.put(PoiKind.SHOES, List.of(new Offer("trapani_mafia:scarpe_cuoio", 7900, 8), new Offer("trapani_mafia:sandali", 2900, 8), new Offer("trapani_mafia:scarpe_ginnastica", 5900, 8), new Offer("trapani_mafia:stivali_gomma", 2600, 8)));
		OFFERS.put(PoiKind.HARDWARE, List.of(new Offer("minecraft:bucket", 900, 12), new Offer("minecraft:lantern", 1800, 10), new Offer("minecraft:shears", 1200, 8),
				new Offer("minecraft:flower_pot", 400, 20), new Offer("minecraft:ladder", 1500, 12), new Offer("trapani_mafia:copia_chiavi", 450, 20), new Offer("minecraft:fishing_rod", 2900, 5),
				// for who mends things alone (phase 22 [CO-27])
				new Offer("trapani_mafia:kit_serratura", 1800, 6), new Offer("trapani_mafia:guarnizioni", 600, 12),
				// the tanks and the autoclave of the water by turns (phase 19 [UL-6]): indicative prices
				new Offer("trapani_mafia:serbatoio_piccolo", 9000, 3), new Offer("trapani_mafia:serbatoio_medio", 18000, 2), new Offer("trapani_mafia:serbatoio_grande", 32000, 1),
				new Offer("trapani_mafia:autoclave", 26000, 1),
				// for the garden and the fields (phase 25 [IT-5]): the prices are those of terra/regole.json
				new Offer("trapani_mafia:zappa_orto", 1600, 6), new Offer("trapani_mafia:vanga", 1900, 5), new Offer("trapani_mafia:rastrello", 1300, 6), new Offer("trapani_mafia:forbici_pota", 1500, 6),
				new Offer("trapani_mafia:cesto_raccolta", 900, 8), new Offer("trapani_mafia:guanti_spine", 700, 8), new Offer("trapani_mafia:cassone_terra", 1400, 8)));
		OFFERS.put(PoiKind.GIFT, List.of(new Offer("trapani_mafia:pupo", 2500, 8), new Offer("trapani_mafia:strummula", 600, 12), new Offer("trapani_mafia:coffa", 2200, 6),
				new Offer("trapani_mafia:sale_trapani", 350, 24), new Offer("trapani_mafia:ciondolo_corallo", 4800, 6)));
		// the camera of journalists, investigators and tourists (phase 16)
		OFFERS.put(PoiKind.ELECTRONICS, List.of(new Offer("trapani_mafia:fotocamera", 12_000, 4)));
		OFFERS.put(PoiKind.BEAUTY, List.of(new Offer("trapani_mafia:profumo", 3200, 10), new Offer("trapani_mafia:sapone_sale", 480, 16)));
		OFFERS.put(PoiKind.FLORIST, List.of(new Offer("trapani_mafia:mazzo_fiori", 1200, 20), new Offer("minecraft:rose_bush", 500, 12), new Offer("minecraft:sunflower", 400, 12), new Offer("minecraft:poppy", 150, 30),
				new Offer("minecraft:cornflower", 150, 30), new Offer("trapani_mafia:lumino_votivo", 250, 20)));
		OFFERS.put(PoiKind.BOOKS, List.of(new Offer("minecraft:writable_book", 600, 20), new Offer("minecraft:book", 1400, 20), new Offer("minecraft:writable_book", 700, 12), new Offer("minecraft:paper", 20, 60)));
		OFFERS.put(PoiKind.NEWSAGENT, List.of(new Offer("trapani_mafia:giornale", 150, 40)));
		OFFERS.put(PoiKind.TOBACCO, List.of(new Offer("trapani_mafia:giornale", 150, 20), new Offer("trapani_mafia:calia_simenza", 250, 20), new Offer("minecraft:paper", 20, 40), new Offer("trapani_mafia:marca_da_bollo", 1600, 20)));
		OFFERS.put(PoiKind.BUTCHER, List.of(new Offer("minecraft:beef", 1200, 16), new Offer("minecraft:porkchop", 800, 16), new Offer("minecraft:chicken", 600, 20), new Offer("minecraft:mutton", 1000, 10)));
		OFFERS.put(PoiKind.WINE, List.of(new Offer("trapani_mafia:vino_bianco", 750, 12), new Offer("trapani_mafia:vino_rosso", 850, 12), new Offer("trapani_mafia:vino_liquoroso", 1400, 8), new Offer("trapani_mafia:marmellata_arance", 480, 8),
				new Offer("trapani_mafia:marmellata_limoni", 480, 8), new Offer("trapani_mafia:fichi_secchi", 420, 10), new Offer("trapani_mafia:olive_condite", 320, 16), new Offer("trapani_mafia:pecorino", 480, 12), new Offer("trapani_mafia:sale_trapani", 250, 24)));

		List<Offer> fruit = List.of(new Offer("minecraft:apple", 40, 60), new Offer("minecraft:melon_slice", 35, 60), new Offer("trapani_mafia:ficodindia", 80, 50), new Offer("trapani_mafia:ficodindia_spine", 48, 40));
		STALLS.put("frutta", fruit);
		STALLS.put("verdura", List.of(new Offer("minecraft:carrot", 30, 60), new Offer("minecraft:potato", 30, 60), new Offer("minecraft:beetroot", 40, 40),
				new Offer("trapani_mafia:aglio_nubia", 500, 16), new Offer("trapani_mafia:pomodori", 55, 60), new Offer("trapani_mafia:mandorle", 75, 40)));
		STALLS.put("formaggi", List.of(new Offer("trapani_mafia:pecorino", 380, 30), new Offer("trapani_mafia:ricotta", 280, 24), new Offer("minecraft:egg", 35, 40)));
		STALLS.put("olive", List.of(new Offer("trapani_mafia:olive_condite", 250, 40), new Offer("trapani_mafia:sale_trapani", 200, 30), new Offer("trapani_mafia:aglio_nubia", 500, 12)));
		STALLS.put("dolciumi", List.of(new Offer("trapani_mafia:calia_simenza", 250, 50), new Offer("trapani_mafia:torrone", 350, 30), new Offer("trapani_mafia:cassatella", 180, 20)));
		// from the lands taken from the organisations, worked by a cooperative: the same price as everybody else's, and it tastes better
		STALLS.put("cooperativa", List.of(new Offer("trapani_mafia:busiate", 220, 40), new Offer("trapani_mafia:semola", 180, 40), new Offer("trapani_mafia:olive_condite", 280, 30), new Offer("trapani_mafia:mandorle", 85, 40),
				new Offer("trapani_mafia:pomodori", 60, 40), new Offer("minecraft:honey_bottle", 650, 12), new Offer("trapani_mafia:basilico", 50, 30)));
		STALLS.put("calia", List.of(new Offer("trapani_mafia:calia_simenza", 300, 80), new Offer("trapani_mafia:torrone", 400, 40)));
		STALLS.put("pesce", List.of(new Offer("minecraft:cod", 600, 30), new Offer("minecraft:salmon", 800, 16), new Offer("trapani_mafia:sgombro", 400, 30)));
		// straight from the boat: less than at the market
		STALLS.put("pescato", List.of(new Offer("trapani_mafia:sgombro", 300, 40), new Offer("minecraft:cod", 480, 30), new Offer("minecraft:salmon", 680, 12)));
		STALLS.put("abiti", List.of(new Offer("trapani_mafia:maglia_righe", 1300, 10), new Offer("trapani_mafia:camicia_sarde", 2100, 10), new Offer("trapani_mafia:camicetta_fiori", 2000, 10), new Offer("trapani_mafia:jeans", 2900, 10), new Offer("trapani_mafia:bermuda", 1400, 10), new Offer("trapani_mafia:gonna_fiori", 2300, 10), new Offer("trapani_mafia:coppola", 1500, 12),
				new Offer("trapani_mafia:ventaglio", 500, 20)));
		STALLS.put("scarpe", List.of(new Offer("trapani_mafia:sandali", 1700, 14), new Offer("trapani_mafia:scarpe_ginnastica", 3500, 14), new Offer("trapani_mafia:stivali_gomma", 1600, 14)));
		STALLS.put("borse", List.of(new Offer("trapani_mafia:coffa", 1500, 12), new Offer("minecraft:bundle", 1200, 12)));
		STALLS.put("stoffe", List.of(new Offer("minecraft:white_wool", 300, 32), new Offer("minecraft:red_wool", 300, 32), new Offer("minecraft:blue_wool", 300, 32),
				new Offer("minecraft:white_carpet", 250, 32)));
		STALLS.put("casalinghi", List.of(new Offer("minecraft:bucket", 500, 16), new Offer("minecraft:bowl", 150, 40), new Offer("minecraft:flower_pot", 250, 24),
				new Offer("minecraft:lantern", 1200, 12), new Offer("minecraft:shears", 700, 10)));
		// what one takes home: salt, a puppet, a fan, the sweets that keep, a painted tile
		STALLS.put("souvenir", List.of(new Offer("trapani_mafia:sale_trapani", 350, 40), new Offer("trapani_mafia:pupo", 2200, 10), new Offer("trapani_mafia:ventaglio", 700, 20), new Offer("trapani_mafia:torrone", 450, 30),
				new Offer("trapani_mafia:maiolica_scacchi", 900, 24), new Offer("trapani_mafia:coppola", 1800, 12)));
		STALLS.put("giocattoli", List.of(new Offer("trapani_mafia:pallone", 300, 24), new Offer("trapani_mafia:strummula", 400, 20), new Offer("trapani_mafia:pupo", 1800, 10)));
	}

	private ShopCatalog() {
	}

	/** The fish that comes from the boats of the morning. */
	static final java.util.Set<String> FRESH_FISH = java.util.Set.of("minecraft:cod", "minecraft:salmon", "trapani_mafia:sgombro", "minecraft:tropical_fish");

	/** Whether the boats brought nothing in on a day: the fishing stop for the cost of fuel, or the maestrale that keeps them in port. */
	public static boolean noCatch(long day) {
		return it.trapanimafia.world.live.Marineria.stopped(day) || it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.MAESTRALE;
	}

	public static List<Offer> offers(PoiKind kind) {
		return OFFERS.getOrDefault(kind, List.of());
	}

	/** The kinds of shop that sell a thing (for the shopping list of a recipe, phase 16), in the order of the catalogue. */
	public static List<PoiKind> sellersOf(String itemId) {
		List<PoiKind> out = new java.util.ArrayList<>();
		OFFERS.forEach((kind, offers) -> {
			if (offers.stream().anyMatch(o -> o.itemId().equals(itemId)) && !out.contains(kind)) {
				out.add(kind);
			}
		});
		out.sort(java.util.Comparator.comparing(Enum::ordinal));
		return out;
	}

	/** Whether a bar or an ice-cream shop still makes the scursunera of Trapani, granita of jasmine and cinnamon: one in nine, the same every year. */
	public static boolean scursunera(long shopRef) {
		long h = shopRef * 0x9E3779B97F4A7C15L;
		return Math.floorMod(h ^ h >>> 29, 9L) == 0;
	}

	/**
	 * What a shop has on a day (phase 11 [5, 17]): in summer the brioche for the granita, in winter the cornetto; the scursunera where they still make it; the
	 * sugar dolls and the fruit of almond paste at the pastry shops in the days of the Dead, the buccellato at Christmas.
	 */
	public static List<Offer> offers(PoiKind kind, long shopRef, long day) {
		List<Offer> base = offers(kind);
		if (base.isEmpty()) {
			return base;
		}
		int cycle = it.trapanimafia.core.CityCalendar.cycleDay(day);
		boolean summer = it.trapanimafia.core.DailyEvents.summer(day), winter = cycle >= 24 || cycle <= 3;
		java.util.List<Offer> out = new java.util.ArrayList<>(base);
		switch (kind) {
			case BAR, CAFE, ICE_CREAM, PASTRY -> {
				if (summer) {
					out.add(new Offer("trapani_mafia:brioche", 150, 30));
					if (kind == PoiKind.ICE_CREAM) {
						out.add(new Offer("trapani_mafia:caldo_freddo", 450, 10)); // born in Trapani, they say
					}
					if (scursunera(shopRef)) {
						out.add(new Offer("trapani_mafia:scursunera", 350, 8));
					}
				} else if (winter && kind != PoiKind.ICE_CREAM) {
					out.add(new Offer("trapani_mafia:cornetto", 120, 30));
				}
				if (kind == PoiKind.PASTRY && cycle >= it.trapanimafia.core.CityCalendar.MORTI_DAY - 2 && cycle <= it.trapanimafia.core.CityCalendar.MORTI_DAY) {
					out.add(new Offer("trapani_mafia:pupo_zucchero", 450, 12));
					out.add(new Offer("trapani_mafia:frutta_martorana", 600, 12));
				}
				if (kind == PoiKind.PASTRY && (it.trapanimafia.core.DailyEvents.christmas(day) || cycle == 25)) {
					out.add(new Offer("trapani_mafia:buccellato", 1200, 6));
				}
			}
			case BAKERY, SUPERMARKET, CONVENIENCE -> {
				// the chain of the bread (phase 16 [NC-46]): half on Sunday and on the holidays; at the bakery the muddica of yesterday's bread
				out.replaceAll(o -> Forno.BREAD.contains(o.itemId()) ? new Offer(o.itemId(), o.priceCents(), Forno.daily(o.dailyStock(), day))
						: o.itemId().equals(Forno.MUDDICA) && kind == PoiKind.BAKERY ? new Offer(o.itemId(), o.priceCents(), Forno.muddica(Forno.BAKERY_BREAD, day)) : o);
				out.removeIf(o -> o.dailyStock() <= 0 && o.itemId().equals(Forno.MUDDICA));
			}
			case FISHMONGER, MARKETPLACE -> {
				// the chain of the fish (phase 16 [NC-46]): when the boats stay ashore — the fuel stop, the maestrale — there is no fresh fish to sell
				if (noCatch(day)) {
					out.replaceAll(o -> FRESH_FISH.contains(o.itemId()) ? new Offer(o.itemId(), o.priceCents(), 0) : o);
				}
			}
			default -> {
			}
		}
		for (Stagionale s : STAGIONALI) {
			for (Offer o : s.di(kind, shopRef, day)) { // what is on the shelf already is not put there twice
				if (out.stream().noneMatch(x -> x.itemId().equals(o.itemId()))) {
					out.add(o);
				}
			}
		}
		return List.copyOf(out);
	}

	/** What another part of the mod puts on the shelves on some days of the year (phase 31 [CB-6, CB-14]). */
	@FunctionalInterface
	public interface Stagionale {
		List<Offer> di(PoiKind kind, long shopRef, long day);
	}

	private static final List<Stagionale> STAGIONALI = new java.util.concurrent.CopyOnWriteArrayList<>();

	public static void stagionale(Stagionale s) {
		STAGIONALI.add(s);
	}

	/** Whether a thing is served at this hour: brioche and cornetto in the morning, arancine from late morning, the rianata in the evening. */
	public static boolean servedAt(String itemId, double hour) {
		return switch (itemId) {
			case "trapani_mafia:brioche", "trapani_mafia:cornetto" -> hour >= 6 && hour < 12.5;
			case "trapani_mafia:arancina", "trapani_mafia:cuoppu_panelle" -> hour >= 10.5;
			case "trapani_mafia:rianata" -> hour >= 16.5;
			default -> true;
		};
	}

	/**
	 * What a shop of a kind can still sell of a thing at an hour, from what it has left (phase 16 [NC-46]): the bread is there once the oven or the round
	 * has brought it, and the town buys its share through the morning. Everything else is what is left. {@code kind} is null for the stalls.
	 */
	public static int available(PoiKind kind, String itemId, int stockLeft, int daily, double hour) {
		if (kind == null || !Forno.BREAD.contains(itemId) || !(Forno.oven(kind) || Forno.grocer(kind))) {
			return stockLeft;
		}
		return Forno.ready(kind, hour) ? Forno.left(stockLeft, daily, hour) : 0;
	}

	public static boolean sells(PoiKind kind) {
		return OFFERS.containsKey(kind);
	}

	/** What a stall of the market, or of a feast, sells; {@code tipico_...} what a town of the province is known for. */
	public static List<Offer> stall(String goods) {
		return goods.startsWith("tipico_") ? tipici(goods.substring(7)) : STALLS.getOrDefault(goods, List.of());
	}

	/** What the trades of a town make, bought there: less than anywhere else (phase 20 [PV-24]). */
	private static final Map<String, List<Offer>> TIPICI = Map.ofEntries(Map.entry("vino", List.of(new Offer("trapani_mafia:mostarda", 320, 30))), Map.entry("olio", List.of(new Offer("trapani_mafia:olio_nuovo", 950, 20), new Offer("trapani_mafia:olive_condite", 210, 30))),
			Map.entry("grano", List.of(new Offer("trapani_mafia:busiate", 170, 40), new Offer("trapani_mafia:semola", 130, 40))), Map.entry("melone", List.of(new Offer("trapani_mafia:melone_giallo", 260, 30))),
			Map.entry("aglio", List.of(new Offer("trapani_mafia:aglio_nubia", 400, 24))), Map.entry("capperi", List.of(new Offer("trapani_mafia:capperi", 520, 30), new Offer("trapani_mafia:capperi_freschi", 36, 40))), Map.entry("sale", List.of(new Offer("trapani_mafia:sale_trapani", 160, 40))),
			Map.entry("pesce", List.of(new Offer("trapani_mafia:sgombro", 280, 30))), Map.entry("formaggio", List.of(new Offer("trapani_mafia:pecorino", 310, 24), new Offer("trapani_mafia:ricotta", 220, 24))),
			Map.entry("marmo", List.of(new Offer("trapani_mafia:mortaio_marmo", 2400, 6))), Map.entry("ortaggi", List.of(new Offer("trapani_mafia:pomodori", 42, 60), new Offer("trapani_mafia:mandorle", 60, 40))),
			Map.entry("agrumi", List.of(new Offer("trapani_mafia:arance", 38, 60))));

	public static List<Offer> tipici(String comune) {
		it.trapanimafia.core.provincia.Comuni.Profilo c = it.trapanimafia.core.provincia.Comuni.of(comune);
		return c == null ? List.of() : c.filiere().stream().flatMap(f -> TIPICI.getOrDefault(f, List.of()).stream()).toList();
	}

	/** What something is worth, new, in cents: what the cheapest who sells it asks; 0 for what nobody sells. */
	public static long valore(String itemId) {
		return java.util.stream.Stream.of(OFFERS.values().stream(), STALLS.values().stream(), TIPICI.values().stream()).flatMap(s -> s).flatMap(List::stream).filter(o -> o.itemId().equals(itemId)).mapToLong(Offer::priceCents).min().orElse(0);
	}

	/** Everything that is for sale somewhere. */
	public static java.util.Set<String> everything() {
		java.util.Set<String> out = new java.util.TreeSet<>();
		OFFERS.values().forEach(l -> l.forEach(o -> out.add(o.itemId())));
		STALLS.values().forEach(l -> l.forEach(o -> out.add(o.itemId())));
		TIPICI.values().forEach(l -> l.forEach(o -> out.add(o.itemId())));
		return out;
	}
}
