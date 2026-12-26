package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.forze.Enti.Ente;
import it.trapanimafia.forze.Operatore.Passo;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.forze.Volontariato.Corso;
import it.trapanimafia.forze.Volontariato.Stazione;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The civil service and the volunteers of the Protezione civile (phase 28 [FA-27…FA-31, NC3-234]). */
class CivileTest {
	private static final long ANNO = 28 * 3;

	/** One call a year, in spring, that stays open a week more than it should. */
	@Test
	void theCall() {
		Enti.Bando b = Enti.bando();
		assertFalse(b.verificato());
		assertEquals(51_947, b.assegno());
		assertEquals(25, b.ore());
		assertEquals(List.of(18, 28), List.of(b.eta()[0], b.eta()[1]));
		int open = 0, more = 0;
		for (long d = ANNO; d < ANNO + 28; d++) {
			if (Operatore.aperto(d)) {
				open++;
				assertTrue(Tempo.mese(d) >= 2 && Tempo.mese(d) <= 4, "in spring");
			}
			more += Operatore.prorogato(d) ? 1 : 0;
			assertEquals(Operatore.aperto(d), Operatore.prossimo(d) == 0);
			assertTrue(Operatore.aperto(d + Operatore.prossimo(d)));
		}
		assertEquals(7, open);
		assertEquals(2, more);
		assertEquals(8, Enti.tutti().size());
		Set<Incarico> all = new HashSet<>();
		for (Ente e : Enti.tutti()) {
			all.addAll(e.incarichi());
			assertTrue(e.mesi() == 9 || e.mesi() == 12, "from eight to twelve months, in whole weeks of the game");
		}
		assertEquals(Set.of(Incarico.values()), all, "each of the twelve is somebody's");
		assertEquals(12, Incarico.values().length);
	}

	/** The talk, the list, who gives up; nobody gets in without the talk. */
	@Test
	void theList() {
		long day = ANNO + 5;
		Operatore o = Operatore.NIENTE.domanda(3, day);
		assertEquals(Passo.COLLOQUIO, o.passo());
		assertFalse(o.puoFareDomanda(day), "one project only");
		int days = 0;
		for (long d = ANNO; d < ANNO + 28; d++) {
			days += o.colloquiabile(d, 11) ? 1 : 0;
		}
		assertTrue(days >= 2, "at least two days for the talk: " + days);
		assertFalse(o.mancato(o.ultimoColloquio()));
		assertTrue(o.mancato(o.ultimoColloquio() + 1));
		assertEquals(10, Operatore.puntiColloquio(6));
		assertEquals(4, Operatore.puntiColloquio(0));
		int in = 0, later = 0, out = 0;
		for (int year = 1; year < 200; year++) {
			for (int e = 0; e < 8; e++) {
				for (int points : new int[] {4, 7, 10}) {
					Operatore g = Operatore.NIENTE.domanda(e, year * 28L + 3).presentato(points).graduatoria();
					assertTrue(Operatore.altri(e, g.lista()).size() >= Enti.di(e).posti() + 3);
					if (g.passo() == Passo.FUORI) {
						out++;
						assertTrue(g.posto() > Enti.di(e).posti());
					} else if (g.subentra()) {
						later++;
						assertTrue(g.dal() % 28 == Enti.bando().subentro());
					} else {
						in++;
						assertTrue(g.dal() % 28 == Enti.bando().inizio());
					}
					assertTrue(points < 10 || g.passo() == Passo.ATTESA, "who does well gets in");
				}
			}
		}
		System.out.printf("civil service: in %d, for who gave up %d, out %d%n", in, later, out);
		assertTrue(later > 100 && out > 500 && in > 1_500);
	}

	private static Operatore dentro(int which) {
		Operatore o = Operatore.NIENTE.domanda(which, ANNO + 3).presentato(10).graduatoria();
		assertSame(Passo.ATTESA, o.passo());
		return o.inizia(o.dal());
	}

	private static void assertSame(Object a, Object b) {
		assertEquals(a, b);
	}

