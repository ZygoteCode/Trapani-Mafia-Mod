package it.trapanimafia.vehicles;

import it.trapanimafia.world.gen.CityHash;

/**
 * Fuel (phase 19 [UL-21]); pure. Each vehicle of the players has its tank: seven litres the scooter, ten the three-wheeler, forty the small car; it uses
 * them with the blocks it drives — three, five and six litres every hundred kilometres, ten times faster in the game, as the compressed calendar does
 * with everything, so that a full tank matters. The litre costs what it cost in Sicily at the beginning of December 2026 where one fills the tank oneself
 * (Ministero delle Imprese, by way of the newspapers), and moves from day to day by a tenth at the most; fifteen cents more when somebody does it for you, which
 * is of the game (phase 32 [AD-17]). The buses and the taxis are not the players' business.
 */
public final class Carburante {
	/** How much faster than in reality fuel goes, unless the configuration says otherwise. */
	public static final double FACTOR = 10;
	static final long PRICE = 192;
	/** What a litre costs more when one stays in one's seat. */
	public static final long SERVITO = 15;
	/** How much the price moves about that at the most. */
	static final double ONDA = 0.10;
	/** Below this share of the tank one is in reserve. */
	static final double RESERVE = 0.15;

	private Carburante() {
	}

	/** The litres a tank holds. */
	public static float capacity(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> 7f;
			case MOTOCARRO -> 10f;
			case UTILITARIA -> 40f;
			case AUTOBUS, MINIBUS, CORRIERA -> 200f;
			case CAMION, CISTERNA, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, CAMION_TELONATO, BLINDATO, CINGOLATO -> 300f;
			case TRATTORE, FUORISTRADA, FUORISTRADA_VVF, FURGONE_VVF, AMBULANZA, AUTOMEDICA, AUTOEMOTECA, FUORISTRADA_TELONATO -> 60f;
			case BICI, MONOPATTINO -> 0f;
		};
	}

	/** Litres every hundred kilometres. */
	static double perHundred(VehicleType kind) {
		return switch (kind) {
			case MOTORINO -> 3;
			case MOTOCARRO -> 5;
			case UTILITARIA -> 6;
			case FUORISTRADA, FUORISTRADA_VVF, FURGONE_VVF, AMBULANZA, AUTOMEDICA, AUTOEMOTECA, FUORISTRADA_TELONATO -> 9;
			case AUTOBUS, MINIBUS, CORRIERA -> 30;
			case CAMION, CISTERNA, PIANALE, AUTOPOMPA, AUTOSCALA, AUTOBOTTEPOMPA, AUTOGRU, CARRO_SOCCORSO, MEZZO_AEROPORTUALE, CAMION_TELONATO, BLINDATO, CINGOLATO -> 28;
			case TRATTORE -> 25;
			case BICI, MONOPATTINO -> 0;
		};
	}

	/** The litres a block driven takes, a block being a metre. */
	static double perBlock(VehicleType kind, double factor) {
		return perHundred(kind) / 100_000.0 * factor;
	}

	/** How many kilometres of the game a tank with so many litres still goes. */
	static double range(VehicleType kind, double litres, double factor) {
		return litres / perBlock(kind, factor) / 1000.0;
	}

	/** What a litre costs on a day, in cents: it goes up for weeks and comes down for weeks, and every morning there is a cent of news. */
	public static long price(long day) {
		double slow = 0.055 * Math.sin(day * 2 * Math.PI / 37 + 0.8), quick = 0.03 * Math.sin(day * 2 * Math.PI / 11), news = 0.015 * (Math.floorMod(CityHash.mix(day * 0x5EEDL + 13), 2001L) / 1000.0 - 1);
		return Math.round(PRICE * (1 + slow + quick + news));
	}

	/** What so many litres cost on a day. */
	public static long cost(double litres, long day) {
		return Math.round(litres * price(day));
	}

	/** Whether a tank is in reserve. */
	static boolean reserve(VehicleType kind, double litres) {
		return litres < capacity(kind) * RESERVE;
	}

	/** Whether the players have to mind the fuel of a kind of vehicle: not of the buses. */
	public static boolean counts(VehicleType kind) {
		return !kind.bus() && !kind.pedals();
	}
}
