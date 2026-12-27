package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Allerte.Livello;
import it.trapanimafia.core.provincia.Allerte.Motivo;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.world.gen.CityHash;

import java.util.Locale;

/**
 * The forecast of the next days (phase 32 [NC3-121]), and the state of the sea hour by hour, that flags, rods and boats go by. The weather itself stays as it always was, day by day ({@link Tempo}): a month here is two or three days, and
 * a storm that lasted three would eat it. What is said of a day is what it will be, less and less surely the farther it is: when it is wrong, it says what that same day was like another year. What is said of today is always right. Pure.
 */
public final class Previsione {
	/** How the sea is, from the pond to the one nobody goes out in. */
	public enum Mare {
		CALMO, POCO_MOSSO, MOSSO, MOLTO_MOSSO, AGITATO;

		public String key() {
			return name().toLowerCase(Locale.ROOT);
		}

		Mare piu(int by) {
			return values()[Math.clamp(ordinal() + by, 0, values().length - 1)];
		}
	}

	/** What is said of a day: the weather, the alert, how sure they are of it (in hundredths), whether it will really be so. */
	public record Giorno(long day, Wind vento, int pioggia, int massima, Livello livello, Motivo motivo, Mare mare, int fiducia, boolean esatta) {
	}

	/** A quarter of a day: the night, the morning, the afternoon, the evening. */
	public record Quarto(int da, Wind vento, int pioggia, Mare mare) {
	}

	/** How sure one is of today, of tomorrow, and so on: as often as it turns out to be so. */
	static final int[] FIDUCIA = {100, 97, 90, 74, 60};
	/** How often the weather that is told is really that of the day. The other times it is that of another year, that four times in ten nobody could tell from it: together they make what is said above. */
	private static final int[] GIUSTA = {100, 95, 84, 58, 35};
	public static final int GIORNI = FIDUCIA.length;

	private Previsione() {
	}

	/** What is said on a day of the one that comes so many days after. */
	public static Giorno di(long today, int ahead) {
		int k = Math.clamp(ahead, 0, GIORNI - 1);
		long day = today + k;
		boolean right = Math.floorMod(CityHash.mix(day * 0x9E3779B97F4A7C15L + k * 0x71L), 100L) < GIUSTA[k];
		// a mistake is a day that has been, at this time of the year, another year
		long said = right ? day : day + CityCalendar.CYCLE * (1 + Math.floorMod(CityHash.mix(day * 31 + k), 40L));
		Tempo.Giorno w = Tempo.di(said);
		Allerte.Allerta a = Allerte.di(said);
		boolean same = said == day || simile(Tempo.di(day), w);
		return new Giorno(day, w.vento(), w.pioggia(), w.massima(), a.livello(), a.motivo(), mare(said, 12), FIDUCIA[k], same);
	}

	/** Whether nobody would notice the difference. */
	static boolean simile(Tempo.Giorno a, Tempo.Giorno b) {
		return a.vento() == b.vento() && a.pioggia() >= 2 == b.pioggia() >= 2 && Math.abs(a.massima() - b.massima()) <= 4;
	}

	/** Whether what was said yesterday of today has turned out wrong. */
	public static boolean sbagliata(long today) {
		return !di(today - 1, 1).esatta;
	}

	/** The sea at an hour of a day. */
	public static Mare mare(long day, double hour) {
		Tempo.Giorno w = Tempo.di(day);
		Allerte.Allerta a = Allerte.di(day);
		int month = Tempo.mese(day), roll = (int) Math.floorMod(CityHash.mix(day * 0x5EAL + 11), 100L);
		boolean winter = month >= 11 || month <= 3;
		Mare base = switch (w.vento()) {
			case MAESTRALE -> a.motivo() == Motivo.VENTO && a.almeno(Livello.ARANCIONE) ? Mare.AGITATO : Mare.MOLTO_MOSSO;
			case SCIROCCO -> roll < 55 ? Mare.MOSSO : Mare.POCO_MOSSO;
			case CALMO -> winter ? roll < 45 ? Mare.POCO_MOSSO : roll < 78 ? Mare.MOSSO : Mare.CALMO : roll < 62 ? Mare.CALMO : roll < 93 ? Mare.POCO_MOSSO : Mare.MOSSO;
		};
		int by = w.pioggia() >= 28 ? 1 : 0;
		if (w.vento() != Wind.MAESTRALE) { // at dawn it is flatter; in the afternoon the breeze lifts it
			by += hour < 8 ? -1 : hour >= 13 && hour < 18 && !winter && roll % 2 == 0 ? 1 : 0;
		} else if (hour >= 20) {
			by--;
		}
		Mare now = base.piu(by);
		return w.vento() != Wind.MAESTRALE && now.ordinal() > Mare.MOLTO_MOSSO.ordinal() ? Mare.MOLTO_MOSSO : now;
	}

	/** The four quarters of a day. */
	public static Quarto[] quarti(long day) {
		Quarto[] out = new Quarto[4];
		for (int k = 0; k < 4; k++) {
			int rain = 0;
			for (double h = k * 6 + 0.5; h < k * 6 + 6; h++) {
				rain = Math.max(rain, Allerte.piove(day, h));
			}
			out[k] = new Quarto(k * 6, Tempo.di(day).vento(), rain, mare(day, k * 6 + 3));
		}
		return out;
	}
}
