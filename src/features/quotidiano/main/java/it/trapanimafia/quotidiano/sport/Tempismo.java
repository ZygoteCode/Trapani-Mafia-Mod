package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.core.TrapaniConfig;

/**
 * How right one has been with the moment (phase 32 [NC3-104]): the same for every match. One in the middle of the green, nothing outside of it; how wide the green is, each chooses ({@code everyday.timing}). Pure, but for the option.
 */
public final class Tempismo {
	private Tempismo() {
	}

	/** How much wider the time to be right is: three sizes. */
	public static double largo() {
		return switch (TrapaniConfig.get().everyday.timing) {
			case "largo" -> 1.6;
			case "stretto" -> 0.7;
			default -> 1;
		};
	}

	/** From nought to one: how good a hit is that comes so many ticks from the best one, when {@code within} ticks are allowed. */
	public static double di(double off, double within) {
		double w = within * largo(), a = Math.abs(off);
		return a >= w ? 0 : a <= w * 0.2 ? 1 : 1 - (a - w * 0.2) / (w * 0.8);
	}
}
