package it.trapanimafia.usi.carte;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Briscola for two: three cards in hand, one face up under the deck that tells the trump; the highest card of the suit that was led takes the trick, unless somebody plays a trump. Of the
 * hundred and twenty points of the deck sixty-one win.
 */
public final class Briscola implements Gioco {
	/** Points of the cards from the ace to the king. */
	private static final int[] WORTH = {11, 0, 10, 0, 0, 0, 0, 2, 3, 4};
	/** Their strength, the same way. */
	private static final int[] FORCE = {9, 0, 8, 1, 2, 3, 4, 5, 6, 7};

	private final int[] deck;
	private final int trump;
	private final int[][] hands = new int[2][];
	private final int[] points = new int[2], taken = new int[2];
	private int drawn, turn, led = -1;

	public Briscola(RandomGenerator random, int first) {
		this(Carte.shuffled(random), first);
	}

	/** With a deck in a known order: the first three to who begins, three to the other, then the trump, which is drawn last. */
	Briscola(int[] order, int first) {
		deck = new int[Carte.ALL - 6];
		hands[first] = new int[] {order[0], order[1], order[2]};
		hands[1 - first] = new int[] {order[3], order[4], order[5]};
		trump = order[6];
		System.arraycopy(order, 7, deck, 0, Carte.ALL - 7);
		deck[deck.length - 1] = trump;
		turn = first;
	}

	public static int worth(int card) {
		return WORTH[Carte.rank(card) - 1];
	}

	/** Whether the second card takes the first one. */
	static boolean beats(int second, int first, int trumpSuit) {
		if (Carte.suit(second) == Carte.suit(first)) {
			return FORCE[Carte.rank(second) - 1] > FORCE[Carte.rank(first) - 1];
		}
		return Carte.suit(second) == trumpSuit;
	}

	@Override
	public String id() {
		return "briscola";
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
		return led < 0 ? new int[0] : new int[] {led};
	}

	@Override
	public int deck() {
		return deck.length - drawn;
	}

	@Override
	public int trump() {
		return trump;
	}

	@Override
	public int points(int who) {
		return points[who];
	}

	@Override
	public int cards(int who) {
		return taken[who];
	}

	@Override
	public List<int[]> ways(int who, int index) {
		return index >= 0 && index < hands[who].length ? List.of(new int[0]) : List.of();
	}

	@Override
	public Mossa play(int who, int index, int way) {
		if (turn() != who || index < 0 || index >= hands[who].length || way != 0) {
			return null;
		}
		int card = hands[who][index];
		hands[who] = Carte.without(hands[who], index);
		if (led < 0) {
			led = card;
			turn = 1 - who;
			return new Mossa(who, card, new int[0], -1, worth(card) >= 10 ? "carico" : "");
		}
		int first = led, worth = worth(first) + worth(card);
		int to = beats(card, first, Carte.suit(trump)) ? who : 1 - who;
		points[to] += worth;
		taken[to] += 2;
		led = -1;
		turn = to;
		// who takes the trick draws first
		for (int k = 0; k < 2 && deck() > 0; k++) {
			int drawer = k == 0 ? to : 1 - to;
			hands[drawer] = Carte.with(hands[drawer], deck[drawn++]);
		}
		return new Mossa(who, card, new int[] {first, card}, to, worth >= 10 ? "presa" : "");
	}

	@Override
	public int[] think(int who, double skill, RandomGenerator random) {
		int[] hand = hands[who];
		int best = 0;
		double most = Double.NEGATIVE_INFINITY;
		for (int k = 0; k < hand.length; k++) {
			double v = (led < 0 ? lead(hand[k]) : answer(hand[k])) + random.nextDouble() * (1 - skill) * 40 + random.nextDouble() * 0.01;
			if (v > most) {
				most = v;
				best = k;
			}
		}
		return new int[] {best, 0};
	}

	/** How good it is to lead a card: the plain ones that are worth nothing, never a trump early, never a load the other may take. */
	private double lead(int card) {
		boolean isTrump = Carte.suit(card) == Carte.suit(trump);
		return -worth(card) * 1.6 - (isTrump ? 7 + FORCE[Carte.rank(card) - 1] * (deck() > 0 ? 0.6 : 0.1) : 0) - FORCE[Carte.rank(card) - 1] * 0.2;
	}

	/** How good it is to answer with a card: to take what is worth it with as little as it needs, else to give nothing away. */
	private double answer(int card) {
		boolean isTrump = Carte.suit(card) == Carte.suit(trump), takes = beats(card, led, Carte.suit(trump));
		double stake = worth(led) + worth(card);
		if (!takes) {
			return -stake * 1.2 - (isTrump ? 6 : 0) - FORCE[Carte.rank(card) - 1] * 0.15;
		}
		double cost = isTrump ? 6 + FORCE[Carte.rank(card) - 1] * 0.9 : FORCE[Carte.rank(card) - 1] * 0.1;
		return stake - cost + (deck() == 0 ? 2 : 0);
	}

	@Override
	public int winner() {
		return points[0] == points[1] ? -1 : points[0] > points[1] ? 0 : 1;
	}

	@Override
	public List<Riga> count() {
		return List.of(new Riga("trapani_mafia.carte.conto.punti", points[0], points[1]), new Riga("trapani_mafia.carte.conto.carte", taken[0], taken[1]));
	}
}
