package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.ombre.Cammino.Punto;
import it.trapanimafia.ombre.Programma.Fase;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.sanita.Serd;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.monument.ServizioDipendenze;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The way back: the meetings, the ring of chairs, the morning after a fall, those of the town who have been through it (phase 30 [DD-18, DD-22, DD-23, DD-34]). */
class PercorsoTest {
	private static final long GIORNO = 24_000;

	@BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	private static Programma vai(Programma q, long day) {
		return q.passa(day).incontro((int) (day % 3), day);
	}

	@Test
	void eightMeetings() {
		assertTrue(Programma.NESSUNO.mai() && !Programma.NESSUNO.atteso(100));
		Programma q = Programma.NESSUNO.chiede(100);
		assertTrue(q.aperto() && q.fase() == Fase.ACCOGLIENZA && q.prossimo() >= 100 && q.prossimo() <= 104);
		Set<Fase> seen = new HashSet<>();
		long day = 100;
		int been = 0;
		while (q.aperto()) {
			seen.add(q.fase());
			if (q.atteso(day)) {
				assertTrue(CityCalendar.weekday(q.prossimo()) < 5);
				Programma twice = vai(q, day);
				assertEquals(twice, twice.incontro(0, day), "twice on one day is once");
				q = twice;
				been++;
			}
			assertTrue(++day < 160, "it takes about a month: " + q);
		}
		assertTrue(been == Programma.INCONTRI && q.concluso() && q.fase() == Fase.CONCLUSO && seen.size() == 4, q + " " + seen);
		assertTrue(day - 100 >= 8 * 3 - 3 && day - 100 <= 45, day - 100 + " days");
		assertTrue(q.patto() >= 0 && q.patto() <= 2);
		// whoever comes back after the end starts from the last part
		Programma again = q.chiede(300);
		assertTrue(again.aperto() && again.fase() == Fase.MONITORAGGIO && again.riaperto() == 1 && again.patto() == q.patto());
		var json = Programma.CODEC.encodeStart(JsonOps.INSTANCE, q).getOrThrow();
		assertEquals(q, Programma.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
		assertEquals(Programma.NESSUNO, Programma.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{}")).getOrThrow());
	}

	/** Three in a row shut the folder; whatever happens, one starts again from where one was. */
	@Test
	void theDoorIsNeverShut() {
		Programma q = Programma.NESSUNO.chiede(200);
		for (long d = 200; q.incontri() < 3; d++) {
			q = q.atteso(d) ? vai(q, d) : q;
		}
		assertEquals(Fase.PATTO, q.fase());
		long day = q.prossimo();
		int moved = 0;
		while (q.aperto()) {
			Programma next = q.passa(++day);
			moved += next != q && next.aperto() ? 1 : 0;
			q = next;
			assertTrue(day < 260);
		}
		assertTrue(moved == 2 && q.incontri() == 3 && q.assenze() == 3 && !q.mai(), moved + " " + q);
		assertFalse(q.atteso(day + 5));
		Programma back = q.chiede(day + 30);
		assertTrue(back.aperto() && back.fase() == Fase.PATTO && back.assenze() == 0 && back.incontri() == 3, "from where one was: " + back);
		for (int who = 0; who < 300; who++) { // whoever goes now and then gets there in the end
			SplittableRandom r = new SplittableRandom(71 + who);
			Programma p = Programma.NESSUNO;
			long d = 50;
			while (!p.concluso()) {
				p = p.passa(d);
				if (!p.aperto() && r.nextInt(12) == 0) {
					p = p.chiede(d);
				}
				if (p.atteso(d) && r.nextInt(3) == 0) {
					p = p.incontro(r.nextInt(3), d);
				}
				assertTrue(++d < 2_000, who + ": " + p);
			}
		}
	}

	@Test
	void theRing() {
		Map<Integer, Integer> told = new TreeMap<>();
		int evenings = 0;
		for (long d = 0; d < 28; d++) {
			boolean open = Serd.gruppo(d, 19.5);
			if (open) {
				assertTrue(CityCalendar.weekday(d) == 0 || CityCalendar.weekday(d) == 3);
				assertFalse(Serd.gruppo(d, 18.5) || Serd.gruppo(d, 20.5));
				told.merge(Gruppo.storia(d), 1, Integer::sum);
				evenings++;
			}
		}
		assertTrue(evenings >= 6 && told.size() == evenings, "nobody tells it twice in a year of the town: " + told);
		Gruppo g = Gruppo.MAI.viene(10);
		assertEquals(g, g.viene(10), "one cannot come twice on one evening");
		assertTrue(g.stasera(10) && g.segue(16) && !g.segue(18) && g.viene(14).volte() == 2);
	}

	@Test
	void whoHasFallenAgain() {
		var what = Catalogo.di("sciauru_grigio");
		Stato s = Stato.MAI.passa(10 * GIORNO, 10, false).usa(what, 10 * GIORNO, 10);
		assertFalse(s.ricaduto(11), "the first time is no fall from anywhere");
		for (int d = 11; d < 24; d++) {
			s = s.passa(d * GIORNO, d, true);
		}
		s = s.usa(what, 23 * GIORNO + 900, 23);
		assertTrue(s.ricaduto(24) && !s.ricaduto(25), "once, the morning after");
		s = s.passa(25 * GIORNO, 25, true).usa(what, 25 * GIORNO, 25);
		assertFalse(s.ricaduto(26), "two days later it is the same fall");
	}

	/** Eighteen in a thousand, evenly: no quarter and no trade has more of them than the others, nobody is a child, nobody belongs to an organisation. */
	@Test
	void theyAreEverywhereAlike() {
		Map<Quartiere, int[]> where = new EnumMap<>(Quartiere.class);
		Map<String, int[]> trade = new TreeMap<>();
		Map<Punto, Integer> how = new EnumMap<>(Punto.class);
		int adults = 0, those = 0;
		for (long seed = 1; seed <= 10; seed++) {
			for (Resident r : CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), seed, new TrapaniConfig().population.virtualResidents).residents()) {
				Punto p = Cammino.di(r, 200);
				if (r.identity().age() < Cammino.DA || !r.faction.isEmpty()) {
					assertNull(p);
					continue;
				}
				adults++;
				int one = p == null ? 0 : 1;
				those += one;
				if (p != null) {
					how.merge(p, 1, Integer::sum);
				}
				for (int[] c : List.of(where.computeIfAbsent(Quartiere.at(r.home().doorX(), r.home().doorZ()), k -> new int[2]), trade.computeIfAbsent(r.profession().name(), k -> new int[2]))) {
					c[0]++;
					c[1] += one;
				}
			}
		}
		double mean = 1_000.0 * those / adults;
		System.out.printf("chi ci e' passato: %d su %d adulti in dieci censimenti (%.1f per mille), %s%n", those, adults, mean, how);
		assertTrue(mean > 15 && mean < 21, mean + "");
		where.forEach((q, c) -> assertTrue(c[0] < 1_500 || 1_000.0 * c[1] / c[0] < 2 * mean, q + ": " + c[1] + " of " + c[0]));
		trade.forEach((t, c) -> assertTrue(c[0] < 1_500 || 1_000.0 * c[1] / c[0] < 2 * mean, t + ": " + c[1] + " of " + c[0]));
		assertTrue(how.get(Punto.GUARITO) > how.get(Punto.IN_CURA) && how.get(Punto.IN_CURA) > how.get(Punto.RICADUTA), "most of them are out of it: " + how);
	}

