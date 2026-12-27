package it.trapanimafia.provincia.giornate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.giornate.Momento.Persona;
import it.trapanimafia.provincia.giornate.Momento.Pezzo;
import it.trapanimafia.provincia.giornate.Momento.Posto;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.route.RouteFinder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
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

/** The days of the province: that each has its words, its pieces and its place; and, when asked (TRAPANI_GIORNATE), the search of the places. */
class GiornateTest {
	private static final Path DATI = Path.of("src/features/provincia/main/resources/data/trapani_mafia/giornate");

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static final Set<AreaKind> MAI = Set.of(AreaKind.WATER, AreaKind.SALT_POND, AreaKind.CEMETERY, AreaKind.MILITARY, AreaKind.RAILWAY, AreaKind.VINEYARD, AreaKind.ORCHARD, AreaKind.FARMLAND, AreaKind.FOREST, AreaKind.PITCH);

	/** Whether something, or somebody, can stand on a column. */
	private static boolean libero(CityRepository.Loaded d, int x, int z, String ground) {
		CityData data = d.data();
		CityIndex index = d.index();
		if (ground.equals("paese") || ground.equals("banchina")) {
			return OpenGround.free(data, index, x, z, OpenGround.Where.PEOPLE);
		}
		if (!CityTerrain.land(data, x, z) || CityTerrain.built(data, index, x, z)) {
			return false;
		}
		if (ground.equals("sabbia")) { // what is on a beach stands on the sand, not on the grass behind it
			boolean sand = false;
			for (int a : index.areas(x, z, x, z)) {
				AreaKind kind = data.areas().get(a).kind();
				sand |= (kind == AreaKind.BEACH || kind == AreaKind.SAND) && data.areas().get(a).shape().containsBlock(x, z);
			}
			if (!sand) {
				return false;
			}
		}
		StreetLevels.Pick pick = StreetLevels.pick(data, index, x, z, true);
		if (pick.road() >= 0 && (StreetLevels.carriageway(data.roads().get(pick.road())) || data.roads().get(pick.road()).kind() == RoadKind.RAIL || data.roads().get(pick.road()).kind() == RoadKind.STEPS)) {
			return false;
		}
		for (int b : index.barriers(x, z, x, z)) {
			if (data.barriers().get(b).line().distance(x * 10 + 5, z * 10 + 5) < 12) {
				return false;
			}
		}
		for (int t : index.trees(x, z, x, z)) {
			var tree = data.trees().get(t);
			if (Math.abs(tree.blockX() - x) <= 1 && Math.abs(tree.blockZ() - z) <= 1) {
				return false;
			}
		}
		for (int a : index.areas(x, z, x, z)) {
			if (MAI.contains(data.areas().get(a).kind()) && data.areas().get(a).shape().containsBlock(x, z)) {
				return false;
			}
		}
		return true;
	}

	/** The columns the pieces and the people of a scene take. */
	private static List<int[]> celle(Momento m, Posto p) {
		List<int[]> out = new ArrayList<>();
		for (Pezzo q : m.pezzi()) {
			int[] at = p.cella(q.u(), q.v());
			if (q.y() > 2 || q.ruolo().equals("fondo")) {
				continue;
			}
			if (q.nome().contains(":")) {
				out.add(at);
			} else {
				new Pieces().add(q.nome(), at[0], 0, at[1], p.way() + q.giro() & 3).blocks().keySet().forEach(b -> out.add(new int[] {b.getX(), b.getZ()}));
			}
		}
		for (Persona g : m.gente()) {
			if (!m.fare().tipo().equals("cammina")) {
				double[] at = p.punto(g.u(), g.v());
				out.add(new int[] {(int) Math.floor(at[0]), (int) Math.floor(at[1])});
			}
		}
		if (out.isEmpty()) {
			out.add(new int[] {p.x(), p.z()});
		}
		return out;
	}

	private static int fondo(CityRepository.Loaded d, int x, int z) {
		return it.trapanimafia.world.geo.TrapaniGrid.SEA_SURFACE_Y - CityTerrain.fondale(d.data(), x, z, -60);
	}

