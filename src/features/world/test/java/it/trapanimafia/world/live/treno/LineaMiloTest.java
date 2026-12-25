package it.trapanimafia.world.live.treno;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.live.treno.LineaMilo.Sezione;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The railway by Milo (phase 20 [PV-8]): as long as the real one, never too steep for a train, through hills and over valleys, without a house on its tracks. */
class LineaMiloTest {
	@Test
	void aTrainCanClimbIt() {
		assertEquals(47_069, LineaMilo.stazione("alcamo").s(), 100, "forty-seven kilometres");
		double worst = 0;
		Map<Sezione, Double> metres = new EnumMap<>(Sezione.class);
		for (double s = 0; s < LineaMilo.LUNGA - 20; s += 4) {
			if (s > LineaMilo.DA && s < LineaMilo.A - 20) {
				worst = Math.max(worst, Math.abs(LineaMilo.quota(s + 20) - LineaMilo.quota(s)) / 20);
			}
			metres.merge(LineaMilo.sezione(s), 4.0, Double::sum);
		}
		Sezione last = null;
		StringBuilder works = new StringBuilder();
		for (double s = LineaMilo.DA; s < LineaMilo.A; s += 4) {
			if (LineaMilo.sezione(s) != last) {
				last = LineaMilo.sezione(s);
				works.append(String.format(java.util.Locale.ROOT, "%.0f %s (%.0f,%.0f) %d; ", s, last.name().charAt(0), LineaMilo.at(s)[0], LineaMilo.at(s)[1], LineaMilo.letto(s)));
			}
		}
		System.out.println("milo opere: " + works);
		System.out.printf("milo: pendenza massima %.1f per mille, %s, da %.0f a %.0f%n", worst * 1000, metres, LineaMilo.DA, LineaMilo.A);
		assertTrue(worst < 0.031, "too steep: " + worst);
		assertTrue(metres.get(Sezione.TERRA) > 30_000 && metres.getOrDefault(Sezione.GALLERIA, 0.0) > 2_000 && metres.getOrDefault(Sezione.VIADOTTO, 0.0) > 400, metres.toString());
	}

	/** The trains (phase 20 [PV-8]): three a day each way, none while the line is shut, never two in the same place. */
	@Test
	void theTrains() {
		TreniMilo.aperta = day -> day >= 10;
		try {
			assertTrue(TreniMilo.at(5 * 24_000).isEmpty() && TreniMilo.departures(9).isEmpty(), "shut");
			assertEquals(3, TreniMilo.departures(12).size());
			int seen = 0, stands = 0;
			double worst = 1e9;
			for (double clock = 12 * 24_000 - 6000; clock < 13 * 24_000 - 6000; clock += 10) {
				var all = TreniMilo.at(clock);
				seen = Math.max(seen, all.size());
				for (int i = 0; i < all.size(); i++) {
					TreniMilo.Treno t = all.get(i);
					stands += t.speed() == 0 ? 1 : 0;
					assertTrue(t.speed() >= 0 && t.speed() <= Treni.TOP && t.fade() >= 0 && t.fade() <= 1, t.toString());
					for (int j = 0; j < i; j++) {
						if (t.fade() > 0.05 && all.get(j).fade() > 0.05) {
							worst = Math.min(worst, Math.abs(t.middle() - all.get(j).middle()));
						}
					}
				}
			}
			System.out.printf("milo: al massimo %d treni in vista, i più vicini a %.0f m%n", seen, worst);
			assertTrue(worst > 120, "two trains on one track, " + worst);
			assertTrue(stands > 200, "they stop at the stations");
			// a train moves on without jumps
			double before = Double.NaN;
			for (double clock = TreniMilo.departures(12).get(1); clock < TreniMilo.departures(12).get(1) + 700; clock += 1) {
				double now = TreniMilo.at(clock).stream().filter(t -> t.out() && t.middle() < 1_300).mapToDouble(TreniMilo.Treno::middle).findFirst().orElse(Double.NaN);
				assertTrue(Double.isNaN(before) || Double.isNaN(now) || now - before >= 0 && now - before <= Treni.TOP + 0.01, before + " -> " + now);
				before = now;
			}
		} finally {
			TreniMilo.aperta = day -> false;
		}
	}