	/** People get out of it, some fall again, nobody stays down for ever. */
	@Test
	void theMonthsGoBy() {
		int[] first = new int[3], later = new int[3];
		int n = 0;
		for (long who = 0; n < 400; who++) {
			if (Cammino.di(who, 0) == null) {
				continue;
			}
			n++;
			first[Cammino.di(who, 0).ordinal()]++;
			later[Cammino.di(who, 28 * 12).ordinal()]++;
			int down = 0, longest = 0;
			for (long m = 0; m < 60; m++) {
				down = Cammino.di(who, m * 28) == Punto.RICADUTA ? down + 1 : 0;
				longest = Math.max(longest, down);
			}
			assertTrue(longest < 14, who + ": " + longest);
		}
		assertTrue(later[Punto.GUARITO.ordinal()] > first[Punto.GUARITO.ordinal()], "after a year there are more who are out of it: " + java.util.Arrays.toString(first) + " " + java.util.Arrays.toString(later));
		assertTrue(later[Punto.RICADUTA.ordinal()] > 0, "and it is true that one may fall");
	}

	/** Open when the health authority says so: every morning of the week, two afternoons; and the afternoon of those at home is one on which nobody else comes. */
	@Test
	void whenItIsOpen() {
		assertEquals("8:30-13:30", Serd.mattina());
		assertEquals("15:00-17:30", Serd.pomeriggi());
		int families = 0, weeks = 0;
		for (long day = 0; day < 400; day++) {
			int w = CityCalendar.weekday(day);
			boolean work = w < 5 && !CityCalendar.holiday(day);
			assertEquals(work, Serd.aperto(day, 9) && Serd.aperto(day, 13.4), "day " + day);
			assertFalse(Serd.aperto(day, 8.4) || Serd.aperto(day, 13.6) || Serd.aperto(day, 14.9) || Serd.aperto(day, 17.6) || Serd.aperto(day, 22));
			assertEquals(work && (w == 1 || w == 3), Serd.aperto(day, 16), "day " + day);
			assertEquals(w == 1 || w == 3 ? "8:30-13:30, 15:00-17:30" : "8:30-13:30", Serd.orari(day));
			weeks += w == 4 ? 1 : 0;
			if (Serd.familiari(day, 16)) {
				assertFalse(Serd.aperto(day, 16));
				families++;
			}
		}
		assertEquals(weeks, families, "those at home have their afternoon every week: no holiday of the short calendar falls on it");
		assertTrue(Serd.visto().matches("\\d\\d/\\d\\d/20\\d\\d"));
	}