	/** Twenty-five hours a week, in shifts of five, two a day at the most; the lessons count, and without them the money waits. */
	@Test
	void theWeeks() {
		Operatore o = dentro(0);
		long day = o.dal();
		assertEquals(4, o.suo().settimane());
		assertTrue(Operatore.aperta(day, 10), "the desk is open on the first day");
		int free = 0;
		for (long d = day; d < day + 7; d++) {
			free += Operatore.aperta(d, 10) ? 1 : 0;
		}
		assertTrue(free >= 3, "days enough for twenty-five hours in the first week, feasts and all: " + free);
		assertEquals(2, o.restano(day));
		o = o.studia(day, 4);
		assertEquals(1, o.lezioni());
		assertFalse(o.puoStudiare(day), "one lesson a day");
		o = o.lavora(day);
		assertEquals(0, o.restano(day));
		assertEquals(10, o.ore());
		o = o.studia(day + 1, 2);
		assertEquals(1, o.lezioni(), "two in four are not enough");
		assertEquals(15, o.ore(), "but one was there");
		o = o.lavora(day + 1).lavora(day + 3);
		assertEquals(25, o.ore());
		assertEquals(0, o.restano(day + 3), "no more than the hours of the week");
		assertNull(o.settimana(day + 6));
		Operatore.Settimana s = o.settimana(day + 7);
		assertEquals(51_947, s.paga());
		o = s.poi();
		assertEquals(0, o.ore());
		assertNull(o.settimana(day + 7), "once");
		// the second week with lessons still to be done: the money waits, and comes with the last one
		o = o.lavora(day + 7).lavora(day + 7).lavora(day + 8).lavora(day + 8);
		assertTrue(o.sospeso(day + 8));
		s = o.settimana(day + 14);
		assertEquals(0, s.paga());
		assertEquals(51_947, s.poi().fermo());
		o = s.poi().studia(day + 14, 3).studia(day + 15, 3).studia(day + 16, 4);
		assertEquals(4, o.lezioni());
		s = o.settimana(day + 21);
		assertEquals(51_947 + 51_947L * 15 / 25, s.paga(), "what was kept back, and three shifts out of five");
		s = s.poi().lavora(day + 21).settimana(day + 28);
		assertEquals(Passo.FINITO, s.poi().passo());
		assertTrue(s.poi().puoFareDomanda(day + 28 + 16), "and one may ask for another");
		// nobody seen for two weeks
		o = dentro(3);
		s = o.settimana(o.dal() + 14);
		assertFalse(s.fuori());
		assertTrue(s.poi().settimana(o.dal() + 14).fuori());
		// whoever comes back after a long time finds every week counted
		o = dentro(1);
		int weeks = 0;
		for (Operatore.Settimana w = o.settimana(o.dal() + 60); w != null; w = w.poi().settimana(o.dal() + 60)) {
			weeks++;
		}
		assertEquals(2, weeks);
	}

	/** Every sheet has its words, in every series, and one right answer (in the talk, one that is worth more). */
	@Test
	void theWords() {
		Set<String> bare = new TreeSet<>();
		java.util.function.Consumer<Component> said = c -> {
			String text = PagineScritte.testo(c);
			if (text.isBlank() || text.contains("trapani_mafia.") || text.contains("%")) {
				bare.add(c.toString());
			}
		};
		for (Serie s : Serie.values()) {
			said.accept(PaginaConcorsi.t("serie." + s.id()));
			for (long seed = 0; seed < 60; seed++) {
				for (int n = 0; n < s.quante; n++) {
					Quesiti.Domanda q = Quesiti.di(s, seed, n);
					q.testo().forEach(said);
					q.risposte().forEach(said);
					for (int k = 0; k < q.risposte().size(); k++) {
						String answer = Quesiti.risposta(s, seed, n, k);
						if (answer != null) {
							said.accept(Component.translatable(answer));
						}
					}
				}
			}
		}
		for (Ente e : Enti.tutti()) {
			for (String end : List.of("", ".testo", ".dice")) {
				said.accept(PaginaCivile.t("ente." + e.id() + end));
			}
		}
		for (Incarico i : Incarico.values()) {
			said.accept(PaginaCivile.t("incarico." + i.id()));
		}
		Map<String, Integer> many = Map.of("collega", 10, "anziano", 5, "spesa.parla", 8, "spesa.piano", 3, "spesa.comprato", 3, "spesa.grazie", 2, "prestito.grazie", 4, "consegna.grazie", 4, "saluto.servizio", 4, "fatto", 3);
		many.forEach((key, n) -> {
			for (int k = 0; k < n; k++) {
				said.accept(PaginaCivile.t(key + "." + k, 5, 10, 25));
			}
		});
		for (int s = 0; s < QuesitiCivili.RACCONTI.length; s++) {
			for (int k = 0; k < QuesitiCivili.FRASI; k++) {
				said.accept(PaginaCivile.t("racconto." + s + "." + k));
			}
		}
		for (String kind : List.of("prova", "estate", "pioggia")) {
			for (int k = 0; k < 5; k++) {
				said.accept(PaginaVolontari.t("parla." + kind + "." + k));
			}
		}
		for (int k = 0; k < 3; k++) {
			said.accept(PaginaVolontari.t("parla.cuoco." + k));
			said.accept(PaginaVolontari.t("turno.fatto." + k));
		}
		assertTrue(bare.isEmpty(), String.join("\n", bare));
	}