	/** The bars of the crossings: down when a train goes by, up for the rest of the day; the cars wait before them. */
	@Test
	void theBarsComeDown() {
		TreniMilo.aperta = day -> true;
		try {
			int milo = 0, marsala = 0;
			for (int[] at : new int[][] {{0, 0}, {5_000, 12_000}, {12_000, 4_000}, {20_000, 9_000}, {27_000, 9_000}, {34_000, 6_000}}) {
				CityRepository.Loaded l = CityRepository.at(at[0], at[1]);
				for (double[] c : PassaggiALivello.di(l.data())) {
					LineaMilo.Posto p = LineaMilo.proietta(c[0], c[1]);
					if (p != null && p.lontano() < 8 && p.s() > LineaMilo.DA && p.s() < LineaMilo.A) {
						milo++;
					} else if (!Double.isNaN(Ferrovia.lungo(c[0], c[1], 10)) && Ferrovia.lungo(c[0], c[1], 10) < Treni.FAR) {
						marsala++;
						double down = 0;
						for (double clock = 24_000 - 6000; clock < 2 * 24_000 - 6000; clock += 5) {
							down += PassaggiALivello.chiusura(c[0], c[1], clock) > 0.5 ? 5 : 0;
						}
						assertTrue(down > 300 && down < 9_000, "the bars at " + c[0] + "," + c[1] + " are down for " + down + " ticks a day");
					}
				}
			}
			System.out.println("milo: passaggi a livello " + milo + " sulla linea di Milo, " + marsala + " su quella di Marsala");
			assertTrue(marsala >= 3 && milo >= 3, marsala + ", " + milo);
			// near a station: up, then coming down, down, and up again behind the train
			double s = LineaMilo.stazione("milo").s() + 200;
			double[] at = LineaMilo.at(s);
			boolean down = false, moved = false, again = false;
			for (double clock = TreniMilo.departures(3).getFirst(); clock < TreniMilo.departures(3).getFirst() + 1_200; clock += 2) {
				double c = PassaggiALivello.chiusura(at[0], at[1], clock);
				moved |= c > 0.1 && c < 0.9;
				down |= c == 1;
				again |= down && c == 0;
			}
			assertTrue(moved && down && again, moved + " " + down + " " + again);
		} finally {
			TreniMilo.aperta = day -> false;
		}
	}

	/** {@code TRAPANI_BINARI="name:x0,z0,x1,z1[,s];..."}: the track there, and a train with its middle at s, for the previews (figure= of tools/preview_strada.py), into build/anteprime-citta/name-binari.json. */
	@Test
	void writesTheTrackForThePreviews() throws Exception {
		String asked = System.getenv("TRAPANI_BINARI");
		if (asked == null || asked.isBlank()) {
			return;
		}
		for (String one : asked.split(";")) {
			String[] n = one.split("[:,]");
			int x0 = Integer.parseInt(n[1]), z0 = Integer.parseInt(n[2]), x1 = Integer.parseInt(n[3]), z1 = Integer.parseInt(n[4]);
			java.util.List<Map<String, Object>> out = new java.util.ArrayList<>();
			for (double s = LineaMilo.DA + 1.5; s < LineaMilo.A; s += 3) {
				double[] a = LineaMilo.at(s - 1.5), b = LineaMilo.at(s + 1.5);
				double x = (a[0] + b[0]) / 2, z = (a[1] + b[1]) / 2;
				if (x > x0 && x < x1 && z > z0 && z < z1) {
					out.add(Map.of("model", "mezzi/binario", "texture", "binario_0", "at", java.util.List.of(x, TreniMilo.rotaia(s) - TreniMilo.ROTAIA + 1, z), "yaw", Math.toDegrees(Math.atan2(-(b[0] - a[0]), b[1] - a[1]))));
				}
			}
			if (n.length > 5) {
				TreniMilo.Treno t = new TreniMilo.Treno(1, true, Double.parseDouble(n[5]), 1, 1);
				for (int k = 0; k < 2; k++) {
					double[] c = t.car(k);
					out.add(Map.of("model", "mezzi/carrozza", "texture", "carrozza_0", "at", java.util.List.of(c[0], c[1], c[2]), "yaw", c[3] + (k == 1 ? 180 : 0), "scale", 2));
				}
			}
			java.nio.file.Files.writeString(java.nio.file.Path.of("build", "anteprime-citta", n[0] + "-binari.json"), new com.google.gson.Gson().toJson(out));
			System.out.println("milo: " + out.size() + " pezzi per " + n[0]);
		}
	}

