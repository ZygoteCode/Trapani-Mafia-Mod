package it.trapanimafia.events.forniture;

import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.EnumMap;
import java.util.Map;

/**
 * The morning supplies to the shops (phase 19 [UL-12]): each kind of shop has its supplier (invented, named by what it brings, no firm of the town), its days
 * and its hour: the newspapers at dawn, the pastries for the bars at half past six, the fruit at seven, the fish from the market, the meat on Tuesday and
 * Friday, the drinks on Tuesday, the tobacconist on Thursday. The van stops in double file a few minutes and the vigili close an eye until half past nine.
 * A shop of a player whose delivery note is not signed gets less: the fresh goods half, the rest most of it. Pure.
 */
public final class Rifornimenti {
	/** A supply: who brings it, on which days (bit 0 Monday), from which hour to which, whether the goods are fresh. */
	public record Fornitura(String supplier, int days, double from, double to, boolean fresh) {
		public boolean on(int weekday) {
			return (days >> weekday & 1) == 1;
		}
	}

	static final int WEEKDAYS = 0b0111111, TUESDAY_FRIDAY = 0b0010010, TUESDAY = 0b0000010, THURSDAY = 0b0001000;
	/** Until when the vigili close an eye on the double file. */
	public static final double TOLERATED = 9.5;
	static final Map<PoiKind, Fornitura> SUPPLIES = new EnumMap<>(PoiKind.class);

	static {
		SUPPLIES.put(PoiKind.NEWSAGENT, new Fornitura("trapani_mafia.forniture.fornitore.giornali", WEEKDAYS | 1 << 6, 5.5, 6.5, false));
		SUPPLIES.put(PoiKind.BAR, new Fornitura("trapani_mafia.forniture.fornitore.dolci", WEEKDAYS, 6.5, 7.3, true));
		SUPPLIES.put(PoiKind.CAFE, new Fornitura("trapani_mafia.forniture.fornitore.dolci", WEEKDAYS, 6.5, 7.3, true));
		SUPPLIES.put(PoiKind.GREENGROCER, new Fornitura("trapani_mafia.forniture.fornitore.ortofrutta", WEEKDAYS, 7.0, 8.0, true));
		SUPPLIES.put(PoiKind.FISHMONGER, new Fornitura("trapani_mafia.forniture.fornitore.ittica", WEEKDAYS, 6.3, 7.2, true));
		SUPPLIES.put(PoiKind.BUTCHER, new Fornitura("trapani_mafia.forniture.fornitore.carni", TUESDAY_FRIDAY, 7.0, 8.0, true));
		SUPPLIES.put(PoiKind.SUPERMARKET, new Fornitura("trapani_mafia.forniture.fornitore.alimentari", WEEKDAYS, 6.0, 8.0, true));
		SUPPLIES.put(PoiKind.CONVENIENCE, new Fornitura("trapani_mafia.forniture.fornitore.alimentari", WEEKDAYS, 7.5, 8.5, true));
		SUPPLIES.put(PoiKind.DELI, new Fornitura("trapani_mafia.forniture.fornitore.alimentari", WEEKDAYS, 7.5, 8.5, true));
		SUPPLIES.put(PoiKind.PUB, new Fornitura("trapani_mafia.forniture.fornitore.bevande", TUESDAY, 9.0, 10.0, false));
		SUPPLIES.put(PoiKind.RESTAURANT, new Fornitura("trapani_mafia.forniture.fornitore.ittica", WEEKDAYS, 8.0, 9.0, true));
		SUPPLIES.put(PoiKind.TOBACCO, new Fornitura("trapani_mafia.forniture.fornitore.tabacchi", THURSDAY, 9.0, 10.0, false));
		SUPPLIES.put(PoiKind.PHARMACY, new Fornitura("trapani_mafia.forniture.fornitore.farmaci", WEEKDAYS, 8.0, 8.8, false));
	}

	private Rifornimenti() {
	}

	/** The supply of a kind of shop, or null for those that bake or make what they sell, or get nothing in the morning. */
	public static Fornitura of(PoiKind kind) {
		return SUPPLIES.get(kind);
	}

	/** Whether the van of a kind of shop comes at an hour of a weekday. */
	public static boolean now(PoiKind kind, int weekday, double hour) {
		Fornitura f = of(kind);
		return f != null && f.on(weekday) && hour >= f.from() && hour < f.to();
	}

	/** The share of the daily stock a shop gets: all when the note was signed, half the fresh goods and most of the rest when it was not. */
	public static double share(boolean fresh, boolean signed) {
		return signed ? 1.0 : fresh ? 0.5 : 0.85;
	}

	/** Whether the vigili let the van stand in double file at an hour. */
	public static boolean tolerated(double hour) {
		return hour < TOLERATED;
	}
}
