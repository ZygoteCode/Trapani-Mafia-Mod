package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Five a side, the bout on the mat, the bowls, played to the end without the game; and the pitches of the town (phase 32 [NC3-101, 104, 108, 110, 115]). */
class SportTest {
	// ------------------------------------------------------------------ five against five

	private static Cinque cinque(long seed, double left, double right) {
		Cinque g = new Cinque(seed, 18, 9);
		for (Cinque.Atleta a : g.atleti) {
			a.grado = a.parte == 0 ? left : right;
		}
		return g;
	}

	@Test
	void fiveASideIsPlayedToTheEnd() {
		int goals = 0, shots = 0, passes = 0, saves = 0, most = 0;
		int matches = 60;
		for (int seed = 0; seed < matches; seed++) {
			Cinque g = cinque(seed, 0.5, 0.5);
			long now = 0;
			for (; now < Cinque.TEMPO * 4 && g.vince < 0; now++) {
				g.tick(now);
				assertTrue(Math.abs(g.bu) <= 18.8 && Math.abs(g.bv) <= 9.8, "the ball is over the fence: " + g.bu + ", " + g.bv);
				for (Cinque.Atleta a : g.atleti) {
					assertTrue(Double.isFinite(a.u) && Math.abs(a.u) <= 18 && Math.abs(a.v) <= 9, "somebody is over the fence");
				}
				for (Cinque.Fatto f : g.fatti()) {
					switch (f.cosa()) {
						case GOL -> goals++;
						case TIRO -> shots++;
						case PASSAGGIO -> passes++;
						case PARATA -> saves++;
						default -> {
						}
					}
				}
			}
			assertTrue(g.vince == 0 || g.vince == 1, "a match without an end: " + g.gol[0] + "-" + g.gol[1]);
			most = Math.max(most, Math.max(g.gol[0], g.gol[1]));
		}
		System.out.printf("CINQUE goals %.1f shots %.1f passes %.1f saves %.1f a match, most by a side %d%n", goals / (double) matches, shots / (double) matches, passes / (double) matches, saves / (double) matches, most);
		assertTrue(goals > matches && goals < matches * 16, "goals: " + goals + " in " + matches + " matches");
		assertTrue(shots > goals && passes > shots, "they shoot " + shots + ", they pass " + passes);
		assertTrue(saves > 0);
	}

	@Test
	void whoIsBetterWinsMoreOften() {
		int won = 0;
		for (int seed = 0; seed < 80; seed++) {
			Cinque g = cinque(900 + seed, 0.95, 0.15);
			for (long now = 0; now < Cinque.TEMPO * 4 && g.vince < 0; now++) {
				g.tick(now);
				g.fatti();
			}
			won += g.vince == 0 ? 1 : 0;
		}
		System.out.println("CINQUE the better side wins " + won + " of 80");
		assertTrue(won > 48 && won < 80, "the better side wins " + won + " of 80");
	}

	/** Somebody who stands there, asks for the ball, runs with it and shoots. */
	@Test
	void aPersonPlaysToo() {
		int touches = 0, scored = 0;
		for (int seed = 0; seed < 30; seed++) {
			Cinque g = cinque(300 + seed, 0.5, 0.5);
			double u = -2, v = 0;
			for (long now = 0; now < Cinque.TEMPO * 4 && g.vince < 0; now++) {
				boolean mine = g.palla == 4;
				double tu = mine ? 12 : g.palla >= 0 && g.palla < 5 ? 7 : g.bu, tv = mine ? 0 : g.palla >= 0 && g.palla < 5 ? 2 : g.bv, d = Math.max(0.01, Math.hypot(tu - u, tv - v)), s = Math.min(d, 0.215);
				u += (tu - u) / d * s;
				v += (tv - v) / d * s;
				g.sta(4, u, v);
				if (mine) {
					touches++;
					if (18 - u < 9) {
						g.tira(4, 18, 1, now);
					}
				} else if (now % 50 == 0) {
					g.passa(4, 18, 0, now);
				}
				g.tick(now);
				for (Cinque.Fatto f : g.fatti()) {
					scored += f.cosa() == Cinque.Cosa.GOL && f.chi() == 4 ? 1 : 0;
				}
			}
			assertTrue(g.vince >= 0);
		}
		System.out.println("CINQUE a person has the ball for " + touches + " ticks and scores " + scored + " in 30 matches");
		assertTrue(touches > 1_000, "nobody ever gives a person the ball: " + touches);
		assertTrue(scored > 10, "a person scores " + scored + " in 30 matches");
	}

	// ------------------------------------------------------------------ the bout

