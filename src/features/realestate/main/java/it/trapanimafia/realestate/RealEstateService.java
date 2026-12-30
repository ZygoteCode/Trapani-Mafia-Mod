package it.trapanimafia.realestate;

import it.trapanimafia.economy.EconomyFeature;
import it.trapanimafia.economy.EconomyService;
import it.trapanimafia.economy.Money;
import it.trapanimafia.economy.shop.ShopStock;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.TrapaniWorld;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.geo.TrapaniGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Homes and businesses of the players: renting or buying real residential lots (protected from other players),
 * taking over real shops (a daily income), salaries by role, and the daily settlement of all of it.
 */
public final class RealEstateService {
	public static final String RENTED = "affitto";
	public static final String OWNED = "proprieta";
	public static final String BUSINESS = "attivita";
	public static final String MORTGAGE = "mutuo";
	/** A warehouse of the industrial zone rented for an activity (phase 19 [UL-30]): the rent goes out, what the activity makes comes in. */
	public static final String CAPANNONE = "capannone";
	/** What the activity in a rented warehouse makes in a day, by its key (the events feature knows): {@code key -> cents}. */
	public static volatile java.util.function.ToLongFunction<String> warehouseIncome = key -> 0;
	/** An old house taken for one euro while the works are going on (phase 20 [PV-17]): of the player already, but nobody can live there yet. */
	public static final String EURO = "euro";
	/** What a house costs at a place, one being as in Trapani, and what one pays there for the rent today: the towns of the province say it (phase 20 [PV-35]). */
	public static volatile java.util.function.ToDoubleBiFunction<Integer, Integer> listino = (x, z) -> 1, canoni = (x, z) -> 1;
	/** How the prices of a place have moved, one being the price of the list (phase 21 [CI-48]). */
	public static volatile java.util.function.ToDoubleBiFunction<Integer, Integer> mercato = (x, z) -> 1;
	/** How many homes one may own at the most. */
	public static final int CASE = 6;
	/** The houses nobody rents or sells, by their key: those a town gives away. */
	public static volatile java.util.function.Predicate<String> riservata = key -> false;
	static final int EVICTION_DAYS = 3;

	private RealEstateService() {
	}

	/** A home on offer. */
	public record Offer(String key, String label, int areaM2, long rentCents, long priceCents, int x, int z, boolean historic, int levels) {
	}

	static PropertyRegistry registry(MinecraftServer server) {
		PropertyRegistry r = server.overworld().getAttached(RealEstateFeature.PROPERTIES);
		return r == null ? PropertyRegistry.EMPTY : r;
	}

	static void save(MinecraftServer server, PropertyRegistry r) {
		server.overworld().setAttached(RealEstateFeature.PROPERTIES, r);
	}

	static String lotKey(Building b, int lot) {
		return "lot/" + b.osmRef() + "/" + lot;
	}

	public static String shopKey(Poi poi) {
		return "shop/" + poi.osmRef();
	}

	/** Whether a shop is a player's own. */
	public static boolean ownsShop(MinecraftServer server, java.util.UUID player, long shopRef) {
		PropertyRegistry.Ownership o = registry(server).get("shop/" + shopRef);
		return o != null && o.ownedBy(player);
	}

	static boolean housing(Building b) {
		return switch (b.kind()) {
			case GENERIC, RESIDENTIAL, APARTMENTS, HOUSE, TERRACE -> true;
			case COMMERCIAL, RETAIL -> b.levels() > 1;
			default -> false;
		};
	}

