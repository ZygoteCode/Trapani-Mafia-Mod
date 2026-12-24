package it.trapanimafia.arredi;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.fuoco.GrandeIncendio;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.provincia.fuoco.Terreno;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.Campagna;
import it.trapanimafia.world.geo.TrapaniGrid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The woods where a great fire can break out (phase 26 [VF-12]). */
class BoschiTest {
	/** About where each of them is; the exact point is looked for on the map of the mod: the thickest of it, away from the houses. */
	private static final Object[][] DOVE = {{"erice", "Pineta di Erice", 38.0330, 12.5820}, {"cofano", "Monte Cofano", 38.1020, 12.6720}, {"zingaro", "Riserva dello Zingaro", 38.0930, 12.7870}, {"scorace", "Bosco di Scorace", 37.9930, 12.7560},
			{"angimbe", "Bosco di Angimbè", 37.9290, 12.8860}, {"montagna_grande", "Montagna Grande", 37.8850, 12.7650}, {"pantelleria", "Montagna Grande di Pantelleria", 36.7830, 11.9990}};

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static int thick(CityRepository.Loaded data, int x, int z) {
		int good = 0;
		for (int i = -4; i <= 4; i++) {
			for (int j = -4; j <= 4; j++) {
				good += Campagna.fuel(data.data(), data.index(), x + i * 34, z + j * 34, false) >= 74 ? 1 : 0;
			}
		}
		return good;
	}

