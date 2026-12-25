package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NomiBloccati;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Consorzio;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.Racconto;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.politica.Temi.Tema;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The life round a town hall (phase 24): what the quarters ask for, the names on the ballot, the papers, the committees, the box in the square, the votes from outside. */
class VicinatoTest {
	private static final String IO = "00000000-0000-0000-0000-000000000001";

	@Test
	void whatTheQuartersTalkAbout() {
		CityRepository.Loaded city = CityRepository.get();
		Census people = CensusGenerator.generate(city.data(), it.trapanimafia.residents.sim.PlaceBook.get(), 42L, 2500);
		StatoProvincia s = StatoProvincia.nuovo(40);
		StatoProvincia.Paese town = s.paesi.get("trapani");
		Set<List<Temi.Peso>> seen = new HashSet<>();
		Map<Tema, Integer> said = new LinkedHashMap<>();
		for (int x = -500; x < 3_500; x += 400) {
			for (int z = -800; z < 1_000; z += 400) {
				int x0 = x, z0 = z;
				List<Resident> here = people.residents().stream().filter(r -> Math.hypot(r.home().doorX() - x0, r.home().doorZ() - z0) < 320).toList();
				if (here.size() < 20) {
					continue;
				}
				List<Temi.Peso> t = Temi.calcola(here, town);
				assertEquals(3, t.size());
				assertTrue(t.get(0).peso() >= t.get(2).peso() && t.get(0).peso() <= 5 && t.get(0).peso() > 0);
				assertEquals(t, Temi.calcola(here, town), "the same people ask for the same things");
				seen.add(t);
				here.forEach(r -> said.merge(Temi.di(r.id().getMostSignificantBits(), r.identity().age(), t), 1, Integer::sum));
			}
		}
		System.out.println("  temi: " + seen.size() + " quartieri diversi; " + said);
		assertTrue(seen.size() >= 3 && said.size() >= 7);
		// a road mended is talked about less
		int before = peso(town, Tema.BUCHE);
		town.indici[Problema.STRADE.ordinal()] = 95;
		assertTrue(peso(town, Tema.BUCHE) < before || before == 0);
	}

	private static int peso(StatoProvincia.Paese town, Tema t) {
		return Temi.calcola(List.of(), town).stream().filter(q -> q.tema() == t).mapToInt(Temi.Peso::peso).sum();
	}

