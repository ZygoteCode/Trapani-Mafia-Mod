package it.trapanimafia.events.chiesa;

/**
 * A game at the table football (phase 23 [CC-20]): the ball goes from one side to the other, faster after each goal, and one shoots when it is before the forward. Who misses gives the ball to the other
 * side, who scores more often than not. To three. Pure.
 *
 * @param mie   the goals of the player; {@code sue} those of the child; {@code da} since which tick this ball is on the table
 */
public record Balilla(int mie, int sue, long da) {
	public static final int A = 3, LARGO = 6;
	/** How near the middle the ball has to be. */
	private static final double PORTA = 1.05;

	public static Balilla nuova(long now) {
		return new Balilla(0, 0, now);
	}

	/** Where the ball is, from -LARGO to LARGO: it goes and comes back. */
	public double palla(long now) {
		double speed = 0.34 + 0.07 * (mie + sue), way = (now - da) * speed % (4 * LARGO);
		return way < 2 * LARGO ? way - LARGO : 3 * LARGO - way;
	}

	/** A shot at a moment. @param luck a number from 0 to 99: whether the other side scores after a miss */
	public Balilla tiro(long now, int luck) {
		return Math.abs(palla(now)) <= PORTA ? new Balilla(mie + 1, sue, now + 6) : new Balilla(mie, sue + (luck < 62 ? 1 : 0), now + 6);
	}

	public boolean finita() {
		return mie >= A || sue >= A;
	}

	/** How it is drawn above the bar: the ball between the two goals. */
	public String campo(long now) {
		StringBuilder out = new StringBuilder("[");
		int at = (int) Math.round(palla(now));
		for (int k = -LARGO; k <= LARGO; k++) {
			out.append(k == at ? '●' : k == 0 ? '|' : '·');
		}
		return out.append(']').toString();
	}
}
