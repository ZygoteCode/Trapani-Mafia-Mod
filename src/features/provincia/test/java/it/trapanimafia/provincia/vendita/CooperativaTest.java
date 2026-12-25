package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The cooperative of who grows: one head one vote, the money at once and at the end of the year (phase 25 [IT-32]). */
class CooperativaTest {
	private static Cooperativa prova(String town) {
		Cooperativa c = Cooperativa.nuova(town, 0);
		for (int k = 0; k < Cooperativa.ALTRI; k++) {
			Cooperativa.Membro m = new Cooperativa.Membro();
			m.id = town + "-" + k;
			m.nome = List.of("Pina Grammatico", "Vito Scuderi", "Nzulu Adragna", "Rosa Genna", "Turi Culcasi", "Cettina Poma", "Peppe Barraco", "Mimma Lombardo", "Gaspare Todaro").get(k);
			m.indole = k % 4;
			c.altri.add(m);
		}
		return c;
	}

	@Test
	void oneHeadOneVote() {
		int moved = 0, all = 0;
		for (Comuni.Profilo town : Comuni.all()) {
			for (int year = 0; year < 4; year++) {
				long day = year * CityCalendar.CYCLE + Cooperativa.ASSEMBLEA;
				Cooperativa a = prova(town.id()), b = prova(town.id());
				a.giorno = b.giorno = day - 5;
				a.entra("x", 0);
				b.entra("x", 0);
				a.conferisce("x", 5_000_000); // who brings a lot has no more votes than who brings nothing
				a.soci.get("x").voto = new int[] {1, 1, 1};
				b.soci.get("x").voto = new int[] {1, 1, 1};
				a.fino(day, 20);
				b.fino(day, 20);
				for (int k = 0; k < 3; k++) {
					assertEquals(Cooperativa.ALTRI + 1, a.conta[k * 2] + a.conta[k * 2 + 1]);
					assertEquals(a.conta[k * 2], b.conta[k * 2]);
				}
				// the same assembly with who plays against, and two members brought over
				Cooperativa c = prova(town.id());
				c.giorno = day - 5;
				c.entra("x", 0);
				c.conferisce("x", 1_000);
				c.soci.get("x").voto = new int[] {-1, -1, -1};
				int won = 0;
				for (int k = 0; k < c.altri.size() && c.soci.get("x").parole < Cooperativa.PAROLE; k++) {
					won += c.parla("x", c.altri.get(k), day - 3, true) ? 1 : 0;
				}
				assertFalse(c.parla("x", c.altri.get(8), day - 3, true), "no more than three");
				c.fino(day, 20);
				all += 3;
				for (int k = 0; k < 3; k++) {
					assertTrue(c.conta[k * 2] <= a.conta[k * 2] - 1);
					moved += c.passata(k) != a.passata(k) ? 1 : 0;
				}
				assertTrue(won <= 3);
				assertEquals(0, c.soci.get("x").parole);
			}
		}
		System.out.println("assemblee: il voto e tre chiacchiere cambiano " + moved + " proposte su " + all);
		assertTrue(moved > all / 8 && moved < all * 2 / 3);
	}

	@Test
	void theBalanceFollowsTheYearAndTheGoods() {
		int good = 0, bad = 0;
		double sum = 0;
		for (Comuni.Profilo town : Comuni.all()) {
			for (int year = 0; year < 8; year++) {
				long from = year * 28L;
				Cooperativa c = prova(town.id());
				c.giorno = from;
				c.entra("grande", from);
				c.entra("piccolo", from);
				assertEquals(60_000, c.conferisce("grande", 100_000));
				assertEquals(6_000, c.conferisce("piccolo", 10_000));
				int how = c.annata(from + 27);
				c.votata = from + 27; // no assembly this time
				List<Cooperativa.Fatto> news = c.fino(from + 28, 1);
				assertEquals(2, news.stream().filter(f -> f.che().equals("saldo")).count());
				long big = c.soci.get("grande").saldo, small = c.soci.get("piccolo").saldo;
				assertTrue(Math.abs(big - 10 * small) <= 10, "in proportion to what was brought");
				double end = (60_000 + big) / 100_000.0;
				sum += end;
				assertTrue(end > 0.9 && end < 1.2, how + " " + end);
				if (how >= 100) {
					good++;
					assertTrue(end >= 1);
				} else {
					bad++;
					assertTrue(end < 1);
				}
			}
		}
		System.out.println("cooperativa: anni buoni " + good + ", cattivi " + bad + ", in media " + sum / (good + bad));
		assertTrue(good > 20 && bad > 20);
		// who goes away has the share back
		Cooperativa c = prova("vita");
		c.entra("x", 0);
		assertEquals(5_000, c.esce("x"));
		assertTrue(c.soci.isEmpty());
	}

	@Test
	void whatIsBoughtTogetherHelps() {
		Cooperativa c = prova("salemi");
		int before = c.annata(10);
		c.opere.add("cella");
		assertTrue(c.annata(10) > before);
		assertEquals("pannelli", c.proposta(1, 10));
		c.opere.addAll(List.of("pannelli", "furgone", "etichette"));
		assertEquals("cena", c.proposta(1, 10));
		c.acconto = 50;
		assertEquals("acconto_su", c.proposta(0, 10));
		c.acconto = 75;
		assertEquals("acconto_giu", c.proposta(0, 10));
		assertTrue(Cooperativa.seduta(18, 18.5) && !Cooperativa.seduta(18, 21) && !Cooperativa.seduta(19, 18.5));
		assertTrue(CityCalendar.weekday(18) < 6);
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Cooperativa c = prova("salemi");
		out.put("fuori", PaginaCooperativa.di(c, "x", true, -1, false, 9, 10));
		c.entra("x", 0);
		c.conferisce("x", 48_200);
		out.put("socio", PaginaCooperativa.di(c, "x", true, 6_400, false, 9, 10));
		c.altri.get(1).sentito = true;
		c.altri.get(1).con = "x";
		c.altri.get(4).sentito = true;
		c.soci.get("x").parole = 2;
		c.soci.get("x").voto = new int[] {1, 0, -1};
		out.put("assemblea", PaginaCooperativa.di(c, "x", true, -1, true, 18, 18.6));
		c.fino(18, 20);
		out.put("dopo", PaginaCooperativa.di(c, "x", true, -1, true, 18, 20));
		out.values().forEach(p -> assertTrue(p.voci().size() > 5 && p.voci().size() < Pagina.MASSIMO));
		PagineScritte.scrive("cooperativa", out);
	}
}
