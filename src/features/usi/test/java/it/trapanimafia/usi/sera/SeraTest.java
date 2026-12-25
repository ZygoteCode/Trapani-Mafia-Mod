package it.trapanimafia.usi.sera;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.usi.sera.Freccette.Giocatore;
import it.trapanimafia.usi.sera.Posti.Locale;
import it.trapanimafia.usi.sera.Rumore.Proposta;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The evenings of the town: the hours, the pact on the music, the darts (phase 22 [CO-12...CO-17], [NC3-116]). */
class SeraTest {
	@Test
	void theBoardCountsRight() {
		assertEquals(50, Freccette.punti(0, 0));
		assertEquals(25, Freccette.punti(0, 0.08));
		assertEquals(20, Freccette.punti(0, -0.3));
		assertEquals(60, Freccette.punti(0, -0.485));
		assertEquals(40, Freccette.punti(0, -0.74));
		assertEquals(0, Freccette.punti(0, -0.9));
		assertEquals(3, Freccette.punti(0, 0.6));
		assertEquals(6, Freccette.punti(0.6, 0));
		assertEquals(11, Freccette.punti(-0.6, 0));
		for (int n : Freccette.NUMERI) {
			for (int times = 1; times <= 3; times++) {
				double[] at = Freccette.bersaglio(n, times);
				assertEquals(n * times, Freccette.punti(at[0], at[1]), n + " x " + times);
			}
		}
	}

	@Test
	void whoWaitsForTheHandWins() {
		double best = 9, when = 0;
		for (int k = 0; k < 100; k++) {
			double a = Freccette.tremito(k / 20.0);
			if (a < best) {
				best = a;
				when = k / 20.0;
			}
		}
		assertTrue(when > 1 && when < 2.2, "still a little after a second: " + when);
		Random r = new Random(4);
		int fast = 0, still = 0;
		for (int k = 0; k < 3_000; k++) {
			double[] at = Freccette.bersaglio(20, 1), quick = Freccette.mano(r.nextLong() >>> 8, 0.1), calm = Freccette.mano(r.nextLong() >>> 8, 1.6);
			fast += Freccette.punti(at[0] + quick[0], at[1] + quick[1]) == 20 ? 1 : 0;
			still += Freccette.punti(at[0] + calm[0], at[1] + calm[1]) == 20 ? 1 : 0;
		}
		assertTrue(still > 2_700 && fast < 1_900, still + " " + fast);
	}

	@Test
	void aMatchEndsAtExactlyNothing() {
		Giocatore g = new Giocatore(41, 101, 1);
		assertEquals(new Giocatore(101, 101, 0), g.dopo(60), "too many: as at the start of the turn");
		assertTrue(new Giocatore(40, 40, 3).dopo(40).vince());
		Random r = new Random(9);
		for (double skill : new double[] {0.36, 0.52, 0.78}) {
			double turns = 0;
			for (int m = 0; m < 200; m++) {
				Giocatore who = Giocatore.NUOVO;
				int t = 0;
				for (; !who.vince() && t < 200; t++) {
					who = who.tocca();
					while (who.dardi() > 0) {
						double[] at = Freccette.tiro(who.resto(), skill, r);
						who = who.dopo(Freccette.punti(at[0], at[1]));
					}
				}
				turns += t;
			}
			System.out.println("FRECCETTE bravura " + skill + ": " + turns / 200 + " turni per chiudere");
			assertTrue(turns / 200 < 45 && turns / 200 > 5, skill + ": " + turns / 200);
		}
	}

