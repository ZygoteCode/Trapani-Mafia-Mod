package it.trapanimafia.economy;

/** Euro formatting in the Italian style ("€ 1.234,50"). Amounts are always handled in cents. */
public final class Money {
	private Money() {
	}

	public static String format(long cents) {
		boolean negative = cents < 0;
		long abs = Math.abs(cents);
		long euros = abs / 100;
		long rest = abs % 100;
		String e = Long.toString(euros);
		StringBuilder grouped = new StringBuilder();
		for (int i = 0; i < e.length(); i++) {
			if (i > 0 && (e.length() - i) % 3 == 0) {
				grouped.append('.');
			}
			grouped.append(e.charAt(i));
		}
		return (negative ? "-€ " : "€ ") + grouped + "," + (rest < 10 ? "0" : "") + rest;
	}

	public static long euros(double value) {
		return Math.round(value * 100);
	}
}
