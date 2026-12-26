package it.trapanimafia.residents.model;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;

/** How one dresses for what one is doing: the clothes of the job at work, a bathing suit at the beach, one's own the rest of the time. */
public final class Vestire {
	private Vestire() {
	}

	/** The clothes of somebody for what they are doing: who serves by the runways is in blue (phase 28 [FA-6]). */
	public static Abito per(Resident r, Activity doing) {
		Resident.Identity who = r.identity();
		Abito a = per(r.profession(), doing, who.female(), who.age(), who.index());
		return a == Abito.MIMETICA && aviere(r) ? Abito.AVIERE : a;
	}

	/** Whether somebody who serves does it at the airport. */
	public static boolean aviere(Resident r) {
		return r.profession() == Profession.MILITARE && r.work().placeName().startsWith("Aeroporto");
	}

	/** The clothes for what somebody is doing. */
	public static Abito per(Profession job, Activity doing, boolean female, int age, int index) {
		if (job == Profession.PRETE) {
			return Abito.PRETE;
		}
		if (doing == Activity.MARE) {
			return age < 13 ? Abito.MARE_BIMBI : female ? Abito.MARE_DONNA : Abito.MARE_UOMO;
		}
		if (doing == Activity.SCHOOL && age >= 5 && age < 11) {
			return Abito.SCOLARO;
		}
		if (doing == Activity.FRESCO && !female && age >= 60 && Math.floorMod(index, 3) == 0) {
			return Abito.ZU_AL_FRESCO;
		}
		if (job == Profession.TURISTA) {
			return Abito.TURISTA;
		}
		if (doing != Activity.WORK && doing != Activity.FISHING && doing != Activity.CAMPI) {
			return Abito.CIVILE;
		}
		int which = Math.floorMod(index, 3);
		return switch (job) {
			case POLIZIOTTO -> Abito.POLIZIA;
			case CARABINIERE -> Abito.CARABINIERI;
			case VIGILE -> Abito.VIGILE;
			case FINANZIERE -> Abito.FINANZA;
			case GUARDIA_COSTIERA -> Abito.GUARDIA_COSTIERA;
			case MILITARE -> Abito.MIMETICA;
			case MEDICO -> Abito.MEDICO;
			case INFERMIERE -> Abito.INFERMIERE;
			case FARMACISTA -> Abito.FARMACISTA;
			case MAGISTRATO -> Abito.TOGA;
			case AVVOCATO -> Abito.AVVOCATO;
			case GIORNALISTA -> Abito.GIORNALISTA;
			case BARISTA -> Abito.BARISTA;
			case RISTORATORE -> which == 0 ? Abito.CUOCO : Abito.CAMERIERE;
			case PANETTIERE, PASTICCERE -> Abito.PANETTIERE;
			case PESCIVENDOLO -> Abito.PESCIVENDOLO;
			case MACELLAIO -> Abito.MACELLAIO;
			case FRUTTIVENDOLO -> Abito.FRUTTIVENDOLO;
			case PARRUCCHIERE -> Abito.PARRUCCHIERE;
			case MECCANICO -> Abito.MECCANICO;
			case PORTUALE -> Abito.PORTUALE;
			case AUTISTA -> Abito.AUTISTA;
			case OPERAIO -> which == 0 ? Abito.MECCANICO : Abito.PORTUALE;
			case MURATORE -> Abito.MURATORE;
			case SALINARO -> Abito.SALINARO;
			case CONTADINO -> Abito.CONTADINO;
			case PESCATORE -> which == 0 ? Abito.PESCATORE_2 : Abito.PESCATORE;
			default -> Abito.CIVILE;
		};
	}

	/** The number of how somebody looks on a day, dressed in that way. */
	public static long look(Resident r, Abito dress, long day) {
		Resident.Identity who = r.identity();
		long id = r.id().getMostSignificantBits() ^ r.id().getLeastSignificantBits() * 31;
		// one wears the same thing for some days, and not all change on the same one
		int outfit = (int) Math.floorMod(Math.floorDiv(day + (id & 3), 2), (long) Aspetto.OUTFITS);
		return Aspetto.withSkin(Aspetto.number(who.female(), who.age(), (int) (id ^ id >>> 32), dress, NameDays.dayOfYear(CityCalendar.cycleDay(day)), outfit),
				Origine.of(who).skin());
	}
}
