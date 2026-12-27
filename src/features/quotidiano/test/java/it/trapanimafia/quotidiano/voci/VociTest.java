package it.trapanimafia.quotidiano.voci;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.phone.Fatti;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is said and written in the town (phase 32): every line exists, nothing true is told of anybody, and the calendars behave. */
class VociTest {
	private static final int ANNI = 6;

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static String t(String key, Object... args) {
		return PagineScritte.testo(Component.translatable("trapani_mafia." + key, args));
	}

	@Test
	void theAlmanacIsRightAboutAsOftenAsOneThinks() {
		int right = 0, days = 0, rain = 0;
		Set<Integer> said = new HashSet<>(), told = new HashSet<>();
		for (long day = 30; day < 30 + 28L * ANNI; day++) {
			Lunario.Detto d = Lunario.di(day);
			assertTrue(d.mese(Tempo.mese(day)), "out of season on " + day);
			said.add(d.n());
			right += Lunario.avvera(d, day) ? 1 : 0;
			days++;
			rain += Lunario.di(day).cosa() == Lunario.Promette.PIOGGIA ? 1 : 0;
			for (long who = 0; who < 12; who++) {
				told.add(Lunario.diUno(day, who * 7_919).n());
			}
			assertTrue(Lunario.giuste(day, 7) <= 7);
		}
		assertTrue(right * 100 / days >= 45 && right * 100 / days <= 82, "right " + right + " days of " + days);
		assertTrue(said.size() >= 12, "the same ones all the time: " + said);
		assertEquals(Lunario.DETTI.size(), told.size(), "whoever asks around learns them all");
		assertTrue(rain * 5 < days * 2, "it does not only rain in it");
		assertTrue(Lunario.avvera(Lunario.DETTI.getFirst(), 77), "the first is always right");
		for (int k = 0; k < Lunario.DETTI.size(); k++) {
			assertEquals(k, Lunario.DETTI.get(k).n());
			assertNotEquals(t("lunario.detto." + k), t("lunario.vuol_dire." + k));
			t("lunario.dice." + k);
		}
	}

	@Test
	void aTaleGoesRoundNowAndThen() {
		int tales = 0, days = 28 * ANNI;
		Set<Integer> which = new HashSet<>();
		for (long day = 0; day < days; day++) {
			List<Chat.Filo> all = Chat.giorno(day);
			assertFalse(Chat.bufala(day) && Chat.bufala(day + 1), "two days running");
			assertEquals(Chat.bufala(day) ? 3 : 2, all.size());
			assertNotEquals(all.getFirst().quale(), all.getLast().quale(), "the same thread twice on " + day);
			for (Chat.Filo f : all) {
				for (int k = 0; k < f.ore().length; k++) {
					t("chat." + (f.bufala() ? "bufala." : "filo.") + f.quale() + "." + k);
					t("chat.nome." + Chat.chi(f, k));
				}
				if (f.bufala()) {
					tales++;
					which.add(f.quale());
					t("chat.bufala." + f.quale() + ".smentita");
				}
			}
			for (double hour : new double[] {7, 12.3, 16.6, 23}) {
				for (String said : new String[] {null, "si", "no"}) {
					Chat.pagina(day, hour, Chat.bufala(day) ? said : null, Chat.bufala(day - 1) ? said : null).voci().forEach(v -> PagineScritte.testo(v.testo()));
				}
			}
		}
		assertTrue(tales > days / 6 && tales < days / 2, tales + " tales in " + days + " days");
		assertEquals(Chat.BUFALE, which.size(), "every tale goes round sooner or later: " + which);
	}

	@Test
	void everybodyIsAJudge() {
		Stelle.Cosa wind = Stelle.COSE.getFirst();
		int before = Stelle.media(wind, List.of()), after = Stelle.media(wind, List.of(5, 5, 5, 5, 5, 5));
		assertTrue(after > before && before >= 10 && after <= 50);
		for (Stelle.Cosa c : Stelle.COSE) {
			for (int stars = 0; stars <= 5; stars++) {
				Stelle.una(c, List.of(new Stelle.Voto("me", c.id(), Math.max(1, stars), 1, 3, true)), "me", 12, stars == 0 ? null : new int[] {stars}).voci().forEach(v -> PagineScritte.testo(v.testo()));
			}
		}
		for (String kind : List.of("male", "cosi", "bene")) {
			for (int f = 0; f < Stelle.FRASI; f++) {
				t("stelle.frase." + kind + "." + f);
			}
			for (int f = 0; f < 3; f++) {
				t("stelle.risposta." + kind + "." + f);
			}
		}
	}

