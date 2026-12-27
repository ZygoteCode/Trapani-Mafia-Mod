package it.trapanimafia.quotidiano.circoli;

import it.trapanimafia.quotidiano.circoli.Dama.Mossa;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Italian draughts (phase 32 [NC3-114]): the moves counted to a depth, the rules of the takings, who plays better wins. */
class DamaTest {
	private static Dama copia(Dama d) {
		Dama out = new Dama();
		System.arraycopy(d.tavola, 0, out.tavola, 0, 32);
		out.tocca = d.tocca;
		return out;
	}

	private static long conta(Dama d, int depth) {
		if (depth == 0) {
			return 1;
		}
		long n = 0;
		for (Mossa m : d.mosse()) {
			Dama next = copia(d);
			next.gioca(m);
			n += next.vince >= 0 ? 1 : conta(next, depth - 1);
		}
		return n;
	}

	@Test
	void theWaysToBeginAreAsManyAsTheyShouldBe() {
		Dama d = new Dama();
		assertEquals(12, d.pezzi(0));
		assertEquals(12, d.pezzi(1));
		assertEquals(List.of(7L, 49L, 302L, 1469L), List.of(conta(d, 1), conta(d, 2), conta(d, 3), conta(d, 4)));
	}

	/** A board with only what is told: side 0 plays. */
	private static Dama tavola(int[]... pieces) {
		Dama d = new Dama();
		java.util.Arrays.fill(d.tavola, Dama.VUOTA);
		for (int[] p : pieces) {
			d.tavola[Dama.casa(p[0], p[1])] = (byte) p[2];
		}
		d.tocca = 0;
		return d;
	}

	private static int[] nera(int row) {
		for (int c = 0; c < 8; c++) {
			if (Dama.casa(row, c) >= 0) {
				return new int[] {row, c};
			}
		}
		throw new IllegalStateException();
	}

	@Test
	void aManDoesNotTakeAKingAndTheMostIsTaken() {
		int[] a = nera(2);
		int c = a[1] + 2;
		// a king in front of a man: nothing to take, and the man goes round it
		Dama d = tavola(new int[] {2, c, Dama.PEDINA}, new int[] {3, c + 1, Dama.DAMA_B}, new int[] {7, nera(7)[1], Dama.PEDINA_B});
		assertTrue(d.mosse().stream().allMatch(m -> m.prese().length == 0), "a man may not take a king");
		// two ways of taking, one man on the right and two on the left: it is two that must be taken
		Dama e = tavola(new int[] {2, c, Dama.PEDINA}, new int[] {3, c + 1, Dama.PEDINA_B}, new int[] {3, c - 1, Dama.PEDINA_B}, new int[] {5, c - 1, Dama.PEDINA_B}, new int[] {7, nera(7)[1], Dama.PEDINA_B});
		List<Mossa> must = e.mosse();
		assertFalse(must.isEmpty());
		assertTrue(must.stream().allMatch(m -> m.prese().length == 2), "the most there is to take is taken");
	}

	@Test
	void whoLooksFurtherWins() {
		int good = 0, bad = 0;
		for (int k = 0; k < 8; k++) {
			Dama d = new Dama();
			Random r = new Random(60 + k);
			int side = k % 2;
			for (int n = 0; n < 220 && d.vince < 0; n++) {
				List<Mossa> all = d.mosse();
				Mossa m = d.tocca == side ? d.pensa(4, 1, r) : all.get(r.nextInt(all.size()));
				assertTrue(all.stream().anyMatch(o -> java.util.Arrays.equals(o.via(), m.via())), "it is one of the moves there are");
				d.gioca(m);
			}
			good += d.vince == side ? 1 : 0;
			bad += d.vince == 1 - side ? 1 : 0;
		}
		assertTrue(good >= 7 && bad == 0, "against who moves at random: " + good + " won, " + bad + " lost");
	}
}
