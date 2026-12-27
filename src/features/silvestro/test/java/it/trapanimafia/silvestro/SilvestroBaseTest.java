package it.trapanimafia.silvestro;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.silvestro.Accensione.Stato;
import it.trapanimafia.silvestro.Catalogo.Categoria;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Ordinanza.Regola;
import it.trapanimafia.silvestro.Regia.Cosa;
import it.trapanimafia.silvestro.Regia.Evento;
import it.trapanimafia.silvestro.Regole.Perche;
import it.trapanimafia.silvestro.Vendita.Esito;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The catalogue, its labels, the counter, the ordinance, what one sees and hears, and what nobody finds in here (phase 31 [CB-1, CB-2, CB-3, CB-4, CB-7, CB-8, CB-9, CB-11, CB-12]). */
class SilvestroBaseTest {
	private static final long STAGIONE = 26, SILVESTRO = 27, PRIMO = 28, MAGGIO = 40;

	@AfterEach
	void back() {
		TrapaniConfig.get().newYear = new TrapaniConfig.NewYear();
		TrapaniConfig.get().gameplay.schoolMode = false;
	}

	private static JsonObject lang(String which) throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src/features/silvestro/main/lang/" + which + ".json"))).getAsJsonObject();
	}

	@Test
	void theCatalogue() throws Exception {
		List<Prodotto> all = Catalogo.tutti();
		assertTrue(all.size() >= 30 && all.size() <= 45, all.size() + " things");
		Set<String> names = new HashSet<>();
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject texts = lang(l);
			names.clear();
			for (Prodotto p : all) {
				assertTrue(texts.has(p.key()), l + " " + p.id());
				assertTrue(names.add(texts.get(p.key()).getAsString()), "two with one name: " + texts.get(p.key()));
			}
		}
		for (Prodotto p : all) {
			assertTrue(p.botto() >= 0 && p.botto() <= 5 && p.animali() >= 0 && p.animali() <= 3 && p.pezzi() >= 1 && p.prezzo() >= 100 && !p.colori().isEmpty() && !p.dove().isEmpty(), p.id());
			assertTrue(p.fumo() >= 0 && p.fumo() <= 3 && p.luce() >= 0 && p.luce() <= 15, p.id());
			// the distance of the real labels: a metre or so for the smallest, eight for F2, twenty-five for F3
			assertTrue(p.categoria() == Categoria.F1 ? p.distanza() <= 2 : p.categoria() == Categoria.F2 ? p.distanza() == 8 : p.categoria() == Categoria.F3 ? p.distanza() == 25 : p.distanza() >= 2, p.id() + " " + p.distanza());
			assertEquals(p.categoria() == Categoria.F1 ? 14 : 18, p.categoria().eta);
			assertFalse(p.mano() && (p.scoppio() || p.categoria() != Categoria.F1), p.id() + ": nothing that bangs is held");
			assertFalse(p.alChiuso() && p.categoria() != Categoria.F1, p.id() + ": under a roof only the smallest");
			assertTrue(p.categoria() != Categoria.F1 || p.botto() <= 1, p.id());
			assertTrue(p.botto() < 2 || p.vietato(), p.id() + " bangs, and the ordinance says nothing of it");
			// at the supermarket, the stationer's and the tobacconist's only what does not bang
			assertTrue(p.dove().equals(Set.of(Vendita.FESTA)) || !p.vietato() && p.categoria() == Categoria.F1, p.id());
			assertTrue(p.dove().contains(Vendita.FESTA), p.id() + " is not even where there is everything");
		}
		assertTrue(all.stream().filter(p -> !p.vietato()).count() >= 18, "what the ordinance allows is not two sparklers");
		assertEquals(1, all.stream().filter(p -> !p.inVendita()).count());
		for (int loud = 1; loud <= 5; loud++) {
			int k = loud;
			assertTrue(all.stream().anyMatch(p -> p.famiglia() == Catalogo.Famiglia.PETARDO && p.botto() == k) || k == 1, "a banger for every step: " + k);
		}
		// a file that says one word more is refused
		JsonObject wrong = JsonParser.parseString("{\"prodotti\": [{\"id\": \"x\", \"peso\": 3}]}").getAsJsonObject();
		assertThrows(IllegalArgumentException.class, () -> Catalogo.leggi(wrong));
	}

	/** The names of real things, and every word that would say how one is made. */
	@Test
	void whatIsNotInHere() throws Exception {
		Pattern brands = Pattern.compile("\\b(super ?zeus|zeus|mega ?magnum|magnum|raudi?o?|rauduni|cipoll[ae]|bomba (di )?\\w+)\\b"), how = Pattern.compile("miscel|polver[ei]|\\bcaric[ah]\\w* (pir|espl|di)|massa attiva|grammi|\\bmg\\b|modific|artigianal|fai da te|composizion|innesc|detonat|esplosiv|nitrat|clorat|zolfo");
		List<String> found = new ArrayList<>();
		try (Stream<Path> files = Files.walk(Path.of("src/features/silvestro"))) {
			for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".json") && !x.toString().contains("models") && !x.toString().contains("items"))::iterator) {
				String text = Files.readString(f).toLowerCase(Locale.ROOT);
				for (Pattern p : List.of(brands, how)) {
					var m = p.matcher(text);
					while (m.find()) {
						found.add(f.getFileName() + ": " + m.group());
					}
				}
			}
		}
		assertTrue(found.isEmpty(), found.toString());
		try (Stream<Path> files = Files.walk(Path.of("src/features"))) { // the real names are nowhere in the mod
			for (Path f : (Iterable<Path>) files.filter(x -> x.toString().replace('\\', '/').contains("/lang/"))::iterator) {
				var m = Pattern.compile("\\b(super ?zeus|mega ?magnum|raudi)\\b").matcher(Files.readString(f).toLowerCase(Locale.ROOT));
				assertFalse(m.find(), f.toString());
			}
		}
		// nothing here blows up, burns or breaks anything
		try (Stream<Path> files = Files.walk(Path.of("src/features/silvestro/main/java"))) {
			for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".java"))::iterator) {
				String code = Files.readString(f);
				for (String no : List.of(".explode(", "destroyBlock(", "removeBlock(", "PrimedTnt", "BaseFireBlock", "Blocks.FIRE", "setBlockAndUpdate(", "igniteForSeconds", "setRemainingFireTicks")) {
					assertFalse(code.contains(no), f.getFileName() + ": " + no);
				}
			}
		}
	}

	@Test
	void theLabels() throws Exception {
		Map<String, Pagina> shown = new LinkedHashMap<>();
		JsonObject it = lang("it_it");
		for (Prodotto p : Catalogo.tutti()) {
			Pagina page = Etichetta.pagina(p, p.vietato()).pagina("botti/etichetta");
			assertTrue(page.voci().size() >= 14 && page.voci().size() < Pagina.MASSIMO, p.id() + " " + page.voci().size());
			assertTrue(page.voci().stream().filter(v -> v.tipo() == Pagina.Tipo.PICCOLO).count() >= 3, p.id() + ": what one does not do with it");
			String drawing = Etichetta.disegno(p).testo();
			assertTrue(drawing.length() < 20_000 && drawing.contains(p.categoria().name()) && drawing.contains("!" + p.distanza()), p.id());
			for (String a : Etichetta.avvertenze(p)) {
				assertTrue(it.has(Etichetta.T + "avverte." + a), a);
			}
			assertTrue(it.has("trapani_mafia.silvestro.famiglia." + Etichetta.famiglia(p)) && it.has("trapani_mafia.silvestro.motto." + Etichetta.famiglia(p)) && it.has(Etichetta.T + "accende." + Etichetta.accende(p)), p.id());
			assertTrue(!p.vietato() || Etichetta.avvertenze(p).containsAll(List.of("aperto", "mai_in_mano", "mancato", "maggiorenni")), p.id());
			shown.put(p.id(), page);
		}
		shown.put("gusti", Libretto.gusti(Preferenze.SOLITE, false));
		shown.put("gusti2", Libretto.gusti(new Preferenze(50, false, true, true), true));
		for (String town : List.of("trapani", "partanna", "marsala")) {
			shown.put("ordinanza_" + town, Libretto.ordinanza(town, SILVESTRO));
		}
		TrapaniConfig.get().newYear.quietNight = true;
		shown.put("ordinanza_tranquilla", Libretto.ordinanza("marsala", SILVESTRO));
		PagineScritte.scrive("silvestro", shown); // tools/preview_foglio.py
	}

	@Test
	void theCounter() {
		Prodotto star = Catalogo.di("stellina_corso"), bang = Catalogo.di("cannoncino"), show = Catalogo.di("finale_tre_torri"), smoke = Catalogo.di("fumo_mare");
		assertEquals(Esito.ETA, Vendita.chiede(13, star, Vendita.FESTA, SILVESTRO, 10));
		assertEquals(Esito.SI, Vendita.chiede(14, star, Vendita.FESTA, SILVESTRO, 10));
		assertEquals(Esito.ETA, Vendita.chiede(17, bang, Vendita.FESTA, SILVESTRO, 10));
		assertEquals(Esito.ETA, Vendita.chiede(17, smoke, Vendita.FESTA, STAGIONE, 10));
		assertEquals(Esito.SI, Vendita.chiede(18, bang, Vendita.FESTA, STAGIONE, 10));
		assertEquals(Esito.TITOLO, Vendita.chiede(50, show, Vendita.FESTA, SILVESTRO, 10), "that one stays behind the glass");
		assertEquals(Esito.NON_QUI, Vendita.chiede(50, bang, Vendita.SUPERMERCATO, SILVESTRO, 10));
		assertEquals(Esito.SI, Vendita.chiede(50, star, Vendita.TABACCHI, SILVESTRO, 10));
		assertEquals(Esito.STAGIONE, Vendita.chiede(50, bang, Vendita.FESTA, SILVESTRO, 19.5), "at seven the shutter comes down");
		assertEquals(Esito.STAGIONE, Vendita.chiede(50, bang, Vendita.FESTA, PRIMO, 10));
		assertEquals(Esito.STAGIONE, Vendita.chiede(50, star, Vendita.FESTA, MAGGIO, 10));
		// for every thing, every age and every shop: nobody under age has anything that is not for them, and F3 goes to nobody
		for (Prodotto p : Catalogo.tutti()) {
			for (int age = 4; age < 90; age++) {
				for (String shop : List.of(Vendita.FESTA, Vendita.CARTOLERIA, Vendita.SUPERMERCATO, Vendita.TABACCHI)) {
					Esito e = Vendita.chiede(age, p, shop, SILVESTRO, 11);
					assertTrue(e != Esito.SI || age >= p.categoria().eta && p.categoria() != Categoria.F3 && p.dove().contains(shop), p.id() + " " + age + " " + shop);
				}
			}
		}
		for (Runnable quiet : List.<Runnable>of(() -> TrapaniConfig.get().newYear.quietNight = true, () -> TrapaniConfig.get().gameplay.schoolMode = true)) {
			back();
			quiet.run();
			assertEquals(Esito.SOLO_LUCI, Vendita.chiede(50, bang, Vendita.FESTA, SILVESTRO, 10));
			assertEquals(Esito.SI, Vendita.chiede(50, star, Vendita.FESTA, SILVESTRO, 10));
			assertTrue(Vendita.scaffale(Vendita.FESTA).stream().noneMatch(Prodotto::vietato) && Vendita.scaffale(Vendita.FESTA).size() >= 18);
			assertEquals(Perche.SOLO_LUCI, Regole.accende(bang, Luogo.Che.LIBERO, false, 0, 0));
		}
	}

	@Test
	void theOrdinance() {
		Prodotto star = Catalogo.di("stellina_corso"), bang = Catalogo.di("tuonetto"), snaps = Catalogo.di("grilli_ballo"), rocket = Catalogo.di("razzetto_rondone"), fountain = Catalogo.di("fontana_favare");
		for (Fase f : Fase.values()) { // from the twenty-second of December to the sixth of January, both in
			assertEquals(f != Fase.NIENTE, Ordinanza.testo("trapani").vale(f), f.name());
			assertEquals(f != Fase.NIENTE, Ordinanza.testo("petrosino").vale(f), f.name());
		}
		for (long day : new long[] {STAGIONE, SILVESTRO, PRIMO}) {
			assertEquals(Regola.SCOPPI, Ordinanza.regola("trapani", day));
			assertTrue(Ordinanza.vieta(bang, "trapani", day, true) && Ordinanza.vieta(rocket, "trapani", day, true), "of free sale, and forbidden all the same");
			assertFalse(Ordinanza.vieta(star, "trapani", day, false) || Ordinanza.vieta(snaps, "trapani", day, false) || Ordinanza.vieta(fountain, "trapani", day, false));
			// where they may be used only in secluded places
			assertTrue(Ordinanza.vieta(bang, "partanna", day, false));
			assertFalse(Ordinanza.vieta(bang, "partanna", day, true));
			assertEquals(Regola.NESSUNA, Ordinanza.regola("marsala", day), "nothing was found for this town");
		}
		assertFalse(Ordinanza.vieta(bang, "trapani", MAGGIO, false));
		// every town of the province has an answer, and the fines are those of the texts
		for (String town : Comuni.IDS) {
			assertNotNull(Ordinanza.regola(town, SILVESTRO));
			assertTrue(Ordinanza.multa(town, 1) >= 2_500 && Ordinanza.multa(town, 9) <= 500_000);
		}
		assertEquals(50_000, Ordinanza.multa("trapani", 1));
		assertEquals(100_000, Ordinanza.multa("trapani", 2));
		assertEquals(500_000, Ordinanza.multa("trapani", 40));
		TrapaniConfig.get().newYear.ordinance = "spenta";
		assertFalse(Ordinanza.vieta(bang, "trapani", SILVESTRO, false));
		TrapaniConfig.get().newYear.quietNight = true;
		assertTrue(Ordinanza.vieta(bang, "marsala", SILVESTRO, true), "the quiet night is quiet everywhere");
		assertFalse(Ordinanza.vieta(star, "marsala", SILVESTRO, false));
	}

	@Test
	void whatHappensMomentByMoment() {
		for (Prodotto p : Catalogo.tutti()) {
			for (long seed = 0; seed < 60; seed++) {
				List<Evento> all = Regia.di(p, seed);
				assertFalse(all.isEmpty(), p.id());
				assertEquals(all, Regia.di(p, seed), "the same for everybody who looks");
				int before = 0, flash = -1000;
				for (Evento e : all) {
					assertTrue(e.tick() >= before, p.id() + ": out of order");
					before = e.tick();
					if (e.cosa() == Cosa.LAMPO) {
						assertTrue(e.tick() - flash >= Regia.TRA_LAMPI, p.id() + ": more than three flashes in a second");
						flash = e.tick();
					}
					if (e.cosa() == Cosa.BOTTO) {
						assertTrue(e.forza() >= 1 && e.forza() <= 5 && e.forza() <= Math.max(1, p.botto() + 1), p.id() + " " + e.forza());
						assertTrue(p.scoppio() || e.forza() == 1 && p.famiglia() == Catalogo.Famiglia.CORIANDOLI, p.id() + " bangs, and does not say so"); // a little pop of paper is no bang
					}
					if (e.y() < 3 && e.cosa() != Cosa.PALLA) {
						assertTrue(Math.hypot(e.x(), e.z()) <= 2.5, p.id() + " goes for a walk");
					}
					assertTrue(Math.hypot(e.x(), e.z()) <= 14 && e.y() <= 40, p.id());
				}
				if (p.scoppio() && p.famiglia() != Catalogo.Famiglia.MOSCONE) {
					assertTrue(all.stream().anyMatch(e -> e.cosa() == Cosa.BOTTO), p.id());
				}
			}
			assertTrue(Regia.dura(p) <= 20 * 90, p.id() + " never ends");
			assertTrue(Regia.resti(p) >= 0 && Regia.resti(p) <= 6);
			assertTrue(!p.mano() || Regia.resti(p) == 0, p.id());
		}
	}

	@Test
	void fromTheMatchToTheEnd() {
		Prodotto bang = Catalogo.di("tuonetto"), fountain = Catalogo.di("fontana_saline");
		assertEquals(Stato.POSATO, Accensione.stato(bang, -1, false));
		assertEquals(Stato.MICCIA, Accensione.stato(bang, 0, false));
		int fuse = Accensione.miccia(bang);
		assertTrue(fuse >= 80, "there is time to walk eight blocks: " + fuse);
		assertEquals(Stato.VIA, Accensione.stato(bang, fuse, false));
		assertEquals(Stato.MANCATO, Accensione.stato(bang, fuse, true));
		assertEquals(Stato.INNOCUO, Accensione.stato(bang, fuse + Accensione.ATTESA, true));
		assertEquals(Stato.FINITO, Accensione.stato(bang, fuse + Regia.dura(bang), false));
		// a hand on one that has not gone gets burnt; on one that is out it does not
		assertTrue(Accensione.scotta(bang, Stato.MANCATO) && Accensione.scotta(fountain, Stato.VIA));
		assertFalse(Accensione.scotta(bang, Stato.FINITO) || Accensione.scotta(bang, Stato.INNOCUO) || Accensione.scotta(bang, Stato.POSATO));
		for (Prodotto p : Catalogo.tutti()) {
			int bad = 0;
			for (int seed = 0; seed < 8_000; seed++) {
				bad += Accensione.difettoso(p, seed) ? 1 : 0;
			}
			assertTrue(p.vietato() ? bad > 100 && bad < 320 : bad == 0, p.id() + ": " + bad + " in 8000 do not go");
			// at a walk (four blocks and a third in a second) one is out of the circle before it goes
			assertTrue(p.mano() || p.famiglia() == Catalogo.Famiglia.GRILLI || p.famiglia() == Catalogo.Famiglia.CORIANDOLI || Accensione.miccia(p) / 20.0 * 4.3 >= Regole.cerchio(p), p.id());
		}
	}

	@Test
	void whereOneMay() {
		Prodotto bang = Catalogo.di("tuonetto"), star = Catalogo.di("stellina_corso"), snaps = Catalogo.di("grilli_ballo"), cake = Catalogo.di("fontanella_torta");
		assertEquals(Perche.SI, Regole.accende(bang, Luogo.Che.LIBERO, false, 0, 0));
		assertEquals(Perche.GENTE, Regole.accende(bang, Luogo.Che.LIBERO, false, 1, 3));
		assertEquals(Perche.BESTIE, Regole.accende(bang, Luogo.Che.LIBERO, false, 0, 1));
		assertEquals(Perche.CHIUSO, Regole.accende(star, Luogo.Che.LIBERO, true, 0, 0));
		assertEquals(Perche.SI, Regole.accende(cake, Luogo.Che.LIBERO, true, 0, 0), "that is what it is for");
		assertEquals(Perche.TITOLO, Regole.accende(Catalogo.di("finale_tre_torri"), Luogo.Che.LIBERO, false, 0, 0));
		for (Luogo.Che where : Luogo.Che.values()) {
			for (Prodotto p : Catalogo.tutti()) {
				Perche why = Regole.accende(p, where, false, 0, 0);
				assertTrue(where == Luogo.Che.LIBERO || !p.vietato() || why != Perche.SI, p.id() + " near " + where);
				assertTrue(where != Luogo.Che.SECCO || why != Perche.SI || p.famiglia() == Catalogo.Famiglia.CORIANDOLI, p.id() + " among dry grass");
				assertTrue(where != Luogo.Che.CARBURANTE && where != Luogo.Che.CHIESA && where != Luogo.Che.OSPEDALE && where != Luogo.Che.CAMPOSANTO || why != Perche.SI, p.id() + " near " + where);
			}
		}
		assertEquals(8, Regole.cerchio(bang));
		assertTrue(Regole.cerchio(star) <= 2 && Regole.cerchio(snaps) <= 2);
		assertEquals(Perche.values().length, Set.of(Perche.values()).size());
	}

	@Test
	void whatTheEarGets() {
		for (int loud = 1; loud <= 5; loud++) {
			double before = 2;
			boolean deaf = false;
			for (double far = 0; far < 500; far += 4) {
				Udito.Sentito s = Udito.di(loud, far, false);
				if (s == null) {
					before = 0;
					continue;
				}
				assertTrue(before > 0, "silent here, and heard further off");
				assertTrue(s.forte() > 0 || far > 100, loud + " at " + far);
				assertTrue(s.forte() <= 1 && s.dopo() == Math.round(far / Udito.PASSO));
				assertTrue(!deaf || s.sordo(), "once it is dull it stays dull");
				assertTrue(s.sordo() != deaf || s.forte() <= before + 1e-6, "louder further off: " + loud + " at " + far);
				deaf = s.sordo();
				before = s.forte();
			}
			if (loud > 1) {
				assertTrue(Udito.di(loud, 18, false).forte() >= Udito.di(loud - 1, 18, false).forte(), "a larger one is louder");
			}
			assertTrue(Udito.di(loud, 10, true).sordo() && Udito.di(loud, 10, true).forte() < Udito.di(loud, 10, false).forte(), "from behind a window");
		}
		assertNull(Udito.di(1, 60, false));
		assertNotNull(Udito.di(5, 300, false));
	}

	@Test
	void howOneWantsIt() {
		Preferenze p = Preferenze.SOLITE;
		assertEquals(1, p.forte(true, false));
		assertEquals(0.5f, p.forte(true, true), "who asks for fewer effects never hears more than half");
		for (int k = 0; k < 9; k++) {
			p = p.tocca("meno");
		}
		assertEquals(0, p.volume());
		assertEquals(0, p.forte(false, false));
		assertEquals(100, p.tocca("solite").volume());
		assertEquals(100, Preferenze.SOLITE.tocca("piu").volume());
		Preferenze lights = Preferenze.SOLITE.tocca("luci");
		assertEquals(0, lights.forte(true, false), "not one bang");
		assertEquals(1, lights.forte(false, false), "a sparkler still fries");
		assertFalse(Preferenze.SOLITE.tocca("lampi").lampi());
		assertTrue(Preferenze.SOLITE.tocca("poche").poche());
		assertEquals(Preferenze.SOLITE, Preferenze.SOLITE.tocca("whatever"));
	}
}
