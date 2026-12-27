package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * Where the dog works, and how often she is right (phase 30 [DD-14]). At the ferries, where one gets on the coach for the airport, at the road block of the evening, along a street now and then, and on two mornings on the quay of the containers.
 * Pure.
 */
final class Fiuto {
	static final String NOME = "Bruma";

	/** How likely it is, out of a hundred, that she sits down before somebody who carries something, once a day for each place. */
	enum Dove {
		PORTO(40), AUTOSTAZIONE(40), BLOCCO(15), STRADA(3), BANCHINA(40);

		final int rischio;

		Dove(int risk) {
			rischio = risk;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	record Turno(Dove dove, double da, double a) {
	}

	private Fiuto() {
	}

	/** Where she is at an hour; null when she sleeps. On a feast nobody asks her anything. */
	static Turno turno(long day, double hour) {
		int week = CityCalendar.weekday(day);
		if (CityCalendar.solemn(day) || CityCalendar.quiet(day) || CityCalendar.holiday(day)) {
			return null;
		}
		Turno[] all = switch (week) {
			case 0, 4 -> new Turno[] {new Turno(Dove.PORTO, 8, 10.5), new Turno(Dove.PORTO, 16.5, 18.5)};
			case 1, 3 -> new Turno[] {new Turno(Dove.BANCHINA, 8.5, 12)};
			case 2, 6 -> new Turno[] {new Turno(Dove.AUTOSTAZIONE, 8, 10.5), new Turno(Dove.AUTOSTAZIONE, 15, 17)};
			default -> new Turno[] {new Turno(Dove.PORTO, 8, 10.5)};
		};
		for (Turno t : all) {
			if (hour >= t.da && hour < t.a) {
				return t;
			}
		}
		if ((week == 1 || week == 5) && hour >= 21) {
			return new Turno(Dove.BLOCCO, 21, 24);
		}
		return week == 3 && hour >= 18 && hour < 20 && Math.floorMod(CityHash.mix(day * 0x2545F491L), 2L) == 0 ? new Turno(Dove.STRADA, 18, 20) : null;
	}

	/** Whether she sits down before somebody who carries something: decided once, for the day and the place. */
	static boolean sente(long who, long day, Dove where) {
		return Math.floorMod(CityHash.mix(who ^ day * 0x9E3779B97F4A7C15L ^ where.ordinal() * 0x51ED27L), 100L) < where.rischio;
	}
}
