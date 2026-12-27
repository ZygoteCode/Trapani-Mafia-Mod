package it.trapanimafia.quotidiano.circoli;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The Italian draughts (phase 32 [NC3-114]): eight by eight, twelve men each on the dark squares, the first three rows. A man goes ahead by one, slanting, and takes ahead; it cannot take a king. A king goes and takes both ways, by one. Who
 * can take must: with as many as possible; if the same, with a king rather than with a man; then with the king that takes the more kings; then with whoever meets a king first. A man that gets to the last row is a king, and stops there. Who
 * cannot move has lost. The squares are numbered from 0 to 31, from the first row of side 0, left to right. Pure.
 */
public final class Dama {
	/** What is on a square: nothing, a man or a king of side 0, a man or a king of side 1. */
	public static final byte VUOTA = 0, PEDINA = 1, DAMA = 2, PEDINA_B = 3, DAMA_B = 4;
	/** After so many moves with nothing taken and no man moved, nobody wins. */
	public static final int PATTA = 40;

	/** A move: the squares one goes through, and those of what is taken. */
	public record Mossa(int[] via, int[] prese) {
		public int da() {
			return via[0];
		}

		public int a() {
			return via[via.length - 1];
		}
	}

	public final byte[] tavola = new byte[32];
	/** Whose turn it is, 0 or 1; who has won, -1 nobody yet, 2 nobody at all. */
	public int tocca;
	public int vince = -1;
	private int ferme;

	public Dama() {
		for (int k = 0; k < 12; k++) {
			tavola[k] = PEDINA;
			tavola[31 - k] = PEDINA_B;
		}
	}

	private Dama(Dama o) {
		System.arraycopy(o.tavola, 0, tavola, 0, 32);
		tocca = o.tocca;
		vince = o.vince;
		ferme = o.ferme;
	}

	public static int riga(int square) {
		return square / 4;
	}

	/** The dark squares: on the first row of side 0 the first is in the corner on its left. */
	public static int colonna(int square) {
		return square % 4 * 2 + riga(square) % 2;
	}

	/** The square at a row and a column, or -1 when it is off the board or white. */
	public static int casa(int row, int column) {
		return row < 0 || row > 7 || column < 0 || column > 7 || (column - row % 2) % 2 != 0 ? -1 : row * 4 + (column - row % 2) / 2;
	}

	public static int parte(byte what) {
		return what == VUOTA ? -1 : what <= DAMA ? 0 : 1;
	}

	public static boolean dama(byte what) {
		return what == DAMA || what == DAMA_B;
	}

	public int pezzi(int side) {
		int n = 0;
		for (byte b : tavola) {
			n += parte(b) == side ? 1 : 0;
		}
		return n;
	}

	/** All that whose turn it is may do: only the takings that must be done, when there are any. */
	public List<Mossa> mosse() {
		List<Mossa> takes = new ArrayList<>(), moves = new ArrayList<>();
		for (int s = 0; s < 32; s++) {
			if (parte(tavola[s]) != tocca) {
				continue;
			}
			byte what = tavola[s];
			prende(what, s, new ArrayList<>(List.of(s)), new ArrayList<>(), takes);
			if (takes.isEmpty()) {
				for (int dr : versi(what)) {
					for (int dc : new int[] {-1, 1}) {
						int to = casa(riga(s) + dr, colonna(s) + dc);
						if (to >= 0 && tavola[to] == VUOTA) {
							moves.add(new Mossa(new int[] {s, to}, new int[0]));
						}
					}
				}
			}
		}
		return takes.isEmpty() ? moves : migliori(takes);
	}

	private static int[] versi(byte what) {
		return dama(what) ? new int[] {1, -1} : new int[] {what == PEDINA ? 1 : -1};
	}

	/** Every way of taking from a square, to its end. */
	private void prende(byte what, int at, List<Integer> road, List<Integer> taken, List<Mossa> out) {
		boolean more = false;
		for (int dr : versi(what)) {
			for (int dc : new int[] {-1, 1}) {
				int over = casa(riga(at) + dr, colonna(at) + dc), to = casa(riga(at) + 2 * dr, colonna(at) + 2 * dc);
				if (over < 0 || to < 0 || taken.contains(over) || parte(tavola[over]) != 1 - parte(what) || !dama(what) && dama(tavola[over]) || tavola[to] != VUOTA && to != road.getFirst()) {
					continue;
				}
				more = true;
				road.add(to);
				taken.add(over);
				if (!dama(what) && riga(to) == (what == PEDINA ? 7 : 0)) { // crowned: it stops there
					fine(road, taken, out);
				} else {
					prende(what, to, road, taken, out);
				}
				road.removeLast();
				taken.removeLast();
			}
		}
		if (!more && !taken.isEmpty()) {
			fine(road, taken, out);
		}
	}

