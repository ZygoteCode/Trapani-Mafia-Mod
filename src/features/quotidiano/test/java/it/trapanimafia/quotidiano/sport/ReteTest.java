package it.trapanimafia.quotidiano.sport;

import it.trapanimafia.quotidiano.sport.Rete.Atleta;
import it.trapanimafia.quotidiano.sport.Rete.Cosa;
import it.trapanimafia.quotidiano.sport.Rete.Fatto;
import it.trapanimafia.quotidiano.sport.Rete.Regole;
import it.trapanimafia.quotidiano.sport.Rete.Tipo;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The games over a net, played to the end without the game (phase 32 [NC3-102, NC3-105, NC3-107, NC3-109]). */
class ReteTest {
	private record Esito(int vince, long dura, double tocchi, int scambi, int[] giochi, Map<Cosa, Integer> fatti) {
	}

	/** @param off how many ticks from the best one the made-up player moves; 99 when there is none */
	private static Esito partita(Tipo what, double mezzo, double largo, long seed, int off, double grade) {
		Rete g = new Rete(Regole.di(what, mezzo, largo), seed, 0.05, 0.05);
		g.comincia(0);
		Map<Cosa, Integer> all = new EnumMap<>(Cosa.class);
		int n = g.regole.uomini();
		for (Atleta a : g.atleti) {
			a.grado = grade;
		}
		double u = 0, v = 0;
		java.util.SplittableRandom r = new java.util.SplittableRandom(seed);
		long now = 0, limit = 20 * 60 * 25;
		if (off != 99) {
			u = g.atleti.getFirst().u;
			v = g.atleti.getFirst().v;
		}
		for (; now < limit && g.vince < 0; now++) {
			if (off != 99) {
				Atleta me = g.atleti.getFirst();
				if (g.devoBattere(0, now)) {
					u = -g.regole.mezzo() - 0.2;
					g.sta(0, u, v);
					g.colpisce(0, g.regole.mezzo() * 0.7, 0, now);
				} else if (g.lanciata() >= 0 && g.batte == 0) {
					g.sta(0, u, v);
					if (now >= g.lanciata() + Rete.BATTI - Rete.Gesto.BATTUTA.contatto + off && !me.occupato(now)) {
						g.colpisce(0, g.regole.mezzo() * 0.7, (r.nextDouble() - 0.5) * g.regole.largo(), now);
					}
				} else {
					Object[] meet = g.tocca(0) ? g.appuntamento(me, now) : null;
					double toU = -g.regole.mezzo() * (n == 1 ? 0.85 : 0.5), toV = 0;
					if (meet != null) {
						toU = (Double) meet[2] - 0.2;
						toV = (Double) meet[3];
						double when = (Double) meet[1] - ((Rete.Gesto) meet[0]).contatto + off;
						if (now >= Math.round(when) && !me.occupato(now) && Math.hypot(toU - u, toV - v) < 1.7) {
							double free = g.atleti.get(n).v;
							g.colpisce(0, g.regole.mezzo() * 0.78, free > 0 ? -g.regole.largo() * 0.6 : g.regole.largo() * 0.6, now);
						}
					}
					double du = toU - u, dv = toV - v, far = Math.hypot(du, dv), step = Math.min(far, 0.23);
					if (far > 0.05) {
						u += du / far * step;
						v += dv / far * step;
					}
					g.sta(0, u, v);
				}
			}
			g.tick(now);
			for (Fatto f : g.fatti()) {
				all.merge(f.cosa(), 1, Integer::sum);
			}
		}
		return new Esito(g.vince, now, g.toccati / (double) Math.max(1, g.scambi), g.scambi, g.giochi.clone(), all);
	}

	private static void prova(Tipo what, double mezzo, double largo, double least, double from, double to) {
		int first = 0, ended = 0;
		double touches = 0, minutes = 0;
		int n = 24;
		for (int k = 0; k < n; k++) {
			Esito e = partita(what, mezzo, largo, 40 + k, 99, 0.5);
			ended += e.vince >= 0 ? 1 : 0;
			first += e.vince == 0 ? 1 : 0;
			touches += e.tocchi / n;
			minutes += e.dura / 1200.0 / n;
		}
		System.out.printf("%s: %d of %d end, first side %d, %.1f touches, %.1f minutes%n", what, ended, n, first, touches, minutes);
		assertEquals(n, ended, what + " ends");
		assertTrue(first > n / 5 && first < n - n / 5, what + ": neither side is the lucky one, " + first);
		assertTrue(touches > least, what + ": the exchanges are exchanges, " + touches);
		assertTrue(minutes > from && minutes < to, what + ": lasts " + minutes);
	}

	@Test
	void beachVolleyIsPlayedToTheEnd() {
		prova(Tipo.VOLLEY, 8, 4, 4.5, 1.2, 9);
	}

	@Test
	void onTheSmallSandToo() {
		prova(Tipo.VOLLEY, 6, 3.2, 3.5, 1, 9);
	}

	@Test
	void tennisIsPlayedToTheEnd() {
		prova(Tipo.TENNIS, 11.885, 5.4, 3, 1, 10);
	}

	@Test
	void padelComesBackFromTheGlass() {
		prova(Tipo.PADEL, 10, 5, 3, 1, 10);
		int glass = 0;
		for (int k = 0; k < 10; k++) {
			glass += partita(Tipo.PADEL, 10, 5, 70 + k, 99, 0.5).fatti.getOrDefault(Cosa.SPONDA, 0);
		}
		assertTrue(glass > 5, "the glass is played: " + glass);
	}

	@Test
	void whoMovesAtTheRightMomentWins() {
		for (Tipo what : Tipo.values()) {
			int right = 0, soon = 0, n = 24;
			for (int k = 0; k < n; k++) {
				double m = what == Tipo.TENNIS ? 11.885 : what == Tipo.PADEL ? 10 : 8, w = what == Tipo.TENNIS ? 5.4 : what == Tipo.PADEL ? 5 : 4;
				right += partita(what, m, w, 500 + k, 0, 0.46).vince == 0 ? 1 : 0;
				soon += partita(what, m, w, 500 + k, -5, 0.46).vince == 0 ? 1 : 0;
			}
			System.out.printf("%s: right %d of %d, too soon %d%n", what, right, n, soon);
			assertTrue(right > soon + 3, what + ": " + right + " against " + soon);
			assertTrue(right > n / 2, what + ": " + right);
		}
	}
}