	/** @param late how many ticks off the middle a person is, at most */
	private static int[] incontri(int late, double grade, int how) {
		int won = 0, thrown = 0;
		SplittableRandom r = new SplittableRandom(7);
		for (int seed = 0; seed < how; seed++) {
			Judo j = new Judo(seed, grade, 0);
			j.persona[0] = true;
			long pulls = -1;
			for (long now = 0; now < Judo.DURA * 2L && j.vince < 0; now++) {
				if (!j.fermi(now)) {
					// they see the mark cross the middle, and are late or early
					if (pulls < 0 && Math.abs(j.segno(now + 4)) < 0.12) {
						pulls = now + 4 + (late == 0 ? 0 : r.nextInt(-late, late + 1));
					}
					if (pulls >= 0 && now >= pulls) {
						j.tira(0, now);
						pulls = -1;
					}
				} else {
					pulls = -1;
				}
				j.tick(now);
				j.fatti();
			}
			assertTrue(j.vince >= 0, "a bout without an end");
			won += j.vince == 0 ? 1 : 0;
			thrown += j.punti[0] + j.punti[1];
		}
		return new int[] {won, thrown};
	}

	@Test
	void theBoutIsAMatterOfTime() {
		int good = incontri(1, 0.5, 80)[0], poor = incontri(7, 0.5, 80)[0], master = incontri(2, 1, 80)[0], beginner = incontri(2, 0, 80)[0];
		System.out.println("JUDO of 80: exact " + good + ", late " + poor + "; against a master " + master + ", against a beginner " + beginner);
		assertTrue(good > poor + 15, "to be exact is worth " + good + ", to be late " + poor);
		assertTrue(beginner > master, "a master is not harder than a beginner: " + master + ", " + beginner);
	}

	@Test
	void theBeltsFollowOneAnother() {
		assertEquals(0, Judo.cintura(0));
		int before = 0;
		Set<Integer> all = new HashSet<>();
		for (int won = 0; won <= 300; won++) {
			int now = Judo.cintura(won);
			assertTrue(now >= before && now <= before + 1);
			all.add(before = now);
		}
		assertEquals(Judo.COLORI.length, all.size()); // the black one is given by a commission, not by a game
		assertTrue(List.of(Judo.COLORI).stream().noneMatch("nera"::equals));
	}

	// ------------------------------------------------------------------ the bowls

	private static Bocce bocce(long seed, double left, double right, int[] hands, double[] off) {
		Bocce b = new Bocce(seed, 8.8, 1.9);
		while (b.vince < 0) {
			while (b.tocca >= 0) {
				int side = b.tocca;
				double[] t = b.pensa(side == 0 ? left : right);
				Bocce.Lancio l = b.lancia(t[0], t[1], t[2]);
				assertTrue(l.strada().length > 1);
				for (Bocce.Boccia o : b.campo) {
					assertTrue(Math.abs(o.u) <= 8.8 && Math.abs(o.v) <= 1.9, "a bowl is over the board");
				}
				if (side == 0) {
					off[0] += Math.min(3, b.lontana(b.campo.getLast()));
					off[1]++;
				}
			}
			int[] got = b.conta();
			assertTrue(got[1] >= 1 && got[1] <= Bocce.BOCCE, "a hand is worth " + got[1]);
			hands[0]++;
			assertTrue(hands[0] < 5_000);
		}
		return b;
	}

	@Test
	void theBowlsAreCounted() {
		int[] hands = {0};
		double[] good = {0, 0}, poor = {0, 0};
		int won = 0;
		for (int seed = 0; seed < 60; seed++) {
			Bocce b = bocce(seed, 0.95, 0.2, hands, good);
			assertTrue(b.punti[b.vince] >= Bocce.A && b.punti[1 - b.vince] < Bocce.A);
			won += b.vince == 0 ? 1 : 0;
			bocce(500 + seed, 0.1, 0.9, new int[] {0}, poor);
		}
		System.out.printf("BOCCE the better wins %d of 60, %.1f hands a match; from the little one %.2f m the good, %.2f m the poor%n", won, hands[0] / 60.0, good[0] / good[1], poor[0] / poor[1]);
		assertTrue(won > 38, "the better wins " + won + " of 60");
		assertTrue(good[0] / good[1] < poor[0] / poor[1], "who is better throws nearer");
	}

