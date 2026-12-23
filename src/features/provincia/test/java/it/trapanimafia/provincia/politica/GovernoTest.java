package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Opere;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A comune in the hands of a player (phase 24): who works keeps what they have promised, who does nothing does not, who gives in goes home. */
class GovernoTest {
	private static final String IO = "00000000-0000-0000-0000-000000000001";

	/** A comune the day after a player has been chosen. */
	private static StatoProvincia eletto(Comuni.Profilo c, long day) {
		StatoProvincia s = StatoProvincia.nuovo(day);
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Corsa k = Corsa.nuova(IO, "Peppe", 0.5);
		k.promesse.addAll(List.of(Problema.ACQUA, Problema.STRADE, Problema.INCENDI));
		k.ammessa = true;
		k.mandati = 1;
		k.governo = new Governo();
		for (Problema q : Problema.values()) {
			k.partenza.put(q, p.indice(q));
		}
		p.insediate = new java.util.ArrayList<>(List.of(k));
		p.giocatore = k;
		p.candidato = Amministrazione.quanteListe(c);
		p.quote = Arrays.copyOf(p.quote, p.quote.length + 1);
		p.quote[p.quote.length - 1] = 400;
		p.seggi = p.quote;
		p.consenso = 60;
		p.attesa = Long.MIN_VALUE;
		return s;
	}

