package it.trapanimafia.civic;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.residents.model.Profession;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The price of the contract: deferred effects, the inspectors, the dissolution, the interdiction; and the money that does not square. */
class ComuneTest {
	@Test
	void aRiggedContractCostsLater() {
		Comune.Data d = Comune.Data.EMPTY.rig(40);
		assertEquals(1, d.rigged());
		assertTrue(d.roads().contains(40L + Comune.ROAD_AFTER), "the road dug up again");
		assertTrue(d.roofs().contains(40L + Comune.ROOF_AFTER), "the roof that leaks");
		assertFalse(d.inspecting(41), "one contract and no evidence: nothing yet");
	}

	@Test
	void evidenceAndTwoContractsBringTheCommission() {
		Comune.Data d = Comune.Data.EMPTY.rig(10).report("signori_busta", 12);
		assertTrue(d.interdicted("signori_busta", 13), "the firm of the inquiry is interdicted");
		assertFalse(d.interdicted("consorzio_compari", 13));
		assertFalse(d.inspecting(13), "one contract only");
		d = d.rig(14);
		assertTrue(d.inspecting(15), "the second contract, with evidence in hand: the inspectors");
		Comune.Data after = d.decide(14 + Comune.INSPECTION);
		assertTrue(after.dissolved(14 + Comune.INSPECTION + 1));
		assertEquals(0, after.rigged(), "the count starts again");
		assertFalse(after.dissolved(14 + Comune.INSPECTION + Comune.COMMISSION), "then a new vote");
		assertFalse(d.interdicted("signori_busta", 12 + Comune.INTERDICTION));
	}

	@Test
	void theRegisterIsKept() {
		Comune.Data d = Comune.Data.EMPTY.rig(3).report("x", 4);
		var json = Comune.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Comune.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void theMoneyThatDoesNotSquare() {
		long builder = Profession.MURATORE.monthlyIncomeCents() * 12;
		assertTrue(Patrimonio.disproportionate(builder, 36_500_000L), "a builder's ten years do not buy house, car and shop");
		assertFalse(Patrimonio.disproportionate(builder, builder * 10), "ten years of income: it squares");
		Patrimonio.Data open = new Patrimonio.Data("a", builder, 50_000_000L, "b", false);
		assertFalse(open.proven(), "without the nominee's word, no seizure");
		assertTrue(new Patrimonio.Data("a", builder, 50_000_000L, "b", true).proven());
	}
}