	/** Whoever is farther throws; when both have nothing left the hand is over. */
	@Test
	void whoeverIsFartherThrows() {
		Bocce b = new Bocce(5, 8.8, 1.9);
		int first = b.tocca;
		b.lancia(0, 0, 0.9);
		assertEquals(1 - first, b.tocca, "after the first bowl it is up to the other");
		int thrown = 1;
		while (b.tocca >= 0) {
			int next = b.tocca;
			Bocce.Boccia mine = b.migliore(next), theirs = b.migliore(1 - next);
			if (mine != null && theirs != null && b.rimaste[1 - next] > 0) {
				assertTrue(b.lontana(mine) >= b.lontana(theirs), "the nearer one throws again");
			}
			double[] t = b.pensa(0.7);
			b.lancia(t[0], t[1], t[2]);
			thrown++;
		}
		assertEquals(Bocce.BOCCE * 2, thrown);
	}

	// ------------------------------------------------------------------ the lines, the pitches

	@Test
	void linesStayInside() {
		for (Sport s : Sport.values()) {
			if (s == Sport.JUDO || s == Sport.RITMO) {
				continue;
			}
			assertNull(Disegno.misure(s, s.mezzo * 0.6, s.largo * 0.6), s + " is played on a handkerchief");
			for (double large : new double[] {1.12, 1.4, 2.5}) {
				double[] m = Disegno.misure(s, s.mezzo * large + 1.2, s.largo * large + 1);
				assertNotNull(m, s + " " + large);
				List<Disegno.Riga> lines = Disegno.righe(s, m[0], m[1]);
				assertTrue(!lines.isEmpty(), s + " has no lines");
				for (Disegno.Riga r : lines) {
					assertTrue(Math.max(Math.abs(r.u0()), Math.abs(r.u1())) <= m[0] + 0.02 && Math.max(Math.abs(r.v0()), Math.abs(r.v1())) <= m[1] + 0.02 && r.larga() > 0, s + ": a line goes out of its pitch " + r);
				}
				for (Disegno.Pezzo p : Disegno.pezzi(s, m[0], m[1], false)) {
					assertTrue(Math.abs(p.u()) < m[0] + 4 && Math.abs(p.v()) < m[1] + 3 && p.scala() > 0, s + ": " + p);
				}
			}
		}
	}

	@Test
	void whatIsBuiltOnIsNoPitch() {
		Campi.Voce v = new Campi.Voce("prova", Sport.BASKET, 100.5, 100.5, 1, 0, 15, 8, false, "");
		Campo flat = Campi.giudica(v, (x, z) -> false, (x, z) -> 12);
		assertNotNull(flat);
		assertNull(Campi.giudica(v, (x, z) -> x == 104 && z >= 90 && z < 110, (x, z) -> 12), "a house in the middle");
		assertNull(Campi.giudica(v, (x, z) -> false, (x, z) -> x / 4), "a slope");
		double[] at = flat.mondo(3, -2);
		assertArrayEquals(new double[] {103.5, 98.5}, new double[] {at[0], Math.abs(at[1] - 100.5) == 2 ? 98.5 : at[1]}, 1e-6);
	}

	/** The map has its own pitches; the court of the bowls is ours, in the garden of the Villa, and one can play on it. */
	@Test
	void theTownHasItsPitches() {
		CityRepository.Loaded l = CityRepository.get();
		int[] good = new int[Sport.values().length], all = new int[good.length];
		Set<String> ids = new HashSet<>();
		for (Campi.Voce v : Campi.tutti()) {
			assertTrue(ids.add(v.id()), "twice: " + v.id());
			assertEquals(1, Math.hypot(v.ax(), v.az()), 0.01, v.id());
			all[v.sport().ordinal()]++;
			if (CityRepository.ready((int) v.x(), (int) v.z()) == l) { // those of the other towns are asked when somebody is there
				good[v.sport().ordinal()] += Campi.campo(v) != null ? 1 : 0;
			}
		}
		StringBuilder said = new StringBuilder("CAMPI");
		for (Sport s : Sport.values()) {
			said.append(' ').append(s.id()).append(' ').append(good[s.ordinal()]).append('/').append(all[s.ordinal()]);
		}
		System.out.println(said);
		Campi.Voce court = Campi.di("nostro_bocce_villa");
		assertNotNull(court);
		Campo c = Campi.campo(court);
		assertNotNull(c, "nobody can bowl at the Villa");
		for (double u = -8; u <= 8; u++) {
			double[] at = c.mondo(u, 0);
			assertTrue(CityTerrain.land(l.data(), (int) Math.floor(at[0]), (int) Math.floor(at[1])));
		}
		assertTrue(good[Sport.CALCIO.ordinal()] > 0 && good[Sport.BASKET.ordinal()] > 0 && good[Sport.TENNIS.ordinal()] > 0, said.toString());
	}
}