	/** What a radio says letter by letter is a word again. */
	@Test
	void theRadio() {
		for (String word : QuesitiCivili.PAROLE) {
			StringBuilder back = new StringBuilder();
			for (String town : QuesitiCivili.sillabata(word).split(", ")) {
				back.append(town.charAt(0));
			}
			assertEquals(word, back.toString(), "every letter has its town");
		}
		assertEquals(0, QuesitiCivili.verso(0, -10));
		assertEquals(2, QuesitiCivili.verso(10, 0));
		assertEquals(4, QuesitiCivili.verso(0, 10));
		assertEquals(7, QuesitiCivili.verso(-10, -10));
	}

	/** The desks and who is about them stand on free, level ground in the open; round those of the paths there is room for what one picks up; there is a shop for who does the shopping. */
	@Test
	void theDesks() {
		var city = CityRepository.get();
		Set<String> wrong = new TreeSet<>();
		for (Ente e : Enti.tutti()) {
			List<int[]> all = new ArrayList<>();
			for (int u = -1; u <= 1; u++) {
				all.add(new int[] {e.x(u, 0), e.z(u, 0)});
			}
			all.add(new int[] {e.x(0, -1), e.z(0, -1)});
			for (int k = 0; k < Civili.GIOVANI; k++) {
				all.add(Civili.giovane(e, k));
			}
			for (int[] at : all) {
				if (!OpenGround.free(city.data(), city.index(), at[0], at[1], OpenGround.Where.ANYWHERE) || CityTerrain.standY(at[0], at[1]) != e.y()) {
					wrong.add(e.id() + " at " + at[0] + " " + at[1]);
				}
			}
			if (e.incarichi().contains(Incarico.PULIZIA)) {
				assertEquals(9, Fuori.Raccolta.posti(e.x(), e.z(), 5, 9, 58, 6).size());
				assertEquals(6, Fuori.Raccolta.posti(e.x(), e.z(), 7, 6, 80, 16).size());
			}
			if (e.incarichi().contains(Incarico.SPESA)) {
				int[] shop = Fuori.Accompagno.bottega(e.x(0, 3), e.z(0, 3));
				assertNotNull(shop, "a shop of food within a walk");
				double far = Math.hypot(shop[0] - e.x(), shop[1] - e.z());
				System.out.printf("the shop is %.0f blocks away%n", far);
				assertTrue(far < 160, "not too far for old legs: " + far);
			}
		}
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
		// the tourists ask for places that are not round the corner, in more than two directions
		Ente museum = Enti.di(Incarico.TURISTI);
		Set<Integer> ways = new HashSet<>();
		for (Enti.Meta m : Enti.mete()) {
			ways.add(QuesitiCivili.verso(m.x() - museum.x(), m.z() - museum.z()));
			assertTrue(Math.hypot(m.x() - museum.x(), m.z() - museum.z()) > 60, m.id());
		}
		assertTrue(ways.size() >= 5, ways.toString());
	}

