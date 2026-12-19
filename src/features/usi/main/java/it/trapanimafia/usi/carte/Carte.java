package it.trapanimafia.usi.carte;

import java.util.random.RandomGenerator;

/**
 * The forty Sicilian cards: a card is a number, ten of each suit (ori, coppe, spade, mazze), from the ace to the king. As in every deck of the island there are no eights,
 * nines and tens: after the seven come the lady, the horse and the king.
 */
public final class Carte {
	public static final int ORI = 0, COPPE = 1, SPADE = 2, MAZZE = 3, ALL = 40;
	/** The "settebello". */
	public static final int SETTEBELLO = ORI * 10 + 6;

	private Carte() {
	}

	public static int suit(int card) {
		return card / 10;
	}

	/** From 1, the ace, to 10, the king. */
	public static int rank(int card) {
		return card % 10 + 1;
	}

	/** A whole deck, shuffled. */
	public static int[] shuffled(RandomGenerator random) {
		int[] deck = new int[ALL];
		for (int k = 0; k < ALL; k++) {
			int j = random.nextInt(k + 1);
			deck[k] = deck[j];
			deck[j] = k;
		}
		return deck;
	}

	/** The name of a card for the texts: "trapani_mafia.carte.seme.0" and "trapani_mafia.carte.valore.7". */
	public static String suitKey(int card) {
		return "trapani_mafia.carte.seme." + suit(card);
	}

	public static String rankKey(int card) {
		return "trapani_mafia.carte.valore." + rank(card);
	}

	static int[] without(int[] cards, int index) {
		int[] out = new int[cards.length - 1];
		for (int k = 0; k < out.length; k++) {
			out[k] = cards[k < index ? k : k + 1];
		}
		return out;
	}

	static int[] with(int[] cards, int card) {
		int[] out = java.util.Arrays.copyOf(cards, cards.length + 1);
		out[cards.length] = card;
		return out;
	}
}
