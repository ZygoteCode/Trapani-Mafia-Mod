package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Tabella;

import java.util.Locale;

/**
 * The trees one plants by oneself (phase 25 [IT-16, IT-21]): how many years of the game before the first fruit and before all of it, how much it gives, in which months it is picked and pruned, how thirsty
 * it is; some are picked again and again as they ripen, the capers every nine days. The numbers are in {@code terra/regole.json}. Pure.
 */
public enum Specie {
	MANDORLO, FICO, FICODINDIA, LIMONE, ARANCIO, MELOGRANO, NESPOLO, GELSO, CAPPERO;

	public final int primo, pieno, resa, sete, ogni;
	private final int[] raccolta, potatura;
	public final String oggetto;

	Specie() {
		String k = "frutti." + name().toLowerCase(Locale.ROOT) + ".";
		primo = Tabella.intero(k + "primo");
		pieno = Tabella.intero(k + "pieno");
		resa = Tabella.intero(k + "resa");
		sete = Tabella.intero(k + "sete");
		ogni = Tabella.intero(k + "ogni");
		raccolta = Tabella.interi(k + "raccolta");
		potatura = Tabella.interi(k + "potatura");
		oggetto = Tabella.testo(k + "oggetto");
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static Specie di(String id) {
		for (Specie s : values()) {
			if (s.id().equals(id)) {
				return s;
			}
		}
		return null;
	}

	/** What a young plant costs; {@code grown} one that has been two years in its pot. */
	public long prezzo(boolean grown) {
		long one = Tabella.cents("frutti." + id() + ".prezzo");
		return grown ? Math.round(one * Tabella.numero("frutteto.adulto") / 50) * 50 : one;
	}

	private static boolean dentro(int[] months, int m) {
		return months[0] <= months[1] ? m >= months[0] && m <= months[1] : m >= months[0] || m <= months[1];
	}

	public boolean matura(int month) {
		return dentro(raccolta, month);
	}

	public boolean pota(int month) {
		return dentro(potatura, month);
	}

	public int raccoglieDa() {
		return raccolta[0];
	}

	public int raccoglieA() {
		return raccolta[1];
	}

	public int potaDa() {
		return potatura[0];
	}

	public int potaA() {
		return potatura[1];
	}

	/** In how many times the fruit of a year is picked. */
	public int volte() {
		if (ogni == 0) {
			return 1;
		}
		int days = 0;
		for (int d = 0; d < CityCalendar.CYCLE; d++) {
			days += matura(Tempo.mese(d)) ? 1 : 0;
		}
		return Math.max(1, (days + ogni - 1) / ogni);
	}

	/** Whether on a day its branches are bare; the citrus, the loquat, the cactus and the caper keep their leaves, or have none to lose. */
	public boolean spoglio(long day) {
		int month = Tempo.mese(day);
		return switch (this) {
			case MANDORLO -> month == 12;
			case FICO, MELOGRANO, GELSO -> month == 12 || month <= 2;
			case CAPPERO -> month == 12 || month <= 3;
			default -> false;
		};
	}

	/** Whether on a day it is in flower: the almond first of all, from the end of January to the first days of March. */
	public boolean fiorisce(long day) {
		int month = Tempo.mese(day);
		return switch (this) {
			case MANDORLO -> CityCalendar.cycleDay(day) <= 2;
			case LIMONE, ARANCIO -> month == 4 || month == 5;
			case MELOGRANO -> month == 5 || month == 6;
			case FICODINDIA -> month == 5 || month == 6;
			case CAPPERO -> month >= 5 && month <= 8;
			default -> false;
		};
	}
}
