package it.trapanimafia.silvestro;

/**
 * How a bang gets to somebody (phase 31 [CB-9]): near, as it is; from some streets away, or from behind a shut window, only what is deep of it; and always after the light, because sound walks. Pure.
 */
public final class Udito {
	/** Blocks in a tick: three hundred and forty metres in a second. */
	public static final double PASSO = 17;
	/** Up to where one hears it as it is, and up to where one hears it at all, for each of the five. */
	private static final double[] VICINO = {0, 20, 40, 60, 80, 105}, FINE = {0, 28, 110, 190, 300, 420};
	/** From how far off the far one seems to come. */
	public static final double DA = 24;

	/** What somebody hears: whether it is only the deep of it, how loud from 0 to 1, after how many ticks. */
	public record Sentito(boolean sordo, float forte, int dopo) {
	}

	private Udito() {
	}

	/** Null when nothing is heard. {@code inside} under a roof. */
	public static Sentito di(int loud, double far, boolean inside) {
		int k = Math.clamp(loud, 1, 5);
		if (far >= FINE[k]) {
			return null;
		}
		int late = (int) Math.round(far / PASSO);
		if (far > VICINO[k]) {
			return new Sentito(true, (float) ((inside ? 0.4 : 0.75) * Math.pow(1 - (far - VICINO[k]) / (FINE[k] - VICINO[k]), 1.4) * (0.5 + 0.1 * k)), late);
		}
		float near = (float) (1 - 0.5 * far / VICINO[k]);
		return inside ? new Sentito(true, near * (0.35f + 0.1f * k), late) : new Sentito(false, near, late);
	}
}
