package it.trapanimafia.civic;

import java.util.List;

/**
 * The shifts of a player in the road crew of the Comune (phase 19 [UL-43]): two jobs, each a row of numbered gestures done in order with the tool the foreman
 * hands over: a pothole (the barriers, the shovel, the hot asphalt, the roller) and a dark street lamp (the barriers, the ladder, the bulb). Paid by the hour
 * of the game, never less than the job's least, and a point of esteem in the town. Pure.
 */
public final class TurnoCantiere {
	/** Cents for an hour of the game, and the least a job pays. */
	public static final long ORA = 900, MINIMO = 600;

	public enum Gesto {
		TRANSENNE, PALA, BITUME, RULLO, SCALA, LAMPADINA
	}

	public enum Lavoro {
		BUCA(List.of(Gesto.TRANSENNE, Gesto.PALA, Gesto.BITUME, Gesto.RULLO)), LAMPIONE(List.of(Gesto.TRANSENNE, Gesto.SCALA, Gesto.LAMPADINA));

		public final List<Gesto> gesti;

		Lavoro(List<Gesto> gesti) {
			this.gesti = gesti;
		}
	}

	private TurnoCantiere() {
	}

	/** The gesture to do now, after so many done; null when the job is finished. */
	public static Gesto next(Lavoro job, int done) {
		return done >= 0 && done < job.gesti.size() ? job.gesti.get(done) : null;
	}

	/** Whether a gesture is the right one now: never one ahead, never one again. */
	public static boolean accepts(Lavoro job, int done, Gesto g) {
		return next(job, done) == g;
	}

	public static boolean finished(Lavoro job, int done) {
		return done >= job.gesti.size();
	}

	/** The pay of a job by the ticks of the game it took: by the hour, never less than the least. */
	public static long pay(long ticks) {
		return Math.max(MINIMO, Math.round(ticks / 1000.0 * ORA));
	}
}
