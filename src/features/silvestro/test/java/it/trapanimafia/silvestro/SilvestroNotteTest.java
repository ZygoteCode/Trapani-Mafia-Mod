package it.trapanimafia.silvestro;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.silvestro.Catalogo.Categoria;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Controlli.Esito;
import it.trapanimafia.silvestro.Ordinanza.Regola;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The evening, midnight, the morning after (phase 31 [CB-15…CB-44]): what can be said without a world. */
class SilvestroNotteTest {
	private static final long STAGIONE = 26, SILVESTRO = 27, PRIMO = 28, DOPO = 29, MAGGIO = 40;

	@AfterEach
	void back() {
		TrapaniConfig.get().newYear = new TrapaniConfig.NewYear();
		TrapaniConfig.get().gameplay.schoolMode = false;
	}

	private static JsonObject lang(String which) throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src/features/silvestro/main/lang/" + which + ".json"))).getAsJsonObject();
	}

	@Test
	void thePairsWhoWalkAbout() {
		assertEquals(4, Controlli.pattuglie(SILVESTRO, 23));
		assertEquals(4, Controlli.pattuglie(PRIMO, 1));
		assertEquals(2, Controlli.pattuglie(STAGIONE, 19));
		assertEquals(0, Controlli.pattuglie(STAGIONE, 11));
		assertEquals(0, Controlli.pattuglie(MAGGIO, 23));
		double before = 0;
		for (int n = 0; n < 12; n++) { // the more one lets off the likelier it is, never certain
			double now = Controlli.viene(n, 100, 4);
			assertTrue(now >= before && now <= 0.9);
			before = now;
		}
		assertTrue(Controlli.viene(0, 100, 5) > Controlli.viene(0, 100, 2) && Controlli.viene(0, 5_000, 4) < Controlli.viene(0, 100, 4) && Controlli.viene(0, 9_999, 1) > 0);
		Diario d = Diario.BIANCO.del(SILVESTRO);
		assertEquals(Esito.AVVISO, Controlli.fanno(d, false), "the first time one is told");
		assertEquals(Esito.MULTA, Controlli.fanno(d, true));
		d = d.avvisato();
		assertEquals(Esito.MULTA, Controlli.fanno(d, false));
		assertEquals(1, Controlli.volta(d));
		assertEquals(2, Controlli.volta(d.multato()));
	}

	@Test
	void onePageForEachYear() {
		assertEquals(Diario.anno(STAGIONE), Diario.anno(SILVESTRO));
		assertEquals(Diario.anno(SILVESTRO), Diario.anno(PRIMO), "midnight does not turn the page");
		assertEquals(Diario.anno(PRIMO), Diario.anno(DOPO));
		assertTrue(Diario.anno(STAGIONE + 28) == Diario.anno(STAGIONE) + 1);
		Diario d = Diario.BIANCO.del(SILVESTRO).avvisato().multato().scottato().cane().raccolto(5).speso(700).speso(250);
		assertEquals(d, d.del(PRIMO));
		assertEquals(List.of(1, 1, 1, 1, 5), List.of(d.avvisi(), d.multe(), d.scottature(), d.cani(), d.resti()));
		assertEquals(950, d.spesi());
		Diario next = d.del(SILVESTRO + 28);
		assertEquals(0, next.avvisi() + next.multe() + next.scottature() + next.cani() + next.resti() + next.spesi());
		Bilancio b = Bilancio.VUOTO.del(SILVESTRO);
		for (Bilancio.Che c : Bilancio.Che.values()) {
			b = b.piu(c, c.ordinal() + 1);
		}
		assertEquals(List.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10), List.of(b.accesi(), b.vietati(), b.multe(), b.sequestri(), b.scottati(), b.scappati(), b.tornati(), b.telefonate(), b.raccolti(), b.spesi()));
		assertEquals(0, b.del(SILVESTRO + 28).accesi());
	}

	@Test
	void theShelves() {
		for (Prodotto p : Catalogo.tutti()) {
			for (int shop = 0; shop < 3; shop++) {
				int before = Integer.MAX_VALUE;
				for (double h = 8.5; h <= 19; h += 0.25) {
					int now = Scorte.restano(shop, p, SILVESTRO, h, 0);
					assertTrue(now >= 0 && now <= before, p.id() + " grows on its shelf");
					before = now;
				}
				assertTrue(Scorte.restano(shop, p, STAGIONE, 9, 0) > 0, p.id() + " is missing in the morning");
				assertEquals(0, p.inVendita() ? Scorte.restano(shop, p, SILVESTRO, 12, 999) : 0);
			}
		}
		assertTrue(Scorte.venduto(SILVESTRO, 19) > Scorte.venduto(STAGIONE, 19));
	}

	@Test
	void theCount() {
		assertEquals(0, Conto.manca(18_000), "midnight");
		assertEquals(1_000, Conto.manca(17_000));
		assertEquals(23_999, Conto.manca(18_001));
		List<Integer> shouted = new ArrayList<>();
		for (int left = 1_200; left > -40; left--) {
			if (Conto.grida(left) > 0) {
				shouted.add(Conto.grida(left));
			}
			assertTrue(Conto.schermo(left).length() <= 8);
		}
		assertEquals(List.of(10, 9, 8, 7, 6, 5, 4, 3, 2, 1), shouted);
		assertEquals("30", Conto.schermo(600));
		assertEquals("1", Conto.schermo(20));
		assertEquals("1", Conto.schermo(1));
		assertTrue(Conto.schermo(0).equals("BON ANNU") && Conto.schermo(-40).equals("AUGURI"));
		assertEquals("22:00", Conto.schermo(2_000));
		assertEquals("", Conto.schermo(-Conto.AUGURI - 1));
	}

	@Test
	void theBand() {
		for (int tune = 0; tune < 3; tune++) {
			int sung = 0, drums = 0, silent = 0;
			for (int q = 0; q < 1_200; q++) {
				Orchestra.Battuta one = Orchestra.di(tune, q);
				assertTrue(one.canto() >= -1 && one.canto() <= 24 && one.basso() >= -1 && one.basso() <= 24 && one.accordo() >= -1 && one.accordo() <= 24, tune + " " + q);
				sung += one.canto() >= 0 ? 1 : 0;
				drums += one.tamburo() ? 1 : 0;
				silent = one.equals(Orchestra.Battuta.ZITTA) ? silent + 1 : silent;
			}
			assertTrue(sung > 450 && drums > 150 && silent > 0, tune + ": " + sung + " " + drums + " " + silent);
			assertTrue(Orchestra.passo(tune) >= 3);
		}
		assertEquals(1, Orchestra.quale(-0.3, 9), "a waltz before midnight");
		assertEquals(2, Orchestra.quale(0.1, 0), "and the tarantella after it");
	}

	@Test
	void howMuchGoesOff() {
		assertEquals(0, Curva.parte(Double.NaN));
		assertEquals(0, Curva.parte(-3));
		assertEquals(0, Curva.parte(3));
		double best = 0, when = -9;
		for (double h = -0.6; h < 2.2; h += 0.01) {
			assertTrue(Curva.parte(h) >= 0 && Curva.parte(h) <= 1.01);
			if (Curva.parte(h) > best) {
				best = Curva.parte(h);
				when = h;
			}
		}
		assertTrue(when >= 0 && when < 0.4, "the most of it is at midnight, not at " + when);
		assertTrue(Curva.parte(1.5) < 0.1);
		assertTrue(Curva.zona(100, 3) < Curva.zona(100, 80), "in the country there is nobody");
		assertTrue(Curva.alSecondo(0.1, 1, Regola.SCOPPI, true) < Curva.alSecondo(0.1, 1, Regola.SCOPPI, false) && Curva.alSecondo(0.1, 1, Regola.SCOPPI, false) < Curva.alSecondo(0.1, 1, Regola.NESSUNA, false));
		SplittableRandom r = new SplittableRandom(5);
		int broke = 0, free = 0;
		for (int k = 0; k < 4_000; k++) {
			assertFalse(Curva.cosa(r, Regola.SCOPPI, true, k % 2 == 0).vietato(), "a quiet night has only lights");
			Prodotto p = Curva.cosa(r, Regola.SCOPPI, false, false), q = Curva.cosa(r, Regola.NESSUNA, false, false);
			assertTrue(p.inVendita() && p.categoria() != Categoria.F3 && !p.mano() && q.inVendita(), p.id());
			broke += p.vietato() ? 1 : 0;
			free += q.vietato() ? 1 : 0;
		}
		assertTrue(broke > 700 && broke < 1_050 && free > 2_600, broke + " " + free);
	}

	@Test
	void theShowFromTheSea() throws Exception {
		for (long year = 0; year < 5; year++) {
			List<Spettacolo.Tiro> all = Spettacolo.di(year);
			assertEquals(all, Spettacolo.di(year));
			assertTrue(all.size() > 120 && all.size() < 600, all.size() + " shots");
			int before = 0;
			for (Spettacolo.Tiro t : all) {
				assertTrue(t.tick() >= before && t.tick() < Spettacolo.DURA && t.parte() >= 0);
				before = t.tick();
				assertTrue(t.y() >= 16 && t.y() <= 110 && Math.abs(t.x()) <= 90 && Math.abs(t.z()) <= 60 && t.botto() >= 0 && t.botto() <= 5, t.toString());
			}
			assertTrue(all.getLast().tick() > Spettacolo.DURA - 260, "the end is at the end");
		}
		Path out = Path.of("build/anteprime/spettacolo.json"); // tools/preview_cielo.py draws them
		Files.createDirectories(out.getParent());
		Files.writeString(out, new com.google.gson.Gson().toJson(Spettacolo.di(1)));
	}

	@Test
	void theTelephone() {
		int before = 0;
		for (int n = 0; n < Auguri.MASSIMO; n++) {
			assertTrue(Auguri.ritardo(n) > before);
			before = Auguri.ritardo(n);
		}
		assertTrue(before < 20 * 150, "the last one gets through before one goes to bed: " + before);
	}

	@Test
	void whatOneBringsToSupper() throws Exception {
		assertEquals(Dono.DOLCE, Dono.di("cassata"));
		assertEquals(Dono.BOLLICINE, Dono.di("bollicine"));
		assertEquals(Dono.LUCI, Dono.di("botto_stellina_corso"));
		assertEquals(Dono.BOTTI, Dono.di("botto_tuonetto"));
		assertNull(Dono.di("fucile_caccia"));
		assertNull(Dono.di("botto_nothing"));
		JsonObject it = lang("it_it");
		for (Dono d : Dono.values()) {
			assertTrue(it.has("trapani_mafia.silvestro.cenone.dono." + d.key()), d.key());
			assertEquals(d != Dono.BOTTI, d.stima > 0);
		}
	}

	@Test
	void aTableInARoom() {
		List<int[]> room = new ArrayList<>();
		for (int x = 0; x < 6; x++) {
			for (int z = 0; z < 5; z++) {
				room.add(new int[] {x, z});
			}
		}
		Apparecchia.Posto best = Apparecchia.cerca(room, (x, z) -> x >= 0 && x < 6 && z >= 0 && z < 5);
		assertNotNull(best);
		assertEquals(6, best.sedie().size());
		Set<String> cells = new HashSet<>();
		for (int k = 0; k < 3; k++) {
			cells.add(best.x() + (best.est() ? k : 0) + "," + (best.z() + (best.est() ? 0 : k)));
		}
		for (int[] s : best.sedie()) {
			assertTrue(cells.add(s[0] + "," + s[1]), "a chair on the table");
			int[] ax = {0, 1, 0, -1}, az = {-1, 0, 1, 0};
			assertTrue(cells.contains(s[0] + ax[s[2]] + "," + (s[1] + az[s[2]])), "it looks away from its plate");
		}
		assertNull(Apparecchia.cerca(room, (x, z) -> z == 2 && x >= 0 && x < 6), "in a corridor nobody sits down");
	}

	@Test
	void howADogTakesIt() {
		assertEquals(0, Paura.arriva(1));
		assertTrue(Paura.arriva(2) > 15 && Paura.arriva(5) > Paura.arriva(4));
		assertEquals(Paura.CALMA, Paura.CALMA.scoppio(1, 2, 100), "a snap at one's feet is nothing");
		assertEquals(Paura.CALMA, Paura.CALMA.scoppio(5, 400, 100));
		Paura p = Paura.CALMA.scoppio(3, 10, 1_000);
		assertTrue(p.trema(1_000) && !p.scappa(1_000));
		assertFalse(p.trema(1_000 + Paura.PASSA), "in twenty minutes of the city it is over");
		assertFalse(p.accanto(80, 1_000).trema(1_001), "sooner with somebody beside it");
		Paura many = Paura.CALMA;
		for (int k = 0; k < 7; k++) {
			many = many.scoppio(4, 10, 1_000 + 20 * k);
		}
		assertTrue(many.scappa(1_130), "too much is too much");
		assertTrue(many.quanta() <= 4);
		// one door in nine, more or less; and in the house on the last evening
		int dogs = 0;
		for (int x = 0; x < 90; x++) {
			for (int z = 0; z < 90; z++) {
				dogs += Cani.haCane(x * 7, z * 11) ? 1 : 0;
			}
		}
		assertTrue(dogs > 700 && dogs < 1_100, dogs + "");
		assertTrue(Cani.fuori(SILVESTRO, 12) && !Cani.fuori(SILVESTRO, 21) && !Cani.fuori(PRIMO, 1) && !Cani.fuori(MAGGIO, 12));
	}

	@Test
	void theDogsOfOneYear() {
		Fuga one = new Fuga(3, 0, "a", 4, 1, 10, 20, 60, 70, false), two = new Fuga(3, 1, "b", 5, 2, 11, 21, 61, 71, false), old = new Fuga(2, 0, "c", 1, 0, 1, 1, 1, 1, false);
		List<Fuga> all = Fuga.con(Fuga.con(List.of(old), one), two);
		assertEquals(2, all.size(), "those of the year before are home long since");
		all = Fuga.con(all, one.tornato());
		assertEquals(2, Fuga.di(all, 3).size());
		assertEquals(1, all.stream().filter(Fuga::casa).count());
		int[] seen = Cani.visto(one);
		double far = Math.hypot(seen[0] - one.x(), seen[1] - one.z());
		assertTrue(far > 10 && far < 18, "near enough to look about, not to fall over it: " + far);
	}

	@Test
	void theMorningAfter() {
		assertTrue(Resto.quanti(600, Regola.NESSUNA, false, 0) > Resto.quanti(600, Regola.SCOPPI, false, 0));
		assertTrue(Resto.quanti(600, Regola.SCOPPI, false, 0) > Resto.quanti(600, Regola.SCOPPI, true, 0));
		assertTrue(Resto.quanti(600, Regola.SCOPPI, false, 100) > Resto.quanti(600, Regola.SCOPPI, false, 0));
		assertEquals(Resto.TETTO, Resto.quanti(90_000, Regola.NESSUNA, false, 9_999));
		assertTrue(Mattino.passa(5) < 0);
		assertEquals(0, Mattino.passa(Resto.SPAZZANO), 1e-9);
		assertEquals(1, Mattino.passa(Resto.PULITO), 1e-9);
		assertTrue(Mattino.giorno(PRIMO) && !Mattino.giorno(SILVESTRO) && !Mattino.giorno(MAGGIO));
	}

	@Test
	void theStocking() throws Exception {
		Diario good = Diario.BIANCO.del(PRIMO), bad = good.multato(), kind = good.cane().raccolto(Marina.SACCO);
		assertFalse(Befana.carbone(good));
		assertFalse(Befana.carbone(good.scottato()), "once happens to everybody");
		assertTrue(Befana.carbone(bad) && Befana.carbone(good.scottato().scottato()));
		assertTrue(Befana.dentro(bad).contains("carbone_dolce") && !Befana.dentro(good).contains("carbone_dolce"));
		assertTrue(Befana.dentro(kind).size() > Befana.dentro(good).size());
		JsonObject food = JsonParser.parseString(Files.readString(Path.of("src/features/food/main/lang/it_it.json"))).getAsJsonObject();
		for (Diario d : List.of(good, bad, kind)) {
			for (String one : Befana.dentro(d)) {
				assertTrue(food.has("item.trapani_mafia." + one), one);
			}
		}
		assertTrue(Befana.inPiazza(PRIMO, 18) && !Befana.inPiazza(PRIMO, 9) && !Befana.inPiazza(SILVESTRO, 18));
	}

	@Test
	void theSignatures() {
		assertEquals(0, Adesioni.daSole(false, 8));
		assertTrue(Adesioni.daSole(false, 20) < Adesioni.daSole(true, 12) && Adesioni.daSole(true, 18) == Adesioni.DA_SOLE);
		assertTrue(Adesioni.DA_SOLE < Adesioni.SERVONO, "by itself it is not enough");
		Adesioni a = Adesioni.NESSUNA.del(SILVESTRO).firma("p").firma("p");
		assertEquals(1, a.giocatori().size());
		int asked = 0;
		while (a.firme(true, 18) < Adesioni.SERVONO) {
			a = a.chiesto("r" + asked++, true);
		}
		assertTrue(asked >= 4 && asked <= 8, asked + " staircases");
		assertEquals(a.portate(), a.chiesto("r0", true).portate(), "nobody signs twice");
		assertTrue(a.vinto().vinti().contains(Diario.anno(SILVESTRO)) && a.vinto().vinto().vinti().size() == 1);
		assertTrue(a.vinto().del(SILVESTRO + 28).vinti().size() == 1 && a.vinto().del(SILVESTRO + 28).portate() == 0);
		assertTrue(Adesioni.dice(20, false, true, 99) && Adesioni.dice(80, false, false, 50) && !Adesioni.dice(20, false, false, 50));
		assertTrue(Comitato.alBanco(STAGIONE, 12) && !Comitato.alBanco(SILVESTRO, 19) && !Comitato.alBanco(MAGGIO, 12));
	}

	@Test
	void whatEverybodySpends() {
		Consumi c = Consumi.di(54_913, false), quiet = Consumi.di(54_913, true);
		assertTrue(c.famiglie() > 20_000 && c.famiglie() < 30_000);
		assertTrue(c.tavola() > 10 * c.botti() && c.volte() == Math.round(c.tavola() / (double) c.botti()));
		assertTrue(quiet.botti() < c.botti() && quiet.tavola() == c.tavola());
	}

	/** Every line of the paper is there in three languages, with as many figures as it is given; and the figures are those of the night. */
	@Test
	void thePaper() throws Exception {
		Bilancio none = Bilancio.VUOTO.del(PRIMO), fined = none.piu(Bilancio.Che.MULTA, 2).piu(Bilancio.Che.SEQUESTRO, 9), calls = none.piu(Bilancio.Che.TELEFONATA, 5), dogs = none.piu(Bilancio.Che.SCAPPATO, 2);
		Set<String> lines = new HashSet<>();
		for (boolean quiet : new boolean[] {true, false}) {
			for (Bilancio b : List.of(none, fined, calls)) {
				lines.add(Notizie.notte(b, quiet));
			}
		}
		assertNull(Notizie.cani(none));
		lines.add(Notizie.cani(dogs));
		lines.add(Notizie.cani(dogs.piu(Bilancio.Che.TORNATO, 2)));
		for (long day = 1; day < 60; day++) {
			for (String one : new String[] {Notizie.prima(day), Notizie.poi(day)}) {
				if (one != null) {
					lines.add(one);
				}
			}
		}
		assertTrue(Notizie.notte(fined, false).endsWith("|=2|=9") && Notizie.notte(calls, false).endsWith("|=5"));
		assertTrue(Notizie.finita(DOPO) && !Notizie.finita(PRIMO) && !Notizie.finita(MAGGIO));
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject texts = lang(l);
			for (String line : lines) {
				String[] w = line.split("\\|");
				assertTrue(texts.has(w[0]), l + " " + w[0]);
				assertEquals(w.length - 1, texts.get(w[0]).getAsString().split("%s", -1).length - 1, l + " " + line);
			}
		}
	}

	@Test
	void whereAndWhen() {
		assertTrue(Bambini.ora(SILVESTRO, 21) && !Bambini.ora(SILVESTRO, 23) && !Bambini.ora(PRIMO, 0.2) && !Bambini.ora(STAGIONE, 21));
		assertEquals(18.5, InChiesa.teDeum(new double[] {9, 11, 17, 18.5}));
		assertEquals(-1, InChiesa.teDeum(new double[] {9, 11}));
		assertTrue(Balconata.ora(0) && !Balconata.ora(3) && !Balconata.ora(Double.NaN));
		assertTrue(Cordone.ora(-0.5) && Cordone.ora(Cordone.FINE) && !Cordone.ora(2.6) && !Cordone.ora(Double.NaN) && Cordone.spingono(0) && !Cordone.spingono(-1.5) && Cordone.FINE < 2.2);
		assertTrue(Nottata.ora(-1) && !Nottata.ora(Double.NaN));
		for (long year = 0; year < 40; year++) {
			double before = -2;
			for (int k = 0; k < 3; k++) {
				assertTrue(Soccorsi.ora(year, k) > before && Soccorsi.ora(year, k) < 2);
				before = Soccorsi.ora(year, k);
			}
		}
		assertEquals(8, Piazza.TUTTE.size());
		for (Piazza p : Piazza.TUTTE) {
			assertTrue(p.dalle() >= 21 && p.dalle() < 24 && p.suona(-0.5) && !p.suona(-0.1) && p.suona(1) && !p.suona(2.5), p.comune());
		}
		assertTrue(SanSilvestro.befana(PRIMO, 18) && SanSilvestro.befana(DOPO, 8) && !SanSilvestro.befana(DOPO, 12));
	}

	/** The sheets, for tools/preview_foglio.py. */
	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("negozio", PaginaBottega.ingresso("peppe", "Articoli da Festa Mastro Peppe", Vendita.Esito.SI, true, false, false));
		shown.put("negozio2", PaginaBottega.ingresso("peppe", "Articoli da Festa Mastro Peppe", Vendita.Esito.SI, true, true, false));
		shown.put("luci", PaginaBottega.scaffale("Articoli da Festa Mastro Peppe", false, p -> Scorte.restano(0, p, SILVESTRO, 15, 0)));
		shown.put("vetro", PaginaBottega.scaffale("Articoli da Festa Mastro Peppe", true, p -> Scorte.restano(0, p, SILVESTRO, 15, 0)));
		shown.put("una", PaginaBottega.una(Catalogo.di("fontana_saline"), 12, false, false));
		Diario d = Diario.BIANCO.del(SILVESTRO);
		shown.put("ronda", Ronda.pagina("trapani", d, 3, null));
		shown.put("ronda2", Ronda.pagina("trapani", d.avvisato(), 3, null));
		shown.put("ronda3", Ronda.pagina("trapani", d.avvisato().multato(), 0, Esito.MULTA));
		shown.put("invito", Cenone.invito("Rosalia", "Via Giovanbattista Fardella", 2));
		shown.put("sera", Cenone.sera("Rosalia"));
		shown.put("auguri", Auguri.pagina(List.of("Rosalia", "Peppe", "Nunzia", "Totò", "Caterina"), false));
		Fuga dog = new Fuga(1, 0, "x", 4, 0, 10, 20, 60, 70, false);
		shown.put("cane", Cani.manifesto(dog, "Nunzia Scaduto", "Via Torrearsa", "Via Giudecca"));
		shown.put("cane2", Cani.manifesto(new Fuga(1, 1, "x", 7, 2, 10, 20, 60, 70, true), "Nunzia Scaduto", "", ""));
		shown.put("conti", Consumi.di(54_913, false).pagina(1_250));
		shown.put("marina", Marina.pagina(7, 41));
		shown.put("calza", Befana.calza(Befana.dentro(d.cane().raccolto(20)), false));
		shown.put("calza2", Befana.calza(Befana.dentro(d.multato()), true));
		shown.put("bassavoce", Comitato.pagina(118, true, 3, false));
		shown.forEach((name, page) -> {
			assertTrue(page.voci().size() > 2 && page.voci().size() < Pagina.MASSIMO, name + " " + page.voci().size());
			page.voci().stream().filter(v -> v.tipo() == Pagina.Tipo.TASTO).forEach(v -> assertTrue(v.azione().contains(":"), name + " " + v.azione()));
		});
		PagineScritte.scrive("silvestro_sera", shown);
	}
}
