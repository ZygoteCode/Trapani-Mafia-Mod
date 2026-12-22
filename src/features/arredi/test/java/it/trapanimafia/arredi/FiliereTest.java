package it.trapanimafia.arredi;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Filiera;
import it.trapanimafia.provincia.Opificio;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the province makes (phase 20 [PV-19, 20, 21]): the seasons, the prices that go against the harvest, the wineries and the mills on the real map. */
class FiliereTest {
	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void theYearOfTheFields() {
		for (Filiera f : Filiera.tutte()) {
			StringBuilder months = new StringBuilder();
			Set<Integer> done = new HashSet<>();
			for (long day = 0; day < 28; day++) {
				int m = Tempo.mese(day);
				if (done.add(m)) {
					months.append(f.raccoglie(day) ? "R" : f.lavora(day) ? "l" : "·");
				}
			}
			double least = 9, most = 0, earn = 0;
			long low = Long.MAX_VALUE, high = 0;
			int years = 0;
			for (long day = 28 * 3; day < 28 * 43; day += 28) {
				double y = f.annata(day + 20);
				long q = f.quota(day + 20);
				least = Math.min(least, y);
				most = Math.max(most, y);
				low = Math.min(low, q);
				high = Math.max(high, q);
				earn += y * q;
				years++;
			}
			System.out.printf("  %-10s %s annata %.2f-%.2f, prezzo %d-%d, resa per prezzo %.2f volte l'ordinario; %s%n", f.id(), months, least, most, low, high, earn / years / f.prezzo(), f.comuni().keySet().stream().limit(4).toList());
			assertTrue(most - least > 0.1 && least >= 0.62 && most <= 1.35, f.id());
			assertTrue(earn / years / f.prezzo() > 0.9 && earn / years / f.prezzo() < 1.12, f.id() + ": a poor year is not a better one");
			f.comuni().keySet().forEach(c -> assertTrue(Comuni.IDS.contains(c), c));
		}
		for (Comuni.Profilo c : Comuni.all()) { // the trades of the profiles are all here
			for (String trade : c.filiere()) {
				if (!Set.of("turismo", "ceramica").contains(trade)) {
					assertTrue(Filiera.di(trade).comuni().containsKey(c.id()), c.id() + " " + trade);
				}
			}
		}
	}

	@Test
	void theYardsOfTheWineries() {
		long grapes = 28 * 6 + 17, olives = 28 * 6 + 21;
		while (!Filiera.di("vino").alLavoro(grapes)) {
			grapes++;
		}
		while (!Filiera.di("olio").alLavoro(olives)) {
			olives++;
		}
		int all = 0, up = 0, boards = 0;
		for (Opificio o : Opificio.tutti()) {
			CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere(o.x() + o.largo() / 2, o.z() + o.lungo() / 2, 20);
			Town town = q.town;
			int here = 0, of = 0;
			for (var s : it.trapanimafia.provincia.Opifici.cortile(o, o.cosa().equals("cantina") ? grapes : olives)) {
				boolean raised = town.raise(s);
				of++;
				here += raised ? 1 : 0;
				boards += raised && s.id().endsWith(o.cosa().equals("cantina") ? "/2" : o.cosa().equals("segheria") ? "/6" : "/1") ? 1 : 0;
			}
			all += of;
			up += here;
			System.out.println("  " + o.comune() + ", " + o.cosa() + ": " + here + " su " + of);
		}
		System.out.println("  in tutto " + up + " su " + all + ", cartelli " + boards + " su " + Opificio.tutti().size());
		assertTrue(up >= all * 0.75, up + " of " + all);
		assertTrue(boards >= Opificio.tutti().size() * 0.8, "boards " + boards);
	}

