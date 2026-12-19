package it.trapanimafia.residents.model;

/**
 * What a body does with its hands: the habit it keeps up (reading, fanning itself), over it what it does once (a wave), and between the two
 * the talking hands of who has something to say. The server tells it to the clients in one number; each side measures the time on the
 * ticks of its own body.
 */
public final class Gesti {
	/** How long it takes to pass from one thing to another, in ticks. */
	private static final float PASSAGE = 6;
	private static final int LONG_AGO = -1000;

	private int number;
	private Gesto habit, before, act;
	private int habitSince = LONG_AGO, actSince = LONG_AGO, speaksFrom = LONG_AGO, speaksTo = LONG_AGO;

	/** The number after that one which says to keep up a habit; null for none. */
	public static int keep(int number, Gesto habit) {
		return number & ~0xFF | (habit == null ? 0 : habit.ordinal() + 1);
	}

	/** The number after that one which says to do something once. */
	public static int once(int number, Gesto act) {
		return number & 0xFF | act.ordinal() + 1 << 8 | ((number >>> 16) + 1 & 0x7FFF) << 16;
	}

	/** Takes in the number that has come, at a tick of the body; what was done before the body was there is over. */
	public void take(int next, int tick) {
		Gesto now = Gesto.byNumber((next & 0xFF) - 1);
		if (now != habit) {
			before = habit;
			habit = now;
			habitSince = tick == 0 ? LONG_AGO : tick;
		}
		if (next >>> 16 != number >>> 16) {
			act = Gesto.byNumber((next >>> 8 & 0xFF) - 1);
			actSince = tick == 0 ? LONG_AGO : tick;
		}
		number = next;
	}

	/** Something is being said, from a tick to another. */
	public void speak(int from, int to) {
		// one line after another: the hands do not stop in between
		if (from > speaksTo) {
			speaksFrom = from;
		}
		speaksTo = to;
	}

	/** What is kept up, or null. */
	public Gesto habit() {
		return habit;
	}

	/** What was kept up before, or null. */
	public Gesto before() {
		return before;
	}

	/** How far it is from the habit before to the one of now, 0 to 1. */
	public float passage(float time) {
		return Math.clamp((time - habitSince) / PASSAGE, 0f, 1f);
	}

	/** What is being done once, or null when it is over. */
	public Gesto act(float time) {
		return act != null && time >= actSince && time < actSince + act.ticks() ? act : null;
	}

	/** How long ago it began, in ticks. */
	public float age(float time) {
		return time - actSince;
	}

	/** How much the body is doing it, 0 to 1: it comes and goes gently. */
	public float weight(float time) {
		return act(time) == null ? 0 : Math.clamp(Math.min(time - actSince, actSince + act.ticks() - time) / PASSAGE, 0f, 1f);
	}

	/** How much the hands are talking, 0 to 1: not at all when they are busy with something else. */
	public float talk(float time) {
		return habit != null && !habit.free() ? 0 : Math.clamp(Math.min(time - speaksFrom, speaksTo - time) / PASSAGE, 0f, 1f);
	}
}
