package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.provincia.podere.Particella;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Rooms to let on a farm (phase 25 [IT-33]): the seasons, the table, the broom, the code, what they write in the book. */
class AgriturismoTest {
	private static final int LAVORI = Tabella.intero("agriturismo.lavori");

	/** A year of somebody who looks after it, or does not. @return the money of the year */
	private static long anno(Agriturismo a, long from, boolean cares, boolean own) {
		long sum = 0;
		for (long d = from; d < from + CityCalendar.CYCLE; d++) {
			if (cares) {
				while (a.pulizia < 80) {
					a.pulizia = Math.min(100, a.pulizia + 35);
				}
				if (a.colazione < 12) {
					a.mette("trapani_mafia:marmellata_arance", 4, own ? 4 : 0);
				}
				if (a.tavola < 14) {
					a.mette("trapani_mafia:olio_nuovo", 2, own ? 2 : 0);
				}
				a.ospiti.forEach(o -> o.salutati = true);
			}
			sum += a.fino(d, true).soldi();
		}
		return sum;
	}

	private static Agriturismo pronto(String farm, int rooms) {
		Agriturismo a = Agriturismo.nuovo("x", farm, 0);
		a.camere = rooms;
		a.codice = 0;
		return a;
	}

	@Test
	void whoLooksAfterItIsKnown() {
		long good = 0, bad = 0;
		double high = 0, low = 0;
		int n = 0;
		for (String farm : List.of("alcamo/0", "marsala/0", "salemi/1", "vita/0", "erice/0", "partanna/1")) {
			Agriturismo a = pronto(farm, 3), b = pronto(farm, 3);
			anno(a, 28, true, true);
			anno(b, 28, false, false);
			good += anno(a, 56, true, true);
			bad += anno(b, 56, false, false);
			high += a.voto;
			low += b.voto;
			n++;
			assertTrue(a.libro.size() <= 5 && a.recensioni > 4, farm);
		}
		System.out.println("agriturismo, secondo anno, tre camere: curato " + good / n / 100 + " euro, voto " + high / n + "; lasciato a se' " + bad / n / 100 + " euro, voto " + low / n);
		assertTrue(high / n > 4 && low / n < 2.6);
		assertTrue(good > bad * 1.5);
		assertTrue(good / n > 150_000 && good / n < 900_000, "" + good / n);
	}

	@Test
	void theSeasonsTheCodeAndTheWorks() {
		Agriturismo a = Agriturismo.nuovo("x", "alcamo/0", 0);
		assertFalse(a.finita(LAVORI - 1));
		assertTrue(a.finita(LAVORI) && !a.aperto(LAVORI));
		assertEquals(0, a.fino(40, true).soldi(), "without the code nobody comes");
		a.codice = 41;
		assertFalse(a.codice(41));
		assertTrue(a.aperto(41 + Tabella.intero("agriturismo.codice_giorni")));
		// without an enterprise nobody new comes either
		assertEquals(0, a.fino(70, false).soldi());
		// August against January, over many farms
		int summer = 0, winter = 0;
		for (Particella p : Particella.tutte()) {
			if (p.numero() < 2) {
				Agriturismo b = pronto(p.id(), 3);
				for (long d = 28; d < 112; d++) {
					b.fino(d, true);
					int m = Tempo.mese(d);
					summer += m == 7 || m == 8 ? b.ospiti.size() : 0;
					winter += m == 1 || m == 2 ? b.ospiti.size() : 0;
				}
			}
		}
		System.out.println("camere piene: luglio e agosto " + summer + ", gennaio e febbraio " + winter);
		assertTrue(summer > winter * 4);
		// what one asks
		a.tariffa = 130;
		long dear = a.notte(15);
		a.tariffa = 75;
		assertTrue(dear > a.notte(15));
	}

	@Test
	void thePantryAndTheSupper() {
		Agriturismo a = pronto("salemi/1", 3);
		assertFalse(a.mette("trapani_mafia:coppola", 1, 1));
		assertTrue(a.mette("trapani_mafia:marmellata_limoni", 2, 2) && a.colazione == 16);
		assertTrue(a.mette("trapani_mafia:pomodori", 12, 0) && a.tavola == 12);
		assertEquals(16 * 100 / 28, a.proprio());
		a.mette("trapani_mafia:ricotta", 1, 1); // good for both: where there is less
		assertEquals(15, a.tavola);
		int suppers = 0;
		a.giorno = 27;
		for (long d = 28; d < 56; d++) {
			a.mette("trapani_mafia:olio_nuovo", 1, 1);
			for (String one : a.fino(d, true).fatti()) {
				if (one.startsWith("cena|")) {
					suppers++;
					assertEquals(5, CityCalendar.weekday(d));
					assertEquals(Integer.parseInt(one.substring(5)), a.cenaDi(d));
				}
			}
		}
		assertEquals(4, suppers);
		// the same days give the same guests, whoever looks and whenever
		Agriturismo b = pronto("vita/0", 2), c = pronto("vita/0", 2);
		b.giorno = 27;
		long x = 0;
		for (long d = 28; d <= 50; d++) {
			x += b.fino(d, true).soldi();
		}
		c.giorno = 27;
		assertEquals(x, c.fino(50, true).soldi());
		assertEquals(b.voto, c.voto);
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		var farm = PaginaTerre.nome(Particella.di("alcamo/0"));
		out.put("offerta", PaginaAgriturismo.offerta(farm, ""));
		out.put("manca", PaginaAgriturismo.offerta(farm, "impresa"));
		Agriturismo a = Agriturismo.nuovo("x", "alcamo/0", 0);
		out.put("lavori", PaginaAgriturismo.di(a, farm, true, List.of(), true, 2));
		a.camere = 3;
		a.codice = 0;
		anno(a, 28, true, true);
		long day = 72;
		a.fino(day, true);
		if (!a.ospiti.isEmpty()) {
			a.ospiti.getFirst().salutati = true;
		}
		out.put("aperto", PaginaAgriturismo.di(a, farm, true, List.of(new PaginaAgriturismo.Cosa("trapani_mafia:marmellata_arance", 3, 3, 24, true), new PaginaAgriturismo.Cosa("trapani_mafia:pecorino", 2, 0, 10, false)), true, day));
		Agriturismo b = pronto("vita/0", 3);
		anno(b, 28, false, false);
		out.put("trascurato", PaginaAgriturismo.di(b, PaginaTerre.nome(Particella.di("vita/0")), false, List.of(), false, 56));
		out.values().forEach(p -> assertTrue(p.voci().size() > 2 && p.voci().size() < Pagina.MASSIMO));
		PagineScritte.scrive("agriturismo", out);
	}
}