	@Test
	void everyMonthHasItsThings() throws Exception {
		Set<String> all = new HashSet<>();
		JsonObject shops = Dati.di("stagioni", "botteghe").getAsJsonObject();
		for (int m = 1; m <= 12; m++) {
			List<String> three = Stagioni.mese(m);
			assertEquals(3, three.size());
			for (String s : three) {
				assertTrue(all.add(s), s + " twice");
				t("stagioni.perche." + m + "." + s);
				PagineScritte.testo(Component.translatable("item.trapani_mafia." + s));
				PoiKind kind = PoiKind.valueOf(shops.getAsJsonObject(s).get("dove").getAsString());
				assertFalse(ShopCatalog.offers(kind).isEmpty(), "nobody opens a " + kind);
				try (var models = Files.list(Path.of("src/features"))) {
					assertTrue(models.anyMatch(f -> Files.exists(f.resolve("main/resources/assets/trapani_mafia/items/" + s + ".json"))), "no such thing: " + s);
				}
			}
			assertFalse(Stagioni.pagina(m, List.of(m + "/" + three.getFirst())).voci().isEmpty());
		}
		assertEquals(36, all.size());
		assertEquals(36, shops.size());
		int shelves = 0;
		for (long day = 0; day < 28; day++) { // on its day each is in some window, and only there
			for (String s : Stagioni.mese(Tempo.mese(day))) {
				int seen = 0;
				for (PoiKind kind : PoiKind.values()) {
					seen += (int) Stagioni.scaffale(kind, 1, day).stream().filter(o -> o.itemId().equals("trapani_mafia:" + s) && o.priceCents() > 0 && o.dailyStock() > 0).count();
				}
				assertEquals(1, seen, s + " on " + day);
				shelves++;
			}
		}
		assertEquals(84, shelves);
		assertTrue(Colazione.gelsi(PoiKind.BAR, 6) && !Colazione.gelsi(PoiKind.BAR, 12) && !Colazione.gelsi(PoiKind.BANK, 6));
		Colazione.VERSIONI.forEach(v -> t("granita.versione." + v, 1, 4));
	}

	@Test
	void theLineIsMendedInTheEnd() {
		Random r = new Random(7);
		UUID who = new UUID(3, 5);
		int longest = 0;
		for (int go = 0; go < 4_000; go++) { // whoever presses at random gets there too
			Linea.Chiamata c = new Linea.Chiamata();
			int n = 0;
			for (; c.voce != Linea.Voce.FATTO && n < 400; n++) {
				Linea.foglio(c, who).voci().forEach(v -> PagineScritte.testo(v.testo()));
				c.preme(r.nextInt(c.voce.tasti), Linea.giusto(who));
				t("linea." + c.detto, c.davanti);
			}
			assertTrue(n < 400, "for ever at " + c.voce);
			longest = Math.max(longest, n);
		}
		assertTrue(longest > 20, "too easy");
		Linea.Chiamata straight = new Linea.Chiamata();
		int n = 0;
		for (int key : new int[] {2, 0, 0, 0, 0, 0, 0}) {
			straight.preme(key, 1);
			n++;
		}
		assertEquals(Linea.Voce.CODICE, straight.voce, "after " + n);
		straight.preme(0, 1);
		assertEquals(Linea.Voce.INIZIO, straight.voce, "the wrong code");
		int broken = 0;
		for (int p = 0; p < 200; p++) {
			UUID id = new UUID(r.nextLong(), r.nextLong());
			Set<String> codes = Set.of(Linea.codice(id, 0), Linea.codice(id, 1), Linea.codice(id, 2));
			assertEquals(3, codes.size());
			long last = 0;
			for (long day = 1; day < 28 * ANNI; day++) {
				if (Linea.siGuasta(id, day, last)) {
					assertTrue(day - last >= 10);
					last = day + 1;
					broken++;
				}
			}
		}
		double year = broken / 200.0 / ANNI;
		assertTrue(year > 0.5 && year < 2.2, "times a year: " + year);
	}

	@Test
	void whoWatchesTheWorksGoesHomeInTheHeat() {
		int mornings = 0;
		for (long day = 0; day < 28L * ANNI; day++) {
			if (Curiosi.mattina(day, 10)) {
				mornings++;
				Tempo.Giorno w = Tempo.di(day);
				assertTrue(w.pioggia() < 2 && w.massima() < 33 && CityCalendar.weekday(day) < 6 && !Allerte.di(day).almeno(Allerte.Livello.GIALLA));
			}
			assertFalse(Curiosi.mattina(day, 13) || Curiosi.mattina(day, 8));
		}
		assertTrue(mornings > 28 * ANNI / 4, "never there: " + mornings);
		for (String g : List.of("sempre", "asfalto", "tubo", "cavo")) {
			for (int k = 0; k < Curiosi.BATTUTE; k++) {
				t("curiosi." + g + "." + k);
			}
		}
		for (int k = 0; k < Rassegna.COMMENTI; k++) {
			t("rassegna.commento." + k);
		}
	}

