package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * A shed that has burnt in the night, and that is built again (phase 26 [VF-47]): what it takes is papers, then hands, then patience. With somebody who helps the owner the works begin a week sooner. Once a year, each time in
 * another town; nobody was inside, and why it burnt is not said here. Saved as its fields; money in cents. Pure.
 */
public final class Ricostruzione {
	/** On which day of the year it burns; after how many days the works begin with the papers done, and without; how long they last; how many shifts of who helps count. */
	static final int GIORNO = 13, PRESTO = 3, TARDI = 8, LAVORI = 8, TURNI = 3;
	/** The three papers. */
	public static final int RAPPORTO = 1, FOTO = 2, PERIZIA = 4, TUTTE = 7;
	public static final int SCATTI = 3;

	public enum Fase {
		INTERO, BRUCIATO, CANTIERE, FESTA
	}

	public long anno = -1, carteFatte = -1;
	public int carte, scatti, turni;
	/** Who has helped: they are asked to the opening. */
	public Set<String> aiutanti = new TreeSet<>();

	/** Another year: another shed. @return whether it has just turned */
	public boolean anno(long day) {
		long year = Math.floorDiv(day, (long) CityCalendar.CYCLE);
		if (year == anno) {
			return false;
		}
		anno = year;
		carteFatte = -1;
		carte = scatti = turni = 0;
		aiutanti = new TreeSet<>();
		return true;
	}

	/** Which of so many sheds it is this year: each of them once before the first comes round again, and not in the order of the list. */
	public static int quale(long day, int sheds) {
		int step = 4;
		while (java.math.BigInteger.valueOf(step).gcd(java.math.BigInteger.valueOf(sheds)).intValue() != 1) {
			step++;
		}
		return (int) Math.floorMod(Math.floorDiv(day, (long) CityCalendar.CYCLE) * step + 1, (long) sheds);
	}

	public long fuoco() {
		return anno * CityCalendar.CYCLE + GIORNO;
	}

	/** The first day of the works, and that of the opening. */
	public long comincia() {
		return carte == TUTTE ? Math.min(fuoco() + TARDI, Math.max(fuoco() + PRESTO, carteFatte + 1)) : fuoco() + TARDI;
	}

	public long riapre() {
		return comincia() + LAVORI - 2 - Math.min(TURNI, turni);
	}

	public Fase fase(long day) {
		return day < fuoco() || day > riapre() ? Fase.INTERO : day < comincia() ? Fase.BRUCIATO : day < riapre() ? Fase.CANTIERE : Fase.FESTA;
	}

	/** How far the works are, 0 to 1. */
	public double avanti(long day) {
		return Math.clamp((day - comincia() + 1) / (double) Math.max(1, riapre() - comincia()), 0, 1);
	}

	/** A paper is done. @return whether it was the last */
	public boolean carta(int which, String who, long day) {
		if ((carte & which) != 0) {
			return false;
		}
		carte |= which;
		aiutanti.add(who);
		if (carte == TUTTE) {
			carteFatte = day;
			return true;
		}
		return false;
	}

	/** A picture of one of the three things to be seen. @return whether they are all taken now */
	public boolean scatta(int which, String who, long day) {
		scatti |= 1 << which;
		if (Integer.bitCount(scatti) >= SCATTI) {
			carta(FOTO, who, day);
			return true;
		}
		return false;
	}

	/** A shift at the works. */
	public void turno(String who) {
		turni++;
		aiutanti.add(who);
	}

	// ------------------------------------------------------------------ the claim

	/** What has been lost, by the end of its key, and how much. */
	public record Danno(String cosa, long cents) {
	}

	private static final List<String> COSE = List.of("tetto", "macchine", "legname", "impianto", "merce");
	private static final long[] DA = {520_000, 640_000, 180_000, 150_000, 210_000};

	/** The list the expert has made this year: round figures, so that one can add them up. */
	public static List<Danno> danni(long year) {
		List<Danno> out = new ArrayList<>();
		for (int k = 0; k < COSE.size(); k++) {
			out.add(new Danno(COSE.get(k), DA[k] + Math.floorMod(CityHash.mix(year * 31 + k * 7_919L), 9L) * 20_000));
		}
		return out;
	}

	public static long totale(long year) {
		return danni(year).stream().mapToLong(Danno::cents).sum();
	}

	/** What the owner bears; what comes at once; what comes when the works are over: together they are the whole. */
	public static long franchigia(long year) {
		return totale(year) / 10;
	}

	public static long acconto(long year) {
		return (totale(year) - franchigia(year)) * 3 / 10;
	}

	public static long saldo(long year) {
		return totale(year) - franchigia(year) - acconto(year);
	}

	/** Three totals, one of them right. */
	public static long[] totali(long year) {
		long right = totale(year), shift = Math.floorMod(CityHash.mix(year * 77 + 5), 3L);
		long[] out = {right - 100_000, right, right + 90_000};
		if (shift != 1) {
			long first = out[(int) shift];
			out[(int) shift] = right;
			out[1] = first;
		}
		return out;
	}
}
