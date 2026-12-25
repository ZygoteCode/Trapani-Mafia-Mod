package it.trapanimafia.provincia.podere;

import com.google.gson.Gson;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.shop.ShopCatalog;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** One's own cellar and one's own pantry (phase 25 [IT-20, IT-24, IT-25]): what the care of a wine is worth, when it turns, how it ages; what is made of what one has picked, and how long it keeps. */
class CantinaTest {
	private static Botte vino(Varieta v, int late, boolean care, boolean strong, int racked) {
		Botte b = Botte.nuova(v, 85, 21.5, late, 50);
		for (long d = 51; d <= 50 + racked; d++) {
			if (care) {
				b.cura(d - 1);
			}
			b.avanza(d);
		}
		b.travasa(50 + racked, strong);
		for (long d = 51 + racked; d < 51 + racked + 10; d++) {
			b.avanza(d);
		}
		return b;
	}

	@Test
	void theWine() {
		double cared = 0, left = 0, late = 0, fresh = 0;
		for (Varieta v : Varieta.values()) {
			if (v.coltura != Coltura.VITE) {
				continue;
			}
			Botte a = vino(v, 2, true, false, 5), b = vino(v, 2, false, false, 7);
			assertEquals(Botte.PRONTO, a.fase, v.id());
			assertTrue(a.vino(70));
			cared += a.qualita;
			left += b.qualita;
			// grapes picked at the end are for the wine that ages, those picked at the beginning for the other
			late += vino(v, 5, true, true, 5).qualita - vino(v, 0, true, true, 5).qualita;
			fresh += vino(v, 2, true, false, 5).qualita - vino(v, 5, true, false, 5).qualita;
			assertEquals(v.nera ? "trapani_mafia:vino_rosso" : "trapani_mafia:vino_bianco", a.oggetto());
		}
		System.out.printf("  vino: curato %.0f, lasciato a se' %.0f%n", cared / 5, left / 5);
		assertTrue(cared > left + 60 && late > 20 && fresh > 10);
		// nobody racks it: vinegar
		Botte forgotten = Botte.nuova(Varieta.GRILLO, 85, 21, 2, 50);
		for (long d = 51; d < 70; d++) {
			forgotten.avanza(d);
		}
		assertEquals(Botte.ACETO, forgotten.fase);
		assertFalse(forgotten.vino(70) || forgotten.travasa(70, false));
		Botte early = Botte.nuova(Varieta.GRILLO, 85, 21, 2, 50);
		assertFalse(early.travasa(51, false), "too early");
		assertTrue(early.cura(51));
		assertFalse(early.cura(51), "once a day");
	}

	/** The years in the barrel: the names go up, and so does the price; the name of the zone only where the zone is. */
	@Test
	void theYears() {
		Botte b = vino(Varieta.GRILLO, 5, true, true, 5);
		Set<String> names = new HashSet<>();
		long before = 0;
		for (int y = 1; y <= 7; y++) {
			long day = 55 + 28L * y;
			while (b.anni(day) < y) {
				day++;
			}
			for (int k = 0; k < 28; k++) {
				b.avanza(day - k);
			}
			names.add(b.nome(day));
			long now = b.bottiglia(day);
			assertTrue(now > before, "year " + y);
			before = now;
		}
		assertEquals(Set.of("fine", "superiore", "riserva", "vergine"), names);
		b.qualita = 90;
		assertTrue(b.assaggia(400, "marsala") && b.denominazione);
		assertFalse(b.assaggia(401, "marsala"), "they taste it once");
		Botte far = vino(Varieta.GRILLO, 5, true, true, 5);
		far.qualita = 90;
		assertTrue(far.assaggia(400, "alcamo"));
		assertFalse(far.denominazione, "not of that zone");
	}

	/** What a barrel leaves against the same grapes taken to the winery: more, but not a fortune. */
	@Test
	void theAccounts() {
		int kilos = Tabella.intero("cantina.chili");
		long grapes = Math.round(kilos * it.trapanimafia.provincia.Filiera.di("vino").quota(50));
		Botte good = vino(Varieta.NERO_DAVOLA, 2, true, false, 5), bad = vino(Varieta.CATARRATTO, 5, false, false, 11), old = vino(Varieta.GRILLO, 5, true, true, 5);
		long a = PaginaCantina.ricavo(good, 70), b = PaginaCantina.ricavo(bad, 70), c = PaginaCantina.ricavo(old, 55 + 28 * 3);
		System.out.println("  una botte: uva " + grapes / 100 + " euro, vino buono " + a / 100 + ", vino trascurato " + b / 100 + ", liquoroso di tre anni " + c / 100);
		assertTrue(a > grapes * 2 && a < grapes * 7);
		assertTrue(b > 0 && b < a);
		assertTrue(c > a);
	}

	@Test
	void theCellarOnTheFarm() throws java.io.IOException {
		Podere o = Podere.nuovo("x", "Pina", Particella.di("alcamo/0"), Podere.PROPRIETA, 45);
		o.cantina = new Cantina();
		o.cantina.posti = 3;
		o.cassette = 700;
		o.colte = 46;
		assertEquals(2, o.cantina.pigia(o, 46));
		assertTrue(o.cassette < 100);
		o.fino(51);
		assertEquals(5, 51 - o.cantina.botti.getFirst().dal);
		Podere back = new Gson().fromJson(new Gson().toJson(o), Podere.class);
		assertEquals(2, back.cantina.botti.size());
		Map<String, Pagina> out = new LinkedHashMap<>();
		Podere none = Podere.nuovo("x", "Pina", Particella.di("alcamo/0"), Podere.PROPRIETA, 45);
		out.put("niente", PaginaCantina.di(none, 45));
		out.put("fermenta", PaginaCantina.di(o, 51));
		o.cantina.botti.get(0).travasa(51, true);
		o.cantina.botti.get(1).travasa(51, false);
		o.fino(90);
		o.cantina.botti.get(1).assaggia(90, "alcamo");
		out.put("pronta", PaginaCantina.di(o, 90));
		Botte sour = Botte.nuova(Varieta.INZOLIA, 40, 18, 0, 60);
		sour.fase = Botte.ACETO;
		o.cantina.botti.add(sour);
		out.put("aceto", PaginaCantina.di(o, 90));
		out.values().forEach(CantinaTest::prova);
		PagineScritte.scrive("cantina", out);
	}

