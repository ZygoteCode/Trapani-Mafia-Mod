package it.trapanimafia.ombre;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Shadows;
import it.trapanimafia.ombre.Catalogo.Famiglia;
import it.trapanimafia.ombre.Catalogo.Sostanza;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.ombre.Stato.Fase;
import it.trapanimafia.realestate.compra.Disegno.Forma;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The levels, the closed catalogue, how somebody is, what it feels like, the shots (phase 30 [DD-1, DD-2, DD-3, DD-4, DD-6]). */
class OmbreBaseTest {
	/** An hour and a day of the town, in ticks. */
	private static final long ORA = 1_000, GIORNO = 24_000;

	@Test
	void theLevels() {
		Map<Livello, Set<Cosa>> may = Map.of(Livello.SPENTO, EnumSet.of(Cosa.PREVENZIONE, Cosa.SERVIZI), Livello.RACCONTO, EnumSet.of(Cosa.PREVENZIONE, Cosa.SERVIZI, Cosa.STORIE, Cosa.CONTROLLI, Cosa.INCONTRI),
				Livello.FILM, EnumSet.complementOf(EnumSet.of(Cosa.LUNGA)), Livello.PIENO, EnumSet.allOf(Cosa.class));
		for (Livello l : Livello.values()) {
			for (Cosa c : Cosa.values()) {
				assertEquals(may.get(l).contains(c), Regole.permesso(l, c), l + " " + c);
			}
			assertEquals(l, Livello.di(l.id()));
			Shadows s = new Shadows();
			s.level = l.id();
			assertEquals(Livello.SPENTO, Livello.vale(s, true, true), "in a class there is nothing of it, whatever is written");
			assertEquals(l.chiede() ? Livello.RACCONTO : l, Livello.vale(s, false, true), "nobody of age has read the notice");
			s.noticeConfirmed = Livello.AVVISO;
			assertEquals(l, Livello.vale(s, false, true));
			assertEquals(l.chiede() ? Livello.RACCONTO : l, Livello.vale(s, false, false), "without the second file there is nothing one can say yes to");
			s.noticeConfirmed = Livello.AVVISO - 1;
			assertEquals(l.chiede() ? Livello.RACCONTO : l, Livello.vale(s, false, true), "an older notice does not count");
		}
		assertEquals("racconto", new Shadows().level, "as it comes");
		assertEquals(Livello.RACCONTO, Livello.di("whatever"));
		// whoever goes back to a story is asked again before a film
		Shadows s = new Shadows();
		Livello.FILM.scrivi(s, true);
		assertEquals(Livello.FILM, Livello.vale(s, false, true));
		Livello.RACCONTO.scrivi(s, false);
		Livello.PIENO.scrivi(s, false);
		assertEquals(Livello.RACCONTO, Livello.vale(s, false, true));
		// a file written before this section
		assertEquals("racconto", new Gson().fromJson("{}", TrapaniConfig.class).shadows.level);
	}

	@Test
	void theCatalogueIsClosed() throws Exception {
		List<Sostanza> all = Catalogo.tutte();
		assertEquals(6, all.size());
		for (Famiglia f : Famiglia.values()) {
			assertEquals(2, all.stream().filter(s -> s.famiglia() == f).count(), f + "");
		}
		assertEquals(3, all.stream().map(Sostanza::involucro).distinct().count());
		String file = Files.readString(Path.of("src/features/ombre/main/resources/data/trapani_mafia/ombre/modulo/catalogo.json"));
		for (String more : List.of("dose", "purezza", "via", "composizione", "prezzo", "provenienza")) { // nobody can write more in it than there is room for
			JsonObject o = JsonParser.parseString(file).getAsJsonObject();
			o.getAsJsonArray("sostanze").get(0).getAsJsonObject().addProperty(more, 1);
			assertThrows(IllegalArgumentException.class, () -> Catalogo.leggi(o), more);
		}
		assertEquals(Catalogo.CAMPI.size(), Sostanza.class.getRecordComponents().length);
		assertNull(Catalogo.di("zucchero"));
	}

