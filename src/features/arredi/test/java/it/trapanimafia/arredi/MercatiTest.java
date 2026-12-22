package it.trapanimafia.arredi;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Fairs;
import it.trapanimafia.world.live.Mercati;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The weekly markets of the towns (phase 20 [PV-24]). */
class MercatiTest {
	/** The town, the day of the week, whether it is the real one, the company, how many stalls at most. */
	private record Riga(String comune, int giorno, boolean vero, int giro, int banchi) {
	}

	/** Where the market of Erice is: not on the mountain but down in Casa Santa, about Piazza Lucca. */
	private static final int[] CASA_SANTA = piazza("Piazza Lucca", 3_400, -400);

	private static int[] piazza(String name, int x, int z) {
		var data = CityRepository.get().data();
		return data.roads().stream().filter(r -> name.equals(data.string(r.name()))).findFirst().map(r -> new int[] {r.line().x(0) / 10, r.line().z(0) / 10}).orElse(new int[] {x, z});
	}

	private static final List<Riga> CALENDARIO = List.of(
			new Riga("erice", 0, true, 0, 18), new Riga("marsala", 1, true, 0, 24), new Riga("mazara_del_vallo", 2, true, 0, 24), new Riga("petrosino", 3, false, 0, 14), new Riga("san_vito_lo_capo", 4, true, 0, 14), new Riga("custonaci", 5, false, 0, 12),
			new Riga("partanna", 0, false, 1, 16), new Riga("castelvetrano", 1, true, 1, 24), new Riga("alcamo", 2, true, 1, 24), new Riga("campobello_di_mazara", 3, false, 1, 16), new Riga("calatafimi_segesta", 4, true, 1, 14), new Riga("castellammare_del_golfo", 5, true, 1, 20),
			new Riga("santa_ninfa", 0, false, 2, 12), new Riga("valderice", 1, false, 2, 16), new Riga("buseto_palizzolo", 2, false, 2, 10), new Riga("gibellina", 3, false, 2, 12), new Riga("paceco", 4, false, 2, 16), new Riga("salemi", 5, true, 2, 16));

	@BeforeAll
	static void register() throws Exception {
		CaseEuroTest.load();
	}

	/** {@code TRAPANI_MERCATI=1} looks for the places again and writes build/mercati.json. */
	@Test
	void whereTheyStand() throws Exception {
		if (System.getenv("TRAPANI_MERCATI") == null || System.getenv("TRAPANI_MERCATI").equals("libera")) {
			return;
		}
		// a name instead of 1: only that town, the others as they are
		String only = System.getenv("TRAPANI_MERCATI");
		List<JsonObject> found = CALENDARIO.parallelStream().map(r -> {
			if (!only.equals("1") && !only.equals(r.comune)) {
				for (var e : Comuni.json("mercati").getAsJsonArray("mercati")) {
					if (e.getAsJsonObject().get("comune").getAsString().equals(r.comune)) {
						return e.getAsJsonObject();
					}
				}
			}
			int[] at = r.comune.equals("erice") ? CASA_SANTA : Piazze.centro(r.comune);
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			List<int[]> places = new ArrayList<>(Mercati.trova(data, at[0], at[1], r.banchi));
			System.out.println("  " + r.comune + ": " + places.size() + " posti" + (places.isEmpty() ? "" : " a " + (int) Math.hypot(places.getFirst()[0] - at[0], places.getFirst()[2] - at[1]) + " m dalla piazza, " + Arrays.toString(places.getFirst())));
			if (places.size() < 7) {
				return null;
			}
			JsonObject o = new JsonObject();
			o.addProperty("comune", r.comune);
			o.addProperty("giorno", r.giorno);
			o.addProperty("vero", r.vero);
			o.addProperty("giro", r.giro);
			o.add("mio", numbers(places.removeLast()));
			JsonArray all = new JsonArray();
			places.forEach(p -> all.add(numbers(p)));
			o.add("banchi", all);
			return o;
		}).filter(java.util.Objects::nonNull).toList();
		scrive(found);
	}

