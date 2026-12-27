package it.trapanimafia.sanita;

/**
 * A helicopter that only has a look (phase 29 [AR-44]): it comes in a straight line, goes round a point leaning inwards, a little lower than it came, and goes away in a straight line. It never comes down. Pure.
 *
 * @param y      how high it goes round, in blocks of the world; it comes and goes {@link #ALTO} higher
 * @param da     the angle at which it meets the circle, in radians: 0 is east of the middle, a quarter of a turn south
 * @param verso  1 when it goes round to its right, -1 to its left
 * @param prima  how long the straight line is before the circle, {@code dopo} after it, in blocks
 * @param giri   how many times it goes round
 */
public record Giro(double cx, double cz, double y, double raggio, double da, int verso, double prima, double dopo, double giri, long parte) implements Tragitto {
	/** Blocks a tick; how much higher it is on the way in and out; in how many ticks it leans over, and by how many degrees. */
	static final double PASSO = 1.55, ALTO = 9, PIEGA = 26, SBANDA = 21;

	private double tondo() {
		return 2 * Math.PI * raggio * giri;
	}

	@Override
	public int lungo() {
		return (int) Math.ceil((prima + tondo() + dopo) / PASSO);
	}

	/** The tick, from its beginning, at which it has gone most of the way round: by then it has seen what there was to see. */
	public int visto() {
		return (int) ((prima + tondo() * 0.75) / PASSO);
	}

	/** The way round {@code cx, cz} of who passes over a point first: from behind it, over it, to where that line touches the circle. */
	public static Giro sopra(double px, double pz, double cx, double cz, double y, double radius, int hand, double behind, double after, double turns, long starts) {
		double dx = px - cx, dz = pz - cz, far = Math.max(radius + 1, Math.hypot(dx, dz)), from = Math.atan2(dz, dx), to = Math.sqrt(far * far - radius * radius);
		// of the two points where a line through it touches the circle, the one from which one goes on round the way one wants to
		return new Giro(cx, cz, y, radius, from + hand * Math.acos(radius / far), hand, to + behind, after, turns, starts);
	}

	@Override
	public Rotta.Punto at(double gone) {
		double s = Math.clamp(gone, 0, lungo()) * PASSO, round = prima + tondo(), a = da + verso * Math.clamp(s - prima, 0, tondo()) / raggio;
		double tx = -Math.sin(a) * verso, tz = Math.cos(a) * verso, along = s < prima ? s - prima : s > round ? s - round : 0;
		double lean = Rotta.liscio((s - prima) / PASSO / PIEGA + 0.5) * Rotta.liscio((round - s) / PASSO / PIEGA + 0.5);
		double low = Rotta.liscio(s / Math.max(1, prima)) * Rotta.liscio((round + dopo - s) / Math.max(1, dopo));
		return new Rotta.Punto(cx + raggio * Math.cos(a) + tx * along, y + ALTO * (1 - low), cz + raggio * Math.sin(a) + tz * along, (float) Math.toDegrees(Math.atan2(-tx, tz)), (float) (5 - 2 * lean), (float) (verso * SBANDA * lean), 1, false);
	}

	@Override
	public String scritta() {
		return "g;" + cx + ";" + cz + ";" + y + ";" + raggio + ";" + da + ";" + verso + ";" + prima + ";" + dopo + ";" + giri + ";" + parte;
	}

	static Giro leggi(String s) {
		String[] v = s.split(";");
		if (v.length != 11 || !v[0].equals("g")) {
			return null;
		}
		try {
			double[] n = new double[9];
			for (int k = 0; k < 9; k++) {
				n[k] = Double.parseDouble(v[k + 1]);
			}
			return new Giro(n[0], n[1], n[2], n[3], n[4], (int) n[5], n[6], n[7], n[8], Long.parseLong(v[10]));
		} catch (NumberFormatException e) {
			return null;
		}
	}
}
