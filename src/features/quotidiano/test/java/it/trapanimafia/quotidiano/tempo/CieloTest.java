package it.trapanimafia.quotidiano.tempo;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is said of the weather, and what the weather does to a town (phase 32 [AD-1, 3, 5, 6, 24, 80, NC3-121]). */
class CieloTest {
	private static final int YEARS = 40 * CityCalendar.CYCLE;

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

	/** The further the day, the less sure: and as sure as it says. Today is always right. */
	@Test
	void theForecastIsAsSureAsItSays() {
		StringBuilder said = new StringBuilder("PREVISIONE");
		double before = 2;
		for (int ahead = 0; ahead < Previsione.GIORNI; ahead++) {
			int right = 0;
			for (long day = 0; day < YEARS; day++) {
				Previsione.Giorno g = Previsione.di(day, ahead);
				assertEquals(day + ahead, g.day());
				assertEquals(Previsione.FIDUCIA[ahead], g.fiducia());
				right += g.esatta() ? 1 : 0;
			}
			double share = right / (double) YEARS;
			said.append(String.format(java.util.Locale.ROOT, " +%d %.2f", ahead, share));
			assertEquals(Previsione.FIDUCIA[ahead] / 100.0, share, 0.045, "it says " + Previsione.FIDUCIA[ahead] + " and is right " + share);
			assertTrue(share <= before + 0.01, "a day further away is known better");
			before = share;
		}
		System.out.println(said);
		assertEquals(1, today(), "today is wrong");
	}

	private static double today() {
		int right = 0;
		for (long day = 0; day < 400; day++) {
			right += Previsione.di(day, 0).esatta() ? 1 : 0;
		}
		return right / 400.0;
	}

	/** An alert of today is told today: nobody is left without it by a mistake of the forecast. */
	@Test
	void anAlertOfTodayIsAlwaysTold() {
		for (long day = 0; day < YEARS; day++) {
			assertEquals(Allerte.di(day).livello(), Previsione.di(day, 0).livello(), "day " + day);
		}
	}

	@Test
	void theSeaFollowsTheWind() {
		for (long day = 0; day < 1_000; day++) {
			for (int hour = 0; hour < 24; hour += 3) {
				Previsione.Mare sea = Previsione.mare(day, hour);
				assertNotNull(sea);
				if (Tempo.di(day).vento() == it.trapanimafia.core.CityWeather.Wind.MAESTRALE) {
					assertTrue(sea.ordinal() >= Previsione.Mare.MOSSO.ordinal(), "flat with the maestrale, day " + day);
				}
			}
			Previsione.Quarto[] q = Previsione.quarti(day);
			assertEquals(4, q.length);
			assertEquals(18, q[3].da());
		}
	}