	/** Whatever it gives, it takes back with interest: for each of them, and at every moment of the fall. */
	@Test
	void oneAlwaysLosesByIt() {
		for (Sostanza s : Catalogo.tutte()) {
			assertTrue(Effetto.conto(s) < -8, s.id() + ": " + Effetto.conto(s));
			assertTrue(s.cade() > 1.5 * s.dura(), s.id());
			assertEquals(0, Effetto.sale(s, 0), 1e-9);
			assertEquals(0, Effetto.sale(s, s.dura()), 1e-9);
			assertEquals(1, Effetto.sale(s, s.dura() * 0.5), 1e-9);
			assertEquals(0, Effetto.cade(s, Effetto.lungo(s)), 1e-9);
			double before = 0, most = 0;
			for (int t = 0; t <= Effetto.lungo(s) + 40; t++) { // nothing jumps: what is on the screen changes by less than a hundredth in a tick
				double now = Effetto.sale(s, t) + Effetto.cade(s, t);
				most = Math.max(most, Math.abs(now - before));
				before = now;
			}
			assertTrue(most < 0.011, s.id() + ": " + most);
		}
	}

	private static Stato piu(Stato s, Sostanza what, long now) {
		return s.passa(now, now / GIORNO, false).usa(what, now, now / GIORNO);
	}

