package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.gen.CityHash;

/**
 * A paper of the town hall that a citizen has asked to read (phase 24 [PE-31]): anybody may ask, without saying why, and there is a day by which one has to be answered. Who is not answered asks for
 * it to be looked at again. Most papers are what they look like; in one out of four there is a line that does not add up. Saved with the province, as its fields. Pure.
 */
public final class Accesso {
	/** How many kinds of papers there are to ask for; by how many days one has to be answered (thirty, in the real year), and how many more when it is looked at again. */
	public static final int ATTI = 6, GIORNI = 4, RIESAME = 2;
	public static final int CHIESTO = 0, TARDI = 1, RIPRESO = 2, RISPOSTO = 3;
	public String chi = "";
	public int atto, stato;
	/** Whether who asked has been told how it stands. */
	public boolean detto = true;
	/** The day it was asked, or asked again. */
	public long giorno;

	public static Accesso nuovo(String who, int what, long day) {
		Accesso a = new Accesso();
		a.chi = who;
		a.atto = Math.floorMod(what, ATTI);
		a.giorno = day;
		return a;
	}

	/** How often, in a hundred, an office is late with who runs it: a clerk made mayor answers the same day, a builder says that he is busy. */
	static int ritardo(Amministrazione.Stile way) {
		return switch (way) {
			case IMPIEGATO -> 8;
			case LAUREATO, MAESTRA -> 18;
			case MEDICO, COOPERATORE -> 28;
			case MARINAIO, GEOMETRA -> 38;
			case COSTRUTTORE -> 50;
		};
	}

	private long tiro(Comuni.Profilo c, int salt) {
		return Math.floorMod(CityHash.mix(c.istat().hashCode() * 61L + giorno * 13L + atto * 7L + salt * 104_729L), 100L);
	}

	/** Whether there is a line that does not add up. */
	public boolean strano(Comuni.Profilo c) {
		return Math.floorMod(CityHash.mix(c.istat().hashCode() * 61L + atto * 7L + Math.floorDiv(giorno, 28L) * 31L), 100L) < 26;
	}

	/** A day more. @return whether something has changed, to be told */
	public boolean avanza(Comuni.Profilo c, StatoProvincia.Paese town, Amministrazione.Stile way, long day) {
		if (stato == CHIESTO && day >= giorno + GIORNI) {
			stato = town.giocatore == null && tiro(c, 1) < ritardo(way) ? TARDI : RISPOSTO;
			detto = false;
			return true;
		}
		if (stato == RIPRESO && day >= giorno + RIESAME) {
			stato = RISPOSTO; // the second time one is always answered
			detto = false;
			return true;
		}
		return false;
	}

	public void riesame(long day) {
		if (stato == TARDI) {
			stato = RIPRESO;
			giorno = day;
		}
	}
}