	private static void scrive(List<JsonObject> found) {
		JsonObject file = new JsonObject();
		file.addProperty("fonte", "Posti trovati da MercatiTest sulle piazze e sui parcheggi di OpenStreetMap (ODbL); giorno vero dove 'vero' è true (elenco pubblico dei mercati settimanali, eventiesagre.it, schede 2021-2026), negli altri comuni è del gioco");
		JsonArray list = new JsonArray();
		found.forEach(list::add);
		file.add("mercati", list);
		try {
			Files.writeString(Path.of("build/mercati.json"), new GsonBuilder().disableHtmlEscaping().create().toJson(file).replace("{\"comune\"", "\n{\"comune\"") + "\n");
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static JsonArray numbers(int[] all) {
		JsonArray out = new JsonArray();
		for (int n : all) {
			out.add(n);
		}
		return out;
	}

	@Test
	void everyStallHasRoomAndNobodyIsInTwoPlaces() {
		Fairs.register();
		assertTrue(Mercati.tutti().size() >= 14 || System.getenv("TRAPANI_MERCATI") != null, "the markets: " + Mercati.tutti().size());
		int all = 0, up = 0;
		List<JsonObject> clean = new ArrayList<>();
		for (Mercati.Mercato m : Mercati.tutti()) {
			Riga r = CALENDARIO.stream().filter(q -> q.comune.equals(m.comune())).findFirst().orElseThrow();
			assertEquals(r.giorno, m.giorno());
			assertTrue(Comuni.of(m.comune()) != null && m.banchi().size() >= 6, m.comune());
			int[] middle = m.banchi().get(m.banchi().size() / 2);
			Town town = new CaseEuroTest.Quartiere(middle[0], middle[2], 60).town;
			int here = 0;
			List<int[]> good = new ArrayList<>();
			boolean mine = town.raise(new it.trapanimafia.world.live.SetUps.SetUp("mio", m.mio()[0], m.mio()[2], 7, 13,
					() -> new it.trapanimafia.world.live.Pieces().add("banco_mio", m.mio()[0], m.mio()[1] + 1, m.mio()[2], m.mio()[3]).blocks()));
			for (var s : m.fiera().stalls()) {
				boolean raised = town.raise(new it.trapanimafia.world.live.SetUps.SetUp(s.id(), s.x(), s.z(), 7, 13, () -> MercatiTest.pezzi(m, s)));
				here += raised ? 1 : 0;
				if (raised) {
					good.add(m.banchi().get(s.number()));
				}
			}
			JsonObject o = new JsonObject();
			o.addProperty("comune", m.comune());
			o.addProperty("giorno", m.giorno());
			o.addProperty("vero", m.vero());
			o.addProperty("giro", m.giro());
			o.add("mio", numbers(mine ? m.mio() : good.removeLast()));
			JsonArray places = new JsonArray();
			good.forEach(p -> places.add(numbers(p)));
			o.add("banchi", places);
			clean.add(o);
			if (System.getenv("TRAPANI_MERCATI") == null) {
				assertTrue(mine, "the place to let at " + m.comune());
			}
			all += m.banchi().size();
			up += here;
			System.out.println("  " + m.comune() + ": " + here + " banchi su " + m.banchi().size() + ", " + m.fiera().lanes().size() + " corsie");
		}
		System.out.println("  in tutto " + up + " su " + all);
		if ("libera".equals(System.getenv("TRAPANI_MERCATI"))) { // only the stalls that stand in the city as it is built, lamp posts and trees included
			scrive(clean);
			return;
		}
		assertTrue(up >= all * 0.95, up + " of " + all);
		for (long day = 0; day < 56; day++) {
			Set<Integer> companies = new HashSet<>();
			for (Mercati.Mercato m : Mercati.tutti()) {
				if (m.oggi(day)) {
					assertTrue(companies.add(m.giro()), "two towns at once on day " + day);
					assertTrue(CityCalendar.weekday(day) < 6);
				}
			}
		}
	}

	private static java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> pezzi(Mercati.Mercato m, it.trapanimafia.world.live.Fair.Stall s) {
		return m.allestimento(s);
	}
}