	/** Daily rent of a lot: by surface, more in the historic centre. */
	static long rentCents(Building b, int areaM2) {
		long rent = 800 + areaM2 * 8L;
		if (b.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE)) {
			rent = rent * 14 / 10;
		}
		return Math.clamp(rent, 1000, 8000);
	}

	// ------------------------------------------------------------------ offers and lookups

	/** Free homes around the player, wherever in the province: the nearest residential lots of different buildings. */
	public static List<Offer> offers(ServerPlayer p) {
		CityRepository.Loaded city = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		if (city == null) {
			return List.of();
		}
		long day = it.trapanimafia.core.CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		return offersAround(city.data(), city.index(), registry(p.level().getServer()), p.getBlockX(), p.getBlockZ(), key -> it.trapanimafia.realestate.compra.Vendesi.cartello(key, day));
	}

	/** Pure part of {@link #offers}: the six nearest free residential lots (one per building) around a point. */
	public static List<Offer> offersAround(it.trapanimafia.world.city.CityData data, it.trapanimafia.world.CityIndex index, PropertyRegistry reg, int px, int pz) {
		return offersAround(data, index, reg, px, pz, key -> false);
	}

	/** As many free homes round a player as one wants, the nearest first: the window of an agency has more than the phone shows. */
	public static List<Offer> offerte(ServerPlayer p, int most) {
		CityRepository.Loaded city = CityRepository.ready(p.getBlockX(), p.getBlockZ());
		if (city == null) {
			return List.of();
		}
		long day = it.trapanimafia.core.CityCalendar.day(p.level().getServer().overworld().getOverworldClockTime());
		return offersAround(city.data(), city.index(), registry(p.level().getServer()), p.getBlockX(), p.getBlockZ(), key -> it.trapanimafia.realestate.compra.Vendesi.cartello(key, day), most);
	}

	/** The same, with the homes that have a board beside the door before the others. */
	public static List<Offer> offersAround(it.trapanimafia.world.city.CityData data, it.trapanimafia.world.CityIndex index, PropertyRegistry reg, int px, int pz, java.util.function.Predicate<String> board) {
		return offersAround(data, index, reg, px, pz, board, 6);
	}

	public static List<Offer> offersAround(it.trapanimafia.world.city.CityData data, it.trapanimafia.world.CityIndex index, PropertyRegistry reg, int px, int pz, java.util.function.Predicate<String> board, int most) {
		List<Offer> out = new ArrayList<>();
		for (int bi : index.buildings(px - 250, pz - 250, px + 250, pz + 250)) {
			Building b = data.buildings().get(bi);
			if (!housing(b) || it.trapanimafia.world.gen.monument.Monument.ofBuilding(data, bi) != null) {
				continue; // nor is a castle or the post office for rent
			}
			int lots = Math.max(1, b.lots().size());
			int perLot = (int) Math.max(30, b.shape().areaSquareMetres() / lots);
			int first = 0; // in a building with a board, the home the board is for
			while (first < lots && !board.test(lotKey(b, first))) {
				first++;
			}
			for (int n = 0; n < lots; n++) {
				int li = first == lots ? n : (first + n) % lots;
				Lot l = b.lots().isEmpty() ? null : b.lots().get(li);
				if (l != null && !l.conPorta()) {
					continue; // the rooms of a shut yard
				}
				String key = lotKey(b, li);
				int doorX = l == null ? Integer.MIN_VALUE : l.doorX();
				int doorZ = l == null ? Integer.MIN_VALUE : l.doorZ();
				if (doorX == Integer.MIN_VALUE) {
					double[] c = b.shape().centroid();
					doorX = (int) Math.floor(c[0] / 10.0);
					doorZ = (int) Math.floor(c[1] / 10.0);
				}
				if (reg.get(key) != null || riservata.test(key)) {
					continue;
				}
				int streetIndex = l != null && l.street() >= 0 ? l.street() : b.street();
				// house numbers are indices in the dataset's string table (they can be "12A")
				int numberIndex = l != null && l.houseNumber() >= 0 ? l.houseNumber() : b.houseNumber();
				String street = streetIndex >= 0 ? data.string(streetIndex) : null;
				String number = numberIndex >= 0 ? data.string(numberIndex) : null;
				String label = (street == null ? "" : street) + (number == null || number.isEmpty() ? "" : " " + number);
				long rent = rentCents(b, perLot);
				double dear = listino.applyAsDouble(doorX, doorZ) * mercato.applyAsDouble(doorX, doorZ), season = canoni.applyAsDouble(doorX, doorZ);
				out.add(new Offer(key, label.isBlank() ? "—" : label.trim(), perLot, season == 1 ? rent : tondo(rent * season), dear == 1 ? rent * 150 : tondo(rent * 150 * dear), doorX, doorZ,
						b.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE), Math.max(1, b.levels())));
				break;
			}
		}
		out.sort(Comparator.comparingDouble(o -> Math.hypot(o.x() - px, o.z() - pz) - (board.test(o.key()) ? 1_000 : 0)));
		return out.size() > most ? List.copyOf(out.subList(0, most)) : List.copyOf(out);
	}

	/** An amount in cents without the odd ones. */
	private static long tondo(double cents) {
		return Math.max(300, Math.round(cents / 10) * 10);
	}

	/** The home a player lives in, with its key; null when they have none. */
	public static Map.Entry<String, Ownership> dove(MinecraftServer server, UUID player) {
		return home(server, player);
	}

	/** Gives somebody the keys of the homes of a player, or takes them back. */
	public static void chiavi(MinecraftServer server, UUID owner, UUID guest, boolean give) {
		Ospiti.set(server, owner, guest, give);
	}

	/** The registry entries of a player (homes first). */
	public static List<Map.Entry<String, Ownership>> holdings(MinecraftServer server, UUID player) {
		List<Map.Entry<String, Ownership>> out = new ArrayList<>();
		for (Map.Entry<String, Ownership> e : registry(server).owned().entrySet()) {
			if (e.getValue().ownedBy(player)) {
				out.add(e);
			}
		}
		out.sort(Comparator.comparing(e -> e.getValue().kind().equals(BUSINESS)));
		return out;
	}

	static Map.Entry<String, Ownership> home(MinecraftServer server, UUID player) {
		// where one lives: the home one rents, or the first one bought that is not let to others
		Map.Entry<String, Ownership> best = null;
		for (Map.Entry<String, Ownership> e : holdings(server, player)) {
			Ownership o = e.getValue();
			if (!casa(o) || !o.kind().equals(RENTED) && it.trapanimafia.realestate.uso.UsoCase.di(server, e.getKey()).data()) {
				continue;
			}
			if (best == null || o.kind().equals(RENTED) || !best.getValue().kind().equals(RENTED) && o.since() < best.getValue().since()) {
				best = e;
			}
		}
		return best;
	}

	/** Whether a property is a home one can live in: no business, no warehouse, no house still to be mended. */
	public static boolean casa(Ownership o) {
		return !o.kind().equals(BUSINESS) && !o.kind().equals(CAPANNONE) && !o.kind().equals(EURO);
	}

	/** The door of the home of a player in the city, {x, z}: where the postman and the vans of the couriers go; null when they have none there. */
	public static int[] portaInCitta(MinecraftServer server, UUID player) {
		CityRepository.Loaded city = CityRepository.get();
		for (Map.Entry<String, Ownership> e : holdings(server, player)) {
			if (casa(e.getValue()) && (city == null || city.data().inRegion(e.getValue().x(), e.getValue().z()))) {
				return new int[] {e.getValue().x(), e.getValue().z()};
			}
		}
		return null;
	}

	/** An old house of a town becomes a player's for one euro: the works begin. */
	public static void euro(ServerPlayer p, String key, String label, int x, int z) {
		MinecraftServer server = p.level().getServer();
		save(server, registry(server).with(key, new Ownership(p.getUUID().toString(), EURO, RoutinePlanner.day(p.level().getOverworldClockTime()), 0, 0, 0, label, x, z, 0)));
	}

	/** Whose an old house is while it is being mended, or once it is done; null when nobody has it. */
	public static Ownership of(MinecraftServer server, String key) {
		return registry(server).get(key);
	}

	/** The works on an old house are over: it is a home like the others. */
	public static void euroFinita(MinecraftServer server, String key) {
		Ownership o = registry(server).get(key);
		if (o != null && o.kind().equals(EURO)) {
			save(server, registry(server).with(key, new Ownership(o.owner(), OWNED, o.since(), 0, 0, 0, o.label(), o.x(), o.z(), 0)));
		}
	}

	/** An old house goes back to the town. */
	public static void euroPersa(MinecraftServer server, String key) {
		Ownership o = registry(server).get(key);
		if (o != null && o.kind().equals(EURO)) {
			save(server, registry(server).with(key, null));
		}
	}

	/** Owner of the lot at a block, or null when nobody owns it. */
	public static Ownership lotOwnerAt(MinecraftServer server, int x, int z) {
		CityRepository.Loaded city = CityRepository.ready(x, z);
		if (city == null) {
			return null;
		}
		int b = CityLocator.buildingAt(city, x, z);
		if (b < 0) {
			return null;
		}
		Building building = city.data().buildings().get(b);
		int lot = building.lots().isEmpty() ? 0 : building.lotAt(x, z);
		return registry(server).get(lotKey(building, Math.max(0, lot)));
	}

	// ------------------------------------------------------------------ homes

	/** Rents a home on offer near the player. Who wants to buy goes through the sheet of the home and the notary ({@link it.trapanimafia.realestate.compra.Acquisti}). */
	static boolean take(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		Offer offer = offers(p).stream().filter(o -> o.key().equals(key)).findFirst().orElse(null);
		if (offer == null) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.unavailable").withStyle(ChatFormatting.RED));
			return false;
		}
		if (holdings(server, p.getUUID()).stream().anyMatch(e -> e.getValue().kind().equals(RENTED))) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.already").withStyle(ChatFormatting.RED));
			return false;
		}
		if (!EconomyService.pay(p, offer.rentCents(), "trapani_mafia.ledger.rent", offer.label())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(offer.rentCents())).withStyle(ChatFormatting.RED));
			return false;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		save(server, registry(server).with(key, new Ownership(p.getUUID().toString(), RENTED, day, 0, 0, offer.rentCents(), offer.label(), offer.x(), offer.z(), 0)));
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.rented", offer.label(), Money.format(offer.rentCents())).withStyle(ChatFormatting.GREEN));
		PhoneService.notify(p, Component.literal("Agenzia Immobiliare Drepanon"), "agenzia", Component.translatable("trapani_mafia.sms.home.rented", offer.label()));
		return true;
	}

	/** Whether somebody is employed in a shop of a player. */
	public static boolean conDipendente(MinecraftServer server, String key) {
		return Dipendenti.all(server).containsKey(key);
	}

	/** All the homes of the players, by their keys. */
	public static Map<String, Ownership> case_(MinecraftServer server) {
		Map<String, Ownership> out = new java.util.TreeMap<>();
		registry(server).owned().forEach((k, o) -> {
			if (casa(o) && !o.kind().equals(EURO)) {
				out.put(k, o);
			}
		});
		return out;
	}

	/** What is written of a home, or null when nobody has it. */
	public static Ownership proprieta(MinecraftServer server, String key) {
		return registry(server).get(key);
	}

	/** The home of a player a place is in, or null. */
	public static Ownership casaIn(MinecraftServer server, int x, int z) {
		Ownership o = lotOwnerAt(server, x, z);
		return o != null && casa(o) ? o : null;
	}

	/** Gives a player a home of the town near where they are (phase 21 [CI-43]), at its small rent; false where there is none. */
	public static boolean assegna(ServerPlayer p, long rent) {
		MinecraftServer server = p.level().getServer();
		Offer o = offers(p).stream().filter(q -> !q.historic()).findFirst().orElse(null);
		if (o == null) {
			return false;
		}
		save(server, registry(server).with(o.key(), new Ownership(p.getUUID().toString(), RENTED, RoutinePlanner.day(p.level().getOverworldClockTime()), 0, 0, rent, o.label(), o.x(), o.z(), 0)));
		PhoneService.notify(p, Component.translatable("trapani_mafia.vicini.comune"), "comune", Component.translatable("trapani_mafia.vicini.sms.popolare", o.label(), Money.format(rent)));
		return true;
	}

	/** Whether nobody has a home yet, of those that can be had. */
	public static boolean libera(MinecraftServer server, String key) {
		return registry(server).get(key) == null && !riservata.test(key);
	}

	/** Whether a player owns as many homes as one may. */
	public static boolean haTroppeCase(MinecraftServer server, UUID player) {
		return holdings(server, player).stream().filter(e -> posseduta(e.getValue())).count() >= CASE;
	}

	/** What a home would be let for in its area, a day. */
	public static long canone(String key, Ownership o) {
		long rent = affitto(key, o);
		double season = canoni.applyAsDouble(o.x(), o.z());
		return season == 1 ? rent : tondo(rent * season);
	}

	/** What a home is worth on the market now, with what has been put into it. */
	public static long valore(MinecraftServer server, String key, Ownership o) {
		double dear = listino.applyAsDouble(o.x(), o.z()) * mercato.applyAsDouble(o.x(), o.z());
		long day = RoutinePlanner.day(server.overworld().getOverworldClockTime());
		return it.trapanimafia.realestate.uso.Mercato.valore(affitto(key, o) * 150 * dear, o.lastTill(), it.trapanimafia.realestate.uso.Mercato.indice(o.x(), o.z(), day) / it.trapanimafia.realestate.uso.Mercato.indice(o.x(), o.z(), o.since()),
				it.trapanimafia.realestate.abitare.Abitare.valore(server, key));
	}

	/** Sells a home for so much: the bank is paid first, what was still to be paid for the home next. False when the money of the sale is not enough for the bank. */
	public static boolean vende(ServerPlayer p, String key, long cents) {
		MinecraftServer server = p.level().getServer();
		Ownership o = registry(server).get(key);
		if (o == null || !o.ownedBy(p.getUUID()) || !posseduta(o)) {
			return false;
		}
		long left = Mortgage.saleProceeds(cents, o.debt());
		if (left < 0 && !EconomyService.pay(p, -left, "trapani_mafia.ledger.mortgage_close", o.label())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.mortgage_sale_short", Money.format(-left)).withStyle(ChatFormatting.RED));
			return false;
		}
		save(server, registry(server).with(key, null));
		if (left > 0) {
			EconomyService.earn(p, left, true, "trapani_mafia.ledger.home_sale", o.label());
		}
		it.trapanimafia.realestate.compra.Decadenza.venduta(p, key, o.since());
		it.trapanimafia.realestate.abitare.Abitare.lascia(p, key, o.label());
		p.sendSystemMessage(Component.translatable("trapani_mafia.home.sold", o.label(), Money.format(Math.max(0, left))).withStyle(ChatFormatting.GOLD));
		return true;
	}

	/** Whether a home has been bought, with the bank or without. */
	public static boolean posseduta(Ownership o) {
		return o.kind().equals(OWNED) || o.kind().equals(MORTGAGE);
	}

	/** Writes a home down as a player's after the deed (phase 21 [CI-6]): everything has been paid but the mortgage, when there is one. The price stays with it: nobody sells it for more. */
	public static void compra(ServerPlayer p, String key, String label, int x, int z, long price, Mortgage.Terms terms) {
		MinecraftServer server = p.level().getServer();
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		save(server, registry(server).with(key, new Ownership(p.getUUID().toString(), terms == null ? OWNED : MORTGAGE, day, 0, price, terms == null ? 0 : terms.instalmentCents(), label, x, z,
				terms == null ? 0 : terms.debtCents())));
	}

	/** The warehouse of a key, or null when nobody rents it. */
	public static Ownership warehouse(MinecraftServer server, String key) {
		Ownership o = registry(server).get(key);
		return o != null && o.kind().equals(CAPANNONE) ? o : null;
	}

	/**
	 * Rents a warehouse of the industrial zone (phase 19 [UL-30]): the first rent and the deposit paid now, then the rent every day as for a home; the
	 * activity named in the label. False when it is rented already or the money is not there.
	 */
	public static boolean rentWarehouse(ServerPlayer p, String key, String label, int x, int z, long dailyCents, long deposit) {
		MinecraftServer server = p.level().getServer();
		if (registry(server).get(key) != null) {
			return false;
		}
		if (!EconomyService.pay(p, dailyCents + deposit, "trapani_mafia.ledger.capannone", label)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(dailyCents + deposit)).withStyle(ChatFormatting.RED));
			return false;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		save(server, registry(server).with(key, new Ownership(p.getUUID().toString(), CAPANNONE, day, 0, 0, dailyCents, label, x, z, deposit)));
		return true;
	}

	/** Gives back a rented warehouse: the deposit comes back. */
	public static boolean leaveWarehouse(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		Ownership o = registry(server).get(key);
		if (o == null || !o.ownedBy(p.getUUID()) || !o.kind().equals(CAPANNONE)) {
			return false;
		}
		save(server, registry(server).with(key, null));
		if (o.debt() > 0) {
			EconomyService.earn(p, o.debt(), true, "trapani_mafia.ledger.capannone_cauzione", o.label());
		}
		return true;
	}

	/** Gives back a rented home, or sells a bought one at 70% of its value. */
	static boolean leave(ServerPlayer p, String key) {
		MinecraftServer server = p.level().getServer();
		Ownership o = registry(server).get(key);
		if (o == null || !o.ownedBy(p.getUUID()) || o.kind().equals(BUSINESS)) {
			return false;
		}
		if (o.kind().equals(EURO)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.euro_lascia", o.label()).withStyle(ChatFormatting.GRAY));
			return false;
		}
		if (posseduta(o) && it.trapanimafia.realestate.uso.UsoCase.di(server, key).data()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.uso.occupata").withStyle(ChatFormatting.GOLD));
			return false;
		}
		it.trapanimafia.realestate.uso.UsoCase.lascia(server, key);
		if (posseduta(o)) {
			it.trapanimafia.realestate.compra.Decadenza.venduta(p, key, o.since());
		}
		if (o.kind().equals(MORTGAGE)) {
			// sold with the mortgage still open: the bank is paid first
			long sale = value(key, o) * 7 / 10 + it.trapanimafia.realestate.abitare.Abitare.valore(server, key);
			long proceeds = Mortgage.saleProceeds(sale, o.debt());
			if (proceeds < 0 && !EconomyService.pay(p, -proceeds, "trapani_mafia.ledger.mortgage_close", o.label())) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.home.mortgage_sale_short", Money.format(-proceeds)).withStyle(ChatFormatting.RED));
				return false;
			}
			save(server, registry(server).with(key, null));
			it.trapanimafia.realestate.abitare.Abitare.lascia(p, key, o.label());
			if (proceeds > 0) {
				EconomyService.earn(p, proceeds, true, "trapani_mafia.ledger.home_sale", o.label());
			}
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.sold", o.label(), Money.format(Math.max(0, proceeds))).withStyle(ChatFormatting.GOLD));
			return true;
		}
		save(server, registry(server).with(key, null));
		if (o.kind().equals(OWNED)) {
			long value = value(key, o) * 7 / 10 + it.trapanimafia.realestate.abitare.Abitare.valore(server, key);
			EconomyService.earn(p, value, true, "trapani_mafia.ledger.home_sale", o.label());
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.sold", o.label(), Money.format(value)).withStyle(ChatFormatting.GOLD));
		} else {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.left", o.label()).withStyle(ChatFormatting.GOLD));
		}
		it.trapanimafia.realestate.abitare.Abitare.lascia(p, key, o.label());
		return true;
	}

	/** The rent of a home in Trapani, from the building it is in. */
	private static long affitto(String key, Ownership o) {
		long rent = 2000;
		CityRepository.Loaded city = CityRepository.at(o.x(), o.z());
		if (city != null) {
			long ref = Long.parseLong(key.split("/")[1]);
			for (int bi : city.index().buildings(o.x() - 60, o.z() - 60, o.x() + 60, o.z() + 60)) {
				Building b = city.data().buildings().get(bi);
				if (b.osmRef() == ref) {
					rent = rentCents(b, (int) Math.max(30, b.shape().areaSquareMetres() / Math.max(1, b.lots().size())));
				}
			}
		}
		return rent;
	}

	/** What a home is worth where it stands. */
	private static long value(String key, Ownership o) {
		long rent = affitto(key, o);
		double dear = listino.applyAsDouble(o.x(), o.z()) * mercato.applyAsDouble(o.x(), o.z());
		long worth = dear == 1 ? rent * 150 : tondo(rent * 150 * dear);
		return o.lastTill() > 0 ? Math.min(worth, o.lastTill()) : worth; // bought at a bargain it does not sell for more, but for what one has put into it
	}

	/** Takes the player to the door of their home. */
	static boolean goHome(ServerPlayer p) {
		MinecraftServer server = p.level().getServer();
		Map.Entry<String, Ownership> home = home(server, p.getUUID());
		ServerLevel city = TrapaniWorld.level(server);
		if (home == null || city == null) {
			return false;
		}
		int x = home.getValue().x(), z = home.getValue().z();
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				city.getChunk((x >> 4) + dx, (z >> 4) + dz);
			}
		}
		BlockPos at = PopulationDirector.walkableNear(city, new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z));
		if (at == null) {
			at = new BlockPos(x, it.trapanimafia.world.CityTerrain.standY(x, z), z);
		}
		p.teleportTo(city, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), p.getYRot(), 0f, true);
		return true;
	}

	// ------------------------------------------------------------------ businesses

	/** Price to take over a shop, by kind. */
	public static long businessPrice(PoiKind kind) {
		return switch (kind) {
			case RESTAURANT -> 1_800_000;
			case BAR, CAFE, PUB -> 1_200_000;
			case PASTRY, ICE_CREAM -> 1_100_000;
			case BAKERY, FISHMONGER, BUTCHER -> 1_000_000;
			case SUPERMARKET -> 2_500_000;
			default -> 900_000;
		};
	}

	/** What the traffic plan of the town makes of the takings of a shop at a place, one being as ever (phase 19 [UL-46]). */
	public static volatile java.util.function.ToDoubleBiFunction<Integer, Integer> plan = (x, z) -> 1;

	/** Daily income of a business from the town's customers (players' purchases come on top). */
	static long businessDaily(PoiKind kind) {
		return switch (kind) {
			case RESTAURANT -> 10_000;
			case BAR, CAFE, PUB -> 7_000;
			case PASTRY, ICE_CREAM -> 6_500;
			case BAKERY, FISHMONGER, BUTCHER -> 6_000;
			case SUPERMARKET -> 14_000;
			default -> 5_000;
		};
	}

	/** A shop a player opens in rooms they rent: what it takes in a day is that of its trade, more or less by the street (phase 22 [CO-50]). */
	public static void apreLocale(MinecraftServer server, it.trapanimafia.realestate.bottega.Contratto c, double street) {
		save(server, registry(server).with(c.chiave(), new Ownership(c.chi(), BUSINESS, c.dal(), 0, 0, Math.round(businessDaily(c.mestiere()) * street), c.nome(), c.x(), c.z(), 0)));
	}

	static boolean buyBusiness(ServerPlayer p, Poi shop, String name) {
		MinecraftServer server = p.level().getServer();
		String key = shopKey(shop);
		if (registry(server).get(key) != null) {
			return false;
		}
		long price = businessPrice(shop.kind());
		if (!EconomyService.pay(p, price, "trapani_mafia.ledger.business_purchase", name)) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.home.no_money", Money.format(price)).withStyle(ChatFormatting.RED));
			return false;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		ShopStock.Shop state = EconomyFeature.shops(server).open(shop.osmRef(), it.trapanimafia.economy.shop.ShopCatalog.offers(shop.kind(), shop.osmRef(), day), day);
		save(server, registry(server).with(key, new Ownership(p.getUUID().toString(), BUSINESS, day, 0, state.till,
				businessDaily(shop.kind()), name, shop.blockX(), shop.blockZ(), 0)));
		p.sendSystemMessage(Component.translatable("trapani_mafia.business.bought", name, Money.format(businessDaily(shop.kind())))
				.withStyle(ChatFormatting.GREEN));
		return true;
	}

	// ------------------------------------------------------------------ the morning settlement

	/** Salary per day by role (paid to the bank in the morning). */
	static long salary(String role) {
		return switch (role) {
			case "forze_ordine" -> 6_000;
			case "avvocato" -> 5_500;
			case "giornalista" -> 4_500;
			case "cittadino" -> 4_000;
			default -> 0;
		};
	}

	/** Once per game day: rents (evicting after three unpaid days), business incomes, salaries. Online players only. */
	static void settle(MinecraftServer server, long day) {
		PropertyRegistry reg = registry(server);
		if (reg.lastSettledDay() >= day) {
			return;
		}
		save(server, reg.settled(day)); // written first: if something fails half way nobody is paid, or made to pay, twice
		Set<UUID> online = new HashSet<>();
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			online.add(p.getUUID());
		}
		ShopStock shops = EconomyFeature.shops(server);
		for (Map.Entry<String, Ownership> e : List.copyOf(reg.owned().entrySet())) {
			Ownership o = e.getValue();
			ServerPlayer owner = server.getPlayerList().getPlayer(UUID.fromString(o.owner()));
			if (owner == null || !online.contains(owner.getUUID())) {
				continue;
			}
			switch (o.kind()) {
				case RENTED -> {
					if (EconomyService.pay(owner, o.dailyCents(), "trapani_mafia.ledger.rent", o.label())) {
						it.trapanimafia.realestate.vicini.Convivenza.spesa(server, e.getKey(), o.dailyCents());
						reg = reg.with(e.getKey(), o.withUnpaid(0));
					} else if (o.unpaid() + 1 >= EVICTION_DAYS) {
						reg = reg.with(e.getKey(), null);
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.evicted", o.label()).withStyle(ChatFormatting.RED));
					} else {
						reg = reg.with(e.getKey(), o.withUnpaid(o.unpaid() + 1));
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.rent_unpaid", o.label(), o.unpaid() + 1, EVICTION_DAYS)
								.withStyle(ChatFormatting.RED));
						it.trapanimafia.core.Antiusura.behind.accept(owner, o.label());
					}
				}
				case CAPANNONE -> {
					// the rent of the warehouse, then what the activity in it made; three unpaid days and it is taken back, the deposit kept
					if (EconomyService.pay(owner, o.dailyCents(), "trapani_mafia.ledger.capannone", o.label())) {
						reg = reg.with(e.getKey(), o.withUnpaid(0));
						long made = warehouseIncome.applyAsLong(e.getKey());
						if (made > 0) {
							EconomyService.earn(owner, made, true, "trapani_mafia.ledger.capannone_incasso", o.label());
							owner.sendSystemMessage(Component.translatable("trapani_mafia.business.income", o.label(), Money.format(made)).withStyle(ChatFormatting.GOLD));
						}
					} else if (o.unpaid() + 1 >= EVICTION_DAYS) {
						reg = reg.with(e.getKey(), null);
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.evicted", o.label()).withStyle(ChatFormatting.RED));
					} else {
						reg = reg.with(e.getKey(), o.withUnpaid(o.unpaid() + 1));
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.rent_unpaid", o.label(), o.unpaid() + 1, EVICTION_DAYS)
								.withStyle(ChatFormatting.RED));
					}
				}
				case MORTGAGE -> {
					long due = Mortgage.due(o.debt(), o.dailyCents());
					if (EconomyService.pay(owner, due, "trapani_mafia.ledger.mortgage", o.label())) {
						long left = o.debt() - due;
						if (left <= 0) {
							reg = reg.with(e.getKey(), o.paidOff());
							owner.sendSystemMessage(Component.translatable("trapani_mafia.home.mortgage_paid_off", o.label()).withStyle(ChatFormatting.GOLD));
						} else {
							reg = reg.with(e.getKey(), o.withDebt(left));
						}
					} else if (o.unpaid() + 1 >= Mortgage.MISSED_LIMIT) {
						reg = reg.with(e.getKey(), null);
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.foreclosed", o.label()).withStyle(ChatFormatting.RED));
					} else {
						reg = reg.with(e.getKey(), o.withUnpaid(o.unpaid() + 1));
						owner.sendSystemMessage(Component.translatable("trapani_mafia.home.mortgage_unpaid", o.label(), o.unpaid() + 1, Mortgage.MISSED_LIMIT)
								.withStyle(ChatFormatting.RED));
						it.trapanimafia.core.Antiusura.behind.accept(owner, o.label());
					}
				}
				case BUSINESS -> {
					if (!it.trapanimafia.realestate.bottega.Locali.mattina(owner, e.getKey(), day)) {
						reg = reg.with(e.getKey(), null); // rented rooms, given back
						continue;
					}
					long till = tillOf(shops, e.getKey());
					long fromPlayers = Math.max(0, till - o.lastTill()) * 3 / 10;
					// with the traffic plan of the town in force the shops of a quarter take more or less (phase 19 [UL-46])
					long income = it.trapanimafia.realestate.bottega.Botteghe.giornata(owner, e.getKey(), o, Math.round(o.dailyCents() * plan.applyAsDouble(o.x(), o.z()) * it.trapanimafia.realestate.bottega.Periferia.fattore(o.x(), o.z(), day - 1)), day - 1) + fromPlayers;
					// a member of an organisation under the anti-mafia interdiction: no more public work, four tenths less until they change partners
					it.trapanimafia.factions.Profile profile = it.trapanimafia.factions.FactionsFeature.profile(owner);
					String faction = profile.faction();
					if (income <= 0) {
						// a bad day: what is missing is taken from the account, as far as it goes
						if (income < 0) {
							EconomyService.pay(owner, -income, "trapani_mafia.ledger.business_loss", o.label());
						}
					} else if (!faction.isEmpty() && it.trapanimafia.core.Prefettura.interdicted.test(faction)) {
						income = income * 6 / 10;
						owner.sendSystemMessage(Component.translatable("trapani_mafia.business.interdittiva", o.label()).withStyle(ChatFormatting.RED));
					} else if (faction.isEmpty() && profile.flags().contains("white_list")) {
						// in the Prefecture's white list: public works too, a tenth more (phase 13 [17])
						income += income / 10;
					}
					// an employee at the counter: a quarter more, the wage paid (phase 16)
					income = Math.max(0, income);
					income += Dipendenti.payday(owner, e.getKey(), income);
					if (income > 0) {
						EconomyService.earn(owner, income, true, "trapani_mafia.ledger.business_income", o.label());
					}
					reg = reg.with(e.getKey(), o.withTill(till));
					owner.sendSystemMessage(Component.translatable("trapani_mafia.business.income", o.label(), Money.format(income))
							.withStyle(ChatFormatting.GOLD));
				}
				default -> {
				}
			}
		}
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			long pay = salary(FactionsFeature.profile(p).role());
			if (pay > 0) {
				EconomyService.earn(p, pay, true, "trapani_mafia.ledger.salary", "");
				p.sendSystemMessage(Component.translatable("trapani_mafia.salary.paid", Money.format(pay)).withStyle(ChatFormatting.GOLD));
			}
		}
		save(server, reg.settled(day));
	}

	private static long tillOf(ShopStock shops, String key) {
		try {
			long ref = Long.parseLong(key.substring("shop/".length()));
			ShopStock.Shop s = shops.peek(ref);
			return s == null ? 0 : s.till;
		} catch (NumberFormatException ex) {
			return 0;
		}
	}
}
