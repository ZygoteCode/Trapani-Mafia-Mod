package it.trapanimafia.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A long line goes into short lines and pages that follow one another; nothing is lost on the way. */
class NuvoletteTest {
	@Test
	void linesAndPages() {
		String line = "Domani cambia, dicono. Il vento di Trapani è come la gente: arriva, alza la voce e se ne va, e il giorno dopo nessuno se lo ricorda più.";
		List<String> lines = Nuvolette.wrap(line, Nuvolette.WIDTH);
		assertTrue(lines.size() > 3, "more than a page: " + lines);
		for (String l : lines) {
			assertTrue(l.length() <= Nuvolette.WIDTH, l);
		}
		assertEquals(line.replaceAll("\\s+", " "), String.join(" ", lines), "the same words, in order");
		List<String> first = Nuvolette.page(line, Nuvolette.WIDTH, Nuvolette.LINES, 0, Nuvolette.PAGE_TICKS),
				second = Nuvolette.page(line, Nuvolette.WIDTH, Nuvolette.LINES, Nuvolette.PAGE_TICKS + 5, Nuvolette.PAGE_TICKS);
		assertEquals(Nuvolette.LINES, first.size());
		assertEquals(lines.subList(0, 3), first);
		assertEquals(lines.subList(3, Math.min(6, lines.size())), second, "the next page after three seconds");
		assertEquals(List.of("Ciao."), Nuvolette.page("Ciao.", 32, 3, 999, 60), "a short line stays as it is");
		assertEquals(List.of("abcdefghij", "klm"), Nuvolette.wrap("abcdefghijklm", 10), "a word too long is cut");
	}
}
