package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A player who runs for mayor (phase 24): the days, what a campaign is worth, the council after, the save. */
class CorsaTest {
	private static final String IO = "00000000-0000-0000-0000-000000000001";

	/** A campaign: 0 nothing but the signatures, 1 half, 2 all of it well done. */
	private static Corsa corsa(Comuni.Profilo c, int how) {
		Corsa k = Corsa.nuova(IO, "Peppe", how * 0.3);
		k.promesse.addAll(List.of(Problema.ACQUA, Problema.STRADE, Problema.SPOPOLAMENTO));
		k.firme = Regole.get().firme(c) + how * 4;
		for (int n = 0; n < how * 3; n++) {
			k.tabelloni.add(n);
		}
		k.porte = how * 14;
		k.comizi = how * Corsa.COMIZI * 0.42;
		k.confronto = how * Corsa.CONFRONTO * 0.42;
		return k;
	}

	@Test
	void theDays() {
		StatoProvincia s = StatoProvincia.nuovo(28);
		for (Comuni.Profilo c : Comuni.all()) {
			long vote = Elezioni.prossima(c, 28);
			StatoProvincia.Paese p = s.paesi.get(c.id());
			p.attesa = Long.MIN_VALUE;
			assertEquals(Fase.VOTO, Fase.di(p, c, vote));
			assertEquals(Fase.SILENZIO, Fase.di(p, c, vote - 1));
			assertEquals(Fase.CAMPAGNA, Fase.di(p, c, vote - Elezioni.CAMPAGNA));
			assertEquals(Fase.DEPOSITO, Fase.di(p, c, vote - Elezioni.CAMPAGNA - 1));
			assertEquals(Elezioni.CAMPAGNA, Regole.get().campagna(), "the same rule in both places");
			p.attesa = vote + 7;
			assertEquals(Fase.CAMPAGNA, Fase.di(p, c, vote + 2), "again before the runoff");
		}
		assertEquals(28 + 13, Elezioni.prossima(Comuni.of("trapani"), 1), "the capital votes early in a new world");
	}

