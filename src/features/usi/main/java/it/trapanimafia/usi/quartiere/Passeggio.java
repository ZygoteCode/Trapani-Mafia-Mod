package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.CityHash;

/**
 * The evening on the streets of the shops (phase 22 [CO-11]): between five and nine Via Fardella and the Corso fill with people who look at the windows and carry bags home; most of them before eight,
 * more on Friday and Saturday, more again in December. Worked out from the census. Pure but for the streets.
 */
public final class Passeggio {
	static final double DALLE = 17, ALLE = 21;
	static final String[] VIE = {"Via Giovanbattista Fardella", "Corso Vittorio Emanuele", "Via Giuseppe Garibaldi", "Via Torrearsa"};

	private Passeggio() {
	}

	public static void register() {
		Programme.register(Passeggio::duty);
	}

	/** How many in a thousand go on a day. */
	static int quanti(long day) {
		int w = CityCalendar.weekday(day);
		return (w == 6 ? 12 : w == 4 || w == 5 ? 44 : 26) + (Tempo.mese(day) == 12 ? 24 : 0);
	}

	/** From when to when somebody goes, or null when they stay at home: three in five are back by eight. */
	static double[] quando(Resident r, long day) {
		int age = r.identity().age();
		if (!r.alive || age < 16 || age > 78 || r.profession() == Profession.BAMBINO || !r.faction.isEmpty() || CityCalendar.quiet(day)) {
			return null;
		}
		long h = CityHash.mix(r.id().getMostSignificantBits() ^ day * 0x9E3779B97F4A7C15L ^ 0xC011L);
		if (Math.floorMod(h, 1000L) >= quanti(day)) {
			return null;
		}
		double from = DALLE + Math.floorMod(h >>> 12, 100L) / 100.0 * (Math.floorMod(h >>> 24, 5L) < 3 ? 1.6 : 2.8);
		return new double[] {from, Math.min(ALLE, from + 0.7 + Math.floorMod(h >>> 32, 60L) / 100.0)};
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < DALLE || hour >= ALLE) {
			return null;
		}
		double[] when = quando(r, day);
		CityRepository.Loaded city = CityRepository.get();
		if (when == null || hour < when[0] || hour >= when[1] || city == null || r.home() == null) {
			return null;
		}
		long h = CityHash.mix(r.id().getLeastSignificantBits() ^ day);
		int[] at = city.streetMidpointNear(VIE[(int) Math.floorMod(h, 7L) % VIE.length], r.home().doorX(), r.home().doorZ(), 900);
		return at == null ? null : new Programme.Duty(Activity.PASSEGGIATA, at[0] + (int) Math.floorMod(h >>> 8, 61L) - 30, at[1] + (int) Math.floorMod(h >>> 20, 7L) - 3);
	}
}
