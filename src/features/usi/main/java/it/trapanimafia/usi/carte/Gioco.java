package it.trapanimafia.usi.carte;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * A game of cards between two, turn by turn: the player is 0, whoever sits before them is 1. Nothing is played for: one plays to win, and to say so afterwards. Pure, without the game of
 * Minecraft: the server plays it, the tests play thousands of them.
 */
public sealed interface Gioco permits Briscola, Scopa {
	/**
	 * What has just happened.
	 *
	 * @param who   who played
	 * @param card  the card
	 * @param taken what went to somebody with it: the trick, or the cards taken from the table; empty when the card stays there
	 * @param to    who took them, or -1
	 * @param event what one would say aloud: "scopa", "carico", "settebello", or nothing
	 */
	record Mossa(int who, int card, int[] taken, int to, String event) {
	}

	String id();

	/** Whose turn it is; -1 when the game is over. */
	int turn();

	int[] hand(int who);

	/** The cards face up in the middle. */
	int[] table();

	/** How many cards are still to be drawn. */
	int deck();

	/** The card that tells the trump, or -1 in the games that have none. */
	int trump();

	/** The points so far, as one may count them aloud: each knows their own. */
	int points(int who);

	/** How many cards somebody has taken. */
	int cards(int who);

	/** The ways a card of the hand can be played: what it would take from the table each time; one empty way when there is no choice. */
	List<int[]> ways(int who, int index);

	/** Plays a card of the hand; null when it is not that one's turn, or there is no such card or way. */
	Mossa play(int who, int index, int way);

	/** What somebody who knows the game would play: {card of the hand, way}. The better they are (0 to 1), the fewer mistakes. */
	int[] think(int who, double skill, RandomGenerator random);

	/** When the game is over: the winner, or -1 for a draw. */
	int winner();

	/** When the game is over: the count, line by line: {key of the text, points of 0, points of 1}. */
	List<Riga> count();

	record Riga(String key, int first, int second) {
	}
}
