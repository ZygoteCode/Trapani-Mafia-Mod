package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.forze.Acrobazia.Figura;
import it.trapanimafia.forze.Acrobazia.Punto;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.cielo.Volo;
import it.trapanimafia.world.live.mare.Navigazione;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What flies because of the base (phase 28 [FA-37, FA-38]): when, how high, how far from people; and the afternoon of the invented team. */
class CieloTest {
	/** Two by two on working days, in the two windows and never outside them; six times in the days of the exercise; never at the end of the week, on a feast, on a day one remembers somebody. */
	@Test
	void theHoursOfTheJets() {
		VoliMilitari.Regole r = VoliMilitari.regole();
		assertFalse(r.verificato());
		assertTrue(r.uscite() == 2 && r.inEsercitazione() == 6);
		int with = 0, without = 0;
		for (long day = 0; day < 28 * 12; day++) {
			List<Volo> all = VoliMilitari.voli(day);
			int cycle = CityCalendar.cycleDay(day);
			if (CityCalendar.weekday(day) >= 5 || Set.of(CityCalendar.MEMORIA_DAY, 16, 17, 21, 23, 24, 25).contains(cycle)) {
				assertTrue(all.isEmpty() && VoliMilitari.silenzio(day), "silence on day " + cycle);
				continue;
			}
			if (VoliMilitari.silenzio(day)) {
				assertTrue(all.isEmpty());
				continue;
			}
			assertTrue(all.isEmpty() || all.size() == (VoliMilitari.esercitazione(day) || Ventomuto.giorno(day) == Ventomuto.Giorno.GRANDE ? 12 : 4), all.size() + " on day " + cycle);
			with += all.isEmpty() ? 0 : 1;
			without += all.isEmpty() ? 1 : 0;
			for (Volo v : all) {
				assertTrue(CityCalendar.hour((long) v.from) >= 8.5 && CityCalendar.day((long) v.from) == day, "it does not wake anybody: " + CityCalendar.hour((long) v.from));
				Volo.Punto before = null;
				for (double t = v.from; t <= v.to; t += 4) {
					Volo.Punto p = v.at(t);
					if (p == null) {
						continue;
					}
					double hour = CityCalendar.hour((long) t);
					if (Math.hypot(p.x() + 500, p.z() - 200) < 6_000) {
						assertTrue(java.util.Arrays.stream(r.finestre()).anyMatch(w -> hour >= w[0] && hour <= w[1]), "over the town at " + hour);
					}
					assertTrue(Math.abs(p.x()) > 4_000 || Math.abs(p.z()) > 3_000 || p.y() > 500, "too low over the town " + p);
					assertTrue(before == null || Math.hypot(p.x() - before.x(), p.z() - before.z()) < v.kind.speed * 4 * 1.4);
					before = p;
				}
			}
		}
		assertTrue(with > without * 2 && without > 0, with + " days with them, " + without + " without");
		assertTrue(VoliMilitari.esercitazione(1) && VoliMilitari.esercitazione(2) && !VoliMilitari.esercitazione(3));
	}

	/** The figures: nobody jumps, nobody comes near anybody else nor near who looks, and each is drawn with its smoke. */
	@Test
	void theFigures() {
		assertTrue(Acrobazia.durata() > 2_400 && Acrobazia.durata() < 4_200, "two or three minutes: " + Acrobazia.durata());
		double near = 9_999, low = 9_999, coast = 9_999;
		for (Figura f : Figura.values()) {
			assertEquals(f, Acrobazia.figura(f.da() + f.ticks / 2.0));
			assertNull(Acrobazia.figura(f.da() + f.ticks + 5));
			Set<Integer> colours = new HashSet<>();
			int most = 0;
			for (double t = f.da(); t < f.da() + f.ticks - 1; t++) {
				int seen = 0;
				Punto[] now = new Punto[Acrobazia.AEREI];
				for (int k = 0; k < Acrobazia.AEREI; k++) {
					now[k] = Acrobazia.punto(k, t);
					Punto next = Acrobazia.punto(k, t + 1);
					if (Acrobazia.fumo(k, t) >= 0) {
						colours.add(Acrobazia.fumo(k, t));
						assertNotNull(now[k]);
					}
					if (now[k] == null || next == null) {
						continue;
					}
					seen++;
					double step = dist(now[k], next);
					assertTrue(step < 14 && step > 2, f + " " + k + " at " + (t - f.da()) + ": " + step + " blocks in a tick");
					low = Math.min(low, now[k].h());
					coast = Math.min(coast, now[k].v());
					for (int j = 0; j < k; j++) {
						if (now[j] != null) {
							double apart = dist(now[k], now[j]);
							assertTrue(apart > 7.5, f + ": " + j + " and " + k + " " + apart + " apart at " + (t - f.da()));
							near = Math.min(near, apart);
						}
					}
					double[][] way = Acrobazia.assetto(k, t);
					if (way != null) {
						assertEquals(0, way[0][0] * way[1][0] + way[0][1] * way[1][1] + way[0][2] * way[1][2], 1e-6, "its back is across its way");
						Punto then = Acrobazia.punto(k, t + 1);
						assertTrue(way[0][0] * (then.u() - now[k].u()) + way[0][1] * (then.h() - now[k].h()) + way[0][2] * (then.v() - now[k].v()) > 0, f + ": it goes nose first");
					}
				}
				most = Math.max(most, seen);
			}
			assertTrue(!colours.isEmpty() && Set.of(Acrobazia.BIANCO, Acrobazia.TURCHESE, Acrobazia.CORALLO).containsAll(colours), f + " " + colours);
			assertTrue(most >= 2, f + ": " + most);
			assertFalse(PagineScritte.testo(Component.translatable("trapani_mafia.forze.aria.voce." + f.ordinal())).isBlank());
		}
		System.out.printf("the show: %d ticks, the nearest to one another %.1f blocks, the lowest %.0f, the nearest to the wall %.0f%n", Acrobazia.durata(), near, low, coast);
		assertTrue(low > 55);
		assertTrue(coast >= Acrobazia.PIU_VICINO, "never over people: " + coast);
	}

