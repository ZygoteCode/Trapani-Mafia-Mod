package it.trapanimafia.forze;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.forze.Tavolo.Esito;
import it.trapanimafia.forze.Ventomuto.Giorno;
import it.trapanimafia.forze.Ventomuto.Ore;
import it.trapanimafia.forze.Ventomuto.Regole;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Soste;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.Closures;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** «Ventomuto»: the three days, the road, those of the fields, the table, the money (phase 28 [FA-48]). */
class EsercitazioneTest {
	private static final long ANNO = 28 * 5;

	private static long giorno(Giorno g) {
		for (long d = ANNO; d < ANNO + 28; d++) {
			if (Ventomuto.giorno(d) == g) {
				return d;
			}
		}
		throw new AssertionError(g.name());
	}

	/** Three days in the autumn, one after the other, on none of those the town keeps for its dead; what is written says it has not been verified. */
	@Test
	void theDays() {
		Regole r = Ventomuto.regole();
		assertFalse(r.verificato());
		long a = giorno(Giorno.ARRIVO), b = giorno(Giorno.CAMPI), c = giorno(Giorno.GRANDE);
		assertTrue(a < b && b < c && c - a <= 4);
		assertEquals(6, CityCalendar.weekday(b), "on a Sunday those of the fields have the time");
		assertTrue(Orario.feriale(c) && !VoliMilitari.silenzio(c), "it is done on a working day");
		for (long d : new long[] {a, b, c}) {
			assertFalse(CityCalendar.solemn(d) || CityCalendar.quiet(d), "day " + d);
		}
		assertTrue(CityCalendar.cycleDay(c) < r.paga() && r.paga() < 28, "and it is paid some days after");
		int seen = 0;
		for (long d = ANNO; d < ANNO + 28; d++) {
			seen += Ventomuto.giorno(d) != Giorno.NESSUNO ? 1 : 0;
			for (double h = 0; h < 24; h += 0.25) {
				Ore shut = Ventomuto.strada(d, false);
				if (shut != null && shut.ora(h)) {
					assertTrue(h >= 7 && h < 20, "never while people sleep");
				}
				assertFalse(Ventomuto.protesta(d, h) && Ventomuto.tavolo(d, h), "first one shouts, then one talks");
				if (Ventomuto.aperto(d, h)) {
					assertEquals(Giorno.GRANDE, Ventomuto.giorno(d));
				}
				if (Ventomuto.tende(d, h)) {
					assertTrue(d >= a && d <= c);
				}
			}
		}
		assertEquals(3, seen);
		assertTrue(Ventomuto.strada(c, true).a() < Ventomuto.strada(c, false).a(), "what is agreed at the table is kept");
		assertNull(Ventomuto.strada(b, false));
	}

	/** What the newspaper says: before, on each of the days, when the money comes. */
	@Test
	void theNews() throws Exception {
		JsonObject it = JsonParser.parseString(Files.readString(Path.of("src/features/forze/main/lang/it_it.json"))).getAsJsonObject();
		int said = 0;
		for (long d = ANNO; d < ANNO + 28; d++) {
			String s = Esercitazione.notizia(d);
			if (s != null) {
				said++;
				String[] parts = s.split("\\|");
				assertTrue(it.has(parts[0]), parts[0]);
				assertEquals(parts.length > 1, it.get(parts[0]).getAsString().contains("%s"));
			}
		}
		assertEquals(5, said);
		assertEquals("4.600 €", Esercitazione.cifra(460_000));
		// everything somebody may say is written
		for (String who : List.of("campi", "strada", "bambino", "ospite", "caffe", "funzionaria", "capitano", "tende")) {
			for (int k = 0; k < 3; k++) {
				assertTrue(it.has(Esercitazione.K + "dice." + who + "." + k), who + " " + k);
			}
		}
		for (String k : List.of("grida.0", "grida.3", "prova.0", "prova.2", "contato.0", "contato.2", "sms.strada", "sms.grazie", "agenda.arrivo", "agenda.campi", "agenda.grande")) {
			assertTrue(it.has(Esercitazione.K + k), k);
		}
	}