	/** Every chain can be made at some time of the year of things that exist, and gives something that somebody sells or keeps. */
	@Test
	void theChains() {
		assertTrue(Catena.tutte().size() >= 7);
		for (Catena c : Catena.tutte()) {
			boolean ever = false;
			for (long d = 28; d < 56; d++) {
				ever |= c.tempo(Tempo.mese(d));
			}
			assertTrue(ever, c.id());
			assertEquals(1, c.volte(i -> c.da().get(i)), c.id());
			assertEquals(0, c.volte(i -> c.da().get(i) - 1), c.id());
			long in = c.da().entrySet().stream().mapToLong(e -> ShopCatalog.valore(e.getKey()) * e.getValue()).sum(), get = c.a().entrySet().stream().mapToLong(e -> ShopCatalog.valore(e.getKey()) * e.getValue()).sum();
			System.out.println("  " + c.id() + ": entra roba per " + in + " centesimi, esce per " + get);
			assertTrue(get > 0 && get < in * 9 + 500, c.id());
			c.a().keySet().forEach(i -> assertTrue(i.startsWith("trapani_mafia:"), i));
		}
		assertNotNull(Catena.di("torrone"));
		assertFalse(Catena.di("torrone").tempo(8), "not in August");
	}

	@Test
	void thePantry() throws java.io.IOException {
		Scaffale s = new Scaffale();
		assertEquals("dispensa_casa_0", s.pezzo());
		for (int k = 0; k < Scaffale.posti(); k++) {
			assertTrue(s.mette(k % 2 == 0 ? "trapani_mafia:salsa_pomodoro" : "trapani_mafia:fichi_secchi", 40 + k % 3));
		}
		assertFalse(s.mette("trapani_mafia:salsa_pomodoro", 41), "it is full");
		assertEquals("dispensa_casa_3", s.pezzo());
		assertFalse(new Scaffale().mette("minecraft:stone", 40), "not everything goes in a pantry");
		assertTrue(s.prende("trapani_mafia:salsa_pomodoro", 45));
		assertEquals(Scaffale.posti() - 1, s.vasi.size());
		int gone = s.pulisce(40 + 30); // the dried figs do not last the winter
		assertEquals(Scaffale.posti() / 2, gone);
		assertFalse(s.prende("trapani_mafia:fichi_secchi", 70));
		s.comincia(Catena.di("capperi"), 2, 70);
		assertTrue(s.pronte(72).isEmpty());
		assertEquals("capperi", s.pronte(70 + Catena.di("capperi").giorni()).getFirst()[0]);
		assertTrue(s.attesa.isEmpty());
		Map<String, Pagina> out = new LinkedHashMap<>();
		s.comincia(Catena.di("fichi_secchi"), 1, 70);
		Map<String, Integer> bag = Map.of("trapani_mafia:arance", 12, "minecraft:sugar", 6, "trapani_mafia:mandorle_guscio", 9, "trapani_mafia:ficodindia_spine", 4, "trapani_mafia:mandorle", 8, "minecraft:honey_bottle", 1);
		out.put("piena", PaginaDispensa.di(s, i -> bag.getOrDefault(i, 0), t -> false, 3, 70));
		out.put("vuota", PaginaDispensa.di(new Scaffale(), i -> 0, t -> true, 0, 40));
		for (long d = 28; d < 56; d++) {
			prova(PaginaDispensa.di(s, i -> 20, t -> true, 3, d));
		}
		out.values().forEach(CantinaTest::prova);
		PagineScritte.scrive("dispensa_casa", out);
		for (String kept : Tabella.ramo("dispensa.durata").keySet()) {
			assertTrue(ShopCatalog.valore("trapani_mafia:" + kept) >= 0);
			assertTrue(List.of("provincia", "food").stream().anyMatch(f -> CantinaTest.class.getResource("/assets/trapani_mafia/items/" + kept + ".json") != null), kept);
		}
	}

	/** One's own mill, its sheet (phase 25 [IT-43]); and how good its oil is held to be. */
	@Test
	void theMill() throws java.io.IOException {
		Podere o = Podere.nuovo("x", "Pina", Particella.di("erice/0"), Podere.PROPRIETA, 45);
		assertEquals(Coltura.OLIVO, o.coltura());
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("vuoto", Frantoi.di(o, 1, 50));
		o.frantoio = new Frantoio();
		out.put("poche", Frantoi.di(o, 1, 50));
		o.cassette = 620;
		o.frantoio.pulizia = 52;
		out.put("pronto", Frantoi.di(o, 1.08, 50));
		assertTrue(Frantoio.voto(15.4, 100, true) > Frantoio.voto(15.4, 100, false) && Frantoio.voto(15.4, 100, true) > Frantoio.voto(15.4, 40, true));
		out.values().forEach(CantinaTest::prova);
		PagineScritte.scrive("frantoio", out);
	}

	private static void prova(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
			assertTrue(v.azione().length() <= 64, v.azione());
		});
	}
}
