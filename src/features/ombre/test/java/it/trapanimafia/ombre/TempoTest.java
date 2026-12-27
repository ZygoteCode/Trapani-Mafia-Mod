package it.trapanimafia.ombre;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.ombre.Fortuna.Passo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The addictions without a substance (phase 30 [DD-43, DD-44]): the telephone, and twenty euros that would come back double. */
class TempoTest {
	private static final int ORA = Sguardo.ORA;

	// ------------------------------------------------------------------ the telephone

	@Test
	void threeHoursAndThenFive() {
		Sguardo s = Sguardo.NIENTE;
		long now = 50_000;
		int told = -1, enough = -1;
		for (int k = 1; k <= 60; k++) { // the television, without a pause
			Sguardo before = s;
			s = s.guarda("tele_drepano", 100, now += 100, 3);
			told = s.avvisa(before) ? 100 * k : told;
			enough = s.basta(before) ? 100 * k : enough;
			assertTrue(s.attenzione() >= 0);
		}
		assertEquals(3 * ORA, told, "after three hours of the town, once");
		assertEquals(5 * ORA, enough, "after five one has had enough, once");
		assertEquals(6 * ORA, s.oggi());
		assertEquals(360, Sguardo.minuti(s.oggi()));
		// the map for a whole afternoon: nobody says anything
		Sguardo map = Sguardo.NIENTE;
		for (int k = 0; k < 80; k++) {
			Sguardo before = map;
			map = map.guarda("mappa", 100, now += 100, 3);
			assertFalse(map.avvisa(before) || map.basta(before));
		}
		assertEquals(100, map.attenzione());
		assertEquals(0, map.fila());
	}

	@Test
	void itComesBack() {
		Sguardo s = Sguardo.NIENTE;
		long now = 9_000;
		for (int k = 0; k < 50; k++) {
			s = s.guarda("notizie", 100, now += 100, 1);
		}
		assertEquals(0, s.attenzione(), 1e-6);
		int sitting = 0, walking = 0;
		for (Sguardo a = s; a.attenzione() < 100; sitting++) {
			a = a.passa(100, false, now + 100L * sitting, 1);
		}
		for (Sguardo a = s; a.attenzione() < 100; walking++) {
			a = a.passa(100, true, now + 100L * walking, 1);
		}
		assertEquals(40, sitting);
		assertEquals(15, walking, "sooner on foot");
		// a pause that is one: the count begins again
		Sguardo rest = s.passa(100, false, now + 600, 1).guarda("notizie", 100, now + 700, 1);
		assertEquals(100, rest.fila());
		Sguardo blink = s.guarda("notizie", 100, now + 300, 1);
		assertEquals(s.fila() + 100, blink.fila(), "half a minute is not a pause");
	}

	@Test
	void anHourInThePocket() {
		Sguardo s = Sguardo.NIENTE.guarda("gruppi", 100, 1_000, 1).posa(1_000);
		assertTrue(s.posato() == 1_000 + Sguardo.UN_ORA);
		assertEquals(0, s.guarda("gruppi", 20, 1_400, 1).posato(), "one has looked");
		assertEquals(s.posato(), s.guarda("messaggi", 20, 1_400, 1).posato(), "to answer somebody is another thing");
		Sguardo done = s;
		long now = 1_000;
		while (done.riuscite() == 0) {
			done = done.passa(100, false, now += 100, 1);
			assertTrue(now <= 1_000 + Sguardo.UN_ORA);
		}
		assertEquals(100, done.attenzione());
		assertEquals(0, done.posato());
		assertEquals(1, done.passa(100, false, now + 100, 1).riuscite(), "once");
	}

	@Test
	void theDaysGoBy() {
		Sguardo s = Sguardo.NIENTE;
		for (long day = 1; day <= 12; day++) {
			s = s.guarda("notizie", (int) day * 10, day * 24_000, day);
			assertEquals(day * 10, s.oggi());
			assertTrue(s.settimana().size() <= Sguardo.GIORNI - 1);
		}
		assertEquals(List.of(110, 100, 90, 80, 70, 60), s.settimana());
		assertEquals(List.of(0, 0, 120, 110, 100, 90), s.giorno(15).settimana(), "the days on which one has not looked at it are days too");
		assertSame(s, s.guarda("notizie", 0, 0, 12));
		assertEquals(s, Sguardo.CODEC.parse(JsonOps.INSTANCE, Sguardo.CODEC.encodeStart(JsonOps.INSTANCE, s).getOrThrow()).getOrThrow());
	}

