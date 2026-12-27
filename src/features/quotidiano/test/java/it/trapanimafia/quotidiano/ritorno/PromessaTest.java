package it.trapanimafia.quotidiano.ritorno;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The visit and the promise (phase 32 [NC2-21]). */
class PromessaTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void aPromiseIsKeptOrItIsNot() {
		Promessa inside = new Promessa(Promessa.ONESTO, "", "", -1, 0, "");
		assertEquals("", inside.guarda(500, 9), "inside nothing counts yet");
		Promessa out = inside.fuori(20, 5);
		assertEquals("", out.guarda(34, 5));
		assertEquals(Promessa.MANTENUTA, out.guarda(35, 5));
		assertEquals(Promessa.MANCATA, out.guarda(22, 6), "something new on the record");
		Promessa sorry = new Promessa(Promessa.SCUSE, "", "x", -1, 0, "").fuori(20, 5);
		assertEquals("", sorry.guarda(24, 5));
		assertEquals(Promessa.MANCATA, sorry.guarda(25, 5), "the days go by");
		assertEquals(Promessa.MANTENUTA, sorry.finita(Promessa.MANTENUTA).guarda(99, 9), "what is done is done");
	}

	/** No money and nothing to be carried: the room has only things to say. */
	@Test
	void theRoom() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("saluto", Colloqui.foglio(Component.literal("Rosalia"), Set.of(), "", null, 70, List.of()));
		out.put("lettera", Colloqui.foglio(Component.literal("Rosalia"), Set.of("lettera", "casa"), "lettera/1", null, 38, List.of()));
		out.put("promessa", Colloqui.foglio(Component.literal("Rosalia"), Set.of("lettera", "casa", "lavoro"), "promessa/onesto", new Promessa(Promessa.ONESTO, "", "", -1, 0, ""), 12, List.of()));
		PagineScritte.scrive("colloquio", out);
		assertEquals(3, out.get("saluto").voci().stream().filter(v -> v.azione().startsWith("colloquio:")).count());
		assertEquals(4, out.get("lettera").voci().stream().filter(v -> v.azione().startsWith("colloquio:")).count(), "one topic left, three promises");
		assertTrue(out.get("promessa").voci().stream().noneMatch(v -> v.azione().contains("prometto")), "one at a time");
	}
}
