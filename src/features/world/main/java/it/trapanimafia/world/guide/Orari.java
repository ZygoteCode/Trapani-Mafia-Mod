package it.trapanimafia.world.guide;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.world.city.CityEnums.PoiKind;

/**
 * When the places of the town are open: the mornings of the shops, the closed hours of the early afternoon (the controra), the
 * evenings. The same hours the citizens work by (RoutinePlanner), as everybody in town knows them: no real timetable of a real
 * shop. The guide of the phone, the rolling shutters and the lights of the shop windows ask here.
 */
public final class Orari {
	private static final double[] NEVER = {}, ALWAYS = {0, 24};

	private Orari() {
	}

	/**
	 * The hours of a kind of place on a day, as pairs from-to (a closing hour over 24 is in the night after); no pairs when it is
	 * closed, null for what has no hours: a monument, a street, a bench.
	 */
	public static double[] of(PoiKind kind, long day) {
		int wd = CityCalendar.weekday(day);
		boolean sunday = wd == 6 || CityCalendar.holiday(day), saturday = wd == 5, monday = wd == 0, weekend = sunday || saturday;
		double[] end = fineAnno(kind, SanSilvestro.di(day));
		if (end != null) {
			return end;
		}
		return switch (kind) {
			case BAR, CAFE -> new double[] {6, 22};
			case PASTRY -> new double[] {7.5, 13.5, 16, 20.5};
			case ICE_CREAM -> new double[] {10, 24};
			case PUB -> new double[] {18, 26};
			case BAKERY -> sunday ? new double[] {7, 13} : new double[] {7, 13.5, 17, 20};
			case RESTAURANT -> monday ? NEVER : new double[] {12, 15, 19, 23.5};
			case FAST_FOOD -> new double[] {11, 15, 18, 24};
			case FISHMONGER, MARKETPLACE -> sunday ? NEVER : new double[] {6, 13};
			case GREENGROCER, BUTCHER, DELI, CONVENIENCE -> sunday ? NEVER : new double[] {7.5, 13, 16.5, 20};
			case SUPERMARKET -> sunday ? new double[] {8.5, 13} : new double[] {8, 20.5};
			case TOBACCO, NEWSAGENT -> sunday ? new double[] {7, 13} : new double[] {6.5, 13, 15.5, 20};
			case HAIRDRESSER, BEAUTY -> sunday || monday ? NEVER : new double[] {9, 13, 15.5, 19.5};
			case CLOTHES, SHOES, HARDWARE, ELECTRONICS, BOOKS, JEWELRY, FURNITURE, BICYCLE, FLORIST, GIFT, OPTICIAN, LAUNDRY, WINE, SHOP_OTHER, PHARMACY, CAR_DEALER,
					CRAFT -> sunday ? NEVER : new double[] {8.5, 13, 16.5, 20};
			case CAR_REPAIR, ESTATE_AGENT, TRAVEL_AGENCY, LAWYER, NOTARY -> weekend ? NEVER : new double[] {8.5, 13, 15.5, 18.5};
			case BANK -> weekend ? NEVER : new double[] {8.5, 13.5, 14.75, 15.75};
			case POST_OFFICE -> sunday ? NEVER : saturday ? new double[] {8.5, 12.5} : new double[] {8.5, 13.5};
			// the afternoon of the public offices: Tuesday and Thursday
			case TOWNHALL, OFFICE, COURTHOUSE -> weekend ? NEVER : wd == 1 || wd == 3 ? new double[] {8, 13.5, 15.5, 17.5} : new double[] {8, 13.5};
			case DOCTORS, DENTIST, CLINIC -> weekend ? NEVER : new double[] {8, 13, 15, 18};
			case SCHOOL, KINDERGARTEN -> weekend ? NEVER : new double[] {8, 13.5};
			case UNIVERSITY -> weekend ? NEVER : new double[] {8, 19};
			case LIBRARY -> sunday ? NEVER : saturday ? new double[] {9, 13} : new double[] {9, 13.5, 15, 18.5};
			case MUSEUM -> monday ? NEVER : sunday ? new double[] {9, 13} : new double[] {9, 19};
			case THEATRE, CINEMA -> new double[] {17, 24};
			case PLACE_OF_WORSHIP -> new double[] {7.5, 12.5, 16.5, 20};
			case GYM, SPORTS_CENTRE -> sunday ? NEVER : new double[] {8, 22};
			case BEACH_RESORT -> DailyEvents.bathing(day) ? new double[] {8, 20} : NEVER; // the rest of the year the cabins are in a shed
			case FUEL -> new double[] {6, 22};
			case HOTEL, GUEST_HOUSE, HOSPITAL, POLICE, FIRE_STATION, PRISON, ATM, FERRY_TERMINAL, TRAIN_STATION, BUS_STATION, MARINA -> ALWAYS;
			default -> null;
		};
	}

