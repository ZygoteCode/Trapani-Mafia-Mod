package it.trapanimafia.sanita;

import java.util.Set;

/**
 * The three things for which time counts more than anything else (phase 27 [OS-22, OS-23, OS-24]): the heart, a stroke, a grave accident. From the first pain to the hospital the minutes are added up;
 * whoever gets there soon stays fewer days, and everybody gets out of it well. When the hospital of the province is not enough one goes on to Palermo, by the motorway. A guess of the game. Pure.
 */
public final class ReteTempo {
	/** How it goes: how many days one is kept. */
	public enum Esito {
		PRESTO(3), IN_TEMPO(4), TARDI(5);

		final int giorni;

		Esito(int days) {
			giorni = days;
		}

		public String key() {
			return "trapani_mafia.ospedale.tempo." + name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	private static final Set<String> RETI = Set.of("cuore", "ictus", "trauma");
	/** Loading and unloading, and the words in between, in minutes. */
	private static final int INTORNO = 9;
	/** How many minutes one square of the bar is, and how many there are. */
	private static final int QUADRO = 10, QUADRI = 12;

	private ReteTempo() {
	}

	/** Whether the minutes count for a condition. */
	public static boolean conta(Condizione c) {
		return c != null && RETI.contains(c.rete()) && c.livello() == 1;
	}

	/** From the first pain to the door of the hospital: the hours one has waited, the road of the ambulance, the trip. */
	public static int minuti(double waited, int road, int trip) {
		return (int) Math.round(Math.clamp(waited, 0, 6) * 60) + road + INTORNO + trip;
	}

	public static Esito esito(int minutes) {
		return minutes <= 60 ? Esito.PRESTO : minutes <= 120 ? Esito.IN_TEMPO : Esito.TARDI;
	}

	/** The minutes as a row of little squares. */
	public static String barra(int minutes) {
		int full = Math.clamp((minutes + QUADRO / 2) / QUADRO, 1, QUADRI);
		return "█".repeat(full) + "░".repeat(QUADRI - full);
	}

	/** How long it takes to Palermo from a hospital of the province: the crow's way, a third more, at the speed of a motorway; from an island one flies. */
	public static int palermo(Presidio from) {
		if (from.isola()) {
			return 55;
		}
		double km = Math.hypot(from.x() - 73_900, from.z() + 9_800) / 1000 * 1.45; // about where the great hospital of Palermo is from the origin of the map
		return (int) Math.round(Math.max(35, km / 100 * 60 + 8));
	}
}
