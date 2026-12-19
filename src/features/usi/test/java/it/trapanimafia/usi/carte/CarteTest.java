package it.trapanimafia.usi.carte;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The card games of the club: the rules as everybody at the table knows them, and an opponent who knows how to play. */
class CarteTest {
	private static int card(int suit, int rank) {
		return suit * 10 + rank - 1;
	}

	/** Plays a game to the end; gives back who won. */
	private static int run(Gioco g, double first, double second, Random random) {
		int moves = 0;
		while (g.turn() >= 0) {
			int who = g.turn();
			assertTrue(g.hand(who).length > 0 && g.hand(who).length <= 3, "from one to three cards in hand");
			int[] choice = g.think(who, who == 0 ? first : second, random);
			assertTrue(choice[1] < g.ways(who, choice[0]).size());
			assertTrue(g.play(who, choice[0], choice[1]) != null, "what one thinks can be played");
			assertTrue(++moves <= 40);
		}
		assertEquals(g instanceof Briscola ? 40 : 36, moves);
		assertEquals(40, g.cards(0) + g.cards(1), "every card ends up with somebody");
		return g.winner();
	}

	@Test
	void theDeckHasFortyCards() {
		Set<Integer> seen = new HashSet<>();
		for (int c : Carte.shuffled(new Random(1))) {
			seen.add(c);
			assertTrue(Carte.suit(c) < 4 && Carte.rank(c) >= 1 && Carte.rank(c) <= 10);
		}
		assertEquals(40, seen.size());
		assertEquals(7, Carte.rank(Carte.SETTEBELLO));
		assertEquals(Carte.ORI, Carte.suit(Carte.SETTEBELLO));
	}

	@Test
	void theBriscolaTakes() {
		int coppe = Carte.COPPE;
		assertTrue(Briscola.beats(card(Carte.ORI, 1), card(Carte.ORI, 3), coppe), "the ace over the three");
		assertTrue(Briscola.beats(card(Carte.ORI, 3), card(Carte.ORI, 10), coppe), "the three over the king");
		assertTrue(Briscola.beats(card(Carte.ORI, 7), card(Carte.ORI, 6), coppe));
		assertFalse(Briscola.beats(card(Carte.SPADE, 1), card(Carte.ORI, 2), coppe), "another suit takes nothing");
		assertTrue(Briscola.beats(card(coppe, 2), card(Carte.ORI, 1), coppe), "the smallest trump takes the ace");
		int sum = 0;
		for (int c = 0; c < 40; c++) {
			sum += Briscola.worth(c);
		}
		assertEquals(120, sum);
	}

	@Test
	void aHandOfBriscola() {
		int[] order = new int[40];
		List<Integer> rest = new ArrayList<>();
		for (int c = 0; c < 40; c++) {
			rest.add(c);
		}
		int[] wanted = {card(Carte.ORI, 1), card(Carte.ORI, 2), card(Carte.SPADE, 4), card(Carte.COPPE, 2), card(Carte.ORI, 3), card(Carte.SPADE, 5), card(Carte.COPPE, 7)};
		for (int k = 0; k < wanted.length; k++) {
			order[k] = wanted[k];
			rest.remove((Integer) wanted[k]);
		}
		for (int k = wanted.length; k < 40; k++) {
			order[k] = rest.get(k - wanted.length);
		}
		Briscola g = new Briscola(order, 0);
		assertEquals(card(Carte.COPPE, 7), g.trump());
		assertNull(g.play(1, 0, 0), "it is not their turn");
		Gioco.Mossa led = g.play(0, 0, 0);
		assertEquals("carico", led.event());
		Gioco.Mossa trick = g.play(1, 0, 0);
		assertEquals(1, trick.to(), "the two of cups, which is trump, takes the ace of coins");
		assertEquals(11, g.points(1));
		assertEquals(1, g.turn(), "who takes leads");
		assertEquals(3, g.hand(0).length);
		assertEquals(order[7], g.hand(1)[2], "and draws first");
		assertEquals(32, g.deck());
	}

	@Test
	void theScopaTakesWhatMakesTheSameValue() {
		int[] table = {card(Carte.ORI, 3), card(Carte.COPPE, 4), card(Carte.SPADE, 7), card(Carte.MAZZE, 2)};
		List<int[]> seven = Scopa.ways(table, card(Carte.ORI, 7));
		assertEquals(1, seven.size(), "there is a seven: it must take that one, not three and four");
		assertArrayEquals(new int[] {card(Carte.SPADE, 7)}, seven.getFirst());
		List<int[]> king = Scopa.ways(table, card(Carte.ORI, 10));
		assertEquals(1, king.size(), "three and seven");
		List<int[]> lady = Scopa.ways(new int[] {card(0, 3), card(1, 5), card(2, 6), card(3, 2)}, card(0, 8));
		assertEquals(2, lady.size(), "three and five, or six and two");
		assertEquals(0, Scopa.ways(table, card(Carte.ORI, 1)).getFirst().length, "an ace stays on the table");
	}

	@Test
	void theyPlayToTheEnd() {
		Random random = new Random(2026);
		int sweeps = 0;
		for (boolean briscola : new boolean[] {true, false}) {
			int games = 1500, better = 0, decided = 0;
			for (int k = 0; k < games; k++) {
				Gioco g = briscola ? new Briscola(random, k % 2) : new Scopa(random, k % 2);
				int winner = run(g, 0.95, 0.0, random);
				if (briscola) {
					assertEquals(120, g.points(0) + g.points(1));
				} else {
					Gioco.Riga total = g.count().getLast();
					assertEquals(g.points(0), total.first());
					sweeps += g.count().get(4).first() + g.count().get(4).second();
					assertTrue(total.first() + total.second() >= 1);
				}
				decided += winner < 0 ? 0 : 1;
				better += winner == 0 ? 1 : 0;
			}
			System.out.println("carte: at " + (briscola ? "briscola" : "scopa") + " who knows how to play wins " + better + " of " + decided);
			assertTrue(better > decided * 0.62, "who plays well wins more often: " + better + " of " + decided);
		}
		System.out.println("carte: " + sweeps + " sweeps in 1500 games");
		assertTrue(sweeps > 300);
	}
}
