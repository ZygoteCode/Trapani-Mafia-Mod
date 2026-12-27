package it.trapanimafia.quotidiano.mare;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.quotidiano.tempo.Previsione;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.live.Lidi;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sea of every day: the lessons of sailing, the flags of the beaches, the notebook of who fishes, the oar (phase 32 [AD-21, 40, NC3-117, 236]). */
class MareTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static void parole(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		});
	}

	// ------------------------------------------------------------------ sailing

	/** Somebody who has understood: at every move whichever heading brings them nearest, with one move of thought ahead. */
	private static Vela naviga(Vela.Campo c, int moves) {
		Vela v = new Vela(c);
		while (!v.finita() && v.mosse < moves) {
			int best = 0;
			double least = 1e9;
			for (int h = 0; h < 8; h++) {
				double[] a = Vela.va(c, v.qui()[0], v.qui()[1], h, v.mosse);
				int buoy = Vela.passa(c, v.boa, v.qui(), a);
				for (int g = 0; g < 8; g++) {
					double[] b = Vela.va(c, a[0], a[1], g, v.mosse + 1);
					int then = Vela.passa(c, buoy, a, b);
					int[] to = then < c.boe().length ? c.boe()[then] : c.via();
					double far = Math.hypot(to[0] - b[0], to[1] - b[1]) - 1_000 * (then - v.boa) - 200 * (buoy - v.boa);
					if (far < least) {
						least = far;
						best = h;
					}
				}
			}
			v.governa(best);
		}
		return v;
	}

	@Test
	void theLessonsCanBeDone() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		int before = 0;
		for (int k = 0; k < Vela.LEZIONI.size(); k++) {
			Vela.Campo c = Vela.LEZIONI.get(k);
			int least = Vela.minimo(c);
			Vela v = naviga(c, 80);
			System.out.println("VELA lesson " + (k + 1) + ": at least " + least + " legs, somebody who has understood " + v.mosse);
			assertTrue(least >= 6 && least < 40, "lesson " + (k + 1) + " in " + least + " legs");
			assertTrue(v.finita(), "lesson " + (k + 1) + " cannot be done");
			assertTrue(v.mosse >= least, "somebody did better than the best: " + v.mosse + " < " + least);
			assertTrue(v.mosse <= least + 6, "who has understood takes " + v.mosse + ", the best is " + least);
			for (double[] p : v.scia) {
				assertTrue(p[0] >= 0 && p[0] <= Vela.LARGO && p[1] >= 0 && p[1] <= Vela.ALTO);
			}
			Vela half = new Vela(c);
			for (int n = 0; n < 4; n++) {
				half.governa(k == 1 ? n % 2 == 0 ? 1 : 7 : 2);
			}
			parole(ScuolaVela.foglio(new Vela(c), k, least, -1));
			parole(ScuolaVela.foglio(half, k, least, 2));
			parole(ScuolaVela.foglio(v, k, least, 2));
			out.put("l" + k + "a", ScuolaVela.foglio(half, k, least, k == 1 ? 1 : 2));
			out.put("l" + k + "b", ScuolaVela.foglio(v, k, least, 2));
			assertTrue(least >= before - 6);
			before = least;
		}
		for (int k = 0; k < 5; k++) {
			PagineScritte.testo(Component.translatable("trapani_mafia.vela.andatura." + k));
		}
		PagineScritte.scrive("vela", out);
	}

	/** Against the wind one does not get anywhere; and who points straight at a buoy that is upwind never rounds it. */
	@Test
	void nobodySailsAgainstTheWind() {
		Vela.Campo c = Vela.LEZIONI.get(1);
		Vela v = new Vela(c);
		double before = v.qui()[1];
		for (int n = 0; n < 12; n++) {
			assertEquals(0, v.governa(0));
		}
		assertTrue(v.qui()[1] >= before - 0.01, "the boat has gone against the wind");
		assertEquals(0, v.boa);
		assertEquals(4, Vela.andatura(4, 0));
		assertEquals(1, Vela.andatura(7, 0));
		assertEquals(2, Vela.andatura(1, 7));
		assertEquals(2, ScuolaVela.bravura(9, 8));
		assertEquals(0, ScuolaVela.bravura(20, 8));
	}

	// ------------------------------------------------------------------ the flags

	/** What the flag says is what the telephone says. */
	@Test
	void theFlagIsTheSeaOfTheForecast() {
		Map<Lidi.Bandiera, Integer> count = new EnumMap<>(Lidi.Bandiera.class);
		for (long day = 0; day < 40 * CityCalendar.CYCLE; day++) {
			if (!DailyEvents.bathing(day)) {
				continue;
			}
			Lidi.Bandiera flag = Lidi.bandiera(day);
			count.merge(flag, 1, Integer::sum);
			Previsione.Mare sea = Previsione.mare(day, 12);
			assertEquals(CityWeather.of(day) == CityWeather.Wind.MAESTRALE, flag == Lidi.Bandiera.ROSSA, "day " + day);
			boolean rough = sea.ordinal() >= Previsione.Mare.MOSSO.ordinal();
			assertEquals(rough, flag != Lidi.Bandiera.VERDE, "day " + day + ": the flag is " + flag + ", the sea " + sea + ", rain " + Tempo.di(day).pioggia());
		}
		System.out.println("BANDIERE " + count);
		int all = count.values().stream().mapToInt(n -> n).sum();
		assertTrue(count.getOrDefault(Lidi.Bandiera.VERDE, 0) > all / 2, "one hardly ever swims: " + count);
		for (String k : List.of("rossa.1", "rossa.2", "rossa.3", "gialla.1", "gialla.2", "gialla.3")) {
			PagineScritte.testo(Component.translatable("trapani_mafia.bandiere." + k));
		}
	}

	// ------------------------------------------------------------------ the notebook, the oar

	@Test
	void theNotebookOfTheFisherman() throws Exception {
		Pescatore.Quaderno q = Pescatore.Quaderno.VUOTO;
		for (int month = 1; month <= 12; month++) {
			parole(QuadernoPesca.pagina(q, 40, month));
			int some = month;
			long inSeason = Pesca.specie().stream().filter(s -> QuadernoPesca.stagione(s, some)).count();
			assertTrue(inSeason > 0, "in month " + month + " nothing is in season");
		}
		PagineScritte.scrive("quaderno", new LinkedHashMap<>(Map.of("vuoto", QuadernoPesca.pagina(q, 40, 6))));
	}

	@Test
	void anOarIsOneOfFour() {
		assertEquals(0, Remo.spinta(0.5), 1e-9);
		assertEquals(-Remo.spinta(0), Remo.spinta(1), 1e-9);
		double all = 0;
		int strokes = 0;
		while (all < Remo.PIU - 1e-6 && strokes < 1_000) {
			all += Remo.spinta(1);
			strokes++;
		}
		assertTrue(strokes > 10 && strokes < 400, "a race of " + strokes + " strokes");
	}
}
