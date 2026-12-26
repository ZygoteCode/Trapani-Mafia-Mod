package it.trapanimafia.forze;

import it.trapanimafia.core.CityWeather.Wind;

import java.util.ArrayList;
import java.util.List;

/**
 * The flag on the pole of a yard (phase 28 [FA-3]): green, white and red, two blocks and a half long, how it hangs on a day without wind and how it stands in the maestrale. Worked out from the clock alone, so that everybody sees the same.
 * Pure.
 */
public final class Drappo {
	public static final double LUNGO = 2.7, ALTO = 1.8;
	/** The foot and the top of the way it makes along the pole, over the ground. */
	public static final double PIEDE = 1.4, CIMA = 8.5;
	private static final int STRISCE = 12, FILE = 3;
	private static final int[] COLORI = {0x2C8A4B, 0xF2F0E8, 0xC4342D};
	/** The plain red one of the range (phase 28 [FA-23]). */
	public static final int[] ROSSA = {0xC4342D, 0xCB3A32, 0xC4342D};

	/** Four corners and a colour. */
	public record Faccia(double[][] punti, int colore) {
	}

	private Drappo() {
	}

	/** How stretched it is by the wind, from 0 to 1. */
	static double teso(Wind wind) {
		return switch (wind) {
			case CALMO -> 0.42;
			case SCIROCCO -> 0.78;
			case MAESTRALE -> 1;
		};
	}

	/** Which way the wind blows to: {x, z}. */
	static double[] verso(Wind wind) {
		return switch (wind) {
			case CALMO -> new double[] {0.94, 0.34};
			case SCIROCCO -> new double[] {-0.64, -0.77};
			case MAESTRALE -> new double[] {0.77, 0.64};
		};
	}

	/**
	 * The cloth.
	 *
	 * @param x    the middle of the pole
	 * @param y    the ground it stands on
	 * @param high how high it is on it, from 0 to 1
	 */
	public static List<Faccia> disegno(double x, double y, double z, double high, double seconds, Wind wind) {
		return disegno(x, y, z, high, seconds, wind, COLORI);
	}

	public static List<Faccia> disegno(double x, double y, double z, double high, double seconds, Wind wind, int[] colours) {
		List<Faccia> out = new ArrayList<>(STRISCE * FILE);
		double[][][] net = new double[STRISCE + 1][FILE + 1][];
		double pull = teso(wind), quick = 2.2 + 4.2 * pull;
		double[] to = verso(wind);
		double top = y + PIEDE + ALTO + (CIMA - PIEDE - ALTO) * high;
		for (int i = 0; i <= STRISCE; i++) {
			double s = i / (double) STRISCE;
			for (int j = 0; j <= FILE; j++) {
				double t = j / (double) FILE;
				// it hangs from its upper corner: the farther from the pole, the lower, and the more it waves
				double droop = (1 - pull) * 1.05 + 0.05 * Math.sin(seconds * 0.9 + s * 2);
				double out1 = LUNGO * s * Math.cos(droop) + 0.08, down = LUNGO * s * Math.sin(droop) * (1 - 0.18 * t);
				double wave = (0.05 + 0.24 * pull) * s * Math.sin(seconds * quick - s * 7.5 + t * 0.9) + (1 - pull) * 0.22 * s * Math.sin(s * 9 + t);
				net[i][j] = new double[] {x + to[0] * out1 - to[1] * wave, top - ALTO * t - down, z + to[1] * out1 + to[0] * wave};
			}
		}
		for (int i = 0; i < STRISCE; i++) {
			for (int j = 0; j < FILE; j++) {
				out.add(new Faccia(new double[][] {net[i][j], net[i + 1][j], net[i + 1][j + 1], net[i][j + 1]}, colours[i * 3 / STRISCE]));
			}
		}
		return out;
	}
}
