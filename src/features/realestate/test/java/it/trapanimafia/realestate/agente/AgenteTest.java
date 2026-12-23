package it.trapanimafia.realestate.agente;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.realestate.agente.Incarico.Esito;
import it.trapanimafia.realestate.compra.Acquisto.Casa;
import it.trapanimafia.realestate.compra.Immobile.Raggiro;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Being an estate agent (phase 21): one can pass by knowing the answers and not by chance; every home can be sold by who thinks; who lies loses the city. */
class AgenteTest {
	private static Incarico casa(int n) {
		return Incarico.nuovo(new Casa("lot/" + n * 104_729L + "/" + n % 3, "Via dei Prova " + (1 + n % 90), 45 + n % 90, 500_000 + n % 11 * 40_000, 1 + n % 5, n % 3 == 0, 28, 0, 0, 0, 0), 28);
	}

	@Test
	void theExamination() {
		int byChance = 0;
		for (int n = 0; n < 2_000; n++) {
			String who = "p" + n;
			Agente a = Agente.ISCRITTO;
			long day = 28;
			Set<Integer> asked = new HashSet<>();
			while (a.stadio() == Agente.Stadio.CORSO) {
				assertTrue(a.lezione(day) && asked.add(Esame.lezione(who, a.lezioni())), "a new one each time");
				a = a.impara(day);
				assertFalse(a.lezione(day), "one a day");
				day++;
			}
			assertEquals(28 + Esame.LEZIONI, day);
			assertTrue(a.puoEsame(day));
			Agente good = a.comincia(day), blind = good;
			for (int q = 0; q < Esame.DOMANDE; q++) {
				int what = Esame.domanda(who, day, q), right = Esame.giusta(what, 1) ? 1 : Esame.giusta(what, 2) ? 2 : 3;
				good = good.risponde(Esame.giusta(what, right), day);
				blind = blind.risponde(Esame.giusta(what, 1 + (n * 7 + q * 5) % 3), day);
			}
			assertEquals(Agente.Stadio.ABILITATO, good.stadio());
			byChance += blind.stadio() == Agente.Stadio.ABILITATO ? 1 : 0;
			if (blind.stadio() != Agente.Stadio.ABILITATO) {
				assertFalse(blind.puoEsame(day + 1));
				assertTrue(blind.puoEsame(day + Esame.RIPROVA));
			}
		}
		assertTrue(byChance < 120, "by chance " + byChance);
	}

	@Test
	void everyHomeCanBeSold() {
		int sold = 0, all = 0, blind = 0;
		long earned = 0;
		for (int n = 0; n < 1_500; n++) {
			Incarico k = casa(n);
			if (k.immobile().raggiro() != Raggiro.NESSUNO) {
				continue;
			}
			all++;
			assertEquals(4, k.prezzi().size());
			assertEquals(3, k.clienti().size());
			long price = k.prezzi().stream().min(java.util.Comparator.comparingLong(p -> Math.abs(p - k.giusto()))).orElseThrow();
			Incarico priced = k.visto().stima(price);
			assertTrue(Math.abs(priced.scarto()) <= 2);
			Incarico best = null;
			for (int c = 0; c < 3; c++) {
				Incarico shown = priced.mostra(c, true, 0);
				best = shown.esito() == Esito.COMPRA ? shown : best;
			}
			if (best != null) {
				sold++;
				earned += best.provvigione();
				assertTrue(best.stimaCitta() > 0, "who works well is spoken well of");
			}
			blind += k.visto().stima(k.prezzi().get(n % 4)).mostra(n / 4 % 3, true, 0).esito() == Esito.COMPRA ? 1 : 0;
			if (!k.immobile().visibili().isEmpty()) {
				assertTrue(priced.mostra(0, false, 0).stimaCitta() < 0, "the damp comes out, and so does the lie");
			}
		}
		System.out.println("  agente: vendibili " + sold + " su " + all + ", a caso " + blind + ", provvigione media " + earned / Math.max(1, sold) / 100 + " euro");
		assertTrue(sold > all * 85 / 100 && blind < sold / 2);
	}

	@Test
	void thePages() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		double now = 40 * 24 + 11;
		out.put("inizio", PaginaAgente.di(null, "io", now, List.of()));
		out.put("lezione", PaginaAgente.di(Agente.ISCRITTO, "io", now, List.of()));
		Agente done = new Agente(Agente.Stadio.ABILITATO, 5, 30, 0, 10, 9, 66, 4, 64_300, null);
		out.put("incarichi", PaginaAgente.di(done, "io", now, List.of(Component.literal("Via dei Prova 8"), Component.literal("Vicolo dei Test 3"))));
		int n = 0;
		while (casa(n).immobile().raggiro() != Raggiro.NESSUNO || casa(n).immobile().visibili().size() != 1) {
			n++;
		}
		Incarico k = casa(n);
		out.put("stima", PaginaAgente.di(done.con(k.visto()), "io", now, List.of()));
		out.put("clienti", PaginaAgente.di(done.con(k.visto().stima(k.giusto())), "io", now, List.of()));
		PagineScritte.scrive("agente", out);
		for (int q = 0; q < Esame.quante(); q++) {
			PagineScritte.testo(PaginaAgente.t("domanda." + (q + 1)));
			PagineScritte.testo(PaginaAgente.t("spiega." + (q + 1)));
			for (int a = 1; a <= 3; a++) {
				PagineScritte.testo(PaginaAgente.t("domanda." + (q + 1) + "." + a));
			}
		}
		for (int m = 0; m < 300; m++) {
			Incarico i = casa(m);
			for (Incarico s : List.of(i, i.visto(), i.visto().stima(i.giusto()), i.visto().stima(i.giusto()).mostra(m % 3, true, now + 5))) {
				PaginaAgente.di(done.con(s), "io", now, List.of()).voci().forEach(v -> {
					PagineScritte.testo(v.testo());
					PagineScritte.testo(v.valore());
				});
			}
		}
		Agente saved = done.con(k.visto().stima(5).mostra(1, false, 900.5));
		assertEquals(saved, Agente.CODEC.parse(JsonOps.INSTANCE, Agente.CODEC.encodeStart(JsonOps.INSTANCE, saved).getOrThrow()).getOrThrow());
		assertNull(done.incarico());
	}
}