	/**
	 * The last day of the year and the first (phase 31 [CB-14, CB-26, CB-37]). On the one, Sunday or not, whoever sells what goes on a table is open until the early afternoon and then goes home to cook, and where one eats, drinks and dances it
	 * goes on until late in the night; on the other one sleeps: a pastry shop, late, some bars. Null for what does as on any other day.
	 */
	private static double[] fineAnno(PoiKind kind, SanSilvestro.Fase when) {
		if (when == SanSilvestro.Fase.SILVESTRO) {
			return switch (kind) {
				case FISHMONGER, MARKETPLACE -> new double[] {6, 13.5};
				case BAKERY -> new double[] {6.5, 14};
				case PASTRY -> new double[] {7, 14, 16, 20};
				case GREENGROCER, BUTCHER, DELI, CONVENIENCE, WINE -> new double[] {7.5, 14};
				case SUPERMARKET -> new double[] {8, 18};
				case TOBACCO, NEWSAGENT -> new double[] {6.5, 13, 15.5, 19};
				case HAIRDRESSER, BEAUTY, CLOTHES, SHOES, HARDWARE, ELECTRONICS, BOOKS, JEWELRY, FURNITURE, BICYCLE, FLORIST, GIFT, OPTICIAN, LAUNDRY, SHOP_OTHER, PHARMACY, CRAFT -> new double[] {8.5, 13.5};
				case BAR, CAFE -> new double[] {6, 26.5};
				case PUB -> new double[] {18, 26.5};
				case RESTAURANT -> new double[] {12, 15, 19.5, 26.5};
				case FAST_FOOD -> new double[] {11, 15, 18, 26.5};
				case GYM, SPORTS_CENTRE, MUSEUM, LIBRARY -> NEVER;
				default -> null;
			};
		}
		return when != SanSilvestro.Fase.PRIMO ? null : switch (kind) {
			case PASTRY -> new double[] {8.5, 13.5};
			case BAR, CAFE -> new double[] {10, 22};
			case TOBACCO, NEWSAGENT -> new double[] {9, 13};
			case RESTAURANT -> new double[] {12.5, 16, 19.5, 23};
			case FAST_FOOD -> new double[] {18, 24};
			case PUB -> new double[] {19, 25};
			case BAKERY, SUPERMARKET, MUSEUM -> NEVER;
			default -> null; // a holiday: what is shut on a Sunday is shut
		};
	}

	/** Whether a kind of place is open; what has no hours is always there. */
	public static boolean open(PoiKind kind, long day, double hour) {
		double[] today = of(kind, day);
		if (today == null) {
			return true;
		}
		if (within(today, hour)) {
			return true;
		}
		double[] yesterday = of(kind, day - 1);
		return yesterday != null && within(yesterday, hour + 24);
	}

	private static boolean within(double[] hours, double hour) {
		for (int k = 0; k + 1 < hours.length; k += 2) {
			if (hour >= hours[k] && hour < hours[k + 1]) {
				return true;
			}
		}
		return false;
	}

	/** At what hour what is open closes, or what is closed opens, today; a negative number when nothing changes before midnight. */
	public static double next(PoiKind kind, long day, double hour) {
		double[] today = of(kind, day);
		if (today == null || today == ALWAYS) {
			return -1;
		}
		for (double h : today) {
			if (h > hour) {
				return h % 24;
			}
		}
		return -1;
	}

	/** Whether the guide shows hours for a kind of place. */
	public static boolean kept(PoiKind kind) {
		return kind != null && of(kind, 1) != null;
	}

	/** "8:30". */
	public static String clock(double hour) {
		int m = (int) Math.round(hour * 60) % (24 * 60);
		return m / 60 + ":" + (m % 60 < 10 ? "0" : "") + m % 60;
	}
}