	private static void fine(List<Integer> road, List<Integer> taken, List<Mossa> out) {
		out.add(new Mossa(road.stream().mapToInt(Integer::intValue).toArray(), taken.stream().mapToInt(Integer::intValue).toArray()));
	}

	/** Those one has to choose among, by the rules of the takings. */
	private List<Mossa> migliori(List<Mossa> all) {
		int most = all.stream().mapToInt(m -> m.prese.length).max().orElse(0);
		List<Mossa> out = all.stream().filter(m -> m.prese.length == most).toList();
		if (out.stream().anyMatch(m -> dama(tavola[m.da()]))) {
			out = out.stream().filter(m -> dama(tavola[m.da()])).toList();
			int kings = out.stream().mapToInt(this::dame).max().orElse(0);
			out = out.stream().filter(m -> dame(m) == kings).toList();
			int first = out.stream().mapToInt(this::prima).min().orElse(0);
			out = out.stream().filter(m -> prima(m) == first).toList();
		}
		return out;
	}

	private int dame(Mossa m) {
		int n = 0;
		for (int s : m.prese) {
			n += dama(tavola[s]) ? 1 : 0;
		}
		return n;
	}

	/** How soon a taking meets a king. */
	private int prima(Mossa m) {
		for (int k = 0; k < m.prese.length; k++) {
			if (dama(tavola[m.prese[k]])) {
				return k;
			}
		}
		return 99;
	}

	/** Plays a move of {@link #mosse}. */
	public void gioca(Mossa m) {
		byte what = tavola[m.da()];
		tavola[m.da()] = VUOTA;
		for (int s : m.prese) {
			tavola[s] = VUOTA;
		}
		boolean crowned = !dama(what) && riga(m.a()) == (what == PEDINA ? 7 : 0);
		tavola[m.a()] = crowned ? what == PEDINA ? DAMA : DAMA_B : what;
		ferme = m.prese.length > 0 || !dama(what) ? 0 : ferme + 1;
		tocca = 1 - tocca;
		if (mosse().isEmpty()) {
			vince = 1 - tocca;
		} else if (ferme >= PATTA) {
			vince = 2;
		}
	}

	/** What somebody who has played it all their life would do: looks some moves ahead, and now and then does not see something. */
	public Mossa pensa(int depth, double grade, Random random) {
		List<Mossa> all = mosse();
		if (all.size() < 2) {
			return all.isEmpty() ? null : all.getFirst();
		}
		Mossa best = null;
		double most = -1e9;
		for (Mossa m : all) {
			Dama next = new Dama(this);
			next.gioca(m);
			double v = -next.vale(depth - 1, -1e9, 1e9) + (random.nextDouble() - 0.5) * (0.2 + 2.6 * (1 - grade));
			if (v > most) {
				most = v;
				best = m;
			}
		}
		return best;
	}

	private double vale(int depth, double low, double high) {
		if (vince >= 0) {
			return vince == 2 ? 0 : vince == tocca ? 100 + depth : -100 - depth;
		}
		List<Mossa> all = mosse();
		if (depth <= 0 && all.getFirst().prese.length == 0) {
			return stima();
		}
		for (Mossa m : all) {
			Dama next = new Dama(this);
			next.gioca(m);
			low = Math.max(low, -next.vale(depth - 1, -high, -low));
			if (low >= high || depth < -8) {
				break;
			}
		}
		return low;
	}

	/** For whose turn it is: the men, the kings, how far ahead they are, the last row kept. */
	private double stima() {
		double v = 0;
		for (int s = 0; s < 32; s++) {
			byte b = tavola[s];
			if (b == VUOTA) {
				continue;
			}
			int side = parte(b), ahead = side == 0 ? riga(s) : 7 - riga(s);
			double one = dama(b) ? 2.6 : 1 + 0.04 * ahead + (ahead == 0 ? 0.12 : 0) + (colonna(s) == 0 || colonna(s) == 7 ? 0.04 : 0);
			v += side == tocca ? one : -one;
		}
		return v;
	}

	/** The board as thirty-two figures, for the wire; and back. */
	public String scritta() {
		StringBuilder s = new StringBuilder(32);
		for (byte b : tavola) {
			s.append((char) ('0' + b));
		}
		return s.toString();
	}
}