	@Test
	void howSomebodyIs() {
		Sostanza what = Catalogo.di("sciauru_grigio");
		assertNotNull(what);
		Stato s = piu(Stato.MAI, what, 10 * GIORNO + 22 * ORA);
		assertEquals(14, s.massima());
		assertEquals(Fase.EFFETTO, s.fase(10 * GIORNO + 22 * ORA + 40));
		assertEquals(Fase.CROLLO, s.fase(10 * GIORNO + 22 * ORA + what.dura() + 10));
		assertEquals(Fase.NIENTE, s.fase(10 * GIORNO + 22 * ORA + Effetto.lungo(what) + 10));
		assertEquals(0, s.giorniPuliti(10));
		assertEquals(3, s.passa(14 * GIORNO, 14, false).giorniPuliti(14));
		assertEquals(-1, Stato.MAI.giorniPuliti(14), "who has never does not count the days");
		// a no makes one firmer, and who is firm gets used to it less
		Stato firm = Stato.MAI;
		for (int k = 0; k < 10; k++) {
			firm = firm.rifiuta();
		}
		assertEquals(20, firm.volonta());
		assertTrue(piu(firm, what, 10 * GIORNO).massima() < s.massima());
		assertTrue(firm.mai());
		// what is written is what is read
		var json = Stato.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
		assertEquals(s, Stato.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertEquals(Stato.MAI, Stato.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
		// a clock that is put back by hand, a world left alone for years
		assertEquals(s.bisogno(), s.passa(3 * GIORNO, 3, false).bisogno());
		Stato years = s.passa(4_000 * GIORNO, 4_000, false);
		assertTrue(years.massima() == 0 && years.bisogno() == 0 && years.forze() == 100, years + "");
	}

	/** A hundred people who live in a hundred ways: nobody ends where there is no way out, and nobody ends at all. */
	@Test
	void thereIsAlwaysAWayOut() {
		for (int who = 0; who < 100; who++) {
			SplittableRandom r = new SplittableRandom(4_100 + who);
			int every = new int[] {3, 8, 24, 72, 240}[who % 5];
			Stato s = Stato.MAI;
			long now = 20 * GIORNO;
			for (int k = 0; k < 60; k++) {
				now += (every + r.nextInt(3)) * ORA;
				s = piu(s, Catalogo.tutte().get(r.nextInt(6)), now);
				assertTrue(s.massima() <= 100 && s.forze() >= 0 && s.bisogno() >= 0 && s.bisogno() <= 100 && s.recupero() >= 0 && s.recupero() <= 100);
			}
			// alone it takes time; with somebody who helps half of it
			int[] days = new int[2];
			for (int helped = 0; helped < 2; helped++) {
				Stato one = s;
				long t = now;
				double before = 1e9;
				while (one.massima() > 0) {
					t += 6 * ORA;
					one = one.passa(t, t / GIORNO, helped == 1);
					days[helped]++;
					assertTrue(days[helped] < 60 * 4, "it never ends: " + one);
					assertTrue(one.massima() <= before);
					before = one.massima();
				}
				one = one.passa(t + 2 * GIORNO, t / GIORNO + 2, helped == 1);
				assertEquals(Fase.NIENTE, one.fase(t + 2 * GIORNO));
				assertTrue(one.bisogno() == 0 && one.forze() == 100, one + "");
			}
			assertTrue(days[1] < days[0] * 0.65 || days[0] <= 8, days[0] + " " + days[1]);
		}
	}

	/** Falling again takes away the count of the days, and one tenth of what one has learnt: never the way one has come. */
	@Test
	void whatIsLearntStays() {
		Sostanza what = Catalogo.di("zagara_nera");
		Stato s = piu(Stato.MAI, what, 5 * GIORNO);
		for (int d = 6; d < 46; d++) {
			s = s.passa(d * GIORNO + ORA, d, true);
			if (d % 7 == 0) {
				s = s.aiuta(10, 3);
			}
		}
		int learnt = s.recupero();
		assertTrue(learnt >= 45, "forty days, and somebody to talk to: " + learnt);
		Stato again = piu(s, what, 46 * GIORNO);
		assertTrue(again.recupero() >= learnt * 0.89 && again.recupero() < learnt, learnt + " " + again.recupero());
		assertEquals(0, again.giorniPuliti(46));
		Stato each = Stato.MAI; // whoever does it every day learns nothing by it
		for (int d = 1; d < 30; d++) {
			each = piu(each, what, d * GIORNO);
		}
		assertEquals(0, each.recupero());
	}

	@Test
	void theShots() throws Exception {
		List<Ripresa.Scena> all = Ripresa.tutte();
		assertEquals(3, all.size());
		Set<String> places = new HashSet<>();
		for (Ripresa.Scena s : all) {
			places.add(s.luogo());
			assertTrue(s.taglio() <= 0.75 && s.pose().getLast().t() <= s.taglio(), "after the cut one sees nothing");
			for (Ripresa.Posa p : s.pose()) {
				assertTrue(Ripresa.POSE.contains(p.nome()), p.nome());
			}
			for (int k = 0; k <= 100; k++) {
				double t = k / 100.0;
				assertTrue(s.nero(t) >= 0 && s.nero(t) <= 1);
				if (t >= s.taglio() && t < 0.9) {
					assertEquals(1, s.nero(t), 1e-9);
				}
				List<Forma> shapes = Ripresa.quadro(s, t);
				assertTrue(shapes.size() > 20 && shapes.size() < 120, s.id() + " " + shapes.size());
			}
		}
		assertEquals(3, places.size());
		assertTrue(Ripresa.CORTA == 40 && Ripresa.LUNGA == 80, "two seconds, or four");
		// a pose with a thing in a hand, or a touch, cannot even be written
		String file = Files.readString(Path.of("src/features/ombre/main/resources/data/trapani_mafia/ombre/modulo/riprese.json"));
		for (String never : List.of("prende", "contatto", "strumento", "tiene_in_mano")) {
			JsonObject o = JsonParser.parseString(file).getAsJsonObject();
			o.getAsJsonArray("riprese").get(0).getAsJsonObject().getAsJsonArray("pose").get(1).getAsJsonObject().addProperty("posa", never);
			assertThrows(IllegalArgumentException.class, () -> Ripresa.leggi(o), never);
		}
	}

	/** The words of the module, and where the invented names may live (phase 30 [DD-47]). In small letters; whole words. */
	private static final List<String> VERI = List.of("cocaina", "eroina", "hashish", "marijuana", "cannabis", "spinell\\w*", "crack", "ketamina", "ecstasy", "mdma", "lsd", "\\w*anfetamin\\w*", "fentanyl", "fentanil", "oppio", "oppiace\\w*", "oppioid\\w*", "morfina", "metadone", "naloxon\\w*",
			"popper", "ganja", "pusher", "heroin", "cocaine");
	private static final List<String> ITALIANI = List.of("erba", "fumo", "neve", "bamba", "spacciator\\w*", "piazza di spaccio", "roba"), INGLESI = List.of("weed", "dealer", "trip", "dope", "stoned", "high");
	/** What one does with them, and with what: nobody says it here. */
	private static final List<String> GESTI = List.of("iniett\\w*", "sniff\\w*", "inal\\w*", "fumar\\w*", "fuma", "ingoi\\w*", "ingerir\\w*", "sciogli\\w*", "scald\\w*", "dosa\\w*", "dose", "dosi", "taglia\\w*", "pesa\\w*", "mescol\\w*", "polver\\w*", "pasticc\\w*", "pastigli\\w*", "pillol\\w*", "sirin\\w*", "ago",
			"laccio", "stagnol\\w*", "cucchiain\\w*", "cartin\\w*", "filtrin\\w*", "gramm\\w*"), GESTURES = List.of("inject\\w*", "snort\\w*", "smok\\w*", "swallow\\w*", "needle", "powder", "pill", "pills", "milligram\\w*");

	@Test
	void nothingOneCouldLearnFrom() throws Exception {
		List<Path> files;
		try (var own = Files.walk(Path.of("src", "features", "ombre", "main"))) {
			files = own.filter(p -> p.toString().endsWith(".json")).toList();
		}
		assertTrue(files.size() >= 5, files + "");
		for (Path p : files) {
			String text = it.trapanimafia.core.NomiVeri.togli(Files.readString(p)); // a real service and a real day have the word in their names
			for (String w : List.of("droga", "droghe", "drug", "drugs", "drogh\\w*")) {
				assertFalse(java.util.regex.Pattern.compile("(?<![\\w'])" + w + "(?!\\w)", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS).matcher(text).find(), p.getFileName() + ": " + w);
			}
			boolean english = p.endsWith("en_us.json"); // «a minute ago» is no needle
			for (List<String> list : english ? List.of(VERI, INGLESI, GESTURES) : List.of(VERI, ITALIANI, GESTI)) {
				for (String w : list) {
					var m = java.util.regex.Pattern.compile("(?<![\\w'])" + w + "(?!\\w)", java.util.regex.Pattern.UNICODE_CHARACTER_CLASS).matcher(text);
					assertFalse(m.find(), () -> p.getFileName() + ": " + m.group());
				}
			}
		}
	}

	/** Whoever plays may be anybody: no Italian line of this module tells them whether they are a man or a woman. */
	@Test
	void nobodyGuessesWhoIsPlaying() throws Exception {
		var guess = java.util.regex.Pattern.compile("\\b(bentornat[oa]|benvenut[oa]|resta svegli[oa]|sei (stat|venut|mancat|andat|arrivat|cadut|rimast|stanc|sol|brav|stran|sicur|pront)[oa]|sono (stat|venut|andat|arrivat|stanc)[oa]|sono sol[oa](?=[.,!?»])|(?<!coscienza )(?<!voce )tranquill[oa](?=[.,!?»]))\\b",
				java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CHARACTER_CLASS);
		for (var e : JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/it_it.json"))).getAsJsonObject().entrySet()) {
			if (e.getKey().contains(".storia.") || e.getKey().endsWith(".corso.dice.seconda")) {
				continue; // somebody who tells their own story; a whole company
			}
			var m = guess.matcher(e.getValue().getAsString());
			assertFalse(m.find(), () -> e.getKey() + ": " + m.group());
		}
	}

	/** The invented names are in the second file and nowhere else: whoever has the mod alone does not read them (phase 30 [DD-48]). */
	@Test
	void theNamesAreOnlyInTheSecondFile() throws Exception {
		try (var all = Files.walk(Path.of("src", "features"))) {
			for (Path p : (Iterable<Path>) all.filter(f -> f.toString().endsWith(".json") && (f.toString().contains("lang") || f.toString().contains("data")) && Files.exists(f))::iterator) {
				String at = p.toString().replace('\\', '/');
				if (at.contains("ombre/modulo/") || at.contains("/city/") || at.contains("/provincia/") || at.contains("riquadri")) {
					continue;
				}
				String text = Files.readString(p).toLowerCase(java.util.Locale.ROOT);
				for (Sostanza s : Catalogo.tutte()) {
					assertFalse(text.contains(s.nome().toLowerCase(java.util.Locale.ROOT)), at + ": " + s.nome());
				}
			}
		}
	}
}
