package it.trapanimafia.sanita;

/**
 * The road to the hospital (phase 27 [OS-5], [NC2-19]): when it is near one lies there and sees all of it; when it is long, after a while one shuts one's eyes and opens them at the end. Whoever would rather stay awake says so, and stays: as
 * long as there is a road to drive on without going out of the map of those parts. Pure.
 */
public final class Trasporto {
	/** So many blocks go by before anybody is tired of it; after how many ticks one shuts one's eyes; how much longer who stays awake is driven, where the road goes out of the map. */
	static final double VICINO = 1_000;
	public static final int OCCHI = 24 * 20, SVEGLIO = 75 * 20;

	/**
	 * @param secondi how long all of it takes, awake; {@code minuti} what a watch says
	 * @param stacco  after how many ticks the eyes shut, 0 for never; {@code tutto} whether who stays awake is driven to the door
	 */
	public record Viaggio(double metri, int secondi, int stacco, int minuti, boolean tutto) {
	}

	private Trasporto() {
	}

	/** @param metri how long the road is; {@code strada} whether all of it is on one map; {@code sirena} whether one runs */
	public static Viaggio di(double metri, boolean strada, boolean sirena) {
		int minutes = (int) Math.max(1, Math.round(metri / 1000 * (sirena ? 1.05 : 1.45)));
		return new Viaggio(metri, (int) Math.round(metri / (sirena ? 12.4 : 9.5)), metri <= VICINO && strada ? 0 : OCCHI, minutes, strada);
	}

	/** When the eyes shut in earnest. @param rifiuta whether one has said that one stays awake; 0 for never */
	public static int stacco(Viaggio v, boolean rifiuta) {
		return !rifiuta ? v.stacco : v.tutto ? 0 : SVEGLIO;
	}
}
