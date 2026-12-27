package it.trapanimafia.armi;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.Calendario.Ambito;
import it.trapanimafia.armi.Calendario.Perche;
import it.trapanimafia.armi.Fauna.Specie;
import it.trapanimafia.armi.Fauna.Stato;
import it.trapanimafia.armi.Fauna.Vita;
import it.trapanimafia.armi.Zone.Che;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The calendar, the zones, the card and who lives in the country (phase 29 [AR-22, AR-23, AR-24, AR-45]). */
class CampagnaVivaTest {
	private static final long CYCLE = 28 * 40;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void theCalendarSaysNoMoreOftenThanYes() {
		int yes = 0;
		for (Specie s : Fauna.tutte()) {
			for (Ambito a : Calendario.ambiti()) {
				for (long d = CYCLE; d < CYCLE + 56; d++) {
					for (double h = 0; h < 24; h += 0.5) {
						Perche why = Calendario.consentito(s.id(), a, d, h, false);
						if (!why.si()) {
							continue;
						}
						yes++;
						assertTrue(s.stato().siCaccia(), s.id() + " is not to be touched");
						int week = CityCalendar.weekday(d);
						assertTrue(week != 1 && week != 4, "a Tuesday or a Friday");
						assertTrue(Calendario.stagione(d) && !CityCalendar.quiet(d));
						assertTrue(h >= Calendario.alba(d) - 1 && h <= Calendario.tramonto(d), s.id() + " at " + h);
						assertFalse(a.chiuso());
						assertFalse(a.vietate().contains(s.id()), s.id() + " in " + a.id());
						assertEquals(Perche.SOSPESA, Calendario.consentito(s.id(), a, d, h, true), "a court stops everything");
					}
				}
			}
		}
		assertTrue(yes > 1000, "and yet now and then it is yes: " + yes);
		// the woodcock has its own hours: nobody waits for it in the half light
		long d = CYCLE;
		while (CityCalendar.cycleDay(d) != 24 || !Calendario.GIORNATE.contains(CityCalendar.weekday(d))) {
			d++;
		}
		assertEquals(Perche.ORA, Calendario.consentito("beccaccia", Calendario.ambito("salemi"), d, Calendario.alba(d) + 0.5, false));
		assertEquals(Perche.SI, Calendario.consentito("tordo", Calendario.ambito("salemi"), d, Calendario.alba(d) + 0.5, false));
		assertEquals(Perche.SPECIE, Calendario.consentito("tordo", Calendario.ambito("favignana"), d, 9, false));
		assertEquals(Perche.AMBITO, Calendario.consentito("tordo", Calendario.ambito("pantelleria"), d, 9, false));
		assertEquals(Perche.TUTELATA, Calendario.consentito("coturnice", Calendario.ambito("salemi"), d, 9, false));
		for (Comuni.Profilo town : Comuni.all()) {
			assertNotNull(Calendario.ambito(town.id()), town.id() + " is in a district");
		}
	}

	@Test
	void whereOneMay() {
		assertEquals(Che.RISERVA, Zone.di(25198, -6146).che(), "the Zingaro");
		assertTrue(Zone.di(25198, -6146).nome().contains("Zingaro"));
		assertEquals(Che.RISERVA, Zone.di(14200, -9000).che(), "Monte Cofano");
		assertEquals(Che.ABITATO, Zone.di(-900, 0).che(), "in the middle of Trapani");
		assertEquals("tp1", Zone.ambito(21331, 3445).id());
		assertEquals("tp2", Zone.ambito(21754, 15129).id());
		Random r = new Random(29);
		Map<Che, Integer> how = new TreeMap<>();
		int n = 0;
		long before = System.nanoTime();
		while (n < 1500) {
			double x = -9000 + r.nextDouble() * 52_000, z = -8000 + r.nextDouble() * 52_000;
			if (Comuni.at(x, z) == null || Zone.di(x, z).che() == Che.ACQUA) {
				continue;
			}
			n++;
			Zone.Dove d = Zone.di(x, z);
			how.merge(d.che(), 1, Integer::sum);
			if (d.libera()) {
				assertNull(Zone.riserva(x, z));
				assertTrue(Zone.casa(x, z, Calendario.CASE) >= Calendario.CASE, "a house at " + x + "," + z);
				assertNotNull(d.ambito());
			}
		}
		double each = (System.nanoTime() - before) / 1e6 / n;
		System.out.println("zone: " + how + ", " + String.format("%.2f", each) + " ms l'una");
		assertTrue(how.get(Che.LIBERA) > n / 4 && how.get(Che.LIBERA) < n * 3 / 4, how.toString());
		int hectares = Zone.riserve().stream().mapToInt(Zone.Riserva::ettari).sum();
		assertTrue(Zone.riserve().size() >= 10 && hectares > 8_000, Zone.riserve().size() + " " + hectares);
	}

