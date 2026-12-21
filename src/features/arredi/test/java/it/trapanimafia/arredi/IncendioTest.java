package it.trapanimafia.arredi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.fuoco.Incendio;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.provincia.fuoco.Terreno;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fires on the real country (phase 20 [PV-15], phase 26 [VF-6, VF-7]): the danger by season, how they grow and always end, what they never touch, what the help does. */
class IncendioTest {
	@org.junit.jupiter.api.BeforeAll
	static void blocks() throws Exception {
		GameBlocks.containers();
	}

	/** The first dry day of August with a wind, or without. */
	private static long august(boolean scirocco) {
		for (long day = 0; ; day++) {
			if (Tempo.mese(day) == 8 && Rischio.di(day) > 55 && (it.trapanimafia.core.CityWeather.of(day) == it.trapanimafia.core.CityWeather.Wind.SCIROCCO) == scirocco) {
				return day;
			}
		}
	}

	@Test
	void theDangerOfTheYear() {
		int[] days = new int[13], sum = new int[13], extreme = new int[13];
		for (long day = 0; day < 60 * CityCalendar.CYCLE; day++) {
			int m = Tempo.mese(day), r = Rischio.di(day);
			days[m]++;
			sum[m] += r;
			extreme[m] += Rischio.livello(r) == Rischio.Livello.ESTREMO ? 1 : 0;
		}
		StringBuilder out = new StringBuilder();
		for (int m = 1; m <= 12; m++) {
			out.append(m).append(": ").append(sum[m] / Math.max(1, days[m])).append(" (").append(extreme[m]).append(")  ");
		}
		System.out.println("rischio per mese: " + out);
		assertEquals(0, extreme[1] + extreme[2] + extreme[3] + extreme[11] + extreme[12], "never extreme in winter");
		assertTrue(sum[8] / days[8] > 3 * sum[4] / days[4], "August is not April");
		assertTrue(extreme[7] + extreme[8] > 3 && extreme[8] < days[8] * 0.6);
	}

	@Test
	void howTheyGo() {
		long day = august(true);
		List<Integer> sizes = new ArrayList<>(), helped = new ArrayList<>(), steps = new ArrayList<>();
		SplittableRandom rng = new SplittableRandom(5);
		long t = System.nanoTime();
		int made = 0;
		double drift = 0;
		for (String town : List.of("custonaci", "san_vito_lo_capo", "castellammare_del_golfo", "buseto_palizzolo", "calatafimi_segesta", "salemi", "pantelleria", "erice")) {
			for (int k = 0; k < 4; k++) {
				int[] at = Terreno.luogo(Comuni.of(town), rng, 0, 0, 0);
				assertNotNull(at, "somewhere to begin in " + town);
				Incendio f = Terreno.prepara(k, town, at[0], at[1], day, 1000 + k), g = Terreno.prepara(k, town, at[0], at[1], day, 1000 + k), again = Terreno.prepara(k, town, at[0], at[1], day, 1000 + k);
				assertTrue(f.accendi(f.cell(at[0], at[1])));
				g.accendi(g.cell(at[0], at[1]));
				again.accendi(again.cell(at[0], at[1]));
				made++;
				double[] begun = {at[0], at[1]};
				while (!f.finito()) {
					f.passo(f.passi > 80);
					again.passo(again.passi > 80);
					// three beaters from the eighth step on, a drop from the air every ten
					g.passo(g.passi > 80);
					if (g.passi > 8) {
						for (int b = 0; b < 3 && !g.finito(); b++) {
							double[] m = g.middle(g.vicina(begun[0] + b * 9, begun[1] - b * 9));
							g.bagna(m[0], m[1], 3, 12);
						}
						if (g.passi % 10 == 0 && !g.finito()) {
							double[] m = g.testa();
							g.bagna(m[0], m[1], 10, 30);
						}
					}
				}
				assertTrue(f.passi <= 262, "it always ends");
				assertArrayEquals(f.state, again.state, "the same seed, the same fire");
				CityRepository.Loaded data = CityRepository.at(at[0], at[1]);
				for (int i = 0; i < f.state.length; i++) {
					if (f.state[i] == Incendio.BRUCIATA) {
						double[] m = f.middle(i);
						assertEquals(0, data.index().buildings((int) m[0] - 4, (int) m[1] - 4, (int) m[0] + 4, (int) m[1] + 4).length, "no house burns");
						assertTrue(data.data().landMask().isLand((int) m[0], (int) m[1]), "nor the sea");
					}
				}
				assertArrayEquals(f.state, Incendio.leggi(f.scrivi()), "written and read");
				sizes.add(f.bruciate());
				helped.add(g.bruciate());
				steps.add(f.passi);
				double[] heart = f.cuore();
				drift += (heart[0] - begun[0]) * f.wx() + (heart[1] - begun[1]) * f.wz();
			}
		}
		sizes.sort(null);
		helped.sort(null);
		steps.sort(null);
		System.out.printf("incendi %d in %.1f s; celle bruciate %s; con l'aiuto %s; passi %s; col vento di %.0f blocchi in media%n", made, (System.nanoTime() - t) / 1e9, sizes, helped, steps, drift / made);
		double half = sizes.get(made / 2) * 16 / 10_000.0, big = sizes.get(made * 9 / 10) * 16 / 10_000.0;
		System.out.printf("ettari: la meta' sotto %.2f, uno su dieci sopra %.1f%n", half, big);
		assertTrue(half > 0.2 && half < 5, "half of them under " + half);
		assertTrue(big > 1.5 && big < 14.5);
		assertTrue(helped.stream().mapToInt(n -> n).sum() < sizes.stream().mapToInt(n -> n).sum() * 0.6, "the help counts");
		assertTrue(drift / made > 4, "they go with the wind");
		assertTrue(Arrays.stream(new int[] {steps.getLast()}).allMatch(n -> n <= 262));
	}
}
