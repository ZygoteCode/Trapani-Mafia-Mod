package it.trapanimafia.events.traslochi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

/**
 * The removal of a player (phase 21 [CI-11]): the day, whether a firm does it or one does it alone with a hired van, how many boxes are in. Nine to one; what is left waits for the next morning, with
 * the van to be paid again. Pure.
 */
public record Trasloco(boolean ditta, long giorno, int scatole, int portate, boolean fatto) {
	public static final Codec<Trasloco> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.BOOL.fieldOf("ditta").forGetter(Trasloco::ditta), Codec.LONG.fieldOf("giorno").forGetter(Trasloco::giorno),
			Codec.INT.fieldOf("scatole").forGetter(Trasloco::scatole), Codec.INT.optionalFieldOf("portate", 0).forGetter(Trasloco::portate), Codec.BOOL.optionalFieldOf("fatto", false).forGetter(Trasloco::fatto)).apply(i, Trasloco::new));
	public static final double DALLE = 9, ALLE = 13;
	/** The van for a day; what a firm takes for coming and for each box; the van of one day more; all in cents. */
	public static final long FURGONE = 4_500, DITTA = 6_000, SCATOLA = 1_200, ANCORA = 2_000;
	/** Within how many days from the keys one still thinks of it. */
	public static final int ENTRO = 21;

	/** How many boxes there are for a home of so many metres. */
	public static int scatole(int metres) {
		return Math.clamp(3 + metres / 18, 5, 12);
	}

	public static long costo(boolean firm, int boxes) {
		return firm ? DITTA + SCATOLA * boxes : FURGONE;
	}

	/** The day one can choose: tomorrow, the Saturday to come, the Sunday to come. */
	public static long giorno(int choice, long today) {
		if (choice == 0) {
			return today + 1;
		}
		long d = today + 1;
		while (CityCalendar.weekday(d) != (choice == 1 ? 5 : 6)) {
			d++;
		}
		return d;
	}

	/** Whether the whole building hears it at the only hour it sleeps. */
	public static boolean disturba(long day) {
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day);
	}

	/** How many boxes a firm has taken in by an hour: all of them before noon. */
	public int daSoli(double hour) {
		return (int) Math.clamp((hour - DALLE) / 2.6 * scatole, 0, scatole);
	}

	public Trasloco porta(int boxes) {
		int n = Math.clamp(boxes, portate, scatole);
		return new Trasloco(ditta, giorno, scatole, n, n >= scatole);
	}

	public Trasloco domani() {
		return new Trasloco(ditta, giorno + 1, scatole, portate, fatto);
	}
}