	@Test
	void theBoardsStandRoundTheReserves() {
		int all = 0;
		for (Zone.Riserva r : Zone.riserve()) {
			List<Tabelle.Tabella> here = Tabelle.in(r.x0() - 200, r.z0() - 200, Math.max(r.x1() - r.x0(), r.z1() - r.z0()) + 400).stream().filter(t -> t.nome().startsWith("riserva/" + Zone.riserve().indexOf(r) + "/")).toList();
			assertTrue(here.size() >= 20, r.nome() + ": " + here.size());
			Set<String> names = new HashSet<>();
			int out = 0;
			for (Tabelle.Tabella t : here) {
				assertTrue(names.add(t.nome()), t.nome() + " twice");
				out += r.contiene(t.x() + 0.5, t.z() + 0.5) ? 0 : 1;
			}
			assertTrue(out >= here.size() * 0.9, r.nome() + ": they stand outside, looking outwards: " + out + " of " + here.size());
			all += here.size();
		}
		System.out.println("tabelle: " + all);
		// asked square by square or all together it is the same
		Zone.Riserva r = Zone.riserve().stream().filter(q -> q.nome().contains("Cofano")).findFirst().orElseThrow();
		Set<String> whole = new HashSet<>(), pieces = new HashSet<>();
		int x0 = Math.floorDiv(r.x0(), 128) * 128 - 128, z0 = Math.floorDiv(r.z0(), 128) * 128 - 128;
		Tabelle.in(x0, z0, 128 * 48).forEach(t -> whole.add(t.nome()));
		for (int i = 0; i < 48; i++) {
			for (int j = 0; j < 48; j++) {
				Tabelle.in(x0 + i * 128, z0 + j * 128, 128).forEach(t -> assertTrue(pieces.add(t.nome())));
			}
		}
		assertEquals(whole, pieces);
	}

