package it.trapanimafia.events.pesce;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The fish auction at dawn on the quay (phase 19 [UL-28]): from half past four to six the crates of the boats come back in are sold one lot after the other by
 * the auctioneer to the fishmongers and the restaurants. Each lot a species and its kilos; the starting price follows the species, the season (the swordfish
 * in summer, the little tunny in autumn), the sea (a rough night, fewer boats, dearer fish) and the diesel of the boats; each buyer of the town goes up to a
 * limit of its own, five in a hundred at a time. Who bids at least what the last buyer would give gets the lot; a crate bought at dawn sells to a fishmonger
 * or a restaurant of the morning for more than the auction, a day later for less, after that for little. The same morning, the same lots. Figures of the game
 * (wholesale prices of their kind, not a market list). Pure.
 */
public final class AstaPesce {
	/** A species: its key, the price a kilo (cents), the days of the cycle of the year it is about (from, to; to below from goes over the new year). */
	public record Specie(String key, long perKilo, int from, int to) {
		boolean inSeason(int cycleDay) {
			return from <= to ? cycleDay >= from && cycleDay <= to : cycleDay >= from || cycleDay <= to;
		}
	}

	/** A lot: its number, the species, the kilos, the starting price and the most the buyers of the town give (cents). */
	public record Lotto(int number, Specie specie, int kilos, long start, long limit) {
	}

	public static final List<Specie> SPECIES = List.of(
			new Specie("sarde", 350, 0, 27), new Specie("alici", 400, 6, 22), new Specie("triglie", 1_200, 0, 27), new Specie("polpo", 1_000, 0, 27),
			new Specie("seppie", 900, 4, 14), new Specie("calamari", 1_400, 18, 6), new Specie("gamberi_rossi", 3_500, 0, 27),
			new Specie("pesce_spada", 1_600, 11, 19), new Specie("ricciola", 1_800, 17, 24), new Specie("tonnetto", 800, 18, 25));
	/** The auction, in hours; how much a raise is; the share of the buyers' limit over the start. */
	public static final double FROM = 4.5, TO = 6.0, RAISE = 0.05, LIMIT_LOW = 1.05, LIMIT_HIGH = 1.35;
	/** What a fishmonger or a restaurant gives for a crate over its starting price: the same morning, the next day, after. */
	static final double FRESH = 1.3, DAY_AFTER = 0.8, STALE = 0.35;

	private AstaPesce() {
	}

	/** The lots of a morning: six to ten, of the species in season, with their kilos and prices; none on Sunday or when the boats stayed in. */
	public static List<Lotto> lots(long day, int cycleDay, boolean roughSea, double diesel) {
		List<Specie> season = SPECIES.stream().filter(s -> s.inSeason(cycleDay)).toList();
		long seed = CityHash.mix(day * 0x5EAL);
		int n = roughSea ? 4 + (int) Math.floorMod(seed, 3L) : 6 + (int) Math.floorMod(seed, 5L);
		double factor = (roughSea ? 1.25 : 1.0) * (0.9 + 0.2 * Math.clamp(diesel, 0, 1));
		List<Lotto> out = new ArrayList<>();
		for (int k = 0; k < n && !season.isEmpty(); k++) {
			long s = CityHash.mix(seed + k * 7919L);
			Specie sp = season.get((int) Math.floorMod(s, (long) season.size()));
			int kilos = 4 + (int) Math.floorMod(s >> 8, 15L);
			long start = Math.round(kilos * sp.perKilo() * factor / 100.0) * 100;
			double share = LIMIT_LOW + (LIMIT_HIGH - LIMIT_LOW) * Math.floorMod(s >> 20, 1000L) / 1000.0;
			out.add(new Lotto(k + 1, sp, kilos, start, Math.round(start * share)));
		}
		return out;
	}

	/** The lot under the hammer at an hour, or -1 before and after the auction. */
	public static int current(int lots, double hour) {
		if (hour < FROM || hour >= TO || lots == 0) {
			return -1;
		}
		return Math.min(lots - 1, (int) Math.floor((hour - FROM) / (TO - FROM) * lots));
	}

	/** The next raise over a price: five in a hundred, rounded up to the euro. */
	public static long raise(long price) {
		return (long) (Math.ceil(price * (1 + RAISE) / 100.0) * 100);
	}

	/** Whether a bid takes the lot: at least what the last buyer of the town would give. */
	public static boolean wins(Lotto lot, long bid) {
		return bid >= lot.limit();
	}

	/** What the buyers of the town go up to when the player stops: the limit, the hammer falls there. */
	public static long hammer(Lotto lot) {
		return lot.limit();
	}

	/** What a fishmonger or a restaurant gives for a crate bought on a day, sold on another. */
	public static long resale(long start, long bought, long day) {
		double share = day == bought ? FRESH : day == bought + 1 ? DAY_AFTER : STALE;
		return Math.round(start * share / 100.0) * 100;
	}
}
