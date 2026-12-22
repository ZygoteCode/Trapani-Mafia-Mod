package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Folla;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.AlMare;
import it.trapanimafia.provincia.Navetta;
import it.trapanimafia.provincia.NavettaPlan;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.Lidi;
import it.trapanimafia.world.live.SetUps;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The summer of the towns by the sea on the real streets (phase 20 [PV-18]): the crowd of the year, the lidi of every beach, the shuttle, the boards of who has no room left. */
class TurismoTest {
	/** A Sunday of June, the middle of August, a day of February. */
	private static final int GIUGNO = 13, AGOSTO = 16, FEBBRAIO = 1;

	@BeforeAll
	static void load() throws Exception {
		CaseEuroTest.load();
	}

	@Test
	void theCurveOfTheYear() {
		Map<String, String> out = new TreeMap<>();
		for (Comuni.Profilo c : Comuni.all()) {
			double year = 0, summer = 0;
			int most = 0, full = 0;
			for (long day = 0; day < 28 * 12; day++) {
				int f = Folla.di(c, day);
				int m = Tempo.mese(day);
				year += f;
				summer += m == 7 || m == 8 ? f : 0;
				most = Math.max(most, f);
				full += f >= Folla.PIENO ? 1 : 0;
				assertTrue(f >= 0 && f <= 135 && Folla.posti(c, day, 12) <= 97);
			}
			out.put(c.id(), String.format("luglio e agosto %.0f%% dell'anno, il giorno più pieno %d, giorni pieni all'anno %.1f, coda %d min", 100 * summer / year, most, full / 12.0, Folla.coda(c, 28 * 40 + AGOSTO, 10.5)));
			if (Folla.meta(c)) {
				assertTrue(summer / year > 0.3 && summer / year < 0.46, c.id() + " " + summer / year); // 38% by the figures of the province
			}
		}
		out.forEach((k, v) -> System.out.println("  " + k + ": " + v));
		Comuni.Profilo svito = Comuni.of("san_vito_lo_capo");
		assertTrue(Folla.di(svito, 28 * 40 + FEBBRAIO) < 25);
		assertTrue(Folla.ora(3) < Folla.ora(9) && Folla.ora(9) < Folla.ora(13) && Folla.ora(21) < 1);
	}