	/** The piece of road that is shut is of the road it says, has the way to the training ground in it, and an end each side. */
	@Test
	void theRoad() {
		Set<Long> legs = Esercitazione.tratto();
		assertTrue(legs.size() >= 2 && legs.size() < 12, legs.size() + " legs");
		CityRepository.Loaded city = CityRepository.get();
		double long_ = 0;
		boolean gate = false;
		for (long key : legs) {
			int road = (int) (key >> 20), i = (int) (key & 0xFFFFF);
			assertEquals(Ventomuto.regole().via(), city.data().string(city.data().roads().get(road).name()));
			Polyline2 l = city.data().roads().get(road).line();
			long_ += Math.hypot(l.x(i + 1) - l.x(i), l.z(i + 1) - l.z(i)) / 10;
			gate |= Math.hypot(l.x(i) / 10.0 - 7460, l.z(i) / 10.0 - 5329) < 3;
			assertEquals(key, Closures.key(road, i));
		}
		assertTrue(gate, "the way to Terrequiete leaves from it");
		assertTrue(long_ > 150 && long_ < 400, long_ + " blocks");
		List<Residuato.Varco> ends = Esercitazione.varchi();
		assertEquals(2, ends.size());
		Residuato.Varco a = ends.get(0), b = ends.get(1);
		double dx = b.x() - a.x(), dz = b.z() - a.z();
		assertTrue(a.ux() * dx + a.uz() * dz < 0 && b.ux() * dx + b.uz() * dz > 0, "who stands there looks at who arrives");
	}

	/** At the table no side can have everything, more than one way is good, an honest count makes it easier, and it can be done in the tries there are. */
	@Test
	void theTable() {
		int[] good = new int[3];
		int cut = 0;
		for (int counted = 0; counted < 3; counted++) {
			for (int a = 0; a < 3; a++) {
				for (int b = 0; b < 3; b++) {
					for (int c = 0; c < 3; c++) {
						Esito e = Tavolo.esito(new int[] {a, b, c}, counted);
						assertTrue(e.campi() >= 0 && e.campi() <= 9 && e.reggimento() >= 0 && e.reggimento() <= 9);
						good[counted] += e.firmato() ? 1 : 0;
						cut += e.firmato() && Tavolo.corta(new int[] {a, b, c}) ? 1 : 0;
					}
				}
			}
			assertFalse(Tavolo.esito(new int[] {0, 0, 0}, counted).firmato(), "everything for the regiment");
			assertFalse(Tavolo.esito(new int[] {2, 2, 2}, counted).firmato(), "everything for the fields");
		}
		assertTrue(good[0] >= 2 && good[1] >= good[0] && good[2] < 14, good[0] + " " + good[1] + " " + good[2]);
		assertTrue(cut > 0);
		assertTrue(Tavolo.esito(new int[] {1, 1, 1}, 0).firmato(), "the reasonable one");
		assertEquals(0, Tavolo.somma(false, 2));
		assertEquals(1, Tavolo.somma(true, 1));
		assertEquals(2, Tavolo.somma(true, 2));
		long[] money = Ventomuto.regole().danni();
		assertTrue(money[0] < money[1] && money[1] < money[2]);
	}

	/** What one finds in the fields: the vehicles, the animals and the years, each of them at least once; one right answer each, never the same twice in a round. */
	@Test
	void theCount() {
		assertEquals(Conta.DOVE.length, Serie.DANNI.quante);
		Set<Integer> who = new HashSet<>();
		for (int k : QuesitiCampi.CHI) {
			who.add(k);
		}
		assertEquals(3, who.size());
		for (long seed = 0; seed < 50; seed++) {
			Set<String> seen = new HashSet<>();
			for (int n = 0; n < Serie.DANNI.quante; n++) {
				Quesiti.Domanda q = Quesiti.di(Serie.DANNI, seed, n);
				assertTrue(seen.add(q.testo().toString()));
				assertNotNull(q.disegno());
				assertEquals(2, q.vale()[0] + q.vale()[1] + q.vale()[2]);
			}
		}
	}

