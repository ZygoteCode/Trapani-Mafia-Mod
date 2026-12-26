package it.trapanimafia.residents.model;

import it.trapanimafia.world.city.CityEnums.PoiKind;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * Jobs of the residents. Each job lists the OSM point-of-interest kinds that employ it, a daily
 * schedule type, a monthly net income (euro cents) and how many people a single workplace employs.
 */
public enum Profession {
	BARISTA(Schedule.SHOP_EARLY, 140_000, 3, PoiKind.BAR, PoiKind.CAFE, PoiKind.ICE_CREAM, PoiKind.PUB),
	RISTORATORE(Schedule.RESTAURANT, 150_000, 4, PoiKind.RESTAURANT, PoiKind.FAST_FOOD),
	PANETTIERE(Schedule.BAKERY, 140_000, 2, PoiKind.BAKERY),
	PASTICCERE(Schedule.SHOP, 150_000, 2, PoiKind.PASTRY),
	PESCIVENDOLO(Schedule.MARKET, 140_000, 2, PoiKind.FISHMONGER),
	MACELLAIO(Schedule.SHOP, 150_000, 2, PoiKind.BUTCHER),
	FRUTTIVENDOLO(Schedule.MARKET, 120_000, 2, PoiKind.GREENGROCER, PoiKind.MARKETPLACE),
	COMMERCIANTE(Schedule.SHOP, 160_000, 2, PoiKind.SUPERMARKET, PoiKind.CONVENIENCE, PoiKind.CLOTHES, PoiKind.SHOES,
			PoiKind.HARDWARE, PoiKind.ELECTRONICS, PoiKind.BOOKS, PoiKind.NEWSAGENT, PoiKind.JEWELRY, PoiKind.FURNITURE,
			PoiKind.FLORIST, PoiKind.GIFT, PoiKind.OPTICIAN, PoiKind.WINE, PoiKind.DELI, PoiKind.SHOP_OTHER, PoiKind.BICYCLE,
			PoiKind.CAR_DEALER, PoiKind.LAUNDRY),
	TABACCAIO(Schedule.SHOP, 150_000, 1, PoiKind.TOBACCO),
	FARMACISTA(Schedule.SHOP, 230_000, 2, PoiKind.PHARMACY),
	PARRUCCHIERE(Schedule.SHOP, 130_000, 2, PoiKind.HAIRDRESSER, PoiKind.BEAUTY),
	MECCANICO(Schedule.OFFICE, 150_000, 2, PoiKind.CAR_REPAIR, PoiKind.FUEL),
	IMPIEGATO(Schedule.OFFICE, 160_000, 4, PoiKind.BANK, PoiKind.POST_OFFICE, PoiKind.OFFICE, PoiKind.TOWNHALL,
			PoiKind.ESTATE_AGENT, PoiKind.TRAVEL_AGENCY, PoiKind.LIBRARY, PoiKind.MUSEUM),
	INSEGNANTE(Schedule.SCHOOL, 170_000, 12, PoiKind.SCHOOL, PoiKind.KINDERGARTEN, PoiKind.UNIVERSITY),
	MEDICO(Schedule.OFFICE, 380_000, 6, PoiKind.HOSPITAL, PoiKind.CLINIC, PoiKind.DOCTORS, PoiKind.DENTIST),
	INFERMIERE(Schedule.SHIFT, 170_000, 10, PoiKind.HOSPITAL, PoiKind.CLINIC),
	AVVOCATO(Schedule.OFFICE, 260_000, 2, PoiKind.LAWYER, PoiKind.NOTARY),
	MAGISTRATO(Schedule.OFFICE, 450_000, 6, PoiKind.COURTHOUSE),
	POLIZIOTTO(Schedule.SHIFT, 180_000, 12, PoiKind.POLICE),
	CARABINIERE(Schedule.SHIFT, 180_000, 8, PoiKind.POLICE),
	VIGILE(Schedule.OFFICE, 160_000, 6, PoiKind.TOWNHALL),
	FINANZIERE(Schedule.SHIFT, 185_000, 2, PoiKind.FERRY_TERMINAL),
	GUARDIA_COSTIERA(Schedule.SHIFT, 180_000, 12),
	/** Who serves in the barracks or on the side of the airport that is not for passengers (phase 28 [FA-6]): not a policeman, nobody is stopped or fined by them. The pay is the game's. */
	MILITARE(Schedule.CASERMA, 160_000, 0),
	PRETE(Schedule.CHURCH, 90_000, 1, PoiKind.PLACE_OF_WORSHIP),
	ALBERGATORE(Schedule.SHOP, 170_000, 3, PoiKind.HOTEL, PoiKind.GUEST_HOUSE),
	PORTUALE(Schedule.OFFICE, 160_000, 6, PoiKind.FERRY_TERMINAL, PoiKind.MARINA),
	AUTISTA(Schedule.OFFICE, 150_000, 6, PoiKind.BUS_STATION),
	ARTIGIANO(Schedule.SHOP, 140_000, 2, PoiKind.CRAFT),
	GIORNALISTA(Schedule.OFFICE, 150_000, 0),
	PESCATORE(Schedule.FISHING, 120_000, 0),
	OPERAIO(Schedule.OFFICE, 130_000, 0),
	MURATORE(Schedule.OFFICE, 130_000, 0),
	SALINARO(Schedule.FISHING, 110_000, 0),
	/** Who works the land, their own or somebody else's: only in the towns of the province (phase 20). */
	CONTADINO(Schedule.FIELD, 105_000, 0),
	STUDENTE(Schedule.STUDENT, 0, 0),
	PENSIONATO(Schedule.RETIRED, 110_000, 0),
	CASALINGO(Schedule.HOME, 0, 0),
	DISOCCUPATO(Schedule.HOME, 0, 0),
	BAMBINO(Schedule.CHILD, 0, 0),
	/** Who is here for a day or for some nights: never in the census (Visitors). */
	TURISTA(Schedule.VISITOR, 0, 0);