	/** In the large house there is a place for each of them, with a floor under their feet. */
	@Test
	void theHouseOnTheAvenue() throws Exception {
		List<Serd.Sede> all = Serd.sedi();
		assertEquals(List.of("trapani", "alcamo", "marsala", "mazara_del_vallo", "castelvetrano"), all.stream().map(Serd.Sede::id).toList());
		assertTrue(all.getFirst().grande() && all.stream().skip(1).noneMatch(Serd.Sede::grande));
		for (Serd.Sede s : all) {
			assertTrue(s.indirizzo().length() > 10 && s.indirizzo().contains(s.grande() ? "Erice" : s.nome()), s.id() + ": the real address: " + s.indirizzo());
			assertEquals(s, Serd.vicina(s.x() + 40, s.z() - 60));
			assertEquals(CityTerrain.standY(s.x(), s.z()), CityTerrain.standY(s.ascolta()[0], s.ascolta()[1]), s.id());
		}
		for (JsonElement e : JsonParser.parseString(Files.readString(Path.of("src/features/sanita/main/resources/data/trapani_mafia/sanita/territorio.json"))).getAsJsonObject().getAsJsonObject("serd").getAsJsonArray("sedi")) {
			JsonObject o = e.getAsJsonObject();
			Serd.Sede s = all.stream().filter(q -> q.id().equals(o.get("id").getAsString())).findFirst().orElseThrow();
			double far = Math.hypot(s.x() - o.getAsJsonArray("vero").get(0).getAsInt(), s.z() - o.getAsJsonArray("vero").get(1).getAsInt());
			assertTrue(far < 80, s.id() + ": beside its real address, not " + far + " steps away");
		}
		Set<Long> taken = new HashSet<>();
		List<int[]> places = new ArrayList<>(List.of(Serd.punto(ServizioDipendenze.SPORTELLO), Serd.punto(ServizioDipendenze.ASCOLTA), Serd.punto(ServizioDipendenze.PARLA)));
		for (int[] c : ServizioDipendenze.SEDIE) {
			places.add(Serd.punto(new int[] {ServizioDipendenze.CERCHIO[0] + c[0], ServizioDipendenze.CERCHIO[1] + c[1], c[2]}));
		}
		for (int[] p : places) {
			assertTrue(taken.add((long) p[0] << 32 | p[1] & 0xFFFFFFFFL), "two on one chair");
			assertTrue(p[0] > all.getFirst().x() && p[0] < all.getFirst().x() + ServizioDipendenze.FONDO && Math.abs(p[1] - all.getFirst().z()) < ServizioDipendenze.U, p[0] + "," + p[1]);
		}
	}

