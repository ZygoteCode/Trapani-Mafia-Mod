package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * The worry of those at home (phase 30 [DD-10]): it goes on by itself as long as it keeps happening. First they ask; then they ring in the evening; then they are at the door; in the end they are all round a table. Whoever stops makes it go
 * back, and none of the four leaves one without a hand. Pure.
 *
 * @param passo  the last thing they have done, 0 to 4; {@code giorno} on which day
 * @param sera   the day of the dinner, while it is still to come, or a day long ago
 * @param aperto whether one has told the truth, once: from then on they do not ask, they help
 */
record Pensieri(int passo, long giorno, long sera, boolean aperto) {
	static final Pensieri NESSUNO = new Pensieri(0, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2, false);
	static final Codec<Pensieri> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("passo", 0).forGetter(Pensieri::passo), Codec.LONG.optionalFieldOf("giorno", Long.MIN_VALUE / 2).forGetter(Pensieri::giorno),
			Codec.LONG.optionalFieldOf("sera", Long.MIN_VALUE / 2).forGetter(Pensieri::sera), Codec.BOOL.optionalFieldOf("aperto", false).forGetter(Pensieri::aperto)).apply(i, Pensieri::new));
	static final int CHIEDE = 1, CHIAMA = 2, ALLA_PORTA = 3, A_TAVOLA = 4;
	/** How long it has been going on for each of them, in days; after how many days without it is another story. */
	private static final int[] SOGLIE = {3, 7, 14, 21};
	static final int PAUSA = 5;

	/** For how many days it has been going on: from the first of those that are not farther than some days from each other to today; 0 when it is over. */
	static int daQuanto(List<Long> when, long day) {
		long first = day;
		boolean any = false;
		for (int k = when.size() - 1; k >= 0; k--) {
			if (first - when.get(k) > PAUSA) {
				break;
			}
			first = when.get(k);
			any = true;
		}
		return any ? (int) (day - first) + 1 : 0;
	}

	/** What they would do after so many days. */
	static int soglia(int days) {
		int n = 0;
		for (int s : SOGLIE) {
			n += days >= s ? 1 : 0;
		}
		return n;
	}

	/** Whether something new is due today: one thing at a time, never two on a day. */
	boolean tocca(int days, long day) {
		return soglia(days) > passo && day > giorno;
	}

	Pensieri avanti(long day) {
		int next = Math.min(A_TAVOLA, passo + 1);
		return new Pensieri(next, day, next == A_TAVOLA ? day + 1 : sera, aperto);
	}

	/** It is over, for now: they breathe. */
	Pensieri respira() {
		return new Pensieri(0, giorno, Long.MIN_VALUE / 2, aperto);
	}

	Pensieri dettaLaVerita() {
		return new Pensieri(passo, giorno, sera, true);
	}

	/** The dinner has been, or nobody went. */
	Pensieri cenato() {
		return new Pensieri(passo, giorno, Long.MIN_VALUE / 2, aperto);
	}
}
