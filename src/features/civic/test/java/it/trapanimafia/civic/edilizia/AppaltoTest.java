package it.trapanimafia.civic.edilizia;

import it.trapanimafia.arredi.GameBlocks;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A front taken on by a player (phase 19 [UL-38]): the sums of the permit and of the crew, the rain, the fine, the three condominiums of the week. */
class AppaltoTest {
	private static Appalto nuovo(int metres, int days, int men) {
		return new Appalto(new UUID(1, 2), 7, "Via Prova", 12, metres, days, men, 0, 1, 0, Appalto.canone(12, days) + Appalto.materiali(metres), 0);
	}

	/** How it ends with so much rain: one day in so many, 0 for never. */
	private static Appalto fine(Appalto a, int rain) {
		long day = 1;
		while (!a.finito() && day < 200) {
			a = a.sera(day, day % 7 != 6 && (rain == 0 || day % rain != 0));
			day++;
		}
		return a;
	}

	@Test
	void theRightNumberOfDays() {
		int metres = 144;
		assertEquals(2 * CantiereEdile.SETTING_UP + 4, Appalto.previsti(metres, 3));
		assertTrue(Appalto.previsti(metres, 6) < Appalto.previsti(metres, 2));
		Appalto calm = fine(nuovo(metres, 11, 3), 0), hasty = fine(nuovo(metres, 6, 2), 3), idle = fine(nuovo(metres, 15, 3), 0);
		assertTrue(calm.finito() && calm.sforati() == 0);
		assertTrue(calm.guadagno() > 0, "who has done the sums earns something: " + calm.guadagno());
		assertTrue(hasty.sforati() > 0 && hasty.guadagno() < calm.guadagno(), "too few days, and it rained: " + hasty.guadagno());
		assertTrue(idle.guadagno() < calm.guadagno(), "too many days are paid for all the same");
		Appalto hands = nuovo(metres, 11, 3).lavora(1, 0).lavora(1, 0);
		assertTrue(fine(hands, 0).guadagno() > calm.guadagno(), "one's own hands are not paid");
	}

	@Test
	void theScaffoldGoesUpFirst() {
		Appalto a = nuovo(144, 8, 3);
		assertFalse(a.daFare(1));
		assertEquals(0, a.sera(1, true).fatto(), 1e-9, "nobody paints while it goes up");
		assertEquals(3, a.sera(1 + CantiereEdile.SETTING_UP, true).fatto(), 1e-9);
		assertEquals(a.spese() + Appalto.prezzi().ponteggio(), a.sera(4, false).spese(), "it rains: only the scaffold is paid for");
		assertEquals(a, a.sera(0, true), "before the permit nothing happens");
	}

	@Test
	void threeCondominiumsAWeek() throws Exception {
		GameBlocks.containers();
		Set<Integer> seen = new HashSet<>();
		for (long week = 0; week < 4; week++) {
			List<CantiereEdile.Sito> three = ImpresaEdile.proposte(week * 7 + 1, Set.of());
			assertEquals(3, three.size());
			assertEquals(three.stream().map(CantiereEdile.Sito::building).toList(), ImpresaEdile.proposte(week * 7 + 4, Set.of()).stream().map(CantiereEdile.Sito::building).toList(), "the same all week");
			for (CantiereEdile.Sito s : three) {
				int metres = (s.c1() - s.c0() + 1) * s.height();
				System.out.println("condominio: " + s.name() + " " + metres + " m2, contratto " + Appalto.contratto(metres) / 100 + ", giorni in tre " + Appalto.previsti(metres, 3));
				assertFalse(s.name().isBlank());
				seen.add(s.building());
			}
		}
		assertTrue(seen.size() >= 10, "they change: " + seen.size());
	}
}