	private static double dist(Punto a, Punto b) {
		return Math.sqrt((a.u() - b.u()) * (a.u() - b.u()) + (a.h() - b.h()) * (a.h() - b.h()) + (a.v() - b.v()) * (a.v() - b.v()));
	}

	/** Once in four years, not when it blows; the figures are over the water, the people along the wall, the seafront shut at its two ends. */
	@Test
	void theAfternoonOfTheAir() {
		int held = 0;
		for (long day = 0; day < 28 * 80; day++) {
			if (GiornataAria.giorno(day)) {
				assertEquals(18, CityCalendar.cycleDay(day));
				assertEquals(0, Math.floorDiv(day, 28L) % 4);
				assertEquals(GiornataAria.tempo(day), GiornataAria.siFa(day));
				assertTrue(CityWeather.of(day) != CityWeather.Wind.MAESTRALE || !GiornataAria.siFa(day));
				held += GiornataAria.siFa(day) ? 1 : 0;
				if (GiornataAria.siFa(day)) {
					assertEquals(0, GiornataAria.istante(Navigazione.clock(day, 15)), 1e-6);
					assertTrue(Acrobazia.durata() < (19.2 - 15) * 1000, "over before the street is open again");
				}
			} else {
				assertFalse(GiornataAria.siFa(day));
			}
		}
		assertTrue(held >= 12 && held < 20, held + " in eighty years");
		CityRepository.Loaded city = CityRepository.get();
		for (double t = 0; t < Acrobazia.durata(); t += 7) {
			for (int k = 0; k < Acrobazia.AEREI; k++) {
				Punto p = Acrobazia.punto(k, t);
				if (p != null && Math.abs(p.u()) < 420) {
					double[] at = GiornataAria.mondo(p.u(), p.v());
					assertFalse(city.data().landMask().isLand((int) at[0], (int) at[1]), "over the sea: " + p);
				}
			}
		}
		double[] o = GiornataAria.mondo(0, 0), right = GiornataAria.mondo(100, 0), out = GiornataAria.mondo(0, 100);
		assertTrue(right[0] > o[0] && right[1] < o[1], "looking at the sea the right is to the north-east");
		assertFalse(city.data().landMask().isLand((int) out[0], (int) out[1]));
		assertTrue(GiornataAria.posti(city).size() >= 12, "places along the wall: " + GiornataAria.posti(city).size());
		assertTrue(GiornataAria.strada(city).size() >= 4);
		Set<String> ids = new TreeSet<>();
		int barriers = 0;
		for (SetUps.SetUp s : GiornataAria.cose(city)) {
			assertTrue(ids.add(s.id()));
			barriers += s.id().contains("transenna") ? 1 : 0;
		}
		assertTrue(barriers >= 8, barriers + " barriers");
	}

	/** Who plays on a server follows its switches, not their own. */
	@Test
	void theSwitchesOfAServer() {
		int mask = Sistema.maschera();
		for (Sistema s : Sistema.values()) {
			assertEquals(s.acceso(), (mask & 1 << s.ordinal()) != 0);
		}
		try {
			Sistema.segui(1 << Sistema.ZONE.ordinal());
			assertTrue(Sistema.ZONE.acceso());
			assertFalse(Sistema.VOLI.acceso());
			assertTrue(VoliMilitari.voli(5).isEmpty());
		} finally {
			Sistema.segui(-1);
		}
		assertEquals(mask, Sistema.maschera());
	}

	@Test
	void theWords() {
		for (var e : Map.of("pubblico", 6, "bimbo", 3, "pilota", 5, "maestro", 3, "civile", 2, "rotta", 7).entrySet()) {
			for (int k = 0; k < e.getValue(); k++) {
				assertFalse(PagineScritte.testo(Component.translatable("trapani_mafia.forze.aria." + e.getKey() + "." + k)).isBlank());
			}
		}
	}
}