	/** 0 does nothing, 1 works, 2 takes every advice. */
	private static void giornata(StatoProvincia s, Comuni.Profilo c, int how, long day) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		if (p.giocatore == null || how == 0) {
			return;
		}
		Governo g = p.giocatore.governo;
		for (Problema q : Problema.values()) {
			if (g.giunta[q.ordinal()] < 0) {
				boolean promised = p.giocatore.promesse.contains(q);
				g.giunta[q.ordinal()] = Governo.candidati(c, p.mandato, q).stream().max(java.util.Comparator.comparingInt(a -> promised ? a.bravura() : a.fedelta())).orElseThrow().numero();
			}
		}
		if (!g.daVotare && Arrays.equals(g.vigente, new int[] {2, 2, 2, 2, 2, 2})) {
			for (Problema q : p.giocatore.promesse) {
				for (int k = 0; k < Governo.VOCI; k++) {
					if (k == Governo.VOCI - 1 || !p.giocatore.promesse.contains(Problema.values()[k])) {
						if (g.proposta[k] > 1 && g.proposta[q.ordinal()] < 3) {
							assertTrue(g.sposta(k, q.ordinal()));
						}
					}
				}
			}
		}
		if (g.lettera >= 0) {
			int letter = g.lettera, best = 0;
			Governo.Effetto[] all = Governo.LETTERE[letter];
			for (int k = 0; k < all.length; k++) {
				boolean can = all[k].spesa() <= g.cassa;
				if (how == 2 && all[k].ombra() || can && !all[k].ombra() && (all[best].spesa() > g.cassa || all[k].gente() + all[k].quanto() > all[best].gente() + all[best].quanto())) {
					best = k;
				}
			}
			Governo.Effetto e = g.risponde(best);
			if (e != null) {
				if (e.dove() != null) {
					s.muovi(c.id(), e.dove(), e.quanto());
				}
				p.consenso = Math.clamp(p.consenso + e.gente(), 5, 95);
			}
		}
		for (Governo.Ordinanza o : List.of(Governo.Ordinanza.TIR_FUORI, Governo.Ordinanza.TERRENI_PULITI, Governo.Ordinanza.MERCATO_SERALE)) {
			if (g.ordinanze.size() < Governo.INSIEME && !g.ordinanze.containsKey(o.name())) {
				g.ordinanze.put(o.name(), day + Governo.ORDINANZA);
			}
		}
		if (p.opera.fase == Opere.Fase.GARA && g.busta < 0 && how == 2) {
			List<Governo.Busta> all = Governo.buste(c, p.opera);
			g.assegna(Governo.consigliata(all), all, day);
			g.ombre += 2;
		}
	}

	@Test
	void whoWorksAndWhoDoesNot() {
		double[] kept = new double[3], esteem = new double[3], out = new double[3];
		int towns = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			long start = Elezioni.prossima(c, 28) + 2;
			for (int how = 0; how < 3; how++) {
				StatoProvincia s = eletto(c, start);
				StatoProvincia.Paese p = s.paesi.get(c.id());
				Corsa me = p.giocatore;
				Map<Problema, Double> now = new EnumMap<>(Problema.class);
				for (long d = start + 1; d < start + 4L * CityCalendar.CYCLE + 20; d++) {
					giornata(s, c, how, d);
					s.fino(d);
					if (p.giocatore == null) {
						break;
					}
					Governo g = p.giocatore.governo;
					assertEquals(Governo.PARTI, Arrays.stream(g.vigente).sum());
					assertEquals(Governo.PARTI, Arrays.stream(g.proposta).sum());
					assertTrue(g.cassa >= 0 && g.ordinanze.size() <= Governo.INSIEME);
				}
				for (Problema q : Problema.values()) {
					now.put(q, p.indice(q));
				}
				out[how] += p.giocatore == null ? 1 : 0;
				kept[how] += me.promesse.stream().filter(q -> me.mantenuta(q, now)).count();
				esteem[how] += p.consenso;
				if (p.giocatore == null) {
					assertTrue(p.commissariato && p.esclusi.containsKey(IO));
					assertEquals("Commissione straordinaria", Elezioni.sindaco(c, p).persona().intero());
					assertNotNull(Amministrazione.di(c, p));
					assertTrue(s.fatti.stream().anyMatch(f -> f.tipo().equals("comune_sciolto")));
				}
			}
			towns++;
		}
		System.out.printf("  promesse mantenute: fermo %.1f, al lavoro %.1f; consenso %.0f, %.0f; sciolti: %.0f, %.0f, chi cede %.0f su %d%n", kept[0] / towns, kept[1] / towns, esteem[0] / towns, esteem[1] / towns, out[0], out[1], out[2], towns);
		assertTrue(kept[1] > kept[0] + towns * 0.8 && kept[1] / towns >= 1.5 && kept[1] / towns < 3, "one can keep one's word, not always");
		assertTrue(esteem[1] > esteem[0] + towns * 8);
		assertTrue(out[0] == 0 && out[1] == 0 && out[2] > towns * 0.6);
	}

	@Test
	void theGiunta() {
		for (Comuni.Profilo c : Comuni.all()) {
			for (Problema q : Problema.values()) {
				List<Governo.Assessore> three = Governo.candidati(c, 3, q);
				assertEquals(3, three.size());
				assertTrue(three.stream().anyMatch(Governo.Assessore::donna) && !three.stream().allMatch(Governo.Assessore::donna), "one can always choose");
				assertEquals(three, Governo.candidati(c, 3, q));
			}
			Governo able = new Governo(), faithful = new Governo();
			for (Problema q : Problema.values()) {
				able.giunta[q.ordinal()] = Governo.candidati(c, 1, q).stream().filter(a -> a.bravura() == 5).findFirst().orElseThrow().numero();
				faithful.giunta[q.ordinal()] = Governo.candidati(c, 1, q).stream().filter(a -> a.fedelta() == 5).findFirst().orElseThrow().numero();
			}
			assertTrue(able.spinta(c, 1, Problema.ACQUA) > faithful.spinta(c, 1, Problema.ACQUA) && able.maggioranza(c, 1, 60) < faithful.maggioranza(c, 1, 60));
		}
	}

	@Test
	void theTenderAndTheAdvice() {
		for (Comuni.Profilo c : Comuni.all()) {
			Opere.Opera work = new Opere.Opera();
			for (long d = 0; d < 30; d++) {
				work.fino = d;
				List<Governo.Busta> all = Governo.buste(c, work);
				assertEquals(1, all.get(Governo.consigliata(all)).qualita(), "nobody ever advises the good one");
			}
		}
	}

	@Test
	void thePetition() {
		Comuni.Profilo c = Comuni.of("alcamo");
		StatoProvincia s = StatoProvincia.nuovo(30);
		StatoProvincia.Paese p = s.paesi.get("alcamo");
		p.petizione = Petizione.nuova(IO, "Peppe", Problema.STRADE, 30);
		p.petizione.firme = Petizione.FIRME;
		for (long d = 31; d < 31 + 60 && p.petizione != null; d++) {
			s.fino(d);
		}
		assertNull(p.petizione);
		p.petizione = Petizione.nuova(IO, "Peppe", Problema.STRADE, s.giorno);
		s.fino(s.giorno + Petizione.DURA + 2);
		assertNull(p.petizione, "one that nobody signs is forgotten");
		assertNotNull(StatoProvincia.leggi(s.scrivi()));
	}

	@Test
	void theDesk() throws java.io.IOException {
		Comuni.Profilo c = Comuni.of("trapani");
		Map<String, Pagina> out = new LinkedHashMap<>();
		long start = Elezioni.prossima(c, 28) + 2;
		StatoProvincia s = eletto(c, start);
		StatoProvincia.Paese p = s.paesi.get("trapani");
		for (long d = start + 1; d < start + 60; d++) {
			giornata(s, c, d % 3 == 0 ? 1 : 0, d);
			s.fino(d);
			for (String sheet : PaginaMandato.FOGLI) {
				for (int from = -1; from < 2; from++) {
					PaginaMandato.di(s, c, sheet, from, d).voci().forEach(v -> {
						PagineScritte.testo(v.testo());
						PagineScritte.testo(v.valore());
					});
				}
			}
			PaginaMandato.albo(s, c, d).voci().forEach(v -> PagineScritte.testo(v.testo()));
		}
		Governo g = p.giocatore.governo;
		for (int n = 0; n < Governo.LETTERE.length; n++) {
			g.lettera = n;
			g.cassa = n % 2 == 0 ? 80 : 5;
			Pagina q = PaginaMandato.di(s, c, "posta", -1, s.giorno);
			q.voci().forEach(v -> PagineScritte.testo(v.testo()));
			for (int k = 0; k < Governo.LETTERE[n].length; k++) {
				PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.mandato.eco." + n + "." + k));
			}
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.mandato.lettera.oggetto." + n));
		}
		for (Governo.Atto a : List.of(new Governo.Atto(1, 1, "accesso", ""), new Governo.Atto(1, 1, "bilancio_no", ""), new Governo.Atto(1, 1, "vicesindaco", ""), new Governo.Atto(1, 1, "nomina", "x"), new Governo.Atto(1, 1, "lettera", "3"), new Governo.Atto(1, 1, "gara", "2"),
				new Governo.Atto(1, 1, "ordinanza_fine", "fontanelle"))) {
			g.albo.addFirst(a);
		}
		PaginaMandato.albo(s, c, s.giorno).voci().forEach(v -> PagineScritte.testo(v.testo()));
		g.lettera = 3;
		g.cassa = 47;
		out.put("scrivania", PaginaMandato.di(s, c, "scrivania", -1, s.giorno));
		out.put("posta", PaginaMandato.di(s, c, "posta", -1, s.giorno));
		out.put("bilancio", PaginaMandato.di(s, c, "bilancio", -1, s.giorno));
		out.put("giunta", PaginaMandato.di(s, c, "giunta", -1, s.giorno));
		p.opera.fase = Opere.Fase.GARA;
		g.busta = -1;
		out.put("gara", PaginaMandato.di(s, c, "gara", -1, s.giorno));
		out.get("gara").voci().forEach(v -> PagineScritte.testo(v.testo()));
		PagineScritte.scrive("mandato", out);
		assertFalse(g.albo.isEmpty());
		// the opposition, the petitions, on the sheet of everybody
		p.giocatore = null;
		p.candidato = 0;
		p.petizione = Petizione.nuova(IO, "Peppe", Problema.ACQUA, s.giorno);
		for (int k = 0; k < 4; k++) {
			p.petizione.firme = k * 6;
			PaginaPolitica.di(s, c, new PaginaPolitica.Io(IO, true, false, k == 1), s.giorno, 12).voci().forEach(v -> PagineScritte.testo(v.testo()));
		}
		assertTrue(Scrivania.consigliere(p, IO));
		for (String fact : List.of("bilancio_passa", "bilancio_bocciato", "accesso_atti", "comune_sciolto", "dimissioni", "petizione_accolta", "interrogazione", "voto_di_scambio", "voto_denunciato", "lista_ammessa", "lista_esclusa")) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.provincia.fatto." + fact, "a", "b", "c"));
		}
	}

	/** The letters come: one every two or three days, all twelve before any comes back [NC3-302]. */
	@Test
	void theLettersCome() {
		Comuni.Profilo c = Comuni.of("trapani");
		StatoProvincia s = StatoProvincia.nuovo(28);
		StatoProvincia.Paese p = s.paesi.get(c.id());
		p.giocatore = Corsa.nuova(IO, "Peppe", 0.5);
		p.giocatore.promesse.addAll(List.of(Problema.ACQUA, Problema.STRADE, Problema.SPOPOLAMENTO));
		p.giocatore.governo = new Governo();
		Set<Integer> come = new HashSet<>();
		for (int d = 0; d < 24; d++) {
			Mandati.avanza(s, c, p, 29 + d);
			if (p.giocatore.governo.lettera >= 0) {
				come.add(p.giocatore.governo.lettera);
				p.giocatore.governo.lettera = -1;
			}
			if (d == 9) {
				assertTrue(come.size() >= 4, "ten days, " + come.size() + " letters");
			}
		}
		assertEquals(12, come.size());
	}
}
