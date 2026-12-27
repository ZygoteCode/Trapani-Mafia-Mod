package it.trapanimafia.quotidiano.serate;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.quotidiano.motori.Traccia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The evenings and the Sundays (phase 32 [AD-31, AD-33, AD-41, AD-45, AD-50]). */
class SerateTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static String t(String key, Object... args) {
		return PagineScritte.testo(Component.translatable("trapani_mafia." + key, args));
	}

	private static void parole(Pagina p) {
		p.voci().forEach(v -> {
			PagineScritte.testo(v.testo());
			PagineScritte.testo(v.valore());
		});
	}

	@Test
	void threeFilmsOfEightScenes() throws Exception {
		for (String f : Film.TITOLI) {
			Map<String, Pagina> out = new LinkedHashMap<>();
			Set<String> lines = new HashSet<>();
			for (int n = 0; n < Film.SCENE; n++) {
				for (int seat = 0; seat < 4; seat++) {
					parole(AlCinema.scena(f, n, seat));
				}
				out.put("s" + n, AlCinema.scena(f, n, 1));
				assertTrue(lines.add(t("cinema.scena." + f + "." + n)));
			}
			parole(AlCinema.cassa(f, 750));
			parole(AlCinema.uscita(f));
			for (int k = 0; k < 3; k++) {
				t("cinema.dopo." + f + "." + k);
			}
			PagineScritte.scrive("film_" + f, out);
		}
		parole(AlCinema.intervallo());
		Set<String> week = new HashSet<>();
		for (long day = 0; day < 12; day++) {
			week.add(Film.stasera(day, 0));
			assertFalse(Film.stasera(day, 0).equals(Film.stasera(day, 1)), "the same film next door");
			assertEquals(CityCalendar.weekday(day) == 2 ? AlCinema.RIDOTTO : AlCinema.BIGLIETTO, AlCinema.prezzo(day));
		}
		assertEquals(3, week.size());
	}

	/** Somebody who runs: fast while there is breath above a point, slow until there is again. Returns {seconds, place}. */
	private static double[] corre(long day, double length, double low, double high) {
		double s = 0, breath = Gara.PIENO, t = 0;
		boolean fast = true;
		int water = 0, slow = 0;
		while (s < length - 2 && t < 900) {
			if (breath <= low) {
				fast = false;
			} else if (breath >= high) {
				fast = true;
			}
			if (breath <= 0) {
				slow = 120;
			}
			double v = slow > 0 ? 3.0 : fast ? 5.6 : 4.3;
			slow--;
			s += v / 20;
			breath = Gara.fiato(breath, fast && slow <= 0, false, 0.05);
			if (water < 2 && s > length * (water + 1) / 3 - 2) {
				water++;
				breath = Math.min(Gara.PIENO, breath + Gara.ACQUA);
			}
			t += 0.05;
		}
		return new double[] {t, Gara.arrivo(day, t, length)};
	}

	@Test
	void whoMindsTheirBreathGoesFurther() {
		int podium = 0, days = 60;
		double wise = 0, rash = 0, walk = 0;
		for (long day = 0; day < days; day++) {
			double[] a = corre(day, 1_140, 12, 55), b = corre(day, 1_140, 0, 8), c = corre(day, 1_140, 101, 200);
			wise += a[1];
			rash += b[1];
			walk += c[1];
			podium += a[1] <= 3 ? 1 : 0;
			for (int k = 0; k < Gara.CORRONO; k++) {
				double last = -1;
				for (double t = 0; t < 320; t += 2) {
					double now = Gara.dove(day, k, t);
					assertTrue(now >= last, "nobody runs backwards");
					last = now;
				}
				assertEquals(1_140, Gara.dove(day, k, Gara.arriva(day, k, 1_140)), 0.5);
			}
			assertEquals(1, Gara.posto(day, 100, 2_000));
			assertEquals(Gara.CORRONO + 1, Gara.posto(day, 100, 0));
		}
		System.out.printf("CORSA wise %.1f rash %.1f walk %.1f podium %d%n", wise / days, rash / days, walk / days, podium);
		assertTrue(wise < rash && rash < walk + 0.01, "wise " + wise / days + ", rash " + rash / days + ", walking " + walk / days);
		assertTrue(podium * 2 > days, "it can be won: " + podium);
		assertTrue(walk / days > 6, "walking is walking");
	}

	/** On the real map: along the front, on dry land. */
	@Test
	void theWayByTheSea() {
		CityRepository.Loaded l = CityRepository.get();
		assertNotNull(l);
		Traccia way = Corsa.strada(l);
		assertNotNull(way);
		assertTrue(way.lunga() > 800 && way.lunga() < 1_500, "" + way.lunga());
		for (double s = 0; s < way.lunga(); s += 5) {
			double[] at = way.a(s);
			assertTrue(CityTerrain.land(l.data(), (int) Math.floor(at[0]), (int) Math.floor(at[1])), "in the sea at " + s);
		}
		int churches = 0, ways = 0;
		for (var p : l.data().pois()) {
			if (p.kind() == PoiKind.PLACE_OF_WORSHIP && Math.abs(p.blockX()) < 3_200 && Math.abs(p.blockZ()) < 1_600 && churches < 24) {
				churches++;
				Traccia to = Corteo.via(l, p.blockX(), p.blockZ());
				if (to != null) {
					ways++;
					assertTrue(to.lunga() > 100 && to.lunga() < 1_900, "a wedding does not cross the town: " + to.lunga());
				}
			}
		}
		System.out.println("CORTEO " + ways + " of " + churches);
		assertTrue(ways * 10 >= churches * 7, ways + " of " + churches);
	}

	@Test
	void onSundays() {
		int hours = 0;
		for (long day = 0; day < 56; day++) {
			for (double h = 0; h < 24; h += 0.5) {
				if (Vasca.ora(day, h)) {
					hours++;
					assertEquals(6, CityCalendar.weekday(day));
				}
			}
		}
		assertTrue(hours > 30, "" + hours);
		for (int k = 1; k <= Vasca.TANTE; k++) {
			t("vasca.fatta." + k, 7);
		}
		for (int k = 0; k < Vasca.SALUTI; k++) {
			t("vasca.saluto." + k);
		}
		for (int k = 0; k < 6; k++) {
			t("corteo.dice." + k);
		}
	}

	@Test
	void oneIsMissing() throws Exception {
		Set<Integer> where = new HashSet<>(), many = new HashSet<>();
		for (long seed = 0; seed < 200; seed++) {
			where.add(Gita.dove(seed));
			many.add(Gita.quanti(seed, 0));
			parole(Gita.foglio(seed, 0, -1));
			parole(Gita.foglio(seed, 1, Gita.quanti(seed, 0)));
			parole(Gita.foglio(seed, 2, 3));
		}
		assertEquals(3, where.size());
		assertTrue(many.size() >= 7, "" + many);
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("conta", Gita.foglio(4, 0, -1));
		out.put("manca0", Gita.foglio(seme(0), 2, Gita.quanti(seme(0), 1)));
		out.put("manca1", Gita.foglio(seme(1), 2, 9));
		out.put("manca2", Gita.foglio(seme(2), 2, 9));
		PagineScritte.scrive("gita", out);
	}

	private static long seme(int where) {
		long s = 0;
		while (Gita.dove(s) != where) {
			s++;
		}
		return s;
	}
}