	/** Daily pattern used by the routine planner. */
	public enum Schedule {
		CASERMA, OFFICE, SHOP, SHOP_EARLY, RESTAURANT, BAKERY, MARKET, SCHOOL, SHIFT, CHURCH, FISHING, FIELD, STUDENT, RETIRED, HOME, CHILD, VISITOR
	}

	private final Schedule schedule;
	private final long monthlyIncomeCents;
	private final int staffPerWorkplace;
	private final Set<PoiKind> workplaces;

	Profession(Schedule schedule, long monthlyIncomeCents, int staffPerWorkplace, PoiKind... workplaces) {
		this.schedule = schedule;
		this.monthlyIncomeCents = monthlyIncomeCents;
		this.staffPerWorkplace = staffPerWorkplace;
		this.workplaces = workplaces.length == 0 ? EnumSet.noneOf(PoiKind.class) : EnumSet.of(workplaces[0], workplaces);
	}

	public Schedule schedule() {
		return schedule;
	}

	/** Police forces of any kind (they witness and report crimes at once, and never flee). */
	public boolean lawEnforcement() {
		return this == POLIZIOTTO || this == CARABINIERE || this == VIGILE || this == FINANZIERE || this == GUARDIA_COSTIERA;
	}

	/** Whose station that is, by its name on the map: the Questura, the Carabinieri, the Finanza, the Polizia Municipale and the Capitaneria each have their own people. */
	public static Profession corps(String station) {
		String n = station == null ? "" : station.toLowerCase(Locale.ROOT);
		return n.contains("carabinieri") || n.contains("forestale") ? CARABINIERE : n.contains("finanza") ? FINANZIERE : n.contains("municipale") || n.contains("locale") ? VIGILE
				: n.contains("capitaneria") || n.contains("guardia costiera") ? GUARDIA_COSTIERA : POLIZIOTTO;
	}

	/** Whether somebody can have this job: nobody is a doctor, or a judge, at twenty. */
	public boolean suits(boolean female, int age) {
		return switch (this) {
			case PRETE -> !female && age >= 26;
			case MEDICO, MAGISTRATO -> age >= 29;
			case AVVOCATO, FARMACISTA -> age >= 27;
			case INSEGNANTE -> age >= 24;
			case POLIZIOTTO, CARABINIERE, VIGILE, FINANZIERE, GUARDIA_COSTIERA -> age < 62;
			case MILITARE -> age >= 18 && age < 60;
			default -> true;
		};
	}

	/** Officers who patrol, chase wanted players and make arrests (Polizia di Stato and Carabinieri). */
	public boolean patrols() {
		return this == POLIZIOTTO || this == CARABINIERE;
	}

	public long monthlyIncomeCents() {
		return monthlyIncomeCents;
	}

	public int staffPerWorkplace() {
		return staffPerWorkplace;
	}

	public Set<PoiKind> workplaces() {
		return workplaces;
	}

	public boolean works() {
		return switch (this) {
			case STUDENTE, PENSIONATO, CASALINGO, DISOCCUPATO, BAMBINO, TURISTA -> false;
			default -> true;
		};
	}

	public String key() {
		return "trapani_mafia.profession." + name().toLowerCase(Locale.ROOT);
	}

	public static Profession byName(String name) {
		try {
			return valueOf(name);
		} catch (IllegalArgumentException e) {
			return DISOCCUPATO;
		}
	}

	/** The job employing at a point of interest, or null. */
	public static Profession forPoi(PoiKind kind) {
		for (Profession p : values()) {
			if (p.workplaces.contains(kind)) {
				return p;
			}
		}
		return null;
	}
}