	/** Who asks is chosen, who does not is not; the seats are as many as they were; and what one has written stays in the town. */
	@Test
	void theCouncil() {
		int asked = 0, silent = 0, all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			for (int list = 0; list < Amministrazione.quanteListe(c); list++) {
				long vote = Elezioni.prossima(c, 28);
				StatoProvincia s = StatoProvincia.nuovo(vote - 12);
				StatoProvincia.Paese p = s.paesi.get(c.id());
				Aspirante good = Aspirante.nuovo(IO, "Peppe", list), lazy = Aspirante.nuovo("altro", "Pina", list);
				lazy.donna = true;
				good.preferenze = 25; // seventy asked, one in three says yes
				p.aspiranti.addAll(List.of(good, lazy));
				s.fino(vote + 9);
				assertTrue(p.aspiranti.isEmpty(), "the next time one begins again");
				Amministrazione a = Amministrazione.di(c, p);
				assertEquals(c.consiglieri(), a.consiglio().size());
				boolean in = p.eletti.stream().anyMatch(q -> q.chi.equals(IO));
				long sits = a.consiglio().stream().filter(q -> q.persona().intero().equals("Peppe")).count();
				assertEquals(in ? 1 : 0, sits, c.nome() + ", list " + list);
				assertEquals(in, Scrivania.consigliere(p, IO));
				int[] seats = Elezioni.seggi(c.consiglieri(), a.listaSindaco(), p.seggi);
				assertEquals(c.consiglieri(), Arrays.stream(seats).sum(), "all the seats, no more");
				asked += in ? 1 : 0;
				silent += p.eletti.stream().anyMatch(q -> q.chi.equals("altro")) ? 1 : 0;
				all++;
				assertNotNull(StatoProvincia.leggi(s.scrivi()));
				assertFalse(s.scriviPerTutti().contains("chiesti"));
			}
		}
		System.out.println("  consiglio: chi chiede entra " + asked * 100 / all + " volte su cento, chi non chiede " + silent * 100 / all);
		assertTrue(asked > all * 0.4 && asked < all * 0.9, asked + " of " + all);
		assertTrue(silent < all * 0.12, silent + " of " + all);
		int[] others = Aspirante.altri(Comuni.of("trapani"), 1, 0);
		for (int k = 1; k < others.length; k++) {
			assertTrue(others[k] <= others[k - 1]);
		}
	}

	@Test
	void theOtherColumn() {
		Comuni.Profilo big = Comuni.of("trapani"), small = Comuni.all().stream().filter(c -> c.abitanti() < Aspirante.DUE_NOMI).findFirst().orElseThrow();
		for (Comuni.Profilo c : List.of(big, small)) {
			List<Nomi.Nome> all = Nomi.candidati(c, 2, 1, List.of());
			assertEquals(4, all.size());
			assertEquals(2, all.stream().filter(Nomi.Nome::donna).count(), "as many women as men");
			all.forEach(n -> assertFalse(NomiBloccati.contains(n.nome())));
			Nomi n = Nomi.VUOTA.dice(c, 2, List.of(), "n0");
			assertEquals(Nomi.VUOTA, n, "first the list");
			n = n.dice(c, 2, List.of(), "l1").dice(c, 2, List.of(), "n0").dice(c, 2, List.of(), "n2");
			assertEquals(1, n.scelti().size(), "two women are not a woman and a man");
			n = n.dice(c, 2, List.of(), "n1");
			assertEquals(c == big ? 2 : 1, n.scelti().size());
			assertEquals(n, n.dice(c, 2, List.of(), "n3"));
			Nomi folded = n.dice(c, 2, List.of(), "piega");
			assertTrue(folded.chiusa() && folded.dice(c, 2, List.of(), "n3").equals(folded));
		}
		Aspirante me = Aspirante.nuovo(IO, "Peppe", 1);
		assertEquals(IO, Nomi.candidati(big, 2, 1, List.of(me)).getLast().chi());
		assertEquals(4, Nomi.candidati(big, 2, 0, List.of(me)).size());
	}

	@Test
	void whoLooksOn() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Set<Integer> cases = new HashSet<>();
		for (long seed = 0; seed < 60; seed++) {
			Vigilanza v = Vigilanza.nuova(seed);
			assertEquals(Vigilanza.QUANTI, new HashSet<>(v.casi()).size());
			cases.addAll(v.casi());
			while (!v.finita()) {
				leggi(v.pagina());
				if (seed == 4 && v.fatti() == 1) {
					out.put("vigilanza", v.pagina());
				}
				v = v.risponde(seed % 2 == 0 ? String.valueOf(Vigilanza.GIUSTE[v.casi().get(v.fatti())]) : String.valueOf((Vigilanza.GIUSTE[v.casi().get(v.fatti())] + 1) % 3));
			}
			leggi(v.pagina());
			assertEquals(seed % 2 == 0 ? Vigilanza.QUANTI : 0, v.giuste());
			assertEquals(v, v.risponde("0"));
		}
		assertEquals(Vigilanza.GIUSTE.length, cases.size(), "every one happens sooner or later");
		PagineScritte.scrive("vigilanza", out);
	}

	private static void leggi(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		});
	}

	/** A paper is always answered in the end; some are late, some have a line that does not add up. */
	@Test
	void thePapers() {
		int late = 0, odd = 0, all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			for (int what = 0; what < Accesso.ATTI; what++) {
				for (long day = 40; day < 200; day += 31) {
					StatoProvincia.Paese p = StatoProvincia.nuovo(40).paesi.get(c.id());
					Accesso a = Accesso.nuovo(IO, what, day);
					Amministrazione.Stile way = Elezioni.sindaco(c, p).stile();
					boolean was = a.strano(c);
					for (long d = day; d <= day + Accesso.GIORNI; d++) {
						a.avanza(c, p, way, d);
						assertTrue(d < day + Accesso.GIORNI || a.stato != Accesso.CHIESTO);
					}
					if (a.stato == Accesso.TARDI) {
						late++;
						assertFalse(a.avanza(c, p, way, day + 9), "it waits for who asked");
						a.riesame(day + 9);
						assertTrue(a.avanza(c, p, way, day + 9 + Accesso.RIESAME));
					}
					assertEquals(Accesso.RISPOSTO, a.stato);
					assertFalse(a.detto);
					odd += was ? 1 : 0;
					all++;
				}
			}
		}
		System.out.println("  accesso agli atti: in ritardo " + late * 100 / all + "%, una riga che non torna " + odd * 100 / all + "%");
		assertTrue(late > all / 10 && late < all / 2 && odd > all / 7 && odd < all * 0.4);
	}

	@Test
	void theCommittees() {
		Comuni.Profilo c = Comuni.of("trapani");
		StatoProvincia s = StatoProvincia.nuovo(28);
		assertEquals(Vicinato.comitati(c), s.paesi.get("trapani").comitati.size());
		s.fino(28 + 60);
		assertTrue(s.paesi.get("trapani").comitati.stream().allMatch(k -> k.forza < 15), "where nobody comes it fades");
		long heard = 0;
		for (long d = 89; d < 89 + 56; d++) {
			Comitato k = s.paesi.get("trapani").comitati.getFirst();
			if (CityCalendar.weekday(d) == Comitato.GIORNO) {
				assertTrue(k.fa(IO, "presenza", d, Comitato.PRESENZA) && !k.fa(IO, "presenza", d, Comitato.PRESENZA), "once a week");
				k.fa(IO, "festa", d, Comitato.FESTA);
				k.fa("altro", "presenza", d, Comitato.PRESENZA);
			}
			s.fino(d);
			heard += s.fatti.stream().filter(f -> f.giorno() == s.giorno && f.comune().equals("trapani") && f.tipo().equals("comitato_ascoltato")).count();
		}
		assertTrue(heard >= 1 && heard <= 4, "with two people and a feast a week it is heard: " + heard);
	}

	@Test
	void theBoxInTheSquare() {
		Map<Partecipato.Cosa, Integer> won = new LinkedHashMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			for (int year = 1; year < 5; year++) {
				long day = year * 28L + Partecipato.GIORNO;
				assertEquals(5, CityCalendar.weekday(day), "a Saturday");
				assertFalse(CityCalendar.solemn(day));
				List<Partecipato.Cosa> all = Partecipato.proposte(c, day);
				assertEquals(3, new HashSet<>(all).size());
				Partecipato p = new Partecipato();
				p.conta(c, List.of(), day);
				assertEquals(40 + c.abitanti() / 180, Arrays.stream(p.conto).sum());
				Partecipato.Cosa first = Partecipato.Cosa.values()[p.vinto];
				won.merge(first, 1, Integer::sum);
				assertNull(p.posata(day + 1));
				assertEquals(first, p.posata(day + 6));
				assertEquals(first, p.posata(day + 28));
				assertNull(p.posata(day + 28 + 6));
				// who comes with their friends can turn it round
				int other = all.indexOf(first) == 0 ? 1 : 0;
				for (int k = 0; k < 40; k++) {
					p.voti.add("p" + k + "/" + other);
				}
				p.conta(c, List.of(), day);
				assertEquals(all.get(other).ordinal(), p.vinto);
				assertTrue(p.voti.isEmpty(), "nobody keeps the ballots");
				assertEquals(3, new HashSet<>(Partecipato.idee(c, day)).size());
			}
		}
		System.out.println("  urna di quartiere: " + won);
		assertTrue(won.size() == Partecipato.Cosa.values().length);
		assertEquals(0, CityCalendar.weekday(Partecipato.CONSULTA), "a Monday");
	}

	@Test
	void theVotesFromOutside() {
		int valid = 0, polls = 0, yes = 0, region = 0;
		Set<Integer> questions = new HashSet<>();
		for (long d = 28; d < 28 * 121; d++) {
			if (!VotoEsterno.oggi(d)) {
				continue;
			}
			assertEquals(5, CityCalendar.weekday(d), "a Saturday");
			VotoEsterno.Esito e = VotoEsterno.esito(d, null);
			assertEquals(1000, Arrays.stream(e.quote()).sum());
			assertEquals(Arrays.toString(e.quote()), Arrays.toString(VotoEsterno.esito(d, null).quote()));
			for (Comuni.Profilo c : Comuni.all()) {
				assertNotEquals(d, Elezioni.prossima(c, d), "never on the day a town votes for itself");
			}
			if (e.tipo() == VotoEsterno.Tipo.REFERENDUM) {
				polls++;
				valid += e.valido() ? 1 : 0;
				yes += e.vinceSi() ? 1 : 0;
				questions.add(e.quesito());
				assertEquals(e.affluenza() > 500, e.valido());
			} else {
				region++;
				assertEquals(VotoEsterno.LISTE.size(), e.quote().length);
			}
		}
		System.out.println("  in 120 anni: " + polls + " referendum, validi " + valid + ", sì " + yes + ", Regione " + region + ", quesiti " + questions.size());
		assertTrue(polls > region && region > 10 && valid > 0 && valid < polls / 2 && yes > 0 && yes < polls && questions.size() == VotoEsterno.QUESITI);
	}

	/** Forty short things, each once before any comes back; and none of them says the name of anybody. */
	@Test
	void theSmileOfTheDay() {
		List<Integer> round = java.util.stream.LongStream.range(28, 28 + 3L * 200).filter(Satira::oggi).mapToObj(Satira::quale).toList();
		assertTrue(new HashSet<>(round.subList(0, 60)).size() > 36);
		for (int k = 1; k < round.size(); k++) {
			assertNotEquals(round.get(k), round.get(k - 1));
		}
		for (int k = 0; k < Satira.QUANTE; k++) {
			for (String lang : List.of("it_it", "en_us", "scn_it")) {
				String text = it.trapanimafia.core.ModLang.text(lang, "trapani_mafia.satira." + k, "X");
				assertTrue(text.startsWith("X: ") && text.length() < 130, text);
				assertFalse(Amministrazione.vera(text) || NomiBloccati.contains(text), text);
			}
		}
	}

	/** Everything that can happen in a year has its words. */
	@Test
	void everythingIsTold() throws java.io.IOException {
		Set<String> kinds = new HashSet<>();
		Map<String, Pagina> out = new LinkedHashMap<>();
		StatoProvincia s = StatoProvincia.nuovo(28);
		for (long d = 29; d < 28 * 9; d++) {
			s.fino(d);
			for (StatoProvincia.Fatto f : s.fatti) {
				if (f.giorno() == d) {
					kinds.add(f.tipo());
					PagineScritte.testo(Racconto.SCHERMO.di(f));
				}
			}
		}
		assertTrue(kinds.containsAll(Set.of("satira", "partecipato", "consulta")) && kinds.stream().anyMatch(k -> k.startsWith("referendum_")), kinds.toString());
		for (String more : List.of("atto_gazzetta", "atto_anac", "manifesti_abusivi")) {
			PagineScritte.testo(Racconto.SCHERMO.di(new StatoProvincia.Fatto(1, "erice", more, List.of("Peppe"))));
		}
		PagineScritte.testo(Racconto.SCHERMO.di(new StatoProvincia.Fatto(1, "erice", "giudizio_campagna", List.of("Peppe", "porte", "comizi"))));
		PagineScritte.testo(Racconto.SCHERMO.di(new StatoProvincia.Fatto(1, "erice", "comitato_ascoltato", List.of("buche"))));
		for (String c : List.of("trapani", "erice", "favignana")) {
			for (long d : new long[] {28 + 1, 28 + Partecipato.CONSULTA, 28 + Partecipato.GIORNO, 28 * 4 + 8, 28 * 3 + 2}) {
				for (int who = 0; who < 4; who++) {
					StatoProvincia.Paese p = s.paesi.get(c);
					PaginaPartecipa.Io me = new PaginaPartecipa.Io(IO, who != 1, false, who == 2, who != 3, who != 3, List.of("Via dei Mille", "", "Via Marsala"));
					p.accessi.clear();
					if (who > 0) {
						Accesso a = Accesso.nuovo(IO, who + (int) (d % 3), d - 2);
						a.stato = who;
						p.accessi.add(a);
					}
					p.comitati.getFirst().iscritti.add(IO);
					p.comitati.getFirst().forza = 55;
					for (String sheet : PaginaPartecipa.FOGLI) {
						Pagina one = PaginaPartecipa.di(s, Comuni.of(c), sheet, me, d, 17.5);
						leggi(one);
						if (c.equals("trapani") && who == (sheet.equals("atti") ? 3 : sheet.equals("consorzio") ? 2 : 0) && d == (sheet.equals("piazza") ? 28 + Partecipato.GIORNO : 28 + 1)) {
							out.put(sheet, one);
						}
					}
				}
			}
		}
		PagineScritte.scrive("partecipa", out);
	}

	/** Every sheet of a campaign, for who stands for mayor, for the council, for nothing. */
	@Test
	void theSheets() throws java.io.IOException {
		Map<String, Pagina> out = new LinkedHashMap<>();
		Comuni.Profilo c = Comuni.of("trapani");
		long vote = Elezioni.prossima(c, 28);
		List<Temi.Peso> quarter = List.of(new Temi.Peso(Tema.BUCHE, 5), new Temi.Peso(Tema.PANCHINE, 3), new Temi.Peso(Tema.ACQUA, 2));
		for (int who = 0; who < 4; who++) {
			for (long d : new long[] {vote - 12, vote - 5, vote - 1, vote, vote + 3}) {
				StatoProvincia s = StatoProvincia.nuovo(vote - 14);
				StatoProvincia.Paese p = s.paesi.get("trapani");
				if (who == 1) {
					p.aspiranti.add(Aspirante.nuovo(IO, "Peppe", 2));
					p.aspiranti.getFirst().preferenze = 14;
				} else if (who >= 2) {
					Corsa k = Corsa.nuova(IO, "Peppe", 0.5);
					k.promesse.addAll(List.of(Problema.ACQUA, Problema.STRADE, Problema.INCENDI));
					k.firme = 40;
					k.spese.put("manifesti", 5_000L);
					k.spese.put("cena_quartiere", 12_000L);
					k.abusivi = who == 3 ? 1 : 0;
					k.cena = vote - 5;
					p.corse.add(k);
				}
				s.fino(d);
				Pagina one = PaginaPolitica.di(s, c, new PaginaPolitica.Io(IO, true, false, false, quarter), d, 19);
				leggi(one);
				if (d == vote - 5 || who == 0 && d == vote - 12) {
					out.putIfAbsent("chi" + who + (d == vote - 5 ? "" : "_prima"), one);
				}
			}
		}
		for (long d : new long[] {28 + VotoEsterno.GIORNO, 28 * 5 + VotoEsterno.GIORNO}) {
			for (double h : new double[] {6, 12, 23}) {
				leggi(Urne.schedaFuori(c, d, h, false));
				leggi(Urne.schedaFuori(c, d, h, true));
			}
			out.put("fuori_" + VotoEsterno.tipo(d).key(), Urne.schedaFuori(c, d, 12, false));
		}
		Pagina.Penna w = new Pagina.Penna();
		Nomi.VUOTA.dice(c, 2, List.of(), "l1").dice(c, 2, List.of(), "n0").pagina(w, c, 2, List.of());
		out.put("nomi", w.pagina("scheda"));
		out.values().forEach(VicinatoTest::leggi);
		PagineScritte.scrive("campagna", out);
	}

	/** In the assembly of the mayors a player counts for what they weigh. */
	@Test
	void theAssembly() {
		Comuni.Profilo c = Comuni.of("trapani");
		int moved = 0;
		StatoProvincia first = ready();
		long day = first.giorno + 1;
		for (String wanted : Consorzio.inCorsa(first)) {
			StatoProvincia s = ready();
			for (int k = 0; k < 10; k++) {
				Aspirante a = Aspirante.nuovo("c" + k, "Tizio " + k, 0);
				s.paesi.get(c.id()).eletti.add(a);
				s.consorzio.preferenze.put("c" + k, wanted);
			}
			StatoProvincia plain = ready();
			s.fino(day);
			plain.fino(day);
			assertTrue(s.consorzio.preferenze.isEmpty(), "forgotten after the vote");
			moved += s.consorzio.presidente.equals(wanted) && s.consorzio.voti >= (plain.consorzio.presidente.equals(wanted) ? plain.consorzio.voti : 0) ? 1 : 0;
		}
		assertTrue(moved >= 1, "ten votes of the capital are felt");
	}

	/** The province on the eve of the vote of its assembly. */
	private static StatoProvincia ready() {
		StatoProvincia s = StatoProvincia.nuovo(28);
		while (Consorzio.prossima(s, s.giorno + 1) != s.giorno + 1) {
			s.fino(s.giorno + 1);
		}
		return s;
	}
}
