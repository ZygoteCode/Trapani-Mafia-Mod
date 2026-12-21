package it.trapanimafia.events.porto;

import it.trapanimafia.world.gen.CityHash;

/**
 * The trip of a player lorry driver (phase 19 [UL-42]): in the afternoon at the depot of the wholesaler one takes a load for a shop of the islands, drives it
 * across the town (the ZTL, and in summer the seafront closed to the heavy vehicles, as the ordinances say) to the queue for the evening ferry, and is paid
 * by the trip; more if in the queue before the boarding starts, nothing if the ferry has gone. Figures of the game. Pure.
 */
public final class TurnoCamion {
	/** Cents for a trip, and for being in the queue before the boarding begins. */
	public static final long TARIFFA = 4500, PUNTUALE = 1500;
	/** When the depot gives loads for the evening ferry. */
	public static final double OFFER_FROM = 13, OFFER_TO = 18;
	/** What goes to the islands, and where. */
	static final String[] CARICHI = {"frutta", "acqua", "materiali", "mobili", "bombole"};
	static final String[] ISOLE = {"Favignana", "Levanzo", "Marettimo"};

	private TurnoCamion() {
	}

	/** Whether a load may still be taken at an hour: in the afternoon, so as to make the queue. */
	public static boolean offered(double hour) {
		return hour >= OFFER_FROM && hour < OFFER_TO;
	}

	/** What a load is and which island it goes to, by the day and the player. */
	public static String carico(long seed) {
		return CARICHI[(int) Math.floorMod(CityHash.mix(seed), (long) CARICHI.length)];
	}

	public static String isola(long seed) {
		return ISOLE[(int) Math.floorMod(CityHash.mix(seed * 7 + 3), (long) ISOLE.length)];
	}

	/** The pay of a trip by the hour the lorry stands in the queue: before the boarding, the bonus; until the ferry leaves, the trip; after, nothing. */
	public static long pay(double hour) {
		if (hour < TrafficoPorto.QUEUE_FROM - 1.5 || hour >= TrafficoPorto.DEPARTS) {
			return 0;
		}
		return hour < TrafficoPorto.BOARD_FROM ? TARIFFA + PUNTUALE : TARIFFA;
	}

	/** Whether the ferry has gone for the day. */
	public static boolean gone(double hour) {
		return hour >= TrafficoPorto.DEPARTS;
	}
}
