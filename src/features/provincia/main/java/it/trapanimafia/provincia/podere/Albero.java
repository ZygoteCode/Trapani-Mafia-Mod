package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Tabella;

/** A tree somebody has planted (phase 25 [IT-16]): what it is, how old, how it is, whether it has been pruned this year, what hangs from it now. Saved as its fields. Pure. */
public final class Albero {
	public String specie = "";
	/** The day it would have been planted if it had always been here: one bought grown is older than its time here. */
	public long nato;
	public double salute = 80;
	/** The year it was pruned last; the day its last fruit ripened, the year it gave the last time. */
	public long potato = Long.MIN_VALUE, maturo = Long.MIN_VALUE, dato = Long.MIN_VALUE;
	/** How many pieces hang from it, ripe. */
	public int attesi;

	/** @param grown whether it comes with two years in its pot */
	public static Albero nuovo(Specie s, long day, boolean grown) {
		Albero a = new Albero();
		a.specie = s.id();
		a.nato = day - (grown ? 2L * CityCalendar.CYCLE : 0);
		return a;
	}

	public Specie specie() {
		return Specie.di(specie);
	}

	private static long anno(long day) {
		return Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	/** How many years it has. */
	public double eta(long day) {
		return Math.max(0, day - nato) / (double) CityCalendar.CYCLE;
	}

	/** From 1, just planted, to 4, a tree as large as it will be. It gives fruit from the third on. */
	public int stadio(long day) {
		double age = eta(day);
		Specie s = specie();
		return age >= s.pieno ? 4 : age >= s.primo ? 3 : age >= 1 || age >= s.primo * 0.5 ? 2 : 1;
	}

	/** How much it gives at a picking, on a day. */
	int resa(long day) {
		Specie s = specie();
		double age = eta(day);
		if (age < s.primo) {
			return 0;
		}
		double grown = Math.min(1, 0.45 + 0.55 * (age - s.primo) / Math.max(1, s.pieno - s.primo)), pruned = potato >= anno(day) - 1 ? 1 + Tabella.numero("frutteto.potatura_percento") / 100 : 1;
		return (int) Math.max(1, Math.round(s.resa * grown * pruned * (0.3 + 0.7 * salute / 100) / s.volte()));
	}

	/** One more day. @param water how much water the ground has, from 0 to 100 */
	void avanza(long day, double water) {
		Specie s = specie();
		int month = Tempo.mese(day);
		boolean young = eta(day) < 2;
		double thirst = water <= 0 ? s.sete * (young ? 1.1 : 0.45) : water < 18 && young ? s.sete * 0.3 : 0;
		salute = Math.clamp(salute + (thirst > 0 ? -thirst : 1.4), 5, 100);
		if (!s.matura(month)) {
			attesi = 0;
			return;
		}
		// the fruit of a season comes all together, or a part at a time
		boolean now = s.ogni == 0 ? dato != stagione(day) : maturo == Long.MIN_VALUE || day - maturo >= s.ogni;
		if (now) {
			attesi = resa(day);
			maturo = day;
			dato = stagione(day);
		}
	}

	/** Which season a day is of: that of the oranges goes over the new year. */
	private long stagione(long day) {
		long y = anno(day);
		return specie().raccoglieDa() > specie().raccoglieA() && Tempo.mese(day) <= specie().raccoglieA() ? y - 1 : y;
	}

	/** Prunes it. @return whether it was the time, and it had not been done yet */
	public boolean pota(long day) {
		if (!specie().pota(Tempo.mese(day)) || potato == anno(day) || stadio(day) < 2) {
			return false;
		}
		potato = anno(day);
		salute = Math.min(100, salute + 4);
		return true;
	}

	public boolean siPota(long day) {
		return specie().pota(Tempo.mese(day)) && potato != anno(day) && stadio(day) >= 2;
	}

	/** Picks by hand. @param most how many come off with one gesture; @param hour the capers are picked at dawn: when the sun is high half of them have opened */
	public int coglie(int most, double hour) {
		int got = Math.min(attesi, most);
		attesi -= got;
		return specie() == Specie.CAPPERO && hour >= 9 ? (got + 1) / 2 : got;
	}

	/** What it looks like: its age, bare, in flower, with its fruit, or green. */
	public String aspetto(long day) {
		int age = stadio(day);
		Specie s = specie();
		String how = attesi > 0 && age >= 3 ? "frutti" : s.spoglio(day) ? "spoglio" : age >= 3 && s.fiorisce(day) ? "fiori" : "verde";
		return s.id() + "/" + age + "/" + how;
	}
}