	@Test
	void theCardOfTheSeason() {
		long monday = CYCLE;
		while (CityCalendar.weekday(monday) != 0 || CityCalendar.cycleDay(monday) != 21) {
			monday++;
		}
		Tesserino t = Tesserino.BIANCO;
		assertNull(t.per(monday).di(monday));
		for (int k : new int[] {0, 2, 3}) {
			assertTrue(t.puo(monday + k));
			t = t.segna(monday + k, "tp1");
		}
		assertEquals(3, t.settimana(monday + 5));
		assertFalse(t.puo(monday + 5), "three days a week and no more");
		assertEquals(t, t.segna(monday + 5, "tp1"));
		assertFalse(t.puo(monday + 3), "one cross a day");
		long next = monday + 7;
		assertTrue(CityCalendar.cycleDay(next) == 0 && Tesserino.stagione(next) == Tesserino.stagione(monday), "January belongs to the season that began in September");
		assertTrue(t.puo(next));
		assertEquals(Tesserino.stagione(monday) + 1, Tesserino.stagione(monday + 28));
		assertTrue(t.per(monday + 28).uscite().isEmpty(), "and then it is white again");
		Calendario.Apertura quail = Calendario.di("quaglia");
		assertTrue(t.troppi(monday + 1, "quaglia", quail), "nothing without its cross");
		for (int k = 0; k < quail.giorno(); k++) {
			assertFalse(t.troppi(monday, "quaglia", quail));
			t = t.prende(monday, "quaglia");
		}
		assertTrue(t.troppi(monday, "quaglia", quail));
		assertEquals(quail.giorno(), t.stagionali("quaglia"));
		var json = Tesserino.CODEC.encodeStart(JsonOps.INSTANCE, t).getOrThrow();
		assertEquals(t, Tesserino.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void everybodyLivesSomewhere() {
		int[][] towns = {{21331, 3445}, {21754, 15129}, {31867, 10335}, {13457, -7000}, {5933, 4362}, {-1000, 26000}, {28000, 40000}, {2000, 38000}};
		Map<String, Integer> seen = new HashMap<>(), months = new HashMap<>();
		int squares = 0, groups = 0;
		for (int month : new int[] {1, 5, 7, 10, 11}) {
			for (int part = 0; part < 4; part++) {
				for (int[] at : towns) {
					for (int k = 0; k < 90; k++) {
						int cx = Math.floorDiv(at[0], 72) + k % 10 - 5, cz = Math.floorDiv(at[1], 72) + k / 10 - 5;
						squares++;
						Selvatici.Posto o = Selvatici.posto(cx, cz, CYCLE + month, part, month, Habitat::di);
						assertEquals(o, Selvatici.posto(cx, cz, CYCLE + month, part, month, Habitat::di), "the same for everybody");
						if (o == null) {
							continue;
						}
						groups++;
						Specie s = o.specie();
						seen.merge(s.id(), 1, Integer::sum);
						assertTrue(s.ora(month), s.id() + " in month " + month);
						assertTrue(o.quanti() >= s.pochi() && o.quanti() <= s.tanti());
						assertTrue(o.x() >= cx * 72 && o.x() < cx * 72 + 72 && o.z() >= cz * 72 && o.z() < cz * 72 + 72);
						assertNotNull(Habitat.di(o.x(), o.z()));
						assertTrue(s.vita() != Vita.ALTROVE);
						assertTrue(part == 0 == s.ore().equals("notte") || s.ore().equals("alba") && part != 0, s.id() + " in part " + part);
						months.merge(s.id() + month, 1, Integer::sum);
					}
				}
			}
		}
		System.out.println("animali: " + groups + " gruppi in " + squares + " riquadri: " + new TreeMap<>(seen));
		for (Specie s : Fauna.tutte()) {
			assertTrue(s.vita() == Vita.ALTROVE || seen.getOrDefault(s.id(), 0) >= 3, s.id() + ": " + seen.get(s.id()));
		}
		assertTrue(groups > squares / 5 && groups < squares * 3 / 5, groups + " of " + squares);
		assertFalse(months.containsKey("tordo7") || months.containsKey("quaglia1") || months.containsKey("riccio1"));
		assertNull(Habitat.di(-900, 0), "nobody of them in the middle of Trapani");
		// who crouches gets nearer than who walks up to them
		assertTrue(Selvatici.pare(10, true, true, false) > 2 * Selvatici.pare(10, false, false, false));
		assertTrue(Selvatici.pare(10, false, false, true) < 10);
	}

	@Test
	void everyAnimalHasItsBody() throws Exception {
		Path client = Path.of("src", "features", "armi", "client", "resources", "assets", "trapani_mafia");
		String table = Files.readString(Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/sounds.json"));
		for (Specie s : Fauna.tutte()) {
			if (s.vita() != Vita.ALTROVE) {
				assertTrue(Files.exists(client.resolve("meshes/selvatici/" + s.id() + ".json")), s.id());
				assertTrue(Files.exists(client.resolve("textures/entity/selvatici/" + s.id() + ".png")), s.id());
			}
			assertTrue(s.verso().isEmpty() || table.contains("\"verso_" + s.verso() + "\""), s.id() + " has a voice nobody made");
			assertTrue(s.fuga() >= 3 && s.fuga() <= 32 && s.pochi() >= 1 && s.tanti() <= 9 && s.pochi() <= s.tanti(), s.id());
			assertEquals(s.stato() == Stato.TUTELATA, Calendario.di(s.id()) == null, s.id());
		}
	}

	private static Set<String> scritte(String language) throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src", "features", "armi", "main", "lang", language + ".json"))).getAsJsonObject().keySet();
	}

	@Test
	void theAppAsOneSeesIt() throws Exception {
		long day = CYCLE;
		while (CityCalendar.cycleDay(day) != 23 || !Calendario.GIORNATE.contains(CityCalendar.weekday(day))) {
			day++;
		}
		Documenti d = Documenti.NIENTE.rilascia(Documento.PORTO_CACCIA, day).rilascia(Documento.TESSERINO, day);
		Tesserino card = Tesserino.BIANCO.segna(day - 2, "tp1").prende(day - 2, "tordo").prende(day - 2, "tordo").prende(day - 2, "colombaccio").segna(day, "tp2").prende(day, "coniglio");
		Zone.Dove free = null, reserve = Zone.di(25198, -6146);
		for (int k = 0; free == null; k++) {
			Zone.Dove q = Zone.di(21754 + k * 37, 14000 - k * 53);
			free = q.libera() ? q : null;
		}
		int mx = 13300, mz = -6900;
		Map<String, Pagina> shown = new LinkedHashMap<>();
		shown.put("oggi", PaginaCaccia.oggi(free, "", card, d, Uscita.NESSUNA, day, 8, false, null));
		shown.put("dallalto", PaginaCaccia.oggi(free, "", card, d, Uscita.NESSUNA, day, 10, false, net.minecraft.network.chat.Component.translatable("trapani_mafia.armi.dallalto.resta.rete", net.minecraft.network.chat.Component.translatable("trapani_mafia.armi.dallalto.verso.nord_est"), 90)));
		shown.put("riserva", PaginaCaccia.oggi(reserve, "zona.riserva", Tesserino.BIANCO, Documenti.NIENTE, Uscita.NESSUNA, day, 8, false, null));
		shown.put("chiusa", PaginaCaccia.oggi(free, "caccia.perche.stagione", Tesserino.BIANCO, d, Uscita.NESSUNA, CYCLE + 10, 8, false, null));
		shown.put("calendario", PaginaCaccia.calendario(day, false));
		shown.put("mappa", PaginaCaccia.mappa(Zone.mappa(mx, mz, Caccia.PASSO, Caccia.LARGA, Caccia.ALTA), mx, mz, mx + 60, mz - 90));
		shown.put("tesserino", PaginaCaccia.tesserino(card, true, day));
		shown.put("rilascio", PaginaCaccia.rilascio(Documenti.NIENTE, day));
		shown.put("sospesa", PaginaCaccia.calendario(day, true));
		shown.put("attesa", PaginaCaccia.mappa(null, 0, 0, 0, 0));
		for (String language : List.of("it_it", "en_us", "scn_it")) {
			Set<String> known = scritte(language);
			for (Pagina p : shown.values()) {
				assertTrue(p.id().length() <= 32);
				p.voci().forEach(v -> {
					for (var c : List.of(v.testo(), v.valore())) {
						if (c.getContents() instanceof TranslatableContents t && t.getKey().startsWith("trapani_mafia.armi")) {
							assertTrue(known.contains(t.getKey()), language + ": " + t.getKey());
						}
					}
				});
			}
			for (Perche why : Perche.values()) {
				assertTrue(known.contains(why.key()), language + ": " + why.key());
			}
			for (Che c : Che.values()) {
				assertTrue(known.contains(c.key()), language + ": " + c.key());
			}
			for (String more : List.of("segna", "veicolo", "residenti")) {
				assertTrue(known.contains("trapani_mafia.armi.caccia.perche." + more));
			}
			for (Ambito a : Calendario.ambiti()) {
				assertTrue(known.contains(a.key()));
			}
		}
		assertTrue(shown.get("mappa").voci().stream().anyMatch(v -> v.tipo() == Pagina.Tipo.DISEGNO && v.testo().getString().length() < 24_000 && v.testo().getString().length() > 2_000), "the map fits in a page");
		assertNotNull(CityRepository.get());
		PagineScritte.scrive("caccia", shown);
	}
}