	@Test
	void aPostcardForSomeOfTheOld() {
		Random r = new Random(3);
		int with = 0, old = 3_000;
		for (int p = 0; p < old; p++) {
			UUID id = new UUID(r.nextLong(), r.nextLong());
			assertEquals(-1, Cartoline.carta(id, 40, 2));
			int card = Cartoline.carta(id, 78, 2);
			with += card >= 0 ? 1 : 0;
			for (long week = 0; week < 40; week++) { // the one who has left does not move house every week
				int again = Cartoline.carta(id, 78, week * 7 + 1);
				assertTrue(again < 0 || card < 0 || again == card);
			}
			assertEquals(-1, Cartoline.carta(id, 78, 5), "answered by the end of the week");
		}
		assertTrue(with > old / 20 && with < old / 6, with + " of " + old);
		for (int c = 0; c < Cartoline.CARTE; c++) {
			for (int how = -1; how < Cartoline.MODI; how++) {
				Cartoline.foglio(c, "Rosalia", how).voci().forEach(v -> PagineScritte.testo(v.testo()));
			}
		}
		for (int how = 0; how < Cartoline.MODI; how++) {
			t("cartoline.scritto." + how);
			t("cartoline.esito." + how + ".0");
			t("cartoline.esito." + how + ".1");
		}
	}

	@Test
	void thePaperIsWrittenByTheTown() throws Exception {
		List<Fatti.Fatto> register = List.of();
		for (int k = 0; k < 90; k++) {
			register = Fatti.con(register, new Fatti.Fatto("campo/" + k % 40, NewsDesk.Foglio.SPORT, "x|=" + k, k / 30, 9));
			assertTrue(register.size() <= Fatti.TANTI);
		}
		assertEquals(register.size(), register.stream().map(Fatti.Fatto::tema).distinct().count(), "the same thing told twice");
		assertEquals("x|=89", Fatti.di(register, NewsDesk.Foglio.SPORT, 2).getFirst(), "the newest first");
		assertTrue(Fatti.di(register, NewsDesk.Foglio.SPORT, 9).isEmpty(), "nothing old");
		assertTrue(Fatti.di(register, NewsDesk.Foglio.CRONACA, 2).isEmpty(), "each on its page");
		int towns = 0;
		Set<String> lines = new HashSet<>();
		for (long day = 0; day < 28L * 3; day++) {
			for (List<String> page : List.of(Gazzettino.cronaca(day), Gazzettino.sport(day), Gazzettino.tempo(day))) {
				assertTrue(page.size() <= NewsDesk.RIGHE, page.size() + " lines on " + day);
				for (String line : page) {
					if (!line.startsWith("@")) {
						lines.add(PagineScritte.testo(Voci.titolo(line)));
					}
				}
			}
			assertEquals(4, Gazzettino.tempo(day).stream().filter(l -> l.startsWith("@cielo|") && l.split("\\|").length == 6).count());
			towns += (int) Gazzettino.cronaca(day).stream().filter(l -> l.contains("paesi")).count();
		}
		assertTrue(towns > 28 * 3, "nothing ever happens in the towns: " + towns);
		assertTrue(lines.size() > 150, "always the same paper: " + lines.size());
		for (String game : List.of("basket", "tennis", "padel", "volley", "beach", "calcio", "judo", "bocce")) {
			PagineScritte.testo(Voci.titolo("trapani_mafia.gazzettino.partita.vinta|trapani_mafia.gazzetta.nome.lettore|trapani_mafia.sport.nome." + game + "|=11|=7|=Via Virgilio"));
		}
		Files.createDirectories(Path.of("build/pagine"));
		StringBuilder out = new StringBuilder();
		for (long day : new long[] {9, 20}) {
			for (List<String> page : List.of(Gazzettino.cronaca(day), Gazzettino.sport(day), Gazzettino.tempo(day))) {
				out.append("# ").append(day).append('\n');
				page.forEach(l -> out.append(l.startsWith("@") ? l : PagineScritte.testo(Voci.titolo(l))).append('\n'));
			}
		}
		Files.writeString(Path.of("build/pagine/gazzettino.txt"), out.toString());
	}

	@Test
	void whatOneReads() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("stelle", Stelle.elenco(List.of()));
		out.put("una", Stelle.una(Stelle.COSE.get(1), List.of(new Stelle.Voto("me", Stelle.COSE.get(1).id(), 2, 0, 3, true)), "me", 6, null));
		long day = 20;
		while (!Chat.bufala(day)) {
			day++;
		}
		out.put("chat", Chat.pagina(day, 21, "si", null));
		out.put("stagioni", Stagioni.pagina(8, List.of("8/fichi", "7/brioche", "7/scursunera", "7/pomodori_secchi", "3/fave")));
		Linea.Chiamata c = new Linea.Chiamata();
		out.put("linea", Linea.foglio(c, new UUID(3, 5)));
		c.preme(2, 1);
		c.preme(0, 1);
		out.put("attesa", Linea.foglio(c, new UUID(3, 5)));
		out.put("cartolina", Cartoline.foglio(4, "Rosalia", -1));
		out.put("cartolina2", Cartoline.foglio(2, "Vito", 2));
		PagineScritte.scrive("voci", out);
		assertEquals(8, out.size());
		assertTrue(JsonParser.parseString(Files.readString(Path.of("build/pagine/voci.json"))).isJsonObject());
	}
}