	/** Works out the sea of every comune from the beaches of all the squares, and compares it with the data; {@code TRAPANI_MARINE}, any value, writes it into build/marine.json. */
	@Test
	void theSeaOfEveryTown() throws Exception {
		Map<String, List<Lidi.Stretch>> sand = new java.util.concurrent.ConcurrentHashMap<>();
		List<int[]> squares = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (Folla.meta(c) && !List.of("trapani", "erice", "valderice").contains(c.id())) {
				int[] at = Piazze.centro(c.id());
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						int q = Math.floorDiv(at[0], CityRepository.SIDE) + dx, r = Math.floorDiv(at[1], CityRepository.SIDE) + dz;
						if (squares.stream().noneMatch(s -> s[0] == q && s[1] == r)) {
							squares.add(new int[] {q, r});
						}
					}
				}
			}
		}
		for (int[] q : squares) {
			CityRepository.Loaded data = CityRepository.square(q[0], q[1]);
			for (Lidi.Stretch b : data == null ? List.<Lidi.Stretch>of() : Lidi.all(data.data(), data.index())) {
				Comuni.Profilo c = Comuni.at(b.x, b.z);
				if (c != null) {
					sand.computeIfAbsent(c.id(), k -> new ArrayList<>()).add(b);
				}
			}
		}
		com.google.gson.JsonObject found = new com.google.gson.JsonObject();
		for (Comuni.Profilo c : Comuni.all()) {
			List<Lidi.Stretch> own = sand.getOrDefault(c.id(), List.of());
			if (!Folla.meta(c) || own.isEmpty() || c.id().equals("trapani")) {
				continue;
			}
			int[] at = Piazze.centro(c.id());
			Lidi.Stretch best = null;
			double most = -1;
			int many = 0;
			for (Lidi.Stretch b : own) {
				int about = own.stream().filter(o -> Math.hypot(o.x - b.x, o.z - b.z) < 700).mapToInt(Lidi.Stretch::umbrellas).sum();
				double worth = about / (1 + Math.hypot(b.x - at[0], b.z - at[1]) / 6_000);
				if (worth > most) {
					most = worth;
					best = b;
					many = about;
				}
			}
			com.google.gson.JsonObject o = new com.google.gson.JsonObject();
			o.addProperty("x", best.x);
			o.addProperty("z", best.z);
			o.addProperty("ombrelloni", many);
			found.add(c.id(), o);
			System.out.printf("  %s: %d tratti (%d lidi), %d ombrelloni in tutto; la marina a %.0f m dalla piazza, con %d ombrelloni%n", c.nome(), own.size(), own.stream().filter(b -> b.lido).count(), own.stream().mapToInt(Lidi.Stretch::umbrellas).sum(),
					Math.hypot(best.x - at[0], best.z - at[1]), many);
			if (System.getenv("TRAPANI_MARINE") == null) {
				it.trapanimafia.core.provincia.Marine.Marina m = it.trapanimafia.core.provincia.Marine.di(c.id());
				assertTrue(m != null && Math.hypot(m.x() - best.x, m.z() - best.z) < 400, c.id() + ": the data are old, write them again");
			}
		}
		if (System.getenv("TRAPANI_MARINE") != null) {
			com.google.gson.JsonObject all = new com.google.gson.JsonObject();
			all.addProperty("fonte", "Il punto di mezzo della spiaggia con più ombrelloni di ogni comune, ricavato dalle spiagge di OpenStreetMap (ODbL) da TurismoTest");
			all.add("marine", found);
			java.nio.file.Files.writeString(java.nio.file.Path.of("build/marine.json"), new com.google.gson.GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(all) + "\n");
		}
	}

	@Test
	void whatTheMayorsDo() {
		StatoProvincia s = StatoProvincia.nuovo(28 * 4);
		Map<String, Integer> did = new TreeMap<>();
		int shuttles = 0;
		for (long day = 28 * 4 + 1; day < 28 * 12; day++) {
			s.fino(day);
			long today = day;
			s.fatti.stream().filter(f -> f.giorno() == today && f.tipo().startsWith("turismo")).forEach(f -> did.merge(f.tipo(), 1, Integer::sum));
			shuttles += s.turismo.misure.values().stream().filter(m -> m.contains("navetta")).count();
			if (Tempo.mese(day) <= 4) {
				assertTrue(s.turismo.misure.isEmpty(), "put away in the winter");
			}
		}
		System.out.println("  in otto anni: " + did + ", giorni di navetta " + shuttles);
		assertTrue(did.getOrDefault("turismo_misure", 0) + did.getOrDefault("turismo_navetta", 0) >= 8 && did.getOrDefault("turismo_fine", 0) >= 8);
		StatoProvincia again = StatoProvincia.leggi(s.scrivi());
		assertEquals(s.turismo.misure, again.turismo.misure);
	}

	@Test
	void theBeachesOfTheProvince() {
		int lidi = 0, umbrellas = 0, carts = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (!Folla.meta(c) || c.id().equals("trapani")) {
				continue;
			}
			var sea = it.trapanimafia.core.provincia.Marine.di(c.id());
			if (sea == null) {
				continue;
			}
			int[] at = {sea.x(), sea.z()};
			CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
			List<Lidi.Stretch> near = Lidi.all(data.data(), data.index()).stream().filter(b -> Math.hypot(b.x - at[0], b.z - at[1]) < 2_500).toList();
			int own = (int) near.stream().filter(b -> b.lido).count(), many = near.stream().mapToInt(Lidi.Stretch::umbrellas).sum();
			lidi += own;
			umbrellas += many;
			carts += (int) near.stream().filter(b -> b.carretto != null).count();
			System.out.printf("  %s: %d lidi, %d tratti liberi, %d ombrelloni; il più vicino a %.0f m%n", c.nome(), own, near.size() - own, many, near.stream().mapToDouble(b -> Math.hypot(b.x - at[0], b.z - at[1])).min().orElse(-1));
		}
		System.out.println("  in tutto " + lidi + " lidi, " + umbrellas + " ombrelloni, " + carts + " carretti");
		assertTrue(lidi >= 8 && umbrellas > 300, lidi + " " + umbrellas);
	}

	@Test
	void theShuttleAndTheBoards() {
		StatoProvincia s = StatoProvincia.nuovo(28 * 4 + AGOSTO);
		int lines = 0, stops = 0, fit = 0, towns = 0, boards = 0, full = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			if (!Folla.meta(c) || it.trapanimafia.core.provincia.Marine.di(c.id()) == null || c.id().equals("erice")) {
				continue;
			}
			towns++;
			s.turismo.misure.put(c.id(), "navetta chiuso");
			NavettaPlan.Linea l = NavettaPlan.trova(c.id());
			System.out.println("  " + c.nome() + ": " + (l == null ? "niente navetta" : l.metri() + " m, da " + l.parcheggio().via() + " a " + l.spiaggia().via() + (l.centro() == null ? "" : " per " + l.centro().via())
					+ String.format(" (%.0f,%.0f > %.0f,%.0f)", l.parcheggio().x(), l.parcheggio().z(), l.spiaggia().x(), l.spiaggia().z())));
			if (l == null) {
				continue;
			}
			lines++;
			for (var f : l.fermate()) {
				CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere((int) f.x(), (int) f.z(), 14);
				stops++;
				fit += Navetta.cartello("prova", "cartello_navetta", f, 0, 24).fitting(q.town, m -> m.keySet().stream().allMatch(p -> q.town.has(p.getX(), p.getZ()))) != null ? 1 : 0;
			}
		}
		// the boards of San Vito on the fullest day
		int[] at = {it.trapanimafia.core.provincia.Marine.di("san_vito_lo_capo").x(), it.trapanimafia.core.provincia.Marine.di("san_vito_lo_capo").z()};
		CityRepository.at(at[0], at[1]);
		Lidi.all(CityRepository.at(at[0], at[1]).data(), CityRepository.at(at[0], at[1]).index());
		List<SetUps.SetUp> all = new ArrayList<>();
		for (int x = Math.floorDiv(at[0] - 900, 128) * 128; x < at[0] + 900; x += 128) {
			for (int z = Math.floorDiv(at[1] - 900, 128) * 128; z < at[1] + 900; z += 128) {
				List<SetUps.SetUp> here = AlMare.cartelli(s, 28 * 4 + AGOSTO, x, z, 128);
				all.addAll(here == null ? List.of() : here);
			}
		}
		for (SetUps.SetUp b : all) {
			CaseEuroTest.Quartiere q = new CaseEuroTest.Quartiere(b.x(), b.z(), 40);
			boards++;
			full += b.fitting(q.town, m -> m.keySet().stream().allMatch(p -> q.town.has(p.getX(), p.getZ()))) != null ? 1 : 0;
		}
		System.out.println("  navette " + lines + " su " + towns + ", paline " + fit + " su " + stops + "; cartelli a San Vito " + full + " su " + boards);
		assertTrue(lines >= towns * 0.6, lines + " of " + towns);
		assertTrue(fit >= stops * 0.8, fit + " of " + stops);
		assertTrue(boards > 0 && full >= boards * 0.6, full + " of " + boards);
	}
}
