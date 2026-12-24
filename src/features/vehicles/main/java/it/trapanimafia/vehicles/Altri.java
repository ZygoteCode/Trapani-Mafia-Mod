package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Coda;
import it.trapanimafia.core.provincia.Tempo;

import java.util.UUID;

/**
 * The others who call for the same vehicle, for who plays alone [NC2-20]: at the hours when everybody goes home, on a wet evening, on a day of strike, some of the taxis are somebody else's, and the tow truck is with another car. They call,
 * they are served, they get off, as players do. The hours are pure.
 */
final class Altri {
	private static final long NOME = 0x416C747269L;
	private final int mezzi, durata;
	private long prossimo;

	/** @param mezzi how many vehicles there are; {@code durata} for about how many ticks each of the others keeps one */
	Altri(int mezzi, int durata) {
		this.mezzi = mezzi;
		this.durata = durata;
	}

	/** How many of ten vehicles others have at an hour. */
	static int decimi(long day, double hour, boolean strike, boolean rain) {
		int week = CityCalendar.weekday(day), much = hour >= 7.5 && hour < 9 || hour >= 12.7 && hour < 14 || hour >= 18 && hour < 20.5 ? 5 : hour >= 1 && hour < 6 ? 0 : 2;
		if ((week == 4 || week == 5) && (hour >= 21.5 || hour < 1)) {
			much = 7;
		}
		return Math.min(10, much + (strike ? 5 : 0) + (rain ? 3 : 0));
	}

	private static boolean altro(UUID who) {
		return who.getMostSignificantBits() == NOME;
	}

	/** Now and then: some get off, some call. */
	void vivono(Coda<UUID> queue, long now, long day, double hour, boolean strike) {
		int out = 0;
		for (UUID u : queue.fuoriDa(0, now)) {
			if (altro(u)) {
				out++;
			}
		}
		for (UUID u : queue.fuoriDa(durata, now)) {
			if (altro(u)) {
				queue.libera(u);
				out--;
			}
		}
		int wanted = (int) Math.round(mezzi * decimi(day, hour, strike, Tempo.di(day).pioggia() >= 8) / 10.0);
		for (UUID u : queue.fila(now)) {
			out += altro(u) ? 1 : 0;
		}
		for (; out < wanted; out++) {
			long n = prossimo++;
			queue.chiama(new UUID(NOME, n), 0, 200 + Math.floorMod(n * 7_919, 1_300), now - Math.floorMod(n * 131, durata));
		}
	}

	void dimentica() {
		prossimo = 0;
	}
}
