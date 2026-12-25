package it.trapanimafia.arredi;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.events.processioni.FestaPaese;
import it.trapanimafia.events.processioni.Percorso;
import it.trapanimafia.events.processioni.Rito;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The feasts of the patrons of the towns (phase 20 [PV-25]). */
class FestaPaeseTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	/** {@code TRAPANI_FESTE=1}: looks for the church and the way of every town, into build/paesi.json (processioni/paesi.json of the resources). */
	@Test
	void theWays() throws Exception {
		if (System.getenv("TRAPANI_FESTE") == null) {
			return;
		}
		Map<String, JsonObject> found = new ConcurrentHashMap<>();
		Comuni.all().parallelStream().filter(c -> !c.id().equals("trapani")).forEach(c -> {
			int[] at = Piazze.centro(c.id());
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			// the largest church near the middle: that of the feast, in most towns
			List<Building> churches = data.data().buildings().stream().filter(b -> b.kind().isReligious() && Math.hypot(mx(b) - at[0], mz(b) - at[1]) < 900)
					.sorted(Comparator.comparingDouble(b -> -b.shape().areaSquareMetres() / (1 + Math.hypot(mx(b) - at[0], mz(b) - at[1]) / 400))).limit(4).toList();
			// where the map has no church as a building there is still its name: the nearest one, however far
			List<int[]> named = churches.isEmpty() ? data.data().pois().stream().filter(p -> p.kind() == PoiKind.PLACE_OF_WORSHIP && Comuni.at(p.blockX(), p.blockZ()) == c).map(p -> new int[] {p.blockX(), p.blockZ()})
					.sorted(Comparator.comparingDouble(p -> Math.hypot(p[0] - at[0], p[1] - at[1]))).limit(3).toList() : churches.stream().map(b -> new int[] {mx(b), mz(b)}).toList();
			if (named.isEmpty()) { // and where there is not even that, from the square
				named = List.of(at);
			}
			for (int n = 0; n < named.size(); n++) {
				int[] middle = named.get(n), town = Math.hypot(middle[0] - at[0], middle[1] - at[1]) < 900 ? at : middle;
				Poi poi = data.data().pois().stream().filter(p -> p.kind() == PoiKind.PLACE_OF_WORSHIP && Math.hypot(p.blockX() - middle[0], p.blockZ() - middle[1]) < 40).min(Comparator.comparingDouble(p -> Math.hypot(p.blockX() - middle[0], p.blockZ() - middle[1]))).orElse(null);
				int[] door = porta(data, churches.isEmpty() ? null : churches.get(n), middle);
				if (door == null) {
					continue;
				}
				List<double[]> line = Percorso.trova(data, middle, new int[] {(middle[0] + town[0]) / 2, (middle[1] + town[1]) / 2}, door);
				if (line == null) {
					continue;
				}
				JsonObject o = new JsonObject();
				o.addProperty("chiesa", poi == null ? "" : data.data().string(poi.name()) == null ? "" : data.data().string(poi.name()));
				JsonArray points = new JsonArray();
				double length = 0;
				double[] last = null;
				for (double[] p : line) {
					JsonArray one = new JsonArray();
					one.add(Math.round(p[0] * 10) / 10.0);
					one.add(Math.round(p[1] * 10) / 10.0);
					points.add(one);
					length += last == null ? 0 : Math.hypot(p[0] - last[0], p[1] - last[1]);
					last = p;
				}
				o.add("linea", points);
				found.put(c.id(), o);
				System.out.printf("  %s: %s, %.0f metri di giro, %d punti%n", c.nome(), o.get("chiesa").getAsString(), length, line.size());
				return;
			}
			System.out.println("  " + c.nome() + ": niente (" + churches.size() + " chiese)");
		});
		JsonObject all = new JsonObject();
		all.addProperty("_", "Giri trovati da FestaPaeseTest (TRAPANI_FESTE=1) sulle strade di OpenStreetMap (ODbL): l'itinerario è del gioco, non quello della processione vera");
		new TreeMap<>(found).forEach(all::add);
		Files.writeString(Path.of("build/paesi.json"), new GsonBuilder().disableHtmlEscaping().create().toJson(all).replace("\"},\"", "\"},\n\"").replace("},\"", "},\n\"") + "\n");
	}

	/** {@code TRAPANI_FESTE=erice}: the way of the Misteri of Erice, by the streets of the real one, added to the file without touching the others. */
	@Test
	void theMisteriOfErice() throws Exception {
		if (!"erice".equals(System.getenv("TRAPANI_FESTE"))) {
			return;
		}
		CityRepository.Loaded data = CityRepository.at(6690, -1943);
		int[] door = {6702, -1945}, church = {6720, -1949};
		List<it.trapanimafia.world.route.StreetRoute.Step> steps = new java.util.ArrayList<>();
		steps.add(it.trapanimafia.world.route.StreetRoute.Step.at(door[0], door[1]));
		for (String s : List.of("Via San Francesco", "Via Vittorio Emanuele", "@6245,-1935", "Via Vito Carvini", "Via Tommaso Guarrasi", "@6540,-2106", "Via Vittorio Emanuele", "Via Generale Giuseppe Salerno", "@6499,-1999", "Via Giuseppe Fontana",
				"Via Antonio Cordici", "Via Gian Filippo Guarnotti")) {
			steps.add(s.startsWith("@") ? it.trapanimafia.world.route.StreetRoute.Step.at(Integer.parseInt(s.substring(1, s.indexOf(','))), Integer.parseInt(s.substring(s.indexOf(',') + 1))) : it.trapanimafia.world.route.StreetRoute.Step.street(s));
		}
		steps.add(it.trapanimafia.world.route.StreetRoute.Step.at(door[0], door[1]));
		var way = it.trapanimafia.world.route.StreetRoute.follow(data.data(), data.index(), steps);
		JsonArray points = new JsonArray();
		List<double[]> line = new java.util.ArrayList<>();
		line.add(new double[] {church[0], church[1]});
		line.addAll(way.line());
		line.add(new double[] {church[0], church[1]});
		for (double[] p : Percorso.pulita(line)) {
			JsonArray one = new JsonArray();
			one.add(Math.round(p[0] * 10) / 10.0);
			one.add(Math.round(p[1] * 10) / 10.0);
			points.add(one);
		}
		JsonObject o = new JsonObject();
		o.addProperty("chiesa", "Chiesa di San Giuliano");
		o.add("linea", points);
		Path file = Path.of("src/features/events/main/resources/data/trapani_mafia/processioni/paesi.json");
		JsonObject all = com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		all.add("misteri_erice", o);
		Files.writeString(file, new GsonBuilder().disableHtmlEscaping().create().toJson(all).replace("},\"", "},\n\"") + "\n");
		System.out.println("  Misteri di Erice: " + Math.round(way.length()) + " metri, " + points.size() + " punti, passi " + java.util.Arrays.toString(way.steps()));
	}

	private static int mx(Building b) {
		return (b.shape().minX + b.shape().maxX) / 20;
	}

	private static int mz(Building b) {
		return (b.shape().minZ + b.shape().maxZ) / 20;
	}

	/** Where one comes out of a church: the door of its lot when it has one, else the open ground nearest to it towards the middle of the town. */
	private static int[] porta(CityRepository.Loaded data, Building church, int[] middle) {
		if (church != null && !church.lots().isEmpty() && church.lots().getFirst().doorX() != Integer.MIN_VALUE) {
			return new int[] {church.lots().getFirst().doorX(), church.lots().getFirst().doorZ()};
		}
		var hit = it.trapanimafia.world.CityLocator.nearestStreet(data, middle[0], middle[1], 60);
		return hit == null ? null : new int[] {hit.x(), hit.z()};
	}

	@Test
	void everyTownHasItsFeast() {
		int arches = 0, up = 0, all = 0;
		assertTrue(Rito.paesi().size() >= 20 || System.getenv("TRAPANI_FESTE") != null, "the towns with a way: " + Rito.paesi().size());
		for (Rito r : Rito.paesi()) {
			Percorso way = Percorso.paese(r.paese.id());
			assertTrue(way.length() > 380 && way.length() < 1_500, r + " " + way.length());
			double[] door = way.point(0, 0), end = way.point(way.length(), 0);
			assertEquals(0, Math.hypot(door[0] - end[0], door[1] - end[1]), 3, "back into the same church");
			int[] days = {0, 0};
			for (long day = 28; day < 56; day++) {
				days[0] += r.on(day) ? 1 : 0;
			}
			assertEquals(1, days[0], r + ": once a year");
			long day = 28 + r.paese.patrono().ciclo();
			CityRepository.Loaded data = CityRepository.at((int) door[0], (int) door[1]);
			Town town = new CaseEuroTest.Quartiere((int) door[0], (int) door[1], 150).town;
			int here = 0, of = 0;
			for (var s : FestaPaese.allestimenti(r, data, day)) {
				if (Math.hypot(s.x() - door[0], s.z() - door[1]) > 130) {
					continue;
				}
				boolean raised = town.raise(s);
				of++;
				here += raised ? 1 : 0;
				arches += raised && s.id().contains("/arco/") ? 1 : 0;
			}
			up += here;
			all += of;
			System.out.println("  " + r.paese.nome() + " (" + r.paese.patrono().nome() + ", " + r.gruppi.getFirst() + "): " + here + " su " + of + ", giro di " + Math.round(way.length()) + " m");
		}
		System.out.println("  in tutto " + up + " su " + all + ", archi " + arches);
		assertTrue(up >= all * 0.8 && arches >= Rito.paesi().size() * 3, up + " of " + all + ", arches " + arches);
	}
}