	/** The apps it knows by name are those there are. */
	@Test
	void theAppsHaveANameHere() throws Exception {
		Set<String> ids = new HashSet<>();
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			for (Path p : all.filter(x -> x.toString().endsWith(".java") && x.toString().contains("client")).toList()) {
				String text = Files.readString(p);
				if (text.contains("PhoneApps.App")) {
					var m = Pattern.compile("String id\\(\\) \\{\\s*return \"([a-z_]+)\"").matcher(text);
					while (m.find()) {
						ids.add(m.group(1));
					}
				}
				var m = Pattern.compile("new (?:it\\.trapanimafia\\.realestate\\.client\\.)?PaginaApp\\(\"([a-z_]+)\"").matcher(text);
				while (m.find()) {
					ids.add(m.group(1));
				}
			}
		}
		assertTrue(ids.size() > 25, "" + ids);
		String other = PagineScritte.testo(PaginaTempo.nome("qualcosa"));
		for (String id : ids) {
			assertTrue(!PagineScritte.testo(PaginaTempo.nome(id)).equals(other), id + " has no name in the app of the time");
		}
		assertTrue(ids.containsAll(Sguardo.SVAGO), "" + Sguardo.SVAGO);
	}

	// ------------------------------------------------------------------ twenty euros

	@Test
	void everyWayEndsAtTheSameTable() {
		int ways = 0, friends = 0;
		long longest = 0;
		for (int w = 0; w < 4_096; w++) { // three answers, or nobody there, at each of the six
			Fortuna f = Fortuna.NIENTE.visto(4);
			assertFalse(f.puoCominciare(4 + Fortuna.PRIMA - 1));
			assertTrue(f.puoCominciare(4 + Fortuna.PRIMA));
			f = f.comincia("x", "Nino", 24);
			List<Passo> seen = new ArrayList<>();
			int k = w;
			while (f.aperto()) {
				seen.add(f.passo());
				long day = f.giorno();
				assertTrue(f.ora(day, f.passo().da()) && !f.ora(day, f.passo().a()));
				if (f.passo() == Passo.SPORTELLO) {
					assertEquals(day, Procedimento.feriale(day), "the door is open");
				} else if (f.passo() == Passo.RESTO) {
					assertEquals(6, CityCalendar.weekday(day), "a Sunday");
				}
				f = f.detto();
				int answer = k % 4;
				k /= 4;
				if (answer == 3) {
					assertSame(f, f.passa(day + Fortuna.ASPETTA));
					f = f.passa(day + Fortuna.ASPETTA + 1);
				} else {
					f = f.risponde(answer, day);
				}
			}
			assertEquals(List.of(Passo.VENTI, Passo.SCONTRINI, Passo.VETRINA, Passo.SPORTELLO, Passo.CARTE, Passo.RESTO), seen);
			assertSame(f, f.risponde(0, 200));
			longest = Math.max(longest, f.giorno() - 24);
			ways++;
			friends += f.amico() ? 1 : 0;
			assertEquals(f, Fortuna.CODEC.parse(JsonOps.INSTANCE, Fortuna.CODEC.encodeStart(JsonOps.INSTANCE, f).getOrThrow()).getOrThrow());
		}
		System.out.printf("venti euro: %d strade, %d da amico, al massimo %d giorni%n", ways, friends, longest);
		assertTrue(friends > 50 && friends < ways / 3 && longest < 60, friends + " " + longest);
		for (Passo p : Passo.values()) {
			if (p != Passo.NIENTE && p != Passo.FINITO) {
				Set<Character> all = new HashSet<>();
				for (int a = 0; a < 3; a++) {
					all.add(Fortuna.che(p, a));
				}
				assertTrue(all.contains('v') && all.size() >= 2, p + ": one may always stay");
			}
		}
	}

	/** There is nothing one can bet on in the whole mod: no such thing, no such word on a button, no prize in money that comes by chance. */
	@Test
	void nothingToBetOn() throws Exception {
		Pattern things = Pattern.compile("slot_?machine|gratta_?e|scommess|roulette|jackpot|casino|videopoker|lotteria|totocalcio|superenalotto|bingo", Pattern.CASE_INSENSITIVE);
		try (Stream<Path> features = Files.list(Path.of("src/features"))) {
			for (Path f : features.toList()) {
				Path it = f.resolve("main/lang/it_it.json");
				if (Files.exists(it)) {
					for (var e : JsonParser.parseString(Files.readString(it)).getAsJsonObject().entrySet()) {
						if (e.getKey().startsWith("item.") || e.getKey().startsWith("block.")) {
							assertFalse(things.matcher(e.getKey() + " " + e.getValue().getAsString()).find(), e.getKey());
						}
						assertTrue(!e.getKey().contains(".ledger.") || !things.matcher(e.getValue().getAsString()).find(), e.getKey() + ": no money comes by chance");
					}
				}
			}
		}
		for (String l : new String[] {"it_it", "en_us", "scn_it"}) { // in the story nobody says how much is won, nor how it is done
			for (var e : JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/" + l + ".json"))).getAsJsonObject().entrySet()) {
				if (e.getKey().startsWith(Venti.T)) {
					assertFalse(Pattern.compile("vint[oa] [0-9]|won [0-9]|jackpot|bonus|combinazion|puntat|\\bbet [0-9]", Pattern.CASE_INSENSITIVE).matcher(e.getValue().getAsString()).find(), e.getKey() + ": " + e.getValue());
				}
			}
		}
	}

	// ------------------------------------------------------------------ the words

	private static void scritto(String key) {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			assertNotEquals(key, ModLang.text(language, key), key + " in " + language);
		}
	}

	@Test
	void whatIsSaidIsWritten() throws Exception {
		List<String> all = new ArrayList<>();
		for (int k = 0; k < 3; k++) {
			all.addAll(List.of(Tempo.T + "avviso." + k, Tempo.T + "riuscita." + k));
		}
		all.addAll(List.of(Tempo.T + "posato", Tempo.T + "rotto", Tempo.T + "basta", "trapani_mafia.phone.app.tempo", Venti.T + "casa", Venti.T + "mancata"));
		for (Passo p : Passo.values()) {
			if (p != Passo.NIENTE && p != Passo.FINITO) {
				all.add(Venti.T + "sms." + p.id());
				if (!p.telefono()) {
					all.addAll(List.of(Venti.T + "agenda." + p.id(), Venti.T + "opzione." + p.id(), Venti.T + "dice." + p.id()));
				}
			}
		}
		all.forEach(TempoTest::scritto);
		Map<String, Pagina> pages = new LinkedHashMap<>();
		Sguardo s = Sguardo.NIENTE;
		int[] days = {900, 2_400, 0, 3_600, 1_500, 4_400};
		for (int d = 0; d < days.length; d++) {
			s = s.guarda("notizie", days[d], 24_000L * d, d + 1);
		}
		pages.put("niente", PaginaTempo.di(Sguardo.NIENTE.giorno(3), 0, 0));
		pages.put("bene", PaginaTempo.di(s.giorno(7).passa(3_000, true, 150_000, 7).guarda("mappa", 500, 151_000, 7).guarda("messaggi", 300, 152_000, 7), 152_000, 1));
		pages.put("fila", PaginaTempo.di(s.giorno(7).passa(9_000, true, 150_000, 7).guarda("mappa", 200, 151_000, 7).guarda("tele_drepano", 3_200, 160_000, 7).guarda("immobiliare", 260, 160_260, 7), 160_300, 2));
		pages.put("poca", PaginaTempo.di(s.giorno(7).passa(9_000, true, 150_000, 7).guarda("tele_drepano", 4_300, 160_000, 7), 160_300, 3));
		pages.put("tasca", PaginaTempo.di(s.giorno(7).posa(160_000), 160_400, 4));
		for (int k = 0; k < 6; k++) {
			pages.put("invece" + k, PaginaTempo.di(s, 1, k));
		}
		PagineScritte.scrive("tempo", pages);
		Map<String, Pagina> story = new LinkedHashMap<>();
		for (Passo p : Passo.values()) {
			if (p != Passo.NIENTE && p != Passo.FINITO) {
				story.put(p.id(), PaginaFortuna.di(p, "Nino"));
				for (int a = 0; a < 3; a++) {
					story.put(p.id() + a, PaginaFortuna.dopo(p, a, "Nino", a == 0));
				}
			}
		}
		PagineScritte.scrive("fortuna", story);
	}
}
