package it.trapanimafia.ombre;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.ombre.Parola.Modo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The town about it (phase 30 [DD-34…DD-38, DD-41, DD-42]): what people say, those who confide, a morning in front of a church, the news, the radio, the young. */
class CittaTest {
	private static final Path LINEE = Path.of("src/features/ombre/main/resources/data/trapani_mafia/dialogue/ombre_citta.json");
	private static final List<List<Resident>> CENSIMENTI = new ArrayList<>();

	@BeforeAll
	static void people() throws Exception {
		GameBlocks.containers();
		for (long seed = 1; seed <= 6; seed++) {
			CENSIMENTI.add(new ArrayList<>(CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), seed, new TrapaniConfig().population.virtualResidents).residents()));
		}
	}

	// ------------------------------------------------------------------ what people say

	@Test
	void mostWouldHelp() {
		Map<Modo, Integer> how = new EnumMap<>(Modo.class);
		Map<String, int[]> trade = new TreeMap<>();
		int all = 0, better = 0, could = 0;
		for (List<Resident> census : CENSIMENTI) {
			for (Resident r : census) {
				Modo m = Parola.di(r, 40);
				if (r.identity().age() < 18 || r.profession() == Profession.TURISTA || !r.faction.isEmpty()) {
					assertNull(m);
					continue;
				}
				assertSame(m, Parola.di(r, 41), "they do not change their mind overnight");
				all++;
				how.merge(m, 1, Integer::sum);
				int[] t = trade.computeIfAbsent(r.profession().name(), k -> new int[2]);
				t[0]++;
				t[1] += m == Modo.SPARLA ? 1 : 0;
				if (Set.of(Profession.PRETE, Profession.MEDICO, Profession.INFERMIERE, Profession.FARMACISTA, Profession.INSEGNANTE).contains(r.profession()) || Cammino.di(r, 40) != null) {
					assertEquals(Modo.AIUTA, m, r.profession().name());
				}
				if (m != Modo.AIUTA) {
					could++;
					better += Parola.ripensa(r, 20) ? 1 : 0;
					assertTrue(!Parola.ripensa(r, 0) || Parola.ripensa(r, 100), "the more they trust one, the more easily");
				}
				assertTrue(m.meglio().ordinal() < m.ordinal() || m == Modo.AIUTA, "a step for the better");
			}
		}
		double help = 100.0 * how.get(Modo.AIUTA) / all, avoid = 100.0 * how.get(Modo.EVITA) / all, gossip = 100.0 * how.get(Modo.SPARLA) / all;
		System.out.printf("la casa sul viale: %.0f%% aiuta, %.0f%% evita, %.0f%% sparla; ci ripensa il %.0f%% di chi non aiuta (%d adulti)%n", help, avoid, gossip, 100.0 * better / could, all);
		assertTrue(help > 45 && avoid > 20 && avoid < 45 && gossip > 7 && gossip < 24, how + " of " + all);
		assertTrue(100.0 * better / could > 40, "a word is worth something");
		trade.forEach((t, c) -> assertTrue(c[0] < 300 || 100.0 * c[1] / c[0] < 2 * gossip, t + " is no worse than the others: " + c[1] + " of " + c[0]));
	}

	private static List<JsonObject> linee() throws Exception {
		List<JsonObject> out = new ArrayList<>();
		for (JsonElement e : JsonParser.parseString(Files.readString(LINEE)).getAsJsonObject().getAsJsonArray("lines")) {
			out.add(e.getAsJsonObject());
		}
		return out;
	}

	/** Words nobody says here, whoever is speaking: what they mean may be unkind, it is never a label. */
	private static final Pattern ETICHETTE = Pattern.compile("drogat|tossic|tossc|junk(ie|y)|druggie|crackhead|\\baddicts?\\b|zombi|feccia|schif|rifiut[oi] uman|\\bscum\\b|delinquent|\\bpazz[oi]\\b|malat[oi] di", Pattern.CASE_INSENSITIVE);
	/** What is never said of an evening that has ended badly. */
	private static final Pattern PARTICOLARI = Pattern.compile("overdose|trovat[oa]|\\bfound\\b|bagno|bathroom|panchina|\\bbench\\b|ambulanz|ambulance|\\banni\\b|years old|\\bvia\\b|strada|quartier|\\bmort|\\bdead\\b|\\bdied\\b|decedut|sostanz|substance", Pattern.CASE_INSENSITIVE);

	@Test
	void unkindButNeverALabel() throws Exception {
		Map<String, Integer> free = new HashMap<>(), topics = new HashMap<>();
		for (JsonObject o : linee()) {
			String topic = o.get("topic").getAsString();
			topics.merge(topic, 1, Integer::sum);
			if (!o.has("when")) {
				free.merge(topic, 1, Integer::sum);
			}
			for (String l : new String[] {"it", "en", "scn"}) {
				assertFalse(ETICHETTE.matcher(o.get(l).getAsString()).find(), o.get("id") + " " + l + ": " + o.get(l));
				assertTrue(!topic.startsWith("ombre_silenzio") || !PARTICOLARI.matcher(o.get(l).getAsString()).find(), o.get("id") + ": " + o.get(l));
			}
			if (o.has("when") && o.getAsJsonObject("when").has("professions")) {
				o.getAsJsonObject("when").getAsJsonArray("professions").forEach(p -> Profession.valueOf(p.getAsString()));
			}
			if (o.has("when") && o.getAsJsonObject("when").has("traits_any")) {
				o.getAsJsonObject("when").getAsJsonArray("traits_any").forEach(t -> Trait.valueOf(t.getAsString()));
			}
		}
		for (String t : new String[] {"ombre_aiuta", "ombre_evita", "ombre_sparla", "ombre_ripensa", "ombre_testardo", "ombre_grazie", "ombre_delusa", "ombre_cura", "ombre_ricaduta", "ombre_guarito", "ombre_insieme", "ombre_chiuso", "ombre_silenzio", "ombre_silenzio_dopo"}) {
			assertTrue(free.getOrDefault(t, 0) >= 2, t + ": whoever is asked has something to say");
		}
		assertTrue(linee().stream().filter(o -> o.get("topic").getAsString().equals("ombre_silenzio_dopo")).noneMatch(o -> o.get("it").getAsString().toLowerCase().contains("domani") || o.get("en").getAsString().toLowerCase().contains("tomorrow")), "on the days after there is no tomorrow at ten");
		assertTrue(topics.get("ombre_aiuta") > topics.get("ombre_evita") + topics.get("ombre_sparla") / 2, "more ways of helping than of keeping away: " + topics);
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			for (var e : JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/" + (language.equals(ModLang.ITALIAN) ? "it_it" : language.equals(ModLang.ENGLISH) ? "en_us" : "scn_it") + ".json"))).getAsJsonObject().entrySet()) {
				assertFalse(ETICHETTE.matcher(e.getValue().getAsString()).find(), e.getKey() + ": " + e.getValue());
			}
		}
	}

	// ------------------------------------------------------------------ a morning in front of a church

	@Test
	void seldomAndNeverOnADayOfSomethingElse() {
		long before = -1;
		int n = 0, days = 28 * 12 * 25;
		for (long day = 0; day < days; day++) {
			if (!Perdita.saputo(day)) {
				assertFalse(Perdita.saluto(day + 1));
				continue;
			}
			n++;
			assertTrue(before < 0 || day - before >= Perdita.MINIMO, before + " and then " + day);
			before = day;
			for (long d : new long[] {day, day + 1}) {
				assertFalse(CityCalendar.solemn(d) || CityCalendar.quiet(d) || CityCalendar.holiday(d) || !CityCalendar.festa(d).isEmpty() || Prevenzione.giornata(d), "day " + d);
			}
			assertNotEquals(6, CityCalendar.weekday(day + 1));
			assertTrue(Perdita.saluto(day + 1) && Perdita.silenzio(day + Perdita.SE_NE_PARLA) && !Perdita.silenzio(day + Perdita.SE_NE_PARLA + 1) && !Perdita.silenzio(day - 1));
		}
		System.out.printf("mattine davanti a una chiesa: %d in %d giorni%n", n, days);
		assertTrue(n >= days / Perdita.OGNI - 1 && n <= days / Perdita.OGNI + 1, "" + n);
		for (String key : new String[] {"titolo", "testo", "fai.0", "fai.1", "fai.2", "fatto.0", "fatto.1", "fatto.2", "parroco", "cosa.0", "cosa.1", "cosa.2", "cenno"}) {
			for (String l : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				String s = ModLang.text(l, Silenzio.T + key);
				assertFalse(PARTICOLARI.matcher(s).find(), key + ": " + s);
			}
		}
		assertFalse(PARTICOLARI.matcher(ModLang.text(ModLang.ITALIAN, Notizie.SILENZIO)).find());
	}

	/** It is always a parish of the town, with some room before it; and nothing is ever offered to anybody there. */
	@Test
	void theChurches() {
		List<Chiesa> all = Silenzio.parrocchie();
		assertTrue(all.size() >= 6, "" + all.size());
		Set<Integer> which = new HashSet<>();
		for (long day = 0; day < 28 * 40; day++) {
			if (Perdita.saputo(day)) {
				List<Chiesa> wide = Silenzio.larghe();
				assertTrue(wide.size() >= 5 && all.containsAll(wide), wide.size() + " with room before the door");
				which.add(Perdita.chiesa(day, wide.size()));
				assertEquals(wide.get(Perdita.chiesa(day, wide.size())), Silenzio.dove(day + 1));
			}
			assertTrue(Perdita.saluto(day) == (Silenzio.dove(day) != null));
		}
		assertTrue(which.size() > 3, "not always the same: " + which);
		for (Chiesa c : all) {
			assertTrue(Serata.vietato(CityRepository.get(), c.sagrato()[0] + 0.5, c.sagrato()[1] + 0.5) && Serata.vietato(CityRepository.get(), c.x() + 0.5, c.z() + 0.5), c.nome() + ": nobody offers anything in front of a church");
		}
	}

	// ------------------------------------------------------------------ the news, the radio

	/** A text as it is written, with the places of what goes into it. */
	private static String nudo(String language, String key) throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src/features/ombre/main/lang/" + (language.equals(ModLang.ITALIAN) ? "it_it" : language.equals(ModLang.ENGLISH) ? "en_us" : "scn_it") + ".json"))).getAsJsonObject().get(key).getAsString();
	}

	@Test
	void neverATitleWithoutALineOfService() throws Exception {
		Set<String> seen = new HashSet<>();
		int days = 28 * 12, n = 0;
		for (long day = 0; day < days; day++) {
			String news = Notizie.di(day);
			if (news == null) {
				continue;
			}
			n++;
			String[] parts = news.split("\\|");
			assertEquals(2, parts.length);
			assertTrue(parts[1].startsWith(Notizie.VOCE));
			seen.add(parts[0]);
			for (String l : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
				String title = nudo(l, parts[0]), line = nudo(l, parts[1]);
				assertTrue(title.endsWith("%s") && !line.isBlank(), title);
				assertFalse(Pattern.compile("[0-9]+ ?(kg|chil|kilo|gramm|gram|ton|euro|€)", Pattern.CASE_INSENSITIVE).matcher(title).find() || title.contains("!"), "nothing that attracts: " + title);
			}
			assertTrue(!Perdita.silenzio(day) || Perdita.saputo(day), "in those days nothing else is said");
		}
		assertEquals(Notizie.TUTTE + 1, seen.size(), "all of them have their turn in a year: " + seen);
		assertTrue(n > days / 9 && n < days / 4, n + " in " + days);
	}

	@Test
	void theyAreLaughedAt() {
		Set<String> pieces = new HashSet<>();
		int n = 0;
		for (long day = 0; day < 112; day++) {
			String[] p = Merce.pezzo(day);
			if (p == null) {
				continue;
			}
			n++;
			pieces.add(p[0]);
			for (String key : p) {
				scritto(key);
			}
		}
		assertEquals(Merce.PEZZI, pieces.size());
		assertEquals(28, n);
	}

	// ------------------------------------------------------------------ what must never be

	private static List<Path> java_(String root) throws Exception {
		try (Stream<Path> all = Files.walk(Path.of(root))) {
			return all.filter(p -> p.toString().endsWith(".java") && !p.toString().contains("test")).toList();
		}
	}

	/** No job of the organisations has to do with it, no rank is earned by it, nobody else in the mod even knows of the module's things [DD-41]. */
	@Test
	void theOrganisationsHaveNothingToGain() throws Exception {
		for (Path p : java_("src/features/ombre/main/java")) {
			String text = Files.readString(p);
			var m = Pattern.compile("withReputation\\(([^,]*),").matcher(text);
			while (m.find()) {
				assertEquals("Profile.CITY", m.group(1).trim(), p.getFileName() + ": only the town thinks better or worse of one");
			}
			assertFalse(text.contains("setRank") || text.contains("factionRank") || text.contains("Mission("), p.getFileName().toString());
		}
		Set<String> words = new HashSet<>();
		for (JsonElement e : Dati.leggi("modulo/catalogo").getAsJsonArray("sostanze")) {
			words.add(e.getAsJsonObject().get("id").getAsString());
		}
		assertTrue(words.size() >= 6);
		try (Stream<Path> features = Files.list(Path.of("src/features"))) {
			for (Path f : features.filter(x -> !x.endsWith("ombre")).toList()) {
				for (Path p : java_(f.toString())) {
					String text = Files.readString(p);
					assertFalse(text.contains("it.trapanimafia.ombre"), p + " knows of the module");
				}
				Path it = f.resolve("main/lang/it_it.json");
				if (Files.exists(it)) {
					for (var e : JsonParser.parseString(Files.readString(it)).getAsJsonObject().entrySet()) {
						if (e.getKey().contains(".mission.") || e.getKey().contains(".faction") || e.getKey().contains(".incaric")) {
							assertFalse(Pattern.compile("sostanz|stupefac|spacci").matcher(e.getValue().getAsString().toLowerCase()).find(), e.getKey() + ": " + e.getValue());
						}
					}
				}
			}
		}
	}

	/** Nobody under age works, carries, stands guard; in the module they are only where somebody teaches or plays [DD-42]. */
	@Test
	void theYoungAreKeptOutOfIt() throws Exception {
		Map<Profession, Integer> what = new EnumMap<>(Profession.class);
		for (List<Resident> census : CENSIMENTI) {
			for (Resident r : census) {
				if (r.identity().age() < 18) {
					what.merge(r.profession(), 1, Integer::sum);
					assertTrue(r.faction.isEmpty(), r.fullName());
				}
			}
		}
		assertEquals(Set.of(Profession.BAMBINO, Profession.STUDENTE), what.keySet(), "" + what);
		Pattern young = Pattern.compile("age\\(\\) >= 1[0-7]\\b");
		Set<String> where = new HashSet<>();
		for (Path p : java_("src/features/ombre/main/java")) {
			if (young.matcher(Files.readString(p)).find()) {
				where.add(p.getFileName().toString());
			}
		}
		assertEquals(Set.of("Laboratorio.java", "Camper.java", "Ragazzi.java"), where, "the yard of a school, the van; and whoever has a child of that age");
	}

	/** Whoever worries for somebody of sixteen: whatever one says it is stopped, and one hears of it. */
	@Test
	void itIsStoppedEveryTime() {
		for (int what = -1; what <= Ragazzo.NIENTE; what++) {
			Ragazzo r = Ragazzo.NESSUNO;
			assertTrue(r.libero(10));
			r = r.ascolta("x", 10);
			assertSame(r, r.ascolta("y", 10), "one at a time");
			assertFalse(r.libero(11));
			r = what < 0 ? r.passa(11) : r.dice(what, 10);
			assertEquals(2, r.passo());
			assertEquals(what < 0 ? Ragazzo.NIENTE : what, r.scelta(), "whoever says nothing has said something");
			assertSame(r, r.dice(0, 11));
			assertFalse(r.siSa(12));
			assertTrue(r.siSa(13));
			assertEquals(r, Ragazzo.CODEC.parse(JsonOps.INSTANCE, Ragazzo.CODEC.encodeStart(JsonOps.INSTANCE, r).getOrThrow()).getOrThrow());
			r = r.chiuso(13);
			assertFalse(r.libero(13 + Ragazzo.RIPOSA - 1));
			assertTrue(r.libero(13 + Ragazzo.RIPOSA));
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
		String d = "trapani_mafia.ombre.dicerie.", c = "trapani_mafia.ombre.confidenze.", b = "trapani_mafia.ombre.ponte.";
		for (int k = 0; k < 3; k++) {
			all.addAll(List.of(d + "dico." + k, c + "dico." + k, c + "sms." + k, b + "altri." + k, b + "sagrato." + k, Silenzio.T + "cosa." + k, Ragazzi.T + "sms." + k));
		}
		all.addAll(List.of(d + "chiede", d + "sentito", c + "chiede", b + "opzione.altri", b + "opzione.io", b + "io", Silenzio.T + "parroco", Silenzio.T + "opzione.resta", Silenzio.T + "opzione.cosa", Silenzio.T + "cenno", Ragazzi.T + "opzione", Ragazzi.T + "voce", Ragazzi.T + "mittente"));
		all.forEach(CittaTest::scritto);
		Map<String, Pagina> pages = new LinkedHashMap<>();
		for (int k = -1; k < 3; k++) {
			pages.put("silenzio" + k, PaginaCitta.silenzio(k));
			pages.put("casa" + k, PaginaCitta.ragazzo(false, k));
			pages.put("scuola" + k, PaginaCitta.ragazzo(true, k));
		}
		PagineScritte.scrive("ombre_citta", pages);
	}
}
