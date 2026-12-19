package it.trapanimafia.usi.carte;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Scopa for two, one deck: a card takes one of the same value from the table, or some that make it together; who leaves the table empty has made a "scopa". At the end a point each for the most
 * cards, the most coins, the seven of coins, the best "primiera", and for every scopa.
 */
public final class Scopa implements Gioco {
	/** What a card counts in the primiera, from the ace to the king: seven, six, ace, five, four, three, two, the figures. */
	private static final int[] PRIMIERA = {16, 12, 13, 14, 15, 18, 21, 10, 10, 10};

	/** How much a sweep is worth to who thinks about the next card. */
	private static final double SWEEP = 8;

	private final int[] deck;
	private final int[][] hands = new int[2][], piles = {{}, {}};
	private final int[] scope = new int[2];
	private int[] table;
	private int drawn, turn, last = -1;

	public Scopa(RandomGenerator random, int first) {
		this(order(random), first);
	}

	/** Three kings or more on the table at the start are dealt again: nobody could ever sweep it. */
	private static int[] order(RandomGenerator random) {
		while (true) {
			int[] deck = Carte.shuffled(random);
			int kings = 0;
			for (int k = 0; k < 4; k++) {
				kings += Carte.rank(deck[k]) == 10 ? 1 : 0;
			}
			if (kings < 3) {
				return deck;
			}
		}
	}

	/** With a deck in a known order: four on the table, then three to who begins and three to the other, each time the hands are empty. */
	Scopa(int[] order, int first) {
		deck = order.clone();
		table = new int[] {deck[0], deck[1], deck[2], deck[3]};
		drawn = 4;
		turn = first;
		deal();
	}

	private void deal() {
		for (int k = 0; k < 2; k++) {
			int who = k == 0 ? turn : 1 - turn;
			hands[who] = new int[] {deck[drawn], deck[drawn + 1], deck[drawn + 2]};
			drawn += 3;
		}
	}

	@Override
	public String id() {
		return "scopa";
	}

	@Override
	public int turn() {
		return hands[0].length + hands[1].length == 0 ? -1 : turn;
	}

	@Override
	public int[] hand(int who) {
		return hands[who].clone();
	}

	@Override
	public int[] table() {
		return table.clone();
	}

	@Override
	public int deck() {
		return deck.length - drawn;
	}

	@Override
	public int trump() {
		return -1;
	}

	/** While one plays only the sweeps are counted aloud. */
	@Override
	public int points(int who) {
		return turn() >= 0 ? scope[who] : count().stream().mapToInt(r -> r.key().endsWith(".totale") ? who == 0 ? r.first() : r.second() : 0).sum();
	}

	@Override
	public int cards(int who) {
		return piles[who].length;
	}

	@Override
	public List<int[]> ways(int who, int index) {
		return index >= 0 && index < hands[who].length ? ways(table, hands[who][index]) : List.of();
	}

	/** The sets of cards of the table that a card can take. When there is one of the same value, it must take one of those. */
	static List<int[]> ways(int[] table, int card) {
		int value = Carte.rank(card);
		List<int[]> out = new ArrayList<>();
		for (int t : table) {
			if (Carte.rank(t) == value) {
				out.add(new int[] {t});
			}
		}
		if (out.isEmpty()) {
			for (int set = 1; set < 1 << table.length; set++) {
				int sum = 0;
				for (int k = 0; k < table.length && sum <= value; k++) {
					sum += (set >> k & 1) == 1 ? Carte.rank(table[k]) : 0;
				}
				if (sum == value) {
					int[] cards = new int[Integer.bitCount(set)];
					for (int k = 0, n = 0; k < table.length; k++) {
						if ((set >> k & 1) == 1) {
							cards[n++] = table[k];
						}
					}
					out.add(cards);
				}
			}
		}
		if (out.isEmpty()) {
			out.add(new int[0]);
		}
		return out;
	}

	private static boolean in(int[] cards, int card) {
		for (int c : cards) {
			if (c == card) {
				return true;
			}
		}
		return false;
	}

	private static int[] minus(int[] cards, int[] gone) {
		int[] out = new int[cards.length];
		int n = 0;
		for (int c : cards) {
			if (!in(gone, c)) {
				out[n++] = c;
			}
		}
		return java.util.Arrays.copyOf(out, n);
	}

