package it.trapanimafia.realestate;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Only what stands on a page is listened to, and all of it is (phase 32). */
class PagineTest {
	@Test
	void whatStandsOnThePageIsListenedTo() {
		Disegno d = new Disegno(20).pieno(0, 0, 9, 9, 0xFFFFFF).tocca(0, 0, 9, 9, "gioco:casa/3").scritta(4, 4, "tre", 0).tocca(10, 0, 19, 9, "sola");
		Pagina p = new Pagina.Penna().titolo(Component.literal("x")).disegno(d).tasto(Component.literal("a"), "gioco:avanti").tasto(Component.literal("b"), "firma").tasto(Component.literal("c"), "conta/*").dato(Component.literal("d"),
				Component.literal("e"), 0x112233).pagina("gioco");
		assertEquals(Set.of("gioco:casa/3", "sola", "gioco:avanti", "firma", "conta/*"), p.azioni());
		Set<String> all = p.azioni();
		assertTrue(Pagina.offre(all, "gioco:casa/3") && Pagina.offre(all, "firma") && Pagina.offre(all, "conta/24"));
		assertFalse(Pagina.offre(all, "gioco:casa/4"));
		assertFalse(Pagina.offre(all, "gioco:indietro") || Pagina.offre(all, "") || Pagina.offre(all, "conta"));
		assertTrue(Pagina.VUOTA.azioni().isEmpty());
	}

	/** The name of the book is cut away when it is there: a button that was written without it says the same thing. */
	@Test
	void aButtonWithoutTheNameOfItsBookIsHeard() {
		assertEquals("avanti", Pagine.comando("gioco", "gioco:avanti"));
		assertEquals("firma", Pagine.comando("edile", "firma"));
		assertEquals("palazzo:2", Pagine.comando("edile", "palazzo:2"));
		assertEquals("lot/12/0", Pagine.comando("casa", "casa:lot/12/0"));
	}
}