	@Test
	void whatIsSaidIsWritten() throws Exception {
		Set<String> keys = new HashSet<>();
		String p = PaginaPercorso.T, s = "trapani_mafia.ombre.serd.";
		for (String k : List.of("mittente", "agenda", "caritas.voce", "sms.appuntamento", "sms.oggi", "sms.spostato", "sms.chiuso", "sms.concluso", "sede")) {
			keys.add(p + k);
		}
		for (String k : List.of("opzione.incontro", "opzione.presenza", "opzione.vorrei", "vorrei.0", "vorrei.1", "incontro", "incontro.tardi", "presenza.0", "presenza.1", "presenza.2", "presenza.ultima", "presenza.fatta")) {
			keys.add(s + k);
		}
		for (String k : List.of("opzione", "opzione.ancora", "siediti", "biscotti")) {
			keys.add(PaginaPercorso.C + k);
		}
		for (String lang : List.of("it_it", "en_us", "scn_it")) {
			JsonObject o = JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/" + lang + ".json"))).getAsJsonObject();
			keys.forEach(k -> assertTrue(o.has(k), lang + ": " + k));
		}
	}

	@Test
	void thePages() throws Exception {
		Map<String, Pagina> all = new LinkedHashMap<>();
		all.put("chi", PaginaPercorso.chi());
		all.put("bene", PaginaPercorso.bene());
		all.put("sapere", PaginaPercorso.sapere());
		all.put("altro", PaginaPercorso.altro(false));
		all.put("altro_ora", PaginaPercorso.altro(true));
		all.put("caritas", PaginaPercorso.caritas(false));
		Programma q = Programma.NESSUNO.chiede(100);
		for (long d = 100; q.aperto(); d++) {
			if (q.atteso(d)) {
				int n = q.incontri();
				all.put("incontro_" + n, PaginaPercorso.incontro(n, -1, q));
				for (int a = 0; a < 3; a++) {
					all.put("dopo_" + n + "_" + a, PaginaPercorso.incontro(n, a, q.incontro(a, d)));
				}
				q = q.incontro(n % 3, d);
				if (n == 4) {
					all.put("stato_aperto", PaginaPercorso.stato(q, Gruppo.MAI.viene(90).viene(94), null, d));
				}
			}
		}
		all.put("stato_niente", PaginaPercorso.stato(Programma.NESSUNO, Gruppo.MAI, null, 100));
		all.put("stato_finito", PaginaPercorso.stato(q, Gruppo.MAI, null, 200));
		all.put("stato_pausa", PaginaPercorso.stato(new Programma(false, 3, 120, 3, 110, 0, -1), Gruppo.MAI, null, 200));
		all.put("ricaduta", PaginaPercorso.ricaduta(38));
		for (int k = 0; k < Gruppo.STORIE; k++) {
			all.put("cerchio_" + k, PaginaPercorso.cerchio(k, -1, 0));
		}
		for (int k = 0; k <= Gruppo.TACE; k++) {
			all.put("cerchio_eco_" + k, PaginaPercorso.cerchio(k, k, k + 1));
		}
		all.forEach((name, x) -> assertTrue(x.id().length() <= 32 && x.voci().size() < Pagina.MASSIMO && x.voci().stream().allMatch(v -> v.azione().length() <= 64), name));
		PagineScritte.scrive("ombre_percorso", all);
	}
}
