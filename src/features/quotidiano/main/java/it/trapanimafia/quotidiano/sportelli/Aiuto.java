package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The telephone of somebody old and the site of an office (phase 32 [AD-12]): where the sheet with the number is; the six figures that come by message and are good for half a minute; the page with one button that goes on and three that
 * do not; and the telephone that rings at the end, with a voice that would like the figures read out. Pure.
 */
final class Aiuto {
	/** Where they may keep the sheet; the buttons of the page; the answers to the voice. */
	static final List<String> POSTI = List.of("frigorifero", "biscotti", "calendario", "cassetto"), TASTI = List.of("avanti", "esperienza", "indietro", "partner"), RISPOSTE = List.of("riattacca", "leggo", "richiami");
	/** For how long a number is good, in ticks. */
	static final int SCADE = 20 * 26;
	static final int PASSI = 4;

	final long seme;
	int passo, sbagli, codici;
	long mandato;

	Aiuto(long seme) {
		this.seme = seme;
	}

	private long tiro(int salt, int of) {
		return Math.floorMod(CityHash.mix(seme * 0x9E3779B97F4A7C15L + salt * 6_151L), (long) of);
	}

	/** Where the sheet really is. */
	String posto() {
		return POSTI.get((int) tiro(1, POSTI.size()));
	}

	/** The figures of the last message. */
	String codice() {
		return String.format("%06d", tiro(100 + codici, 1_000_000));
	}

	/** Three to choose among: two of the figures change places, one changes. */
	List<String> codiciSimili() {
		String right = codice();
		char[] a = right.toCharArray(), b = right.toCharArray();
		int k = (int) tiro(7 + codici, 5);
		char c = a[k];
		a[k] = a[k + 1];
		a[k + 1] = c;
		int j = (int) tiro(17 + codici, 6);
		b[j] = (char) ('0' + (b[j] - '0' + 3 + (int) tiro(27, 5)) % 10);
		String x = new String(a).equals(right) ? alt(right) : new String(a), y = new String(b);
		List<String> out = new ArrayList<>(List.of(x, y));
		out.add((int) tiro(37 + codici, 3), right);
		return out;
	}

	private static String alt(String s) {
		return s.substring(0, 5) + (char) ('0' + (s.charAt(5) - '0' + 1) % 10);
	}

	/** The buttons of the page, in the order they come this time. */
	List<String> tasti() {
		List<String> out = new ArrayList<>(TASTI);
		java.util.Collections.rotate(out, (int) tiro(3, 4));
		return out;
	}

	void manda(long now) {
		codici++;
		mandato = now;
	}

	boolean scaduto(long now) {
		return now - mandato > SCADE;
	}

	/**
	 * Something is chosen.
	 *
	 * @return the word for what has happened: {@code bene}, {@code no} (one tries again), {@code scaduto} (another message)
	 */
	String fa(String what, long now) {
		switch (passo) {
			case 0 -> {
				if (!what.equals(posto())) {
					sbagli++;
					return "no";
				}
				manda(now);
			}
			case 1 -> {
				if (scaduto(now)) {
					manda(now);
					return "scaduto";
				}
				if (!what.equals(codice())) {
					sbagli++;
					manda(now);
					return "no";
				}
			}
			case 2 -> {
				if (!what.equals("avanti")) {
					sbagli++;
					return "no";
				}
			}
			case 3 -> {
				if (what.equals("leggo")) { // they do not let one: nothing is ever read out
					sbagli++;
					return "no";
				}
			}
			default -> {
				return "no";
			}
		}
		passo++;
		return "bene";
	}

	boolean finito() {
		return passo >= PASSI;
	}
}