	@Test
	void thePageOfTheWeatherHasAllItsWords() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (long day = 0; day < CityCalendar.CYCLE * 3; day++) {
			for (double hour : new double[] {7, 13, 22}) {
				parole(AppMeteo.pagina(day, hour, (int) (day % 6)));
			}
		}
		out.put("oggi", AppMeteo.pagina(CityCalendar.CYCLE + 9, 9, 3));
		PagineScritte.scrive("cielo", out);
	}

	// ------------------------------------------------------------------ the doors

	@Test
	void sheetsOnTheDoors() {
		SplittableRandom r = new SplittableRandom(6);
		int ordinary = 0, mayor = 0, quiet = 0, alert = 0;
		for (int n = 0; n < 60_000; n++) {
			int x = r.nextInt(5_000), z = r.nextInt(5_000);
			long day = r.nextInt(YEARS);
			String s = Portoni.foglio(x, z, day);
			boolean warned = Allerte.di(day).almeno(Allerte.Livello.ARANCIONE) || Allerte.di(day + 1).almeno(Allerte.Livello.ARANCIONE);
			alert += warned ? 1 : 0;
			if (s != null) {
				if (s.matches("\\d+")) {
					ordinary++;
				} else {
					mayor++;
				}
			}
			quiet += warned ? 0 : 1;
		}
		double share = ordinary / 60_000.0;
		assertTrue(share > 0.03 && share < 0.07, "one door in " + 1 / share + " has a sheet of its own");
		assertTrue(alert == 0 || mayor > 0, "on a day of alert the mayor says nothing");
		assertTrue(quiet > 30_000);
		for (int k = 0; k < Portoni.ORDINARI; k++) {
			parole(Portoni.pagina(String.valueOf(k)));
		}
		for (Allerte.Motivo m : Allerte.Motivo.values()) {
			for (long day = 0; day < YEARS; day++) {
				if (Allerte.di(day).motivo() == m && Allerte.di(day).almeno(Allerte.Livello.ARANCIONE)) {
					parole(Portoni.pagina(m.name().toLowerCase(java.util.Locale.ROOT)));
					break;
				}
			}
		}
		// the same week, the same sheet; it is not there for ever
		boolean changed = false;
		for (int x = 0; x < 4_000 && !changed; x++) {
			String a = Portoni.foglio(x, 7, 21), b = Portoni.foglio(x, 7, 60);
			changed = a != null && a.matches("\\d+") && b == null;
		}
		assertTrue(changed, "the sheets stay for ever");
	}

	/** On a day of gale the stalls stay in the lorries; not for the heat; and not so often that nobody ever sees the market. */
	@Test
	void theMarketStopsForTheWeather() {
		int stopped = 0, thursdays = 0;
		for (long day = 0; day < YEARS; day++) {
			if (Allerte.di(day).motivo() == Allerte.Motivo.CALDO) {
				assertTrue(!Portoni.ferma(day), "the heat stops nobody");
			}
			if (CityCalendar.weekday(day) == 3) {
				thursdays++;
				stopped += Portoni.mancato(day) ? 1 : 0;
			}
		}
		System.out.println("MERCATO stopped " + stopped + " Thursdays of " + thursdays);
		assertTrue(stopped > 0 && stopped < thursdays / 5, "stopped " + stopped + " of " + thursdays);
	}

	// ------------------------------------------------------------------ who is alone

	@Test
	void onHotDaysOneKnocks() {
		int hot = 0, silent = 0;
		for (long day = 0; day < YEARS; day++) {
			if (Soli.giorno(day)) {
				hot++;
				int month = Tempo.mese(day);
				assertTrue(month >= 5 && month <= 10, "the heat in month " + month);
			}
		}
		for (int n = 0; n < 5_000; n++) {
			silent += Soli.silenzio(new UUID(n * 7919L, n * 104_729L), 40) ? 1 : 0;
		}
		assertTrue(hot > 0, "it is never hot in Trapani");
		assertTrue(silent > 700 && silent < 1_300, "nobody answers " + silent + " times of 5000");
	}

	/** The morning at the place of who looks after somebody: the right way is never always in the same place, and one gets to the end whatever one says. */
	@Test
	void aMorningInTheirPlace() throws Exception {
		int[] at = new int[3];
		Map<String, Pagina> out = new LinkedHashMap<>();
		for (long seed = 0; seed < 300; seed++) {
			Mattinata m = new Mattinata(seed);
			while (!m.finita()) {
				parole(m.pagina("Ninetta"));
				if (seed == 4) {
					out.put("p" + m.passo(), m.pagina("Ninetta"));
				}
				int before = m.giuste(), button = (int) (seed % 3);
				m.sceglie(button);
				at[button] += m.giuste() - before;
			}
			parole(m.pagina("Ninetta"));
			assertEquals(Mattinata.PASSI, m.passo());
			assertTrue(m.giuste() <= Mattinata.PASSI);
		}
		for (int n : at) {
			assertTrue(n > 100, "the right way is always behind the same button: " + at[0] + ", " + at[1] + ", " + at[2]);
		}
		PagineScritte.scrive("mattinata", out);
	}

	@Test
	void theyWalkWhenItIsFine() {
		int walks = 0;
		for (long day = 0; day < YEARS; day++) {
			if (Assistenti.passeggiata(day)) {
				walks++;
				assertTrue(CityCalendar.weekday(day) != 6);
				assertEquals(0, Allerte.piove(day, 10.5));
			}
		}
		assertTrue(walks > YEARS / 3 && walks < YEARS, "they walk " + walks + " days of " + YEARS);
	}

	// ------------------------------------------------------------------ who comes from outside

	/** Nobody in January, everybody in August, some at Easter. */
	@Test
	void visitorsFollowTheMonths() {
		double[] by = new double[13];
		int[] many = new int[13];
		for (int day = 0; day < CityCalendar.CYCLE; day++) {
			double v = DailyEvents.turisti(day);
			assertTrue(v >= 0 && v <= 1);
			by[Tempo.mese(day)] += v;
			many[Tempo.mese(day)]++;
		}
		for (int m = 1; m <= 12; m++) {
			by[m] /= Math.max(1, many[m]);
		}
		assertTrue(by[8] > 0.95 && by[1] < 0.15 && by[5] > by[2] && by[12] > by[1], java.util.Arrays.toString(by));
	}
}
