package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.Locale;
import java.util.UUID;

/**
 * Somebody who goes to the hospital again and again (phase 27 [OS-37]): three mornings a week to the armchairs of the dialysis, or one a week for what everybody calls «the treatments». Nothing more is said of it. Pure.
 *
 * @param gruppo which mornings: for the first kind 0 Monday, Wednesday, Friday, 1 the others; for the second the day of the week
 */
public record TerapiaPeriodica(Tipo tipo, int gruppo) {
	public enum Tipo {
		DIALISI, CURE;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** What somebody has, by who they are and how old; null for nearly everybody. */
	public static TerapiaPeriodica di(UUID who, int age) {
		long h = CityHash.mix(who.getMostSignificantBits() * 31 ^ who.getLeastSignificantBits() ^ 0x5A17L);
		if (age >= 45 && Math.floorMod(h, (long) Territorio.numero("terapie", "dialisi_ogni")) == 0) {
			return new TerapiaPeriodica(Tipo.DIALISI, (int) (h >>> 40 & 1));
		}
		if (age >= 35 && Math.floorMod(h >>> 8, (long) Territorio.numero("terapie", "cure_ogni")) == 1) {
			return new TerapiaPeriodica(Tipo.CURE, (int) Math.floorMod(h >>> 40, 5L));
		}
		return null;
	}

	/** Whether it is one of their mornings. */
	public boolean oggi(long day) {
		int week = CityCalendar.weekday(day);
		return tipo == Tipo.DIALISI ? week < 6 && week % 2 == gruppo : week == gruppo;
	}

	public static boolean ora(double hour) {
		return hour >= Territorio.numero("terapie", "dalle") && hour < Territorio.numero("terapie", "alle");
	}
}