	@Test
	void theEveningsHaveTheirHours() {
		long friday = 0;
		while (CityCalendar.weekday(friday) != 4 || CityCalendar.quiet(friday) || CityCalendar.quiet(friday + 1)) {
			friday++;
		}
		Locale cat = Posti.locale("gatto");
		assertTrue(Posti.pub(cat, friday, 20) && Posti.pub(cat, friday + 1, 1.5), "until two on a Friday");
		assertFalse(Posti.pub(cat, friday, 17) || Posti.pub(cat, friday + 1, 2.5));
		assertTrue(Posti.musica(cat, friday, 23.5, 25) && Posti.musica(cat, friday + 1, 0.5, 25) && !Posti.musica(cat, friday + 1, 1.5, 25), "the music stops before the pub");
		assertFalse(Posti.musica(cat, friday + 1, 0.5, 24));
		assertTrue(Posti.forno(friday, 23.7) && Posti.forno(friday + 1, 4.9) && !Posti.forno(friday, 12));
		int summer = 0;
		for (long d = 0; d < 28; d++) {
			summer += Posti.estate(d) ? 1 : 0;
			assertFalse(Posti.discoteca(d, 23.5) && !Posti.estate(d), "the disco is a thing of the summer");
			assertFalse(CityCalendar.quiet(d) && (Posti.marina(d, 23) || Posti.discoteca(d, 23.5) || Posti.pub(cat, d, 21)), "nothing of this on the days of silence: " + d);
		}
		assertTrue(summer >= 5 && summer <= 10, "" + summer);
	}

	@Test
	void theTwoSidesCanAgree() {
		Rumore r = Rumore.NUOVO;
		int warnings = 0, fines = 0, shut = 0;
		for (long day = 1; day <= 280; day++) {
			Rumore.Notte n = r.passa(day, Posti.LOCALI);
			for (Rumore.Atto a : n.atti().values()) {
				warnings += a == Rumore.Atto.AVVISO ? 1 : 0;
				fines += a == Rumore.Atto.MULTA ? 1 : 0;
				shut += a == Rumore.Atto.CHIUSO ? 1 : 0;
			}
			r = n.dopo();
			assertTrue(r.casa() >= 0 && r.casa() <= 100 && r.locali() >= 0 && r.locali() <= 100);
		}
		System.out.println("RUMORE dieci anni senza patto: casa " + r.casa() + ", locali " + r.locali() + "; avvisi " + warnings + ", multe " + fines + ", chiusure " + shut);
		assertTrue(warnings >= fines && fines >= shut && warnings > 5, "one step after the other");
		assertTrue(r.lenzuola() > 0, "without a pact there are sheets on the balconies");
		// nobody signs at once; who listens to both sides for some days gets there
		assertFalse(r.propone(Proposta.LE_DUE, 281).patto(281));
		int days = 0;
		Rumore now = r;
		while (!(now.accettaCasa(Proposta.L_UNA_E_VETRI) && now.accettanoLocali(Proposta.L_UNA_E_VETRI)) && days < 40) {
			now = now.ascoltato(true).ascoltato(false).passa(282 + days, Posti.LOCALI).dopo();
			days++;
		}
		assertTrue(days < 20, "listening helps: " + days);
		Rumore signed = now.propone(Proposta.L_UNA_E_VETRI, 340);
		assertTrue(signed.patto(340) && signed.patto(367) && !signed.patto(368) && signed.vetri());
		assertTrue(signed.casa() < now.casa() && signed.locali() <= now.locali());
	}

	@Test
	void everyWordIsWritten() {
		for (Locale l : Posti.LOCALI) {
			for (String k : new String[] {"", ".prego", ".voce"}) {
				scritto("pub." + l.id() + k);
			}
		}
		for (Proposta p : Proposta.values()) {
			scritto("proposta." + p.key());
		}
		for (String g : gusti()) {
			scritto("gusto." + g);
		}
		for (Rumore.Atto a : Rumore.Atto.values()) {
			scritto("atto." + a.name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	private static java.util.List<String> gusti() {
		return java.util.List.of("mandorla", "pistacchio", "limone", "gelsomino", "cioccolato", "fragola", "nocciola", "ricotta");
	}

	private static void scritto(String key) {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			assertNotEquals("trapani_mafia.sera." + key, ModLang.text(language, "trapani_mafia.sera." + key), language);
		}
	}
}
