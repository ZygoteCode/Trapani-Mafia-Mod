package it.trapanimafia.civic;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.world.live.FalceNuova;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The confiscated concrete works: the boycott, the cycle that holds, the cooperative, the register. */
class ImpresaTest {
	@Test
	void fiveOrdersACycleAndTheCooperativeIsBorn() {
		Impresa.Data d = new Impresa.Data(0, 3, false, Long.MIN_VALUE, 0, List.of(), Map.of());
		Impresa.Data lean = d.close(4, 4, 112);
		assertFalse(lean.cooperative());
		assertEquals(1, lean.lean(), "a lean cycle more");
		Impresa.Data held = lean.ordered("p", 113).client("muratore-1").close(5, 5, 140);
		assertTrue(held.cooperative());
		assertEquals(140, held.founded());
		assertEquals(0, held.orders(), "the orders start again from nothing");
		assertEquals(List.of("muratore-1"), held.clients(), "the builders keep buying there");
		assertTrue(held.close(6, 0, 168).cooperative(), "a cooperative stays one");
	}

	@Test
	void aBuilderCountsOnce() {
		Impresa.Data d = Impresa.Data.EMPTY.client("a").client("a").client("b");
		assertEquals(List.of("a", "b"), d.clients());
	}

	@Test
	void theRegisterIsKept() {
		Impresa.Data d = new Impresa.Data(2, 7, true, 190, 3, List.of("a"), Map.of("p", 195L));
		var json = Impresa.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Impresa.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void thePlaqueTellsWhoRunsIt() {
		assertEquals("CALCESTRUZZI FALCE NUOVA", Impresa.plaqueText(false).getFirst());
		assertEquals("COOPERATIVA FALCE NUOVA", Impresa.plaqueText(true).getFirst());
		for (int[] post : FalceNuova.POSTS) {
			assertTrue(FalceNuova.inside(post[0], post[1]), "who works there stands in the yard");
		}
	}
}
