package it.trapanimafia.realestate.bottega;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.realestate.bottega.Gestione.Assortimento;
import it.trapanimafia.realestate.bottega.Gestione.Orario;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Running a shop (phase 22): deciding nothing changes nothing; there is no trick that makes a fortune; the greedy lose their customers. */
class GestioneTest {
	private static final long BASE = 7_000;

	/** What is left in a day, on the average of four years. */
	private static double anno(Gestione g, PoiKind kind, boolean employed) {
		double sum = 0;
		int days = 28 * 4;
		for (long d = 28; d < 28 + days; d++) {
			var day = g.lavora("shop/1", kind, BASE, d, employed);
			sum += day.resta();
			g = day.dopo();
		}
		return sum / days;
	}

	@Test
	void theMiddleIsAsBefore() {
		double left = anno(Gestione.NUOVA, PoiKind.HARDWARE, false);
		System.out.println("  bottega: come prima " + Math.round(left) + " su " + BASE);
		assertTrue(left > BASE * 0.85 && left < BASE * 1.2, "about what it made before: " + left);
	}

	@Test
	void everyWayOfRunningIt() {
		double best = 0, worst = 1e9;
		String how = "";
		for (Orario o : Orario.values()) {
			for (int p : Gestione.PREZZI) {
				for (Assortimento a : Assortimento.values()) {
					for (boolean sunday : new boolean[] {false, true}) {
						double left = anno(Gestione.NUOVA.con(o).con(p).con(a).laDomenica(sunday), PoiKind.HARDWARE, true);
						if (left > best) {
							best = left;
							how = o + " " + p + " " + a + " " + sunday;
						}
						worst = Math.min(worst, left);
					}
				}
			}
		}
		System.out.println("  bottega: meglio " + Math.round(best) + " (" + how + "), peggio " + Math.round(worst));
		assertTrue(best > BASE * 1.12 && best < BASE * 1.75, "who runs it well earns more, not a fortune: " + best);
		assertTrue(worst < BASE * 0.7);
		double greedy = anno(Gestione.NUOVA.con(125), PoiKind.HARDWARE, true), fair = anno(Gestione.NUOVA, PoiKind.HARDWARE, true);
		assertTrue(greedy < fair, "the dear shop empties: " + greedy + " and " + fair);
	}

	@Test
	void beingInOrder() {
		double yes = anno(Gestione.NUOVA, PoiKind.HARDWARE, false), no = anno(Gestione.NUOVA.regola(false), PoiKind.HARDWARE, false);
		assertTrue(yes > no, "in the end the fines cost more: " + yes + " and " + no);
		assertEquals(null, Gestione.NUOVA.lavora("shop/1", PoiKind.BAR, BASE, 30, false).multa());
	}

	@Test
	void theSeasons() {
		for (PoiKind k : new PoiKind[] {PoiKind.CLOTHES, PoiKind.FLORIST, PoiKind.BAR, PoiKind.PASTRY, PoiKind.HARDWARE}) {
			double sum = 0;
			for (long d = 0; d < 28; d++) {
				sum += Gestione.mese(k, d) / 28;
			}
			assertTrue(sum > 0.93 && sum < 1.08, k + " " + sum);
		}
		Gestione g = Gestione.NUOVA.con(Orario.SERALE).lavora("shop/1", PoiKind.BAR, BASE, 30, false).dopo();
		assertEquals(g, Gestione.CODEC.parse(JsonOps.INSTANCE, Gestione.CODEC.encodeStart(JsonOps.INSTANCE, g).getOrThrow()).getOrThrow());
	}

	@Test
	void thePage() throws java.io.IOException {
		Gestione g = Gestione.NUOVA.con(Orario.CONTINUATO).con(Assortimento.DEL_TERRITORIO);
		for (long d = 28; d < 36; d++) {
			g = g.lavora("shop/1", PoiKind.DELI, BASE, d, true).dopo();
		}
		java.util.Map<String, it.trapanimafia.realestate.compra.Pagina> out = new java.util.LinkedHashMap<>();
		out.put("bottega", PaginaBottega.di(g, "Sale e Finocchietto", true));
		out.put("cara", PaginaBottega.di(Gestione.NUOVA.con(125).regola(false).con(Orario.SERALE), "Sale e Finocchietto", false));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("bottega", out);
		for (String fine : new String[] {"prezzi", "igiene"}) {
			it.trapanimafia.realestate.compra.PagineScritte.testo(PaginaBottega.t("multa." + fine, "a", "b"));
		}
	}
}