	/** Whoever changes a slab on the easel must see the whole of the other one, not four times its first quarter. */
	@Test
	void aSlabInThePlaceOfAnother() {
		var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
		var veined = blocks.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath("trapani_mafia", "cavalletto_lastra_venata"));
		var parts = new java.util.HashSet<net.minecraft.world.level.block.state.BlockState>();
		var before = new it.trapanimafia.world.live.Pieces().add("cavalletto_vuoto", 0, 60, 0, 1).blocks();
		var after = new it.trapanimafia.world.live.Pieces().add("cavalletto_lastra_venata", 0, 60, 0, 1).blocks();
		before.forEach((at, state) -> {
			parts.add(it.trapanimafia.world.live.SetUps.come(veined, state));
			org.junit.jupiter.api.Assertions.assertEquals(after.get(at), it.trapanimafia.world.live.SetUps.come(veined, state));
		});
		org.junit.jupiter.api.Assertions.assertEquals(4, parts.size());
	}

	/** Looks for the wineries and the mills in all the squares, and compares them with the data; {@code TRAPANI_OPIFICI}, any value, writes them into build/opifici.json. */
	@Test
	void theWorkshops() throws Exception {
		if (System.getenv("TRAPANI_OPIFICI") == null) {
			assertTrue(Opificio.tutti().stream().filter(o -> o.cosa().equals("cantina")).count() >= 8, "the wineries: " + Opificio.tutti().size());
			assertTrue(Opificio.tutti().stream().filter(o -> o.cosa().equals("frantoio")).count() >= 8, "the mills");
			return;
		}
		if (System.getenv("TRAPANI_OPIFICI").equals("segheria")) { // the marble works [PV-23], beside the sheds of the industrial areas and of the quarries
			JsonArray more = new JsonArray();
			Opificio.tutti().stream().filter(o -> !o.cosa().equals("segheria")).forEach(o -> add(more, o, Piazze.centro(o.comune())));
			for (String town : List.of("custonaci", "valderice")) {
				int[] at = Piazze.centro(town);
				CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
				List<int[]> stone = data.data().areas().stream().filter(a -> a.kind() == it.trapanimafia.world.city.CityEnums.AreaKind.QUARRY || a.kind() == it.trapanimafia.world.city.CityEnums.AreaKind.INDUSTRIAL)
						.map(a -> new int[] {(a.shape().minX + a.shape().maxX) / 20, (a.shape().minZ + a.shape().maxZ) / 20}).toList();
				List<Building> sheds = new ArrayList<>(data.data().buildings().stream().filter(b -> (b.kind() == BuildingKind.INDUSTRIAL || b.kind() == BuildingKind.WAREHOUSE) && b.shape().areaSquareMetres() > 400).toList());
				java.util.function.ToDoubleFunction<Building> far = b -> stone.stream().mapToDouble(s -> Math.hypot((b.shape().minX + b.shape().maxX) / 20.0 - s[0], (b.shape().minZ + b.shape().maxZ) / 20.0 - s[1])).min().orElse(9_999)
						+ Math.hypot((b.shape().minX + b.shape().maxX) / 20.0 - at[0], (b.shape().minZ + b.shape().maxZ) / 20.0 - at[1]) / 10;
				sheds.sort(Comparator.comparingDouble(far));
				System.out.println("  " + town + ": " + stone.size() + " aree, " + sheds.size() + " capannoni");
				for (Building b : sheds.stream().limit(60).toList()) {
					int x = (b.shape().minX + b.shape().maxX) / 20, z = (b.shape().minZ + b.shape().maxZ) / 20;
					Comuni.Profilo here = Comuni.at(x, z);
					Opificio found = here == null || !here.id().equals(town) ? null : Opificio.cortile(data, town, "segheria", x, z);
					if (found != null && found.largo() * found.lungo() >= 104) {
						add(more, found, at);
						break;
					}
				}
			}
			scrive(more);
			return;
		}
		if (System.getenv("TRAPANI_OPIFICI").equals("coda")) { // only the queues, for the places already known
			JsonArray same = new JsonArray();
			for (Opificio o : Opificio.tutti()) {
				CityRepository.Loaded data = CityRepository.at((int) o.arrivoX(), (int) o.arrivoZ());
				add(same, new Opificio(o.comune(), o.cosa(), o.x(), o.z(), o.largo(), o.lungo(), o.arrivoX(), o.arrivoZ(), o.arrivoVerso(), o.via(), Opificio.dietro(data, o.arrivoX(), o.arrivoZ(), o.arrivoVerso(), 3, 8.5)), Piazze.centro(o.comune()));
			}
			scrive(same);
			return;
		}
		Map<String, List<int[]>> tanks = new TreeMap<>();
		for (int c = -8; c <= 7; c++) {
			for (int r = -4; r <= 8; r++) {
				CityRepository.Loaded data = c < -4 && r < 14 && r > 3 ? null : CityRepository.square(c, r);
				for (int[] g : data == null ? List.<int[]>of() : Opificio.silos(data)) {
					Comuni.Profilo town = Comuni.at(g[0], g[1]);
					if (town != null) {
						tanks.computeIfAbsent(town.id(), k -> new ArrayList<>()).add(g);
					}
				}
			}
		}
		tanks.forEach((k, v) -> System.out.println("  silos a " + k + ": " + v.stream().sorted(Comparator.comparingInt(g -> -g[2])).limit(5).map(g -> g[2] + " a " + g[0] + "," + g[1]).toList()));
		JsonArray out = new JsonArray();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			int[] at = Piazze.centro(c.id());
			if (Filiera.di("vino").comuni().containsKey(c.id())) {
				List<int[]> own = new ArrayList<>(tanks.getOrDefault(c.id(), List.of()));
				own.sort(Comparator.comparingDouble(g -> -g[2] / (1 + Math.hypot(g[0] - at[0], g[1] - at[1]) / 5_000)));
				Opificio found = null;
				for (int[] g : own.stream().limit(8).toList()) {
					found = found == null && g[2] >= 2 ? Opificio.cortile(CityRepository.at(g[0], g[1]), c.id(), "cantina", g[0], g[1]) : found;
				}
				add(out, found, at);
			}
			if (Filiera.di("olio").comuni().containsKey(c.id())) {
				CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
				List<Building> sheds = new ArrayList<>(data.data().buildings().stream().filter(b -> (b.kind() == BuildingKind.INDUSTRIAL || b.kind() == BuildingKind.WAREHOUSE || b.kind() == BuildingKind.FARM) && b.shape().areaSquareMetres() > 260).toList());
				sheds.sort(Comparator.comparingDouble(b -> Math.abs(Math.hypot((b.shape().minX + b.shape().maxX) / 20.0 - at[0], (b.shape().minZ + b.shape().maxZ) / 20.0 - at[1]) - 1_100)));
				Opificio found = null;
				for (Building b : sheds.stream().limit(40).toList()) {
					int x = (b.shape().minX + b.shape().maxX) / 20, z = (b.shape().minZ + b.shape().maxZ) / 20;
					Comuni.Profilo here = Comuni.at(x, z);
					found = found == null && here != null && here.id().equals(c.id()) ? Opificio.cortile(data, c.id(), "frantoio", x, z) : found;
				}
				add(out, found, at);
			}
		}
		scrive(out);
	}

	private static void scrive(JsonArray out) throws Exception {
		JsonObject all = new JsonObject();
		all.addProperty("fonte", "Cortili accanto ai silos (cantine) e ai capannoni (frantoi) di OpenStreetMap (ODbL), scelti da FiliereTest: nessuna azienda vera è nominata");
		all.add("opifici", out);
		Files.writeString(Path.of("build/opifici.json"), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(all) + "\n");
	}

	private static void add(JsonArray out, Opificio o, int[] middle) {
		if (o == null) {
			return;
		}
		JsonObject j = new JsonObject();
		j.addProperty("comune", o.comune());
		j.addProperty("cosa", o.cosa());
		j.addProperty("x", o.x());
		j.addProperty("z", o.z());
		j.addProperty("largo", o.largo());
		j.addProperty("lungo", o.lungo());
		j.addProperty("ax", Math.round(o.arrivoX() * 100) / 100.0);
		j.addProperty("az", Math.round(o.arrivoZ() * 100) / 100.0);
		j.addProperty("averso", Math.round(o.arrivoVerso() * 10) / 10.0);
		j.addProperty("via", o.via());
		JsonArray queue = new JsonArray();
		for (Opificio.Posto q : o.coda()) {
			JsonArray at = new JsonArray();
			at.add(q.x());
			at.add(q.z());
			at.add(Math.round(q.yaw() * 10) / 10.0);
			queue.add(at);
		}
		j.add("coda", queue);
		out.add(j);
		System.out.printf("  %s, %s: cortile %dx%d a %d,%d (%.0f m dalla piazza), %s%n", o.comune(), o.cosa(), o.largo(), o.lungo(), o.x(), o.z(), Math.hypot(o.x() - middle[0], o.z() - middle[1]), o.via());
	}
}