	@Test
	void whatACampaignIsWorth() {
		double[] won = new double[3], share = new double[3];
		int all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			for (int cycle = 0; cycle < 6; cycle++) {
				long vote = Elezioni.prossima(c, 28 + cycle * 140L);
				for (int how = 0; how < 3; how++) {
					StatoProvincia s = StatoProvincia.nuovo(vote - 30);
					s.fino(vote - 9);
					Corsa k = corsa(c, how);
					s.paesi.get(c.id()).corse.add(k);
					s.fino(vote - 3);
					assertTrue(k.ammessa);
					assertEquals(Amministrazione.quanteListe(c) + 1, Elezioni.candidati(c, s.paesi.get(c.id())).size());
					s.fino(vote + 9);
					StatoProvincia.Paese p = s.paesi.get(c.id());
					share[how] += p.quote[p.quote.length - 1] / 10.0;
					won[how] += p.giocatore != null ? 1 : 0;
					assertTrue(p.corse.isEmpty(), "the next time one begins again");
					Amministrazione a = Amministrazione.di(c, p);
					assertEquals(p.giocatore != null ? "Peppe" : a.sindaco().intero(), a.sindaco().intero());
					assertEquals(c.consiglieri(), a.consiglio().size());
					long own = a.consiglio().stream().filter(q -> q.persona().intero().equals("Peppe")).count();
					assertTrue(own <= 1 && (p.giocatore == null || own == 0), "the mayor does not sit among the councillors");
				}
				all++;
			}
		}
		System.out.printf("  senza campagna %.0f%% dei voti, vince %.0f%%; a meta' %.0f%%, %.0f%%; ben fatta %.0f%%, %.0f%%%n", share[0] / all, won[0] / all * 100, share[1] / all, won[1] / all * 100, share[2] / all, won[2] / all * 100);
		assertTrue(won[0] / all < 0.05 && won[1] / all > 0.08 && won[1] / all < 0.6 && won[2] / all > 0.6 && won[2] / all < 0.97, "it is earned, and never certain");
	}

	@Test
	void theListsClose() {
		Comuni.Profilo c = Comuni.of("trapani");
		long vote = Elezioni.prossima(c, 28);
		StatoProvincia s = StatoProvincia.nuovo(vote - 20);
		Corsa few = corsa(c, 1), none = corsa(c, 1);
		few.firme = Regole.get().firme(c) - 1;
		none.promesse.clear();
		s.paesi.get("trapani").corse.addAll(List.of(few, none));
		s.fino(vote - 6);
		assertTrue(s.paesi.get("trapani").corse.isEmpty());
		assertEquals(2, s.fatti.stream().filter(f -> f.tipo().equals("lista_esclusa")).count());
	}

	@Test
	void theTermAndThePromises() {
		Comuni.Profilo c = Comuni.of("trapani");
		long vote = Elezioni.prossima(c, 28);
		StatoProvincia s = StatoProvincia.nuovo(vote - 20);
		Corsa k = corsa(c, 2);
		k.stima = 1;
		k.comizi = Corsa.COMIZI;
		k.porte = 90;
		s.paesi.get("trapani").corse.add(k);
		s.fino(vote + 9);
		StatoProvincia.Paese p = s.paesi.get("trapani");
		if (p.giocatore == null) {
			return; // it is never certain
		}
		assertEquals(1, p.giocatore.mandati);
		assertEquals(Problema.values().length, p.giocatore.partenza.size());
		Map<Problema, Double> now = new java.util.EnumMap<>(Problema.class);
		for (Problema q : Problema.values()) {
			now.put(q, Math.min(98, p.giocatore.partenza.get(q) + 12));
		}
		assertTrue(p.giocatore.bilancio(now) > 0 && p.giocatore.bilancio(p.giocatore.partenza) <= p.giocatore.bilancio(now));
		StatoProvincia read = StatoProvincia.leggi(s.scrivi());
		assertNotNull(read);
		assertEquals("Peppe", Elezioni.sindaco(c, read.paesi.get("trapani")).persona().intero());
		assertEquals(p.giocatore.promesse, read.paesi.get("trapani").giocatore.promesse);
		// a world saved before the players could stand
		StatoProvincia old = StatoProvincia.leggi(s.scrivi().replace("\"corse\":[],", ""));
		assertNotNull(old);
		assertTrue(old.paesi.get("trapani").corse.isEmpty());
	}

	@Test
	void thePlaces() {
		for (Comuni.Profilo c : Comuni.all()) {
			List<int[]> at = Allestimenti.luoghi(c);
			if (at == null) {
				int[] mid = it.trapanimafia.provincia.Piazze.centro(c.id());
				it.trapanimafia.world.CityRepository.at(mid[0], mid[1]);
				at = Allestimenti.luoghi(c);
			}
			assertNotNull(at, c.nome());
			int[] square = Allestimenti.piazza(c, at.getFirst());
			System.out.println("  " + c.nome() + ": tabelloni " + at.size() + ", piazza " + square[0] + "," + square[1]);
			assertTrue(!at.isEmpty() && at.size() <= Corsa.TABELLONI);
		}
	}

	@Test
	void thePlatform() {
		Comuni.Profilo c = Comuni.of("alcamo");
		for (long seed = 0; seed < 60; seed++) {
			for (boolean radio : new boolean[] {false, true}) {
				for (String always : new String[] {"giusta", "altri", "battuta", "concreto"}) {
					Comizio q = Comizio.nuovo(c, seed, corsa(c, 1), radio);
					while (!q.finito()) {
						for (Pagina.Voce v : q.pagina().voci()) {
							PagineScritte.testo(v.testo());
						}
						q = q.risponde(!always.equals("giusta") ? always : q.promesse().contains(q.domanda()) ? "concreto" : "onesto");
					}
					for (Pagina.Voce v : q.pagina().voci()) {
						PagineScritte.testo(v.testo());
					}
					double most = radio ? Corsa.CONFRONTO : Corsa.COMIZI / Regole.get().comizi();
					assertTrue(always.equals("giusta") ? Math.abs(q.valore() - most) < 1e-9 : always.equals("altri") ? q.valore() == 0 : always.equals("battuta") ? q.valore() < most : q.valore() <= most + 1e-9);
				}
			}
		}
	}

	@Test
	void theSheet() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			long vote = Elezioni.prossima(c, 28);
			for (int back : new int[] {30, 12, 5, 2, 1, 0}) {
				StatoProvincia s = StatoProvincia.nuovo(vote - back);
				StatoProvincia.Paese p = s.paesi.get(c.id());
				p.attesa = Long.MIN_VALUE;
				for (int who = 0; who < 5; who++) {
					p.corse.clear();
					if (who >= 3) {
						Corsa k = corsa(c, who - 2);
						k.ammessa = back <= 7;
						k.firme = who == 3 ? 7 : 30;
						if (who == 3) {
							k.promesse.removeLast();
						}
						k.multe = who - 3;
						p.corse.add(k);
					}
					for (Pagina.Voce v : PaginaPolitica.di(s, c, new PaginaPolitica.Io(IO, who != 1, who == 2), vote - back, 19).voci()) {
						PagineScritte.testo(v.testo());
						PagineScritte.testo(v.valore());
					}
					if (c.id().equals("trapani") && who == 3 && back == 12) {
						out.put("lista", PaginaPolitica.di(s, c, new PaginaPolitica.Io(IO, true, false), vote - back, 19));
					}
					if (c.id().equals("trapani") && who == 4 && back == 2) {
						p.corse.getFirst().multe = 0;
						out.put("campagna", PaginaPolitica.di(s, c, new PaginaPolitica.Io(IO, true, false), vote - back, 19));
					}
				}
			}
		}
		out.put("comizio", Comizio.nuovo(Comuni.of("trapani"), 5, corsa(Comuni.of("trapani"), 1), false).risponde("concreto").pagina());
		PagineScritte.scrive("politica", out);
		assertNull(Elezioni.sindaco(Comuni.of("trapani"), StatoProvincia.nuovo(28).paesi.get("trapani")).persona().cognome().isEmpty() ? "x" : null);
		assertEquals(0, CityCalendar.weekday(28));
	}
}