	/** Whether a scene can stand there: free ground, level or nearly; what lies in the water in enough of it. */
	static boolean ci_sta(CityRepository.Loaded d, Momento m, Posto p) {
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int[] c : celle(m, p)) {
			if (!libero(d, c[0], c[1], m.terreno())) {
				return false;
			}
			int y = CityTerrain.streetY(c[0], c[1]);
			low = Math.min(low, y);
			high = Math.max(high, y);
			if (high - low > (m.terreno().equals("campagna") || m.terreno().equals("spiaggia") || m.terreno().equals("sabbia") ? 1 : 0)) {
				return false;
			}
		}
		for (Pezzo q : m.pezzi()) {
			if (q.ruolo().equals("fondo")) {
				int[] at = p.cella(q.u(), q.v());
				for (var b : new Pieces().add(q.nome(), at[0], 0, at[1], p.way() + q.giro() & 3).blocks().keySet()) {
					int deep = CityTerrain.land(d.data(), b.getX(), b.getZ()) ? 0 : fondo(d, b.getX(), b.getZ());
					if (deep < 2 || deep > 7) {
						return false;
					}
				}
			}
		}
		return true;
	}

	/** Looks for the places of those that have none yet, or of those named: TRAPANI_GIORNATE="1" or "id,id". */
	@Test
	void theirPlaces() throws IOException {
		String asked = System.getenv("TRAPANI_GIORNATE");
		if (asked == null) {
			return;
		}
		Set<String> names = Set.of(asked.split(","));
		Map<String, JsonObject> kept = new TreeMap<>();
		JsonParser.parseString(Files.readString(DATI.resolve("posti.json"))).getAsJsonObject().entrySet().forEach(e -> kept.put(e.getKey(), e.getValue().getAsJsonObject()));
		kept.keySet().removeIf(k -> Momento.di(k) == null || names.contains(k));
		List<JsonObject> todo = new ArrayList<>();
		JsonParser.parseString(Files.readString(DATI.resolve("momenti.json"))).getAsJsonArray().forEach(e -> {
			if (!kept.containsKey(e.getAsJsonObject().get("id").getAsString())) {
				todo.add(e.getAsJsonObject());
			}
		});
		Map<String, JsonObject> found = new java.util.concurrent.ConcurrentHashMap<>();
		todo.parallelStream().forEach(o -> {
			Momento m = Momento.di(o.get("id").getAsString());
			try {
				JsonObject place = cerca(m, o);
				if (place != null) {
					found.put(m.id(), place);
				}
			} catch (RuntimeException e) {
				System.out.println("POSTO " + m.id() + " errore " + e);
			}
			System.out.println("POSTO " + m.id() + " " + (found.containsKey(m.id()) ? found.get(m.id()).toString().substring(0, Math.min(90, found.get(m.id()).toString().length())) : "NESSUNO"));
		});
		kept.putAll(found);
		StringBuilder out = new StringBuilder("{\n");
		int n = 0;
		for (Map.Entry<String, JsonObject> e : kept.entrySet()) {
			out.append("\t\"").append(e.getKey()).append("\": ").append(e.getValue()).append(++n < kept.size() ? ",\n" : "\n");
		}
		Files.writeString(DATI.resolve("posti.json"), out + "}\n");
	}

	/** Whether there is room for who looks: no house for a dozen steps before the scene. */
	private static boolean largo(CityRepository.Loaded d, Momento m, Posto p) {
		for (int k = 1; !m.pezzi().isEmpty() && k <= 12; k++) {
			for (int u = -2; u <= 2; u += 2) {
				int[] at = p.cella(u, k);
				if (CityTerrain.built(d.data(), d.index(), at[0], at[1])) {
					return false;
				}
			}
		}
		return true;
	}

	/** Whether the sea is behind the scene, for who looks at it. */
	private static boolean davantiAlMare(CityRepository.Loaded d, Posto p) {
		for (int k = 5; k <= 20; k++) {
			int[] at = p.cella(0, -k);
			if (!CityTerrain.land(d.data(), at[0], at[1])) {
				return true;
			}
			if (CityTerrain.built(d.data(), d.index(), at[0], at[1])) {
				return false;
			}
		}
		return false;
	}

	private static JsonObject cerca(Momento m, JsonObject o) {
		JsonArray v = o.getAsJsonArray("vicino");
		int cx = v.get(0).getAsInt(), cz = v.get(1).getAsInt(), far = v.size() > 2 ? v.get(2).getAsInt() : 120, fixed = v.size() > 3 ? v.get(3).getAsInt() : -1;
		CityRepository.Loaded d = CityRepository.over(cx - far - 60, cz - far - 60, cx + far + 60, cz + far + 60);
		JsonObject out = new JsonObject();
		Posto best = null;
		for (int r = 0; r <= far && best == null; r += 2) {
			int steps = r == 0 ? 1 : Math.max(8, r * 2);
			for (int k = 0; k < steps && best == null; k++) {
				double a = Math.PI * 2 * k / steps;
				for (int way = 0; way < 4 && best == null; way++) {
					Posto p = new Posto(cx + (int) Math.round(Math.cos(a) * r), cz + (int) Math.round(Math.sin(a) * r), fixed >= 0 ? fixed : way, List.of(), List.of());
					if ((fixed < 0 || way == 0) && ci_sta(d, m, p) && largo(d, m, p) && (!o.has("mare") || davantiAlMare(d, p))) {
						best = p;
					}
				}
			}
		}
		if (best == null) {
			if (m.terreno().equals("spiaggia")) { // how deep it is there, to know where to put what lies on the bottom
				for (int dz = -120; dz <= 120; dz += 40) {
					StringBuilder line = new StringBuilder("  acqua z " + (cz + dz) + ":");
					for (int dx = -120; dx <= 60; dx += 6) {
						line.append(CityTerrain.land(d.data(), cx + dx, cz + dz) ? " T" : " " + fondo(d, cx + dx, cz + dz));
					}
					System.out.println("POSTO " + line);
				}
			}
			return null;
		}
		JsonArray at = new JsonArray();
		at.add(best.x());
		at.add(best.z());
		at.add(best.way());
		out.add("p", at);
		if (o.has("punti")) { // the lecterns of a visit: near where one says, on free ground, looking at the way one comes from
			JsonArray all = new JsonArray();
			for (JsonElement e : o.getAsJsonArray("punti")) {
				int px = e.getAsJsonArray().get(0).getAsInt(), pz = e.getAsJsonArray().get(1).getAsInt();
				CityRepository.Loaded here = CityRepository.over(px - 70, pz - 70, px + 70, pz + 70);
				int[] spot = null;
				for (int r = 0; r <= 45 && spot == null; r++) {
					for (int k = 0; k < Math.max(1, r * 6) && spot == null; k++) {
						double a = Math.PI * 2 * k / Math.max(1, r * 6);
						int x = px + (int) Math.round(Math.cos(a) * r), z = pz + (int) Math.round(Math.sin(a) * r);
						if (libero(here, x, z, m.terreno().equals("paese") ? "paese" : "campagna")) {
							spot = new int[] {x, z};
						}
					}
				}
				if (spot == null) {
					System.out.println("  senza leggio " + m.id() + " " + px + "," + pz);
					return null;
				}
				double tx = best.x() - spot[0], tz = best.z() - spot[1];
				JsonArray one = new JsonArray();
				one.add(spot[0]);
				one.add(spot[1]);
				one.add(Math.abs(tx) > Math.abs(tz) ? tx > 0 ? 1 : 3 : tz > 0 ? 2 : 0);
				all.add(one);
			}
			out.add("punti", all);
		}
		if (o.has("cammino")) {
			List<int[]> stops = new ArrayList<>();
			o.getAsJsonArray("cammino").forEach(e -> stops.add(new int[] {e.getAsJsonArray().get(0).getAsInt(), e.getAsJsonArray().get(1).getAsInt()}));
			int x0 = stops.stream().mapToInt(s -> s[0]).min().getAsInt(), x1 = stops.stream().mapToInt(s -> s[0]).max().getAsInt(), z0 = stops.stream().mapToInt(s -> s[1]).min().getAsInt(), z1 = stops.stream().mapToInt(s -> s[1]).max().getAsInt();
			CityRepository.Loaded way = CityRepository.over(x0 - 200, z0 - 200, x1 + 200, z1 + 200);
			List<double[]> line = RouteFinder.route(way.data(), way.index(), stops);
			if (line.size() < 2) {
				System.out.println("  senza strada " + m.id());
				return null;
			}
			JsonArray all = new JsonArray();
			double[] last = null;
			for (double[] q : line) {
				if (last == null || Math.hypot(q[0] - last[0], q[1] - last[1]) > 3 || q == line.getLast()) {
					JsonArray one = new JsonArray();
					one.add(Math.round(q[0] * 10) / 10.0);
					one.add(Math.round(q[1] * 10) / 10.0);
					all.add(one);
					last = q;
				}
			}
			out.add("linea", all);
		}
		return out;
	}

	/** Each has a place, on ground where it can stand, in its own town. */
	@Test
	void whereTheyAre() {
		List<String> without = new ArrayList<>(), tight = new ArrayList<>();
		for (Momento m : Momento.tutti().values()) {
			Posto p = m.posto();
			if (p == null) {
				without.add(m.id());
				continue;
			}
			CityRepository.Loaded d = CityRepository.over(p.x() - 80, p.z() - 80, p.x() + 80, p.z() + 80);
			if (!ci_sta(d, m, p)) {
				tight.add(m.id());
			}
			assertFalse(Giornate.allestimento(m).isEmpty() && m.gente().isEmpty(), m.id() + ": nothing to see");
			if (m.fare().tipo().equals("cammina")) {
				assertTrue(p.linea().size() > 1, m.id());
				assertTrue(Giornate.lunga(p.linea()) / Giornate.PASSO + 0.5 <= m.alle() - m.dalle(), m.id() + ": " + Math.round(Giornate.lunga(p.linea())) + " blocks are too many for its hours");
			}
			if (m.pezzi().stream().noneMatch(q -> q.scheda() >= 0)) {
				assertEquals(m.schede(), p.punti().size(), m.id() + ": a lectern for each card");
			}
		}
		assertTrue(without.isEmpty(), "without a place: " + without);
		assertTrue(tight.isEmpty(), "no room any more (TRAPANI_GIORNATE=" + String.join(",", tight) + " looks for it again)");
	}

	/** Nobody stands on a table or inside a stall: a piece may be wider than its first block. */
	@Test
	void nobodyStandsOnTheTables() {
		List<String> wrong = new ArrayList<>();
		for (Momento m : Momento.tutti().values()) {
			if (m.fare().tipo().equals("cammina")) {
				continue;
			}
			Posto p = m.posto() == null ? new Posto(0, 0, 0, List.of(), List.of()) : m.posto();
			Map<Long, String> taken = new LinkedHashMap<>();
			for (Pezzo q : m.pezzi()) {
				if (q.y() > 1 || q.ruolo().equals("fondo") || q.nome().contains(":")) {
					continue;
				}
				int[] at = p.cella(q.u(), q.v());
				new Pieces().add(q.nome(), at[0], q.y(), at[1], p.way() + q.giro() & 3).blocks().forEach((b, state) -> {
					var shape = state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, b);
					if (b.getY() < 2 && !shape.isEmpty() && b.getY() + shape.max(net.minecraft.core.Direction.Axis.Y) > 0.3) {
						taken.putIfAbsent((long) b.getX() << 32 | b.getZ() & 0xFFFFFFFFL, q.nome());
					}
				});
			}
			for (int k = 0; k < m.gente().size(); k++) {
				Persona g = m.gente().get(k);
				double[] at = p.punto(g.u(), g.v());
				String on = taken.get((long) (int) Math.floor(at[0]) << 32 | (int) Math.floor(at[1]) & 0xFFFFFFFFL);
				if (on != null) {
					wrong.add(m.id() + " " + k + " " + g.u() + "," + g.v() + " " + on);
				}
			}
		}
		wrong.forEach(w -> System.out.println("  SOPRA " + w));
		assertTrue(wrong.isEmpty(), wrong.size() + " stand on something: " + wrong);
	}

	/** Its days, its hours, its words in the three languages, and what one does there holds together. */
	@Test
	void everythingIsTold() {
		int days = 0;
		for (Momento m : Momento.tutti().values()) {
			assertNotNull(Comuni.of(m.comune()), m.id());
			assertTrue(m.dalle() >= 0 && m.dalle() < m.alle() && m.alle() <= 24, m.id());
			if (m.se().isEmpty()) {
				assertTrue(m.prossimo(CityCalendar.CYCLE) >= 0, m.id() + " never comes");
			}
			for (String c : m.se().split("\\+")) { // a story goes on from something that is there
				if (c.contains(":")) {
					assertNotNull(Momento.di(c.substring(c.indexOf(':') + 1)), m.id() + ": " + c);
				}
			}
			days += m.sempre() ? 0 : 1;
			List<String> words = new ArrayList<>(List.of("nome", "che", "fatto"));
			for (int k = 0; k < m.frasi(); k++) {
				words.add("frase." + k);
			}
			for (int k = 0; k < m.schede(); k++) {
				words.add("scheda." + k);
				words.add("scheda." + k + ".titolo");
			}
			if (m.giornale()) {
				words.add("giornale");
			}
			long a = m.pezzi().stream().filter(q -> q.ruolo().equals("a")).count(), b = m.pezzi().stream().filter(q -> q.ruolo().equals("b")).count(), l = m.pezzi().stream().filter(q -> q.ruolo().equals("l")).count();
			switch (m.fare().tipo()) {
				case "porta" -> {
					assertTrue(a > 0 && b > 0 && m.fare().volte() > 0, m.id());
					words.addAll(List.of("tasto", "comincia", "preso", "prima", "messo"));
				}
				case "lavora" -> {
					assertTrue(l >= m.fare().volte() && m.fare().volte() > 0, m.id());
					words.addAll(List.of("tasto", "comincia", "messo"));
				}
				case "assaggia" -> {
					words.add("tasto");
					cosa(m, m.fare().dato());
				}
				case "ascolta" -> {
					words.add("tasto");
					assertFalse(m.gente().isEmpty(), m.id());
					for (int k = 0; k < m.fare().volte(); k++) {
						words.add("racconto." + k);
					}
				}
				case "cammina" -> {
					words.addAll(List.of("tasto", "comincia"));
					for (int k = 0; k < m.fare().volte(); k++) {
						words.add("tappa." + k);
					}
				}
				case "scegli" -> {
					assertTrue(m.fare().scelte().size() >= 2, m.id());
					for (int k = 0; k < m.fare().scelte().size(); k++) {
						words.add("scelta." + k);
						words.add("esito." + k);
						if (m.fare().scelte().get(k).dopo() > 0) {
							words.add("dopo." + k);
						}
					}
				}
				case "barca" -> {
					words.add("tasto");
					assertNotNull(Momento.di(m.fare().dato()), m.id() + ": " + m.fare().dato());
				}
				case "gara" -> assertEquals("cronoscalata", m.fare().dato());
				case "gioco" -> {
					words.add("tasto");
					assertFalse(m.fare().dato().isEmpty(), m.id());
					for (int k = 0; k < m.fare().volte(); k++) { // what is told afterwards
						words.add("racconto." + k);
					}
				}
				case "classifica" -> assertTrue(m.frasi() > 0);
				case "" -> assertTrue(m.schede() > 0 || m.frasi() > 0, m.id() + ": nothing to do");
				default -> throw new AssertionError(m.id() + ": " + m.fare().tipo());
			}
			for (String w : words) {
				for (String lang : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
					String text = ModLang.text(lang, m.chiave(w));
					assertFalse(text.isEmpty() || text.equals(m.chiave(w)), lang + " " + m.chiave(w));
				}
			}
			if (!m.premio().dato().isEmpty()) {
				cosa(m, m.premio().dato());
			}
			if (!m.premio().associazione().isEmpty()) {
				it.trapanimafia.provincia.Associazioni.Tipo.valueOf(m.premio().associazione());
			}
		}
		System.out.println("  giornate: " + Momento.tutti().size() + ", di cui " + days + " in un giorno loro");
	}

	/** What is given is a thing of the mod: it has its name. */
	private static void cosa(Momento m, String item) {
		String key = "item.trapani_mafia." + item, block = "block.trapani_mafia." + item;
		assertTrue(!ModLang.text(ModLang.ITALIAN, key).equals(key) || !ModLang.text(ModLang.ITALIAN, block).equals(block), m.id() + ": " + item);
	}

	/** The pages, to be looked at. */
	@Test
	void thePages() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("app", PaginaGiornate.prima(PaginaGiornate.prossimi(40, 0, 0, false), 40, new HashSet<>()));
		out.put("posti", PaginaGiornate.posti(PaginaGiornate.prossimi(40, 0, 0, true), new HashSet<>()));
		out.put("visti", PaginaGiornate.visti(new HashSet<>()));
		for (Momento m : Momento.tutti().values()) {
			out.put(m.id(), PaginaGiornate.foglio(m, true, -1, -1, false));
			for (int k = 0; k < m.schede(); k++) {
				out.put(m.id() + "_" + k, PaginaGiornate.scheda(m, k, k + 1));
			}
		}
		PagineScritte.scrive("giornate", out);
		assertTrue(out.size() > Momento.tutti().size());
	}

	/** A string of bulbs is not in the air by itself: it goes up with its pole, once (phase 32). */
	@Test
	void whatHangsGoesUpWithItsPole() {
		int hung = 0;
		for (Momento m : Momento.tutti().values()) {
			if (m.posto() == null || m.fare().tipo().equals("cammina")) {
				continue;
			}
			List<it.trapanimafia.world.live.SetUps.SetUp> all = Giornate.allestimento(m);
			for (Pezzo q : m.pezzi()) {
				if (Giornate.regge(m, q) == null) {
					assertTrue(q.y() < 2 || q.ruolo().startsWith("fondo"), m.id() + ": " + q.nome() + " hangs from nothing");
					continue;
				}
				hung++;
				int[] at = m.posto().cella(q.u(), q.v());
				long many = all.stream().filter(s -> s.blocks().get().keySet().stream().anyMatch(b -> b.getX() == at[0] && b.getZ() == at[1] && b.getY() == CityTerrain.standY(at[0], at[1]) + q.y())).count();
				assertTrue(many == 1, m.id() + ": " + q.nome() + " goes up " + many + " times");
			}
		}
		assertTrue(hung > 0);
	}
}