	@Test
	void theWoods() throws IOException {
		if (System.getenv("TRAPANI_BOSCHI") == null) {
			return;
		}
		List<String> out = new ArrayList<>();
		for (Object[] w : DOVE) {
			double[] at = TrapaniGrid.toBlock((double) w[2], (double) w[3]);
			int best = -1, bx = 0, bz = 0;
			for (int dx = -1_600; dx <= 1_600; dx += 80) {
				for (int dz = -1_600; dz <= 1_600; dz += 80) {
					int x = (int) at[0] + dx, z = (int) at[1] + dz;
					CityRepository.Loaded data = CityRepository.at(x, z);
					if (data == null || Comuni.at(x, z) == null || data.index().buildings(x - 100, z - 100, x + 100, z + 100).length > 0) {
						continue;
					}
					int n = thick(data, x, z) * 10 - (int) (Math.hypot(dx, dz) / 40);
					if (n > best) {
						best = n;
						bx = x;
						bz = z;
					}
				}
			}
			out.add(String.format(java.util.Locale.ROOT, "\t[\"%s\", \"%s\", \"%s\", %d, %d]", w[0], w[1], Comuni.at(bx, bz) == null ? "?" : Comuni.at(bx, bz).id(), bx, bz));
			System.out.println("BOSCO " + out.getLast() + " folto " + best + " a " + Math.round(Math.hypot(bx - at[0], bz - at[1])));
		}
		Files.createDirectories(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri"));
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/boschi.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	/** One in a cycle at the most, on a dry and dangerous day of the summer; in the end every wood has had its turn. */
	@Test
	void whenTheyBreakOut() {
		java.util.Map<String, Integer> where = new java.util.TreeMap<>();
		int years = 90, none = 0;
		for (long c = 1; c <= years; c++) {
			GrandeIncendio g = GrandeIncendio.delCiclo(c);
			if (g == null) {
				none++;
				continue;
			}
			assertEquals(c, Math.floorDiv(g.giorno(), (long) it.trapanimafia.core.CityCalendar.CYCLE));
			assertTrue(Rischio.di(g.giorno()) >= 62 && it.trapanimafia.core.provincia.Allerte.piove(g.giorno(), 14) == 0, "a dangerous day: " + Rischio.di(g.giorno()));
			int m = it.trapanimafia.core.provincia.Tempo.mese(g.giorno());
			assertTrue(m >= 6 && m <= 9 && g.ora() >= 11 && g.ora() < 14 && g.fronti() >= 2 && g.fronti() <= 3);
			assertEquals(g, GrandeIncendio.del(g.giorno()));
			assertEquals(null, GrandeIncendio.del(g.giorno() + 1));
			where.merge(g.bosco().id(), 1, Integer::sum);
		}
		System.out.println("  grandi incendi in " + years + " cicli: " + (years - none) + " " + where);
		assertTrue(none >= years / 12 && none <= years / 2, none + " cycles without");
		assertEquals(Bosco.tutti().size(), where.size(), "every wood");
	}

	/** Round each wood there is a road to stand by, a height to look from, and the fronts burn, end, and touch no house. */
	@Test
	void howTheyGo() {
		long day = -1;
		for (long d = 0; day < 0; d++) {
			day = Rischio.di(d) >= 70 && it.trapanimafia.core.provincia.Allerte.piove(d, 14) == 0 ? d : -1;
		}
		double[] wind = Rischio.vento(day);
		for (Bosco b : Bosco.tutti()) {
			CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
			GrandeIncendio.Campo c = GrandeIncendio.campo(data, b, 3, wind[0], wind[1], 7);
			assertNotNull(c, b.id());
			assertTrue(c.inneschi().size() >= 2, b.id() + " fronts " + c.inneschi().size());
			double far = Math.hypot(c.x() - b.x(), c.z() - b.z());
			assertTrue(c.inneschi().stream().allMatch(i -> Math.hypot(i[0] - c.x(), i[1] - c.z()) >= 205) && far < 1_600, b.id() + " post at " + far);
			assertTrue(!it.trapanimafia.world.CityTerrain.built(data.data(), data.index(), c.x(), c.z()) && !c.mezzi().isEmpty(), b.id());
			double hectares = 0, helped = 0;
			int longest = 0, lasts = 0;
			for (int k = 0; k < c.inneschi().size(); k++) {
				int[] at = c.inneschi().get(k);
				for (int help = 0; help < 2; help++) {
					Incendio f = Terreno.prepara(k, b.comune(), at[0], at[1], day, 50 + k, GrandeIncendio.FORTE);
					assertTrue(f.accendi(f.cell(at[0], at[1])), b.id());
					assertTrue(Math.hypot(f.ox - at[0], f.oz - at[1]) < 5, "it knows where it began");
					while (!f.finito()) {
						f.passo(false);
						int teams = 0;
						for (int since : GrandeIncendio.SQUADRE) { // they are told at the third step
							teams += f.passi - 3 >= since ? 1 : 0;
						}
						for (int t = 0; help == 1 && t < teams * GrandeIncendio.CHIAZZE && !f.finito(); t++) {
							double[] m = f.middle(f.vicina(at[0] + t * 11, at[1] - t * 9));
							f.bagna(m[0], m[1], 4, 16);
						}
						// the aircraft: over one front in three
						if (help == 1 && k == 0 && f.passi > 16 && f.passi % 14 == 0 && f.accese() + f.bruciate() > 40 && !f.finito()) {
							double[] m = f.testa();
							f.bagna(m[0], m[1], 11, 34);
						}
					}
					assertTrue(f.passi <= 420, "it always ends: " + f.passi);
					longest = help == 0 ? Math.max(longest, f.passi) : longest;
					lasts = help == 1 ? Math.max(lasts, f.passi) : lasts;
					for (int i = 0; i < f.state.length; i++) {
						if (f.state[i] == Incendio.BRUCIATA) {
							double[] m = f.middle(i);
							assertEquals(0, data.index().buildings((int) m[0] - 4, (int) m[1] - 4, (int) m[0] + 4, (int) m[1] + 4).length, "no house burns");
						}
					}
					if (help == 0) {
						hectares += f.ettari();
					} else {
						helped += f.ettari();
					}
				}
			}
			List<it.trapanimafia.provincia.fuoco.Evacuazione.Casa> homes = it.trapanimafia.provincia.fuoco.Evacuazione.di(data, b.x(), b.z(), wind[0], wind[1], 9);
			for (var h : homes) {
				assertEquals(1, Math.abs(h.wx()) + Math.abs(h.wz()));
				assertTrue(!it.trapanimafia.world.CityTerrain.built(data.data(), data.index(), h.x() + h.wx(), h.z() + h.wz()));
				int convinced = 0;
				for (var said : it.trapanimafia.provincia.fuoco.Evacuazione.Perche.values()) {
					convinced += it.trapanimafia.provincia.fuoco.Evacuazione.convince(h, said) ? 1 : 0;
				}
				assertTrue(convinced >= 1, "there is always a word that convinces");
			}
			System.out.printf("  %s: comando a %.0f blocchi, vedetta %d metri piu' in alto, %d fronti, %.1f ettari (%.1f con l'aiuto), fino a %d passi (%d), %d case%n", b.nome(), far,
					it.trapanimafia.world.CityTerrain.terrainY(c.vedetta()[0], c.vedetta()[1]) - it.trapanimafia.world.CityTerrain.terrainY(c.x(), c.z()), c.inneschi().size(), hectares, helped, longest, lasts, homes.size());
			assertTrue(helped < hectares * 0.85, b.id() + ": the help counts, " + helped + " of " + hectares);
		}
	}

	@Test
	void theyAreWoods() {
		assertEquals(DOVE.length, Bosco.tutti().size());
		for (Bosco b : Bosco.tutti()) {
			CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
			assertNotNull(data, b.id());
			assertEquals(b.comune(), Comuni.at(b.x(), b.z()).id());
			assertTrue(thick(data, b.x(), b.z()) > 30, b.id() + " " + thick(data, b.x(), b.z()));
			assertEquals(0, data.index().buildings(b.x() - 90, b.z() - 90, b.x() + 90, b.z() + 90).length, b.id());
		}
	}
}