	/** Who and what is there: on the ground, off the carriageway, clear of one another; the tractors do not shut the gate. */
	@Test
	void whatStandsThere() {
		CityRepository.Loaded city = CityRepository.get();
		long day = giorno(Giorno.CAMPI);
		Set<Long> taken = new HashSet<>();
		int signs = 0;
		for (Esercitazione.Chi c : Esercitazione.chi(day, 10)) {
			assertTrue(taken.add((long) c.x() << 32 | c.z() & 0xFFFFFFFFL), c.key() + " where somebody else is");
			signs += c.mano() == it.trapanimafia.personaggi.Accessorio.CARTELLO_FAVE ? 1 : 0;
			if (c.key().startsWith("campi/")) {
				assertEquals(CityTerrain.standY(c.x(), c.z()), c.y(), 1e-6);
				CityLocator.StreetHit hit = CityLocator.nearestStreet(city, c.x() + 0.5, c.z() + 0.5, 30);
				assertTrue(hit == null || hit.distance() > 4.5, c.key() + " is " + (hit == null ? "" : hit.distance()) + " from the street");
				for (Soste.Sosta s : Esercitazione.mezzi(day)) {
					assertTrue(Math.hypot(s.x() - c.x() - 0.5, s.z() - c.z() - 0.5) > 3.2, c.key() + " is under a tractor");
				}
			}
		}
		assertEquals(2, signs);
		List<Soste.Sosta> tractors = Esercitazione.mezzi(day).stream().filter(s -> s.kind() == it.trapanimafia.vehicles.VehicleType.TRATTORE).toList();
		assertEquals(3, tractors.size());
		for (Soste.Sosta s : tractors) {
			assertTrue(Math.abs(Terrequiete.u(s.x(), s.z())) > 6, "the gate stays free");
		}
		Set<String> names = new HashSet<>();
		for (long d = ANNO; d < ANNO + 28; d++) {
			names.clear();
			for (SetUps.SetUp s : Esercitazione.cose(d)) {
				assertTrue(names.add(s.id()), s.id() + " twice");
				assertTrue(s.from() < s.to() && s.to() <= 24, s.id());
			}
			assertEquals(CityCalendar.cycleDay(d) >= Ventomuto.regole().arrivo() && CityCalendar.cycleDay(d) <= Ventomuto.regole().grande(), names.stream().anyMatch(n -> n.contains("campo/ventomuto")), "tents on day " + d);
		}
		assertTrue(Esercitazione.chi(giorno(Giorno.GRANDE), 10).stream().filter(c -> c.key().startsWith("ospite/")).count() >= 8);
		assertEquals(4, Esercitazione.chi(day, 17).stream().filter(c -> c.key().startsWith("tavolo/")).count());
	}

	@Test
	void theSheets() throws Exception {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("prima", PaginaTavolo.pagina(new int[] {0, 0, 0}, null, 0, 2));
		int[] bad = {0, 1, 0}, good = {1, 1, 1};
		pages.put("no", PaginaTavolo.pagina(bad, Tavolo.esito(bad, 2), 1, 2));
		pages.put("firmato", PaginaTavolo.pagina(good, Tavolo.esito(good, 2), 2, 2));
		pages.put("finito", PaginaTavolo.pagina(bad, Tavolo.esito(bad, 0), 3, 0));
		for (int k = 0; k < 6; k++) {
			for (long seed = 0; seed < 200; seed++) {
				if (Quesiti.pesca(QuesitiCampi.CHI.length, seed, 0) == k) {
					pages.put("danno" + k, PaginaConcorsi.quesito(Serie.DANNI, Quesiti.di(Serie.DANNI, seed, 0), 0));
					break;
				}
			}
		}
		assertEquals(10, pages.size());
		assertTrue(pages.get("prima").voci().stream().anyMatch(v -> "tavolo:propongo".equals(v.azione())));
		assertTrue(pages.get("firmato").voci().stream().noneMatch(v -> "tavolo:propongo".equals(v.azione())));
		PagineScritte.scrive("ventomuto", pages);
	}
}