	@Test
	void whereAColumnIs() {
		for (LineaMilo.Stazione q : LineaMilo.stazioni()) {
			double[] p = LineaMilo.at(q.s());
			LineaMilo.Posto at = LineaMilo.proietta(p[0], p[1]);
			assertNotNull(at, q.nome());
			assertEquals(q.s(), at.s(), 1, q.nome());
			assertEquals(0, at.lontano(), 0.1);
			LineaMilo.Posto beside = LineaMilo.proietta(p[0] - p[3] * 5, p[1] + p[2] * 5);
			assertEquals(5, beside.d(), 0.5, "on the right of who goes to Alcamo");
			System.out.printf("milo: %s a %.0f,%.0f, %.0f m, letto %d, %s%n", q.nome(), p[0], p[1], q.s(), LineaMilo.letto(q.s()), LineaMilo.sezione(q.s()));
		}
		assertNull(LineaMilo.proietta(0, 4000));
	}

	@Test
	void whatItMeets() {
		Set<String> houses = new HashSet<>();
		int level = 0, over = 0, under = 0;
		Set<Long> roads = new HashSet<>();
		for (double s = LineaMilo.DA; s < LineaMilo.A; s += 3) {
			double[] p = LineaMilo.at(s);
			CityRepository.Loaded l = CityRepository.at((int) p[0], (int) p[1]);
			if (l == null || LineaMilo.sezione(s) == Sezione.GALLERIA) {
				continue;
			}
			int x = (int) Math.floor(p[0]), z = (int) Math.floor(p[1]);
			for (int b : l.index().buildings(x - 2, z - 2, x + 2, z + 2)) {
				for (int dz = -2; dz <= 2; dz++) {
					for (int dx = -2; dx <= 2; dx++) {
						if (l.data().buildings().get(b).shape().containsBlock(x + dx, z + dz)) {
							houses.add(l.data().buildings().get(b).osmRef() + " a " + x + "," + z + " " + LineaMilo.sezione(s));
						}
					}
				}
			}
			for (int r : l.index().roads(x, z, x, z)) {
				var rd = l.data().roads().get(r);
				if (rd.kind() != RoadKind.RAIL && rd.kind().carriesCars() && rd.line().distance(p[0] * 10, p[1] * 10) < 20 && roads.add(rd.osmRef())) {
					int off = it.trapanimafia.world.CityTerrain.terrainY(x, z) - LineaMilo.letto(s);
					if (off >= LineaMilo.SCAVALCA) {
						over++;
					} else if (off <= -LineaMilo.SCAVALCA) {
						under++;
					} else {
						level++;
					}
				}
			}
		}
		System.out.println("milo: strade a raso " + level + ", sopra " + over + ", sotto " + under + "; edifici sul binario " + houses.size() + " " + houses);
		assertTrue(houses.size() <= 12, "houses on the tracks: " + houses);
	}
}
