package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Calata.Fatto;
import it.trapanimafia.provincia.pompieri.Calata.Tappa;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Down the tower with the rope (phase 26 [VF-42]): it can be done, it is held when it goes wrong, and the ropes hang where there is nothing. */
class CalataTest {
	private static final double RX = Calata.ALTA[0] + 0.5, RZ = Calata.ALTA[1] + 0.5, BX = Calata.BASSA[0] + 0.5, BZ = Calata.BASSA[1] + 0.5;

	private static Calata pronta(int... answers) {
		Calata c = new Calata();
		for (int k = 0; k < 3; k++) {
			c.risponde(answers.length > k ? answers[k] : Calata.GIUSTE.get(k));
		}
		assertEquals(Tappa.TETTO, c.tappa());
		return c;
	}

	/** Climbs down a column, as fast as the game lets one. */
	private static Fatto giu(Calata c, double x, double z, double from, double to) {
		Fatto last = Fatto.NIENTE;
		for (double y = from; y > to; y -= 0.15) {
			last = c.passo(x, y, z, false);
			assertEquals(Fatto.NIENTE, last, "at " + y);
		}
		return c.passo(x, to, z, true);
	}

	@Test
	void theTwoOfThem() {
		Calata c = pronta();
		c.passo(Calata.IMBRACO[0] + 0.5, Calata.CIMA, Calata.IMBRACO[1] + 0.5, true);
		assertEquals(Fatto.SUL_TETTO, giu(c, RX, RZ, Calata.CIMA + 1.6, Calata.TETTO));
		c.passo(BX, Calata.TETTO, BZ - 1, true);
		assertFalse(c.aggancia(BX, Calata.TETTO, BZ), "too high");
		for (double y = Calata.TETTO; y > Calata.APPESO + 1; y -= 0.15) {
			assertEquals(Fatto.NIENTE, c.passo(BX, y, BZ, false));
		}
		assertTrue(c.aggancia(BX, Calata.APPESO + 1, BZ));
		assertEquals(Fatto.A_TERRA, giu(c, BX, BZ, Calata.APPESO + 1, Calata.CORTE));
		System.out.println("calata: " + c.secondi() + " secondi, voto " + c.voto());
		assertEquals(10, c.voto());
	}

	@Test
	void whoLetsGoIsHeld() {
		Calata c = pronta(1, 1, 1);
		// over the parapet and beside the rope
		for (double y = Calata.CIMA + 1.2; y > Calata.TETTO; y -= 0.6) {
			c.passo(RX + 2, y, RZ, false);
		}
		assertEquals(Fatto.SICURA, c.passo(RX + 2, Calata.TETTO, RZ, true));
		assertEquals(Tappa.TETTO, c.tappa(), "one begins this part again");
		assertEquals(Calata.CIMA, c.daCapo()[1]);
		assertEquals(1, c.cadute());
		assertTrue(c.voto() >= 2 && c.voto() < 6);
	}

	/** Where the ropes hang there is air, with a wall behind them down to where one stands; where the harness is there is a floor. */
	@Test
	void theWallsAreThere() {
		CityRepository.Loaded data = CityRepository.over(5640, 780, 5760, 890);
		Monument house = Monument.all(data.data()).stream().filter(m -> m.name().equals("caserma_milo")).findFirst().orElseThrow();
		int base = Percorso.SUOLO - 1;
		Column c = new Column();
		house.plan(Calata.ALTA[0], Calata.ALTA[1], c);
		assertTrue(c.solid(Calata.TETTO - base - 1), "the roof to stand on");
		for (int y = Calata.TETTO - base; y <= Calata.CIMA + 2 - base; y++) {
			assertTrue(c.get(y) == null || c.get(y).equals(Column.AIR), "the upper rope at " + y + ": " + c.get(y));
		}
		house.plan(Calata.ALTA[0], Calata.ALTA[1] - 1, c);
		int wall = 0;
		for (int y = Calata.TETTO - base; y < Calata.CIMA - base; y++) {
			wall += c.solid(y) ? 1 : 0;
		}
		assertTrue(wall >= 4, "the tower behind it: " + wall);
		house.plan(Calata.BASSA[0], Calata.BASSA[1] - 1, c);
		for (int y = 2; y < Calata.TETTO - base; y++) {
			assertTrue(c.solid(y), "the wall of the court at " + y);
		}
		house.plan(Calata.BASSA[0], Calata.BASSA[1], c);
		for (int y = 1; y <= Calata.TETTO - base; y++) {
			assertTrue(c.get(y) == null || c.get(y).equals(Column.AIR), "the lower rope at " + y + ": " + c.get(y));
		}
		house.plan(Calata.IMBRACO[0], Calata.IMBRACO[1], c);
		assertTrue(c.solid(Calata.CIMA - base - 1) && (c.get(Calata.CIMA - base) == null || c.get(Calata.CIMA - base).equals(Column.AIR)));
	}
}
