package it.trapanimafia.provincia.gozzo;

import it.trapanimafia.arredi.Gozzo;
import it.trapanimafia.personaggi.vita.Scalo;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A boat from the shipwright: one at a time, cheaper and better for who gives a hand, down to the water on the sixteenth day (phase 25 [IT-46]). */
class GozzoTest {
	private static Commissione nuova(int number, List<Commissione> all, long day) {
		Commissione c = new Commissione();
		c.numero = number;
		c.nome = "SCIROCCO";
		c.turno = Commissione.libero(all, day);
		c.ordinata = day;
		c.pagato = Tabella.cents("gozzo.acconto");
		return c;
	}

	@Test
	void oneAtATime() {
		List<Commissione> all = new ArrayList<>();
		for (int k = 0; k < 4; k++) {
			all.add(nuova(k + 1, all, 40));
		}
		assertEquals(4, all.stream().map(c -> c.turno).distinct().count(), "each has the stocks for itself");
		assertTrue(Scalo.inizio(all.getFirst().turno) >= 39);
		for (long day = 0; day < 200; day++) {
			long t = Scalo.turno(day);
			assertTrue(day >= Scalo.inizio(t) && day < Scalo.inizio(t + 1));
			assertEquals(day == Scalo.inizio(t), Scalo.fase(day) == Scalo.Fase.ORDINATE && Scalo.fase(day - 1) != Scalo.Fase.ORDINATE, "a new keel on the first day");
			assertEquals(day == Scalo.inizio(t) + 15, Scalo.fase(day) == Scalo.Fase.VUOTO);
		}
	}

	@Test
	void whoHelpsPaysLessAndRowsFaster() {
		Commissione alone = nuova(1, List.of(), 40), helped = nuova(1, List.of(), 40);
		List<Integer> told = new ArrayList<>();
		for (long day = 40; day < 80; day++) {
			int news = helped.novita(day);
			if (news > 0) {
				told.add(news);
			}
			if (helped.aiuta(day)) {
				assertFalse(Commissione.passi(Scalo.fase(day)).isEmpty());
				helped.fatto(day);
				assertFalse(helped.aiuta(day), "one morning a day");
			}
			if (helped.pronta(day)) {
				helped.vara(day);
				break;
			}
		}
		assertEquals(List.of(1, 2, 3, 4), told);
		assertEquals(Tabella.intero("gozzo.mani"), helped.mani);
		System.out.println("gozzo: " + alone.prezzo() / 100 + " euro da solo, " + helped.prezzo() / 100 + " con " + helped.mani + " mattine; saldo " + helped.saldo() / 100 + "; remi " + Math.round(Gozzo.spinta(helped.mani, false) * 100) + "% in piu', senza pece " + Math.round(Gozzo.spinta(helped.mani, true) * 100) + "%");
		assertTrue(helped.prezzo() < alone.prezzo() * 0.65 && helped.prezzo() > Tabella.cents("gozzo.acconto"));
		assertTrue(Gozzo.spinta(helped.mani, false) > 0.1 && Gozzo.spinta(0, false) == 0 && Gozzo.spinta(helped.mani, true) < 0);
		assertEquals(28, helped.tiene(helped.varata));
	}

	@Test
	void theLaunch() {
		Varo v = new Varo(10, 70.5, 20, 1, 0, 6, 63.4);
		double before = -1;
		for (int k = 0; k <= Varo.TUTTO; k++) {
			double[] at = v.a(k);
			assertTrue(at[0] >= before, "it never goes back");
			assertTrue(at[1] >= 63.2 && at[1] <= 70.51 && at[2] == 20);
			if (k > 0) {
				assertTrue(at[0] - before < 0.4, "nor does it jump: " + k + " " + (at[0] - before));
			}
			before = at[0];
		}
		assertEquals(70.5, v.a(Varo.SCIVOLA - 1)[1], 1e-6);
		assertEquals(63.4, v.a(Varo.TUTTO)[1], 0.01);
		assertEquals(-90, v.yaw());
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (int paint = 0; paint < 4; paint++) {
			out.put("ordina" + paint, PaginaGozzo.ordina(paint, paint, List.of("SCIROCCO", "NUNZIA", "STELLA MARINA", "LUNA CHINA").get(paint), Commissione.libero(List.of(), 40), 40, List.of()));
		}
		Commissione c = nuova(1, List.of(), 40);
		c.colore = 1;
		c.segno = 1;
		c.nome = "NUNZIA";
		long first = Scalo.inizio(c.turno);
		c.mani = 4;
		out.put("cresce", PaginaGozzo.cresce(c, first + 8, List.of()));
		c.mani = 9;
		out.put("pronta", PaginaGozzo.cresce(c, first + 15, List.of()));
		c.vara(first + 15);
		out.put("mio", PaginaGozzo.ordina(3, 2, "SCIROCCO", c.turno + 1, first + 18, List.of(c)));
		out.put("acqua", PaginaGozzo.ordina(2, 0, "SCIROCCO", c.turno + 4, first + 50, List.of(c)));
		out.values().forEach(p -> p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		}));
		for (Scalo.Fase f : Scalo.Fase.values()) {
			for (String piece : Commissione.passi(f)) {
				String key = "passo." + f.name().toLowerCase(java.util.Locale.ROOT) + "." + (piece.endsWith("_") ? piece.substring(0, piece.length() - 1) : piece);
				assertFalse(PagineScritte.testo(PaginaGozzo.t(key, 1, 2)).contains("gozzo_mio"), key);
			}
		}
		PagineScritte.scrive("gozzo", out);
	}
}