	/** Sixteen young people a year, of the right age, near where they serve, and others the year after. */
	@Test
	void whoServes() {
		var census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 20_281L, 3600);
		Map<UUID, Resident> by = new HashMap<>();
		census.residents().forEach(r -> by.put(r.id(), r));
		List<List<UUID>> a = Civili.scegli(census, 3), b = Civili.scegli(census, 4);
		Set<UUID> all = new HashSet<>();
		double far = 0;
		for (int e = 0; e < 8; e++) {
			assertEquals(Civili.GIOVANI, a.get(e).size());
			for (UUID id : a.get(e)) {
				Resident r = by.get(id);
				assertTrue(all.add(id), "nobody serves twice");
				assertTrue(r.identity().age() >= 18 && r.identity().age() <= 28);
				assertTrue(r.faction.isEmpty());
				far += Math.hypot(r.home().doorX() - Enti.di(e).x(), r.home().doorZ() - Enti.di(e).z());
			}
		}
		System.out.printf("they live %.0f blocks from the desk on average%n", far / all.size());
		Set<UUID> next = new HashSet<>();
		b.forEach(next::addAll);
		next.retainAll(all);
		assertTrue(next.size() < 6, "others the year after: " + next.size() + " the same");
	}

	// ------------------------------------------------------------------ the volunteers

	@Test
	void theVolunteers() {
		Volontariato.Regole r = Volontariato.regole();
		assertFalse(r.verificato());
		assertEquals(12, r.associazioni().size());
		assertEquals(4, r.associazioni().stream().filter(a -> a.comune().equals("trapani")).count());
		assertEquals(12, new HashSet<>(r.associazioni().stream().map(Volontariato.Associazione::id).toList()).size());
		r.associazioni().forEach(a -> assertNotNull(Comuni.of(a.comune()), a.comune()));
		Volontariato v = Volontariato.NIENTE.iscrive("nessuna");
		assertFalse(v.iscritto());
		v = v.iscrive("pala");
		assertFalse(v.puoUscire(ANNO), "first the courses");
		for (Corso c : Corso.values()) {
			v = v.supera(c);
		}
		assertTrue(v.puoUscire(ANNO));
		v = v.smonta(ANNO);
		assertEquals(1, v.turni());
		assertFalse(v.puoUscire(ANNO), "one turn a day");
		assertEquals(v, v.smonta(ANNO));
		int drills = 0, watch = 0;
		for (long d = ANNO; d < ANNO + 28; d++) {
			drills += Volontariato.esercitazione(d) ? 1 : 0;
			watch += Volontariato.turno(d, 11, false) == Volontariato.Turno.VIGILANZA ? 1 : 0;
			if (Volontariato.esercitazione(d)) {
				assertEquals(5, Tempo.mese(d), "at the end of May");
			}
			assertEquals(Volontariato.Turno.ALLUVIONE, Volontariato.turno(d, 11, true));
			if (Volontariato.accoglienza(d).equals("estate")) {
				assertTrue(Tempo.mese(d) == 7 || Tempo.mese(d) == 8, "from July to August, as in 2026");
			}
		}
		assertEquals(1, drills);
		assertTrue(watch >= 6);
		long day = ANNO + r.provaGiorno();
		assertEquals(v, v.passa(Stazione.RADIO, day + 1), "only on its day");
		for (Stazione s : Stazione.values()) {
			assertFalse(v.tutte(day));
			v = v.passa(s, day);
		}
		assertTrue(v.tutte(day));
		assertEquals(1, v.prove());
		assertFalse(v.tutte(day + 28), "the year after one begins again");
	}

	/** Both camps are whole: every tent, the kitchen, the tables; nothing on top of anything else, and nobody inside a tent wall. */
	@Test
	void theCamps() {
		var wrong = new TreeSet<String>();
		for (CampoMobile c : List.of(ProtezioneCivile.prova(), ProtezioneCivile.accoglienza())) {
			boolean drill = c == ProtezioneCivile.prova();
			List<CampoMobile.Cosa> all = new ArrayList<>(CampoMobile.sempre());
			if (drill) {
				all.addAll(CampoMobile.prova());
			}
			Map<String, String> taken = new HashMap<>();
			int[][] ahead = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
			for (CampoMobile.Cosa t : all) {
				int[] at = c.posto(t);
				if (at == null) {
					wrong.add((drill ? "prova " : "accoglienza ") + t.pezzo() + " " + t.destra() + " " + t.avanti() + " has no level ground");
					continue;
				}
				int[] f = ahead[t.giro()];
				for (int w = 0; w < t.largo(); w++) {
					for (int d = 0; d < t.fondo(); d++) {
						int u = t.destra() + w * f[1] + d * f[0], v = t.avanti() - w * f[0] + d * f[1];
						int px = c.x(u, v) + at[0] - c.x(t.destra(), t.avanti()), pz = c.z(u, v) + at[1] - c.z(t.destra(), t.avanti());
						String before = taken.put(px + "," + pz, t.pezzo());
						if (before != null) {
							wrong.add(t.pezzo() + " on " + before + " at " + u + " " + v);
						}
						if (CityLocator.buildingAt(CityRepository.at(px, pz), px, pz) >= 0) {
							wrong.add(t.pezzo() + " in a house");
						}
					}
				}
			}
			List<CampoMobile.Ruolo> people = new ArrayList<>(CampoMobile.GENTE);
			if (drill) {
				people.addAll(CampoMobile.STAZIONI);
			}
			for (CampoMobile.Ruolo r : people) {
				String in = taken.get(c.x(r.destra(), r.avanti()) + "," + c.z(r.destra(), r.avanti()));
				if (in != null && !in.equals("panca_sagra") && !in.equals("gazebo_comando") && !in.equals("tenda_campo")) {
					wrong.add(r.id() + " is in " + in);
				}
			}
		}
		assertTrue(wrong.isEmpty(), String.join("\n", wrong));
	}

	/** The pages, for tools/preview_casa.py and tools/preview_foglio.py. */
	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		long day = ANNO + 7;
		all.put("prima", PaginaConcorsi.prima(Ferma.NIENTE, day, true, w -> PaginaCivile.voce(w, Operatore.NIENTE, day)));
		all.put("progetti", PaginaCivile.progetti(Operatore.NIENTE, day));
		all.put("ente", PaginaCivile.ente(Operatore.NIENTE, Enti.di(1), day));
		Operatore o = Operatore.NIENTE.domanda(1, day);
		all.put("colloquio", PaginaCivile.mio(o, day));
		o = o.presentato(8).graduatoria();
		all.put("lista", PaginaCivile.lista(o, "Tu"));
		Operatore s = dentro(1);
		s = s.studia(s.dal(), 4).lavora(s.dal());
		all.put("mio", PaginaCivile.mio(s, s.dal()));
		all.put("incarichi", PaginaCivile.incarichi(s, s.dal() + 3, 10, false));
		for (Serie q : List.of(Serie.SCHEDE, Serie.SCADENZE, Serie.TURISTI, Serie.COMPITI, Serie.MODULI, Serie.APPELLO, Serie.RADIO, Serie.MOTIVI, Serie.COSTITUZIONE)) {
			for (int n = 0; n < 2; n++) {
				all.put(q.id() + n, PaginaConcorsi.quesito(q, Quesiti.di(q, 5, n), n));
			}
		}
		for (int n = 0; n < 3; n++) {
			all.put("vedetta" + n, PaginaConcorsi.quesito(Serie.VEDETTA, Quesiti.di(Serie.VEDETTA, 5, n), n));
		}
		Volontariato v = Volontariato.NIENTE;
		all.put("scegli", PaginaVolontari.base(v, day, Volontariato.Turno.MAGAZZINO, true, false));
		all.put("corsi", PaginaVolontari.base(v.iscrive("pala").supera(Corso.RADIO), day, Volontariato.Turno.MAGAZZINO, true, false));
		all.put("turno", PaginaVolontari.base(v.iscrive("pala").supera(Corso.RADIO).supera(Corso.POMPA).supera(Corso.TENDA), ANNO + 15, Volontariato.Turno.VIGILANZA, true, false));
		all.put("campo", PaginaVolontari.campo(v, ANNO + 15, false));
		all.put("prova", PaginaVolontari.prova(v.passa(Stazione.RADIO, ANNO + 10), ANNO + 10));
		PagineScritte.scrive("civile", all);
		for (Map.Entry<String, Pagina> e : all.entrySet()) {
			assertTrue(e.getValue().voci().size() < Pagina.MASSIMO, e.getKey());
			assertTrue(e.getValue().id().length() <= 32, e.getValue().id());
			for (Pagina.Voce x : e.getValue().voci()) {
				assertTrue(x.azione().length() <= 64, x.azione());
				for (Component c : List.of(x.testo(), x.valore())) {
					assertFalse(PagineScritte.testo(c).contains("trapani_mafia."), e.getKey() + ": " + PagineScritte.testo(c));
				}
			}
		}
	}
}
