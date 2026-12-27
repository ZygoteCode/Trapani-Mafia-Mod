package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The counters of the town halls (phase 20 [PV-31]). */
class PraticaTest {
	@Test
	void howLongItTakes() {
		int late = 0, all = 0;
		for (Comuni.Profilo c : Comuni.all()) {
			for (long day = 28; day < 84; day++) {
				for (Pratica p : Pratica.values()) {
					long ready = Pratica.pronta(c.id(), p, day);
					assertTrue(CityCalendar.weekday(ready) < 5 && !CityCalendar.holiday(ready), "ready on a working day");
					assertTrue(ready >= day + p.giorni && ready <= day + p.giorni + 6, p + " " + (ready - day));
					late += Pratica.ritardo(c.id(), p, day) ? 1 : 0;
					all++;
				}
			}
		}
		assertTrue(late > all * 0.26 && late < all * 0.38, late + " of " + all);
		assertTrue(Pratica.aperto(29, 10) && !Pratica.aperto(29, 16) && Pratica.aperto(31, 16));
		assertFalse(Pratica.aperto(28, 10), "not on the first of January");
		assertFalse(Pratica.aperto(33, 10), "not on a Saturday");
	}

	@Test
	void theVotesAreCountedInTheNight() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Comuni.Profilo c = Comuni.of("alcamo");
		long vote = Elezioni.prossima(c, 1);
		s.fino(vote);
		assertTrue(urne(s, c, vote));
		int before = s.paesi.get("alcamo").mandato;
		long counted = s.paesi.get("alcamo").voto;
		s.fino(vote + 1);
		assertEquals(vote, s.paesi.get("alcamo").voto, "in the morning after one knows");
		assertTrue(counted != vote && (s.paesi.get("alcamo").mandato > before || s.paesi.get("alcamo").attesa > vote));
	}

	private static boolean urne(StatoProvincia s, Comuni.Profilo c, long day) {
		return s.paesi.get(c.id()).attesa == day || Elezioni.prossima(c, day) == day;
	}
}
