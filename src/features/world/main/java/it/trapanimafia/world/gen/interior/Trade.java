package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.PoiKind;

/** What is done on a ground floor that is no dwelling, from the kind of place OpenStreetMap has there. */
public enum Trade {
	BAR, GELATERIA, PASTRY, BAKERY, FISH, MEAT, FRUIT, GROCERY, TOBACCO, PHARMACY, HARDWARE, BARBER, CLOTHES, JEWELS, CRAFT, BOOKS,
	RESTAURANT, TAKEAWAY, COUNTERS, OFFICE, POLICE,
	/** A station of the fire brigade ({@link Caserma}). */
	CASERMA,
	/** The main body of a hospital ({@link Ospedale}). */
	OSPEDALE,
	TOWNHALL, COURT, CLINIC, HOTEL, SCHOOL, GYM, MUSEUM, LAUNDRY, FURNITURE, ELECTRONICS,
	WORKSHOP, FLOWERS, VARIOUS,
	/** Those the map does not have ({@link it.trapanimafia.world.gen.OurPlaces}): where the pensioners play cards, the newspaper, the desk against the racket. */
	CLUB, NEWSROOM, ANTIRACKET,
	/** The gunsmith's (phase 29 [AR-12]): shut cabinets, a register, and never a weapon in the window. */
	ARMERIA,
	/** Balloons, paper hats and, at the end of the year, what sparkles (phase 31 [CB-6]): what bangs stands behind glass. */
	FESTA,
	/** Windows with a number and somebody with a pen (phase 32 [AD-13, AD-61]): who does the papers of the others, who looks for work for them. */
	SPORTELLI,
	/** What becomes of the properties confiscated from the organisations ({@link it.trapanimafia.world.live.Restituiti}): help with the homework, a library, a place for the young, one for the old, a cooperative; a workshop with straw targets and wooden bows (phase 29 [AR-46]). */
	DOPOSCUOLA, BIBLIOTECA, GIOVANI, ANZIANI, COOPERATIVA, RAGAZZI;

	/** The trade of a kind of place, or null for what is no shop and no office. */
	public static Trade of(PoiKind kind) {
		return switch (kind) {
			case BAR, CAFE, PUB -> BAR;
			case ICE_CREAM -> GELATERIA;
			case PASTRY -> PASTRY;
			case BAKERY -> BAKERY;
			case FISHMONGER -> FISH;
			case BUTCHER -> MEAT;
			case GREENGROCER -> FRUIT;
			case SUPERMARKET, CONVENIENCE, DELI, WINE -> GROCERY;
			case TOBACCO, NEWSAGENT -> TOBACCO;
			case PHARMACY -> PHARMACY;
			case HARDWARE -> HARDWARE;
			case HAIRDRESSER, BEAUTY -> BARBER;
			case CLOTHES, SHOES -> CLOTHES;
			case JEWELRY -> JEWELS;
			case CRAFT -> CRAFT;
			case BOOKS, LIBRARY -> BOOKS;
			case RESTAURANT -> RESTAURANT;
			case FAST_FOOD -> TAKEAWAY;
			case BANK, POST_OFFICE -> COUNTERS;
			case OFFICE, LAWYER, NOTARY, ESTATE_AGENT, TRAVEL_AGENCY -> OFFICE;
			case POLICE -> POLICE;
			case FIRE_STATION -> CASERMA;
			case TOWNHALL -> TOWNHALL;
			case COURTHOUSE -> COURT;
			case CLINIC, DOCTORS, DENTIST, OPTICIAN, HOSPITAL -> CLINIC;
			case HOTEL, GUEST_HOUSE -> HOTEL;
			case SCHOOL, KINDERGARTEN, UNIVERSITY -> SCHOOL;
			case GYM -> GYM;
			case MUSEUM -> MUSEUM;
			case LAUNDRY -> LAUNDRY;
			case FURNITURE -> FURNITURE;
			case ELECTRONICS -> ELECTRONICS;
			case CAR_REPAIR, BICYCLE, CAR_DEALER -> WORKSHOP;
			case FLORIST -> FLOWERS;
			case SHOP_OTHER, GIFT, CINEMA, THEATRE -> VARIOUS;
			default -> null;
		};
	}

	/** Whether one really buys there (the list of the economy, ShopCatalog, which comes after the world): its windows show what is for sale. */
	public static boolean sells(PoiKind kind) {
		return switch (kind) {
			case BAR, CAFE, PUB, PASTRY, ICE_CREAM, BAKERY, RESTAURANT, FAST_FOOD, FISHMONGER, SUPERMARKET, CONVENIENCE, GREENGROCER, CAR_DEALER, BICYCLE, MARKETPLACE, DELI, CLOTHES, SHOES, HARDWARE, GIFT, FLORIST, BEAUTY,
				 BOOKS, NEWSAGENT, TOBACCO, BUTCHER, WINE, ELECTRONICS -> true;
			default -> false;
		};
	}

	/** What its windows on the street show (the paints of the block {@code vetrina_strada}); null for what has no shop windows: a court, a school, a hotel. */
	public String window() {
		return switch (this) {
			case PASTRY, GELATERIA -> "dolci";
			case BAKERY -> "pane";
			case BAR, GROCERY, TAKEAWAY -> "bottiglie";
			case FRUIT -> "frutta";
			case PHARMACY -> "farmacia";
			case HARDWARE, WORKSHOP -> "attrezzi";
			case CLOTHES -> "vestiti";
			case JEWELS, CRAFT -> "gioielli";
			case BOOKS -> "libri";
			case FLOWERS -> "fiori";
			case ELECTRONICS -> "elettro";
			case RESTAURANT, FISH, MEAT, CLUB -> "tendina";
			case TOBACCO, FURNITURE, VARIOUS, FESTA -> "ceramiche";
			case BARBER, COUNTERS, OFFICE, CLINIC, LAUNDRY, GYM, NEWSROOM, ANTIRACKET, ARMERIA, SPORTELLI -> "tende";
			case POLICE, CASERMA, OSPEDALE, TOWNHALL, COURT, HOTEL, SCHOOL, MUSEUM, DOPOSCUOLA, BIBLIOTECA, GIOVANI, ANZIANI, COOPERATIVA, RAGAZZI -> null;
		};
	}

	/** Whether there is none in the city until a property is given back to it. */
	public boolean given() {
		return compareTo(DOPOSCUOLA) >= 0;
	}

	/** Whether one eats and drinks there: the citizens sit down. */
	public boolean table() {
		return this == BAR || this == GELATERIA || this == PASTRY || this == RESTAURANT || this == TAKEAWAY;
	}
}
