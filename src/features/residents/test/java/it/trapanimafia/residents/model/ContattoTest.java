package it.trapanimafia.residents.model;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The touches of the gestures (phase 15 [NC3-345]): as many as there are in a round, once and for all in what is done once. */
class ContattoTest {
	@BeforeAll
	static void game() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void eachTouchIsHeardOnce() {
		for (Contatto c : Contatto.values()) {
			assertEquals(c, Contatto.di(c.gesto));
			assertTrue(c.primo() >= 0 && c.primo() < c.gesto.ticks(), c + " within its round");
			int heard = 0, rounds = c.gesto.once() ? 1 : 5;
			for (int t = 0; t < c.gesto.ticks() * rounds; t++) {
				heard += c.tocca(t + 0.3, t + 1.3) ? 1 : 0;
			}
			int inARound = heard / rounds;
			assertTrue(inARound >= 1 && heard == inARound * rounds, c + ": " + heard + " in " + rounds);
		}
		assertNull(Contatto.di(Gesto.LEGGE), "who reads touches nothing");
	}
}
