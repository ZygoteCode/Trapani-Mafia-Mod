package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;

/**
 * A barrel of one's own wine (phase 25 [IT-20]): the must works for some days and wants to be looked at every day; it is racked at the right moment, or it turns; then it rests, and it is wine; or one adds
 * the spirit, and it ages for years. How strong and how fresh it is comes from the grapes. A story of cellars, not a manual. Saved as its fields. Pure.
 */
public final class Botte {
	public static final String FERMENTA = "fermenta", RIPOSA = "riposa", INVECCHIA = "invecchia", PRONTO = "pronto", ACETO = "aceto";

	public String varieta = "", fase = FERMENTA;
	/** The day it was filled, the day its present state began, the last day somebody has looked at it. */
	public long nato, dal, visto = Long.MIN_VALUE;
	/** How good it is, from 0 to 100; how sweet the grapes were, in degrees; how late they were picked. */
	public double qualita, grado;
	public int tardi;
	public boolean liquoroso, denominazione, assaggiato;
	/** How many of the days of the must somebody has been there. */
	public int curata;

	/** @param health how the vines are, from 0 to 100; {@code sugar} as at the weighbridge; {@code late} how many days of the harvest had gone by */
	public static Botte nuova(Varieta v, double health, double sugar, int late, long day) {
		Botte b = new Botte();
		b.varieta = v.id();
		b.nato = b.dal = day;
		b.grado = sugar;
		b.tardi = late;
		b.qualita = Math.clamp(34 + health * 0.32 + (v.prezzo - 1) * 20, 10, 78);
		return b;
	}

	public Varieta varieta() {
		return Varieta.di(varieta);
	}

	/** A look, a hand: once a day, while it works. */
	public boolean cura(long day) {
		if (!fase.equals(FERMENTA) || visto == day) {
			return false;
		}
		visto = day;
		curata++;
		qualita = Math.min(100, qualita + 3);
		return true;
	}

	public void avanza(long day) {
		if (fase.equals(FERMENTA)) {
			if (visto != day - 1 && day - dal <= Tabella.intero("cantina.fermenta") && day - dal > 1) { // nobody was there yesterday
				qualita = Math.max(5, qualita - 5);
			}
			if (day - dal > Tabella.intero("cantina.travaso_a")) {
				qualita = Math.max(5, qualita - 5);
			}
			if (day - dal >= Tabella.intero("cantina.aceto")) {
				fase = ACETO;
				dal = day;
			}
		} else if (fase.equals(RIPOSA) && day - dal >= Tabella.intero("cantina.riposo")) {
			fase = PRONTO;
			dal = day;
		} else if (fase.equals(INVECCHIA)) {
			qualita = Math.min(100, qualita + 0.22);
		} else if (fase.equals(PRONTO) && day - dal > 3L * CityCalendar.CYCLE) { // a wine to be drunk young does not wait for ever
			qualita = Math.max(5, qualita - 0.4);
		}
	}

	/** Whether it can be racked. */
	public boolean siTravasa(long day) {
		return fase.equals(FERMENTA) && day - dal >= Tabella.intero("cantina.travaso_da");
	}

	/** Racks it, and says what it will be. @param strong with the spirit, to age: better with grapes picked late; without, fresher with grapes picked early */
	public boolean travasa(long day, boolean strong) {
		if (!siTravasa(day)) {
			return false;
		}
		liquoroso = strong;
		if (day - dal <= Tabella.intero("cantina.travaso_a")) {
			qualita += 6;
		}
		qualita = Math.clamp(qualita + (strong ? tardi * 2.2 - 3 : 5 - Math.abs(tardi - 2) * 2.5), 5, 100);
		fase = strong ? INVECCHIA : RIPOSA;
		dal = day;
		return true;
	}

	/** How many whole years it has been in the barrel. */
	public int anni(long day) {
		return fase.equals(INVECCHIA) ? (int) ((day - dal) / CityCalendar.CYCLE) : 0;
	}

	public boolean vino(long day) {
		return fase.equals(PRONTO) || fase.equals(INVECCHIA) && anni(day) >= 1;
	}

	/** How the wine that ages is called, by its years: the names of the province, not of a house. */
	public String nome(long day) {
		if (!liquoroso) {
			return varieta().nera ? "rosso" : "bianco";
		}
		int years = anni(day);
		return years >= 5 ? "vergine" : years >= 4 ? "riserva" : years >= 2 ? "superiore" : "fine";
	}

	/** The board that tastes it: once. A wine that ages can have the name of the zone only where the zone is. */
	public boolean assaggia(long day, String town) {
		if (assaggiato || !vino(day)) {
			return false;
		}
		assaggiato = true;
		denominazione = qualita >= Tabella.numero("cantina.punteggio") && (!liquoroso || !java.util.List.of("pantelleria", "favignana", "alcamo").contains(town) && !varieta().equals(Varieta.ZIBIBBO));
		return true;
	}

	/** What a bottle is worth to who buys them all, in cents. */
	public long bottiglia(long day) {
		double base = Tabella.cents(liquoroso ? "cantina.prezzo_liquoroso" : varieta().nera ? "cantina.prezzo_rosso" : "cantina.prezzo_bianco");
		double years = liquoroso ? 1 + Tabella.numero("cantina.anno_in_piu") * Math.min(10, anni(day)) : 1;
		return Math.max(20, Math.round(base * years * (0.45 + qualita / 100 * 0.9) * (denominazione ? 1 + Tabella.numero("cantina.denominazione_piu") : 1)));
	}

	/** The thing one takes home. */
	public String oggetto() {
		return "trapani_mafia:" + (liquoroso ? "vino_liquoroso" : varieta().nera ? "vino_rosso" : "vino_bianco");
	}
}
