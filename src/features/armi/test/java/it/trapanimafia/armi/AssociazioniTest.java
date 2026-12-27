package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.armi.Associazioni.Esito;
import it.trapanimafia.armi.Associazioni.Quale;
import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Who hunts and who counts (phase 29 [AR-42]): two associations, a table on Saturdays, nobody who wins. */
class AssociazioniTest {
	private static final long DAY = 28 * 12;

	@BeforeAll
	static void registries() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
	}

	private static JsonObject lang(String which) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/features/armi/main/lang/" + which + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** Every topic has both voices, a folder and three proposals, in three languages; only the one in the middle is signed by both, and each of the others is refused by the other side: neither wins. */
	@Test
	void nobodyWins() throws IOException {
		assertEquals(7, Associazioni.temi().size());
		assertEquals(Esito.FIRMA, Associazioni.esito(2));
		assertEquals(Esito.ZAMPA_NO, Associazioni.esito(0));
		assertEquals(Esito.ALBA_NO, Associazioni.esito(1));
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = lang(l);
			int alba = 0, zampa = 0;
			for (String topic : Associazioni.temi()) {
				for (String end : List.of("titolo", "alba.0", "alba.1", "zampa.0", "zampa.1", "fascicolo", "proposta.0", "proposta.1", "proposta.2", "firma")) {
					assertTrue(words.has(Associazioni.T + topic + "." + end), l + " " + topic + "." + end);
				}
				alba += words.get(Associazioni.T + topic + ".alba.0").getAsString().length() + words.get(Associazioni.T + topic + ".alba.1").getAsString().length();
				zampa += words.get(Associazioni.T + topic + ".zampa.0").getAsString().length() + words.get(Associazioni.T + topic + ".zampa.1").getAsString().length();
				String page = words.get("trapani_mafia.news.special.a_confronto_caccia." + topic).getAsString();
				assertTrue(page.length() > 80, "a page of the paper for " + topic);
			}
			assertTrue(alba * 10 > zampa * 7 && zampa * 10 > alba * 7, l + ": as many words to the one as to the other, " + alba + " and " + zampa);
			// the institute that gives its opinion on the calendar is a real one: it is named, and nobody puts words in its mouth
			words.entrySet().stream().filter(e -> e.getValue().getAsString().contains("ISPRA")).forEach(e -> assertFalse(e.getValue().getAsString().matches("(?s).*ISPRA[^.]*[«\"“].*"), l + " " + e.getKey()));
		}
		Set<String> orders = new HashSet<>();
		for (long d = 0; d < 28 * 10; d++) {
			int[] order = Associazioni.ordine(d);
			assertEquals(Set.of(0, 1, 2), Set.of(order[0], order[1], order[2]));
			orders.add(order[0] + "" + order[1] + order[2]);
		}
		assertEquals(6, orders.size());
	}

	/** The table is there on Saturdays that are no feast; the paper has the two voices on the Sunday after; when a court has stopped the calendar one speaks of that. */
	@Test
	void theSaturdays() {
		int tables = 0, stopped = 0;
		Set<String> seen = new HashSet<>();
		for (long d = 0; d < 28 * 12; d++) {
			boolean table = Associazioni.tavolo(d);
			tables += table ? 1 : 0;
			assertTrue(!table || CityCalendar.weekday(d) == 5 && !CityCalendar.holiday(d) && !Ricordi.chiuso(d), "day " + d);
			assertEquals(table, Associazioni.notizia(d + 1) != null);
			assertFalse(Associazioni.tavolo(d, 16) || Associazioni.tavolo(d, 19));
			assertEquals(table, Associazioni.tavolo(d, 18));
			if (table) {
				seen.add(Associazioni.tema(d));
				boolean last = Associazioni.tema(d).equals("sospensione");
				stopped += last ? 1 : 0;
				long[] stop = Sospensione.di(Math.floorDiv(d, 28L));
				assertTrue(!last || stop != null && d >= stop[0] && d < stop[0] + 7);
			}
			double[] hours = Associazioni.ore(d);
			assertTrue(hours == null ? !Associazioni.sede(d, 17) && !Associazioni.sede(d, 10) : Associazioni.sede(d, hours[0]) && !Associazioni.sede(d, hours[1]));
		}
		assertTrue(tables >= 24, tables + " tables in twelve years");
		assertTrue(seen.size() >= 6 && stopped >= 1, seen + ", " + stopped + " of them on the stopped calendar");
		assertTrue(Associazioni.tavolo(Associazioni.prossimo(DAY)) && Associazioni.prossimo(DAY) >= DAY);
	}

	/** The rabbits go free when nobody hunts, on days that are no day one remembers, each year somewhere else; the crates stand apart. */
	@Test
	void theCrates() {
		Set<String> places = new HashSet<>();
		for (long d = 0; d < 28 * 12; d++) {
			if (!Associazioni.rilascio(d)) {
				assertTrue(Rilascio.cose(d).isEmpty());
				continue;
			}
			assertFalse(Calendario.giornata(d, false).si(), "nobody hunts on day " + d);
			assertFalse(Ricordi.chiuso(d));
			places.add(Associazioni.dove(d).id());
			List<SetUps.SetUp> crates = Rilascio.cose(d);
			assertEquals(4, crates.size());
			assertEquals(4, crates.stream().map(s -> s.x() + "," + s.z()).distinct().count());
			for (SetUps.SetUp s : crates) {
				assertFalse(s.blocks().get().isEmpty());
			}
		}
		assertTrue(places.size() >= 3, "" + places);
		assertTrue(Associazioni.rilascio(Associazioni.prossimoRilascio(DAY)));
	}

	/** One belongs to the one, to the other or to neither; what one has done stays done; the fee runs out. */
	@Test
	void ofTheOneOrOfTheOther() {
		Socio s = Socio.NESSUNO;
		assertFalse(s.di(Quale.ALBA, DAY) || s.di(Quale.ZAMPA, DAY));
		s = s.iscrive(Quale.ALBA, DAY + 28).rilascia().risponde(DAY, true).risponde(DAY + 7, false);
		assertTrue(s.di(Quale.ALBA, DAY + 27) && !s.di(Quale.ALBA, DAY + 28) && !s.di(Quale.ZAMPA, DAY));
		s = s.iscrive(Quale.ZAMPA, DAY + 40).esce(DAY + 9).conta(5).esce(DAY + 10).conta(3).siede(DAY + 12, true).siede(DAY + 19, false);
		assertTrue(s.di(Quale.ZAMPA, DAY + 20) && !s.di(Quale.ALBA, DAY + 20), "never of both");
		assertTrue(s.rilasci() == 1 && s.serate() == 1 && s.censimenti() == 2 && s.specie() == 5 && s.accordi() == 1 && s.tavolo() == DAY + 19 && s.giro() == DAY + 10);
		assertTrue(s.lascia().di().isEmpty() && s.lascia().censimenti() == 2);
		for (long c = 0; c < 20; c++) {
			assertTrue(Math.abs(Associazioni.soci(Quale.ALBA, c * 28) - Associazioni.soci(Quale.ZAMPA, c * 28)) < 60);
		}
		for (long seed = 0; seed < 50; seed++) {
			List<Domanda> five = Sedi.domande(seed);
			assertEquals(5, five.size());
			assertEquals(5, five.stream().map(Domanda::id).distinct().count());
		}
	}

	/** Three stops, far enough one from the other. */
	@Test
	void theStops() {
		List<int[]> stops = new ArrayList<>();
		assertTrue(Censimento.lontano(stops, 10, 10, 60));
		stops.add(new int[] {10, 10});
		assertFalse(Censimento.lontano(stops, 40, 10, 60));
		assertEquals(30, Censimento.manca(stops, 40, 10, 60), 1e-9);
		assertTrue(Censimento.lontano(stops, 75, 10, 60));
		stops.add(new int[] {75, 10});
		assertFalse(Censimento.lontano(stops, 20, 20, 60), "nor back to the first");
		assertTrue(Censimento.aperto(new Zone.Dove(Zone.Che.RISERVA, "x", null)), "one may count in a reserve too");
		assertFalse(Censimento.aperto(new Zone.Dove(Zone.Che.ABITATO, "x", null)));
	}

	/** Both offices are there with the module on, on ground floors of their own; the table stands before the gate of the town hall, in the open, on level ground, everybody on their own feet. */
	@Test
	void whereTheyAre() {
		CityRepository.Loaded city = CityRepository.at(250, 40);
		Set<String> doors = new HashSet<>();
		for (Quale q : Quale.values()) {
			OurPlaces.Place at = Sedi.luogo(q);
			assertNotNull(at, q.nome());
			assertTrue(doors.add(at.doorX() + "," + at.doorZ()));
			assertNotNull(Sedi.accanto(at, q.zona()[0], q.zona()[1]));
			assertTrue(Math.hypot(at.doorX() - q.zona()[0], at.doorZ() - q.zona()[1]) < 125);
		}
		int[] gate = Tavolo.soglia();
		assertNotNull(gate);
		assertTrue(gate[1] > -85, "on the square, not in the yard: " + gate[0] + "," + gate[1]);
		Set<String> feet = new HashSet<>();
		double level = CityTerrain.standY(Tavolo.punto(0, 9)[0], Tavolo.punto(0, 9)[1]);
		for (Tavolo.Posto o : Tavolo.gente()) {
			int[] at = Tavolo.punto(o.u(), o.v());
			assertTrue(feet.add(at[0] + "," + at[1]), o.parte());
			assertFalse(CityTerrain.built(city.data(), city.index(), at[0], at[1]), o.parte() + " in a wall at " + at[0] + "," + at[1]);
			assertTrue(Math.abs(CityTerrain.standY(at[0], at[1]) - level) <= 1.01, o.parte());
		}
		for (SetUps.SetUp s : Tavolo.cose()) {
			assertFalse(CityTerrain.built(city.data(), city.index(), s.x(), s.z()), s.id());
			assertTrue(s.id().contains("sedia") || feet.add(s.x() + "," + s.z()), s.id() + " where somebody stands");
			assertFalse(s.blocks().get().isEmpty());
		}
	}

	@Test
	void theSheets() throws IOException {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		Socio alba = Socio.NESSUNO.iscrive(Quale.ALBA, DAY + 20).rilascia().risponde(DAY - 7, true), zampa = Socio.NESSUNO.iscrive(Quale.ZAMPA, DAY + 14).conta(6).conta(4);
		pages.put("alba", PaginaSedi.sede(Quale.ALBA, alba, 0, DAY, 17, false, false));
		pages.put("zampa", PaginaSedi.sede(Quale.ZAMPA, zampa, 3, DAY, 10, false, true));
		pages.put("altra", PaginaSedi.sede(Quale.ZAMPA, alba, 0, DAY, 17, false, false));
		pages.put("domanda", PaginaSedi.domanda(Sedi.domande(3).getFirst(), 0, 5, 0));
		Map<String, Integer> found = new TreeMap<>(Map.of("coniglio", 7, "upupa", 1, "gheppio", 1, "cardellino", 12));
		pages.put("censimento", PaginaSedi.censimento(found, List.of(new int[] {0, 0}, new int[] {70, 0}, new int[] {140, 0})));
		for (String topic : Associazioni.temi()) {
			pages.put("tavolo_" + topic, PaginaSedi.tavolo(topic, new int[] {1, 2, 0}, false));
		}
		pages.put("firma", PaginaSedi.verbale("cartelli", 2));
		pages.put("rinvio", PaginaSedi.verbale("cartelli", 1));
		PagineScritte.scrive("sedi", pages);
	}
}