	@Override
	public Mossa play(int who, int index, int way) {
		if (turn() != who || index < 0 || index >= hands[who].length) {
			return null;
		}
		int card = hands[who][index];
		List<int[]> ways = ways(table, card);
		if (way < 0 || way >= ways.size()) {
			return null;
		}
		hands[who] = Carte.without(hands[who], index);
		int[] takes = ways.get(way);
		String event = "";
		boolean end = deck() == 0 && hands[0].length + hands[1].length == 0;
		int[] taken = new int[0];
		if (takes.length == 0) {
			table = Carte.with(table, card);
		} else {
			table = minus(table, takes);
			taken = Carte.with(takes, card);
			for (int c : taken) {
				piles[who] = Carte.with(piles[who], c);
			}
			last = who;
			event = in(taken, Carte.SETTEBELLO) ? "settebello" : "";
			// the last card of the game sweeps nothing
			if (table.length == 0 && !end) {
				scope[who]++;
				event = "scopa";
			}
		}
		turn = 1 - who;
		if (hands[0].length + hands[1].length == 0) {
			if (deck() > 0) {
				deal();
			} else if (last >= 0) {
				for (int c : table) {
					piles[last] = Carte.with(piles[last], c);
				}
				table = new int[0];
			}
		}
		return new Mossa(who, card, taken, taken.length == 0 ? -1 : who, event);
	}

	@Override
	public int[] think(int who, double skill, RandomGenerator random) {
		int[] best = {0, 0};
		double most = Double.NEGATIVE_INFINITY;
		for (int k = 0; k < hands[who].length; k++) {
			List<int[]> ways = ways(table, hands[who][k]);
			for (int w = 0; w < ways.size(); w++) {
				double v = good(who, hands[who][k], ways.get(w)) + random.nextDouble() * (1 - skill) * 22 + random.nextDouble() * 0.01;
				if (v > most) {
					most = v;
					best = new int[] {k, w};
				}
			}
		}
		return best;
	}

	private static double dear(int card) {
		return 0.6 + (Carte.suit(card) == Carte.ORI ? 1.4 : 0) + (card == Carte.SETTEBELLO ? 7 : 0) + (Carte.rank(card) == 7 ? 2 : Carte.rank(card) == 6 ? 0.8 : 0);
	}

	/** What a play brings, less what the other may take after it: whoever counts the cards that have gone by knows which ones may still be in the other's hand. */
	private double good(int who, int card, int[] takes) {
		double v = 0;
		int[] left;
		if (takes.length == 0) {
			left = Carte.with(table, card);
		} else {
			v += dear(card);
			for (int c : takes) {
				v += dear(c);
			}
			left = minus(table, takes);
			v += left.length == 0 ? SWEEP : 0;
		}
		List<Double> theirs = new ArrayList<>();
		for (int c = 0; c < Carte.ALL; c++) {
			if (!in(hands[who], c) && !in(table, c) && !in(piles[0], c) && !in(piles[1], c)) {
				double best = 0;
				for (int[] way : ways(left, c)) {
					if (way.length > 0) {
						double w = dear(c) * 0.6 + (way.length == left.length ? SWEEP : 0);
						for (int t : way) {
							w += dear(t);
						}
						best = Math.max(best, w);
					}
				}
				theirs.add(best);
			}
		}
		theirs.sort(java.util.Comparator.reverseOrder());
		double held = theirs.isEmpty() ? 0 : Math.min(1, hands[1 - who].length / (double) theirs.size()), none = 1;
		for (double w : theirs) {
			v -= w * held * none;
			none *= 1 - held;
		}
		return v;
	}

	private static int primiera(int[] pile) {
		int sum = 0;
		for (int suit = 0; suit < 4; suit++) {
			int best = 0;
			for (int c : pile) {
				best = Carte.suit(c) == suit ? Math.max(best, PRIMIERA[Carte.rank(c) - 1]) : best;
			}
			if (best == 0) {
				return 0; // without a suit there is no primiera
			}
			sum += best;
		}
		return sum;
	}

	private static int ori(int[] pile) {
		int n = 0;
		for (int c : pile) {
			n += Carte.suit(c) == Carte.ORI ? 1 : 0;
		}
		return n;
	}

	private static Riga point(String what, int a, int b) {
		return new Riga("trapani_mafia.carte.conto." + what, a > b ? 1 : 0, b > a ? 1 : 0);
	}

	@Override
	public List<Riga> count() {
		List<Riga> out = new ArrayList<>(List.of(point("carte", piles[0].length, piles[1].length), point("ori", ori(piles[0]), ori(piles[1])),
				point("settebello", in(piles[0], Carte.SETTEBELLO) ? 1 : 0, in(piles[1], Carte.SETTEBELLO) ? 1 : 0), point("primiera", primiera(piles[0]), primiera(piles[1])),
				new Riga("trapani_mafia.carte.conto.scope", scope[0], scope[1])));
		out.add(new Riga("trapani_mafia.carte.conto.totale", out.stream().mapToInt(Riga::first).sum(), out.stream().mapToInt(Riga::second).sum()));
		return List.copyOf(out);
	}

	@Override
	public int winner() {
		Riga total = count().getLast();
		return total.first() == total.second() ? -1 : total.first() > total.second() ? 0 : 1;
	}
}
