package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Bersagli.Bersaglio;
import it.trapanimafia.forze.Bersagli.Fine;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.forze.Tiro.Colpo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Torretta;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.Column;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The two ranges of the training ground: when, by which rules, what a shot at a sheet of paper is worth, how one from the tracked vehicle goes (phase 28 [FA-23, FA-47]). */
class PoligonoTest {
	private static final double OCCHI = 1.62;

	/** Tuesday and Thursday mornings, never on a feast or a silent day; the flag is up before the first shot and after the last one. */
	@Test
	void whenItIsInUse() {
		int days = 0;
		for (long d = 0; d < 28 * 7; d++) {
			if (!Poligono.giorno(d)) {
				assertFalse(Poligono.aperto(d, 10));
				assertEquals(0, Poligono.bandiera(d, 10), "no shots, no flag");
				continue;
			}
			days++;
			int week = CityCalendar.weekday(d);
			assertTrue(week == 1 || week == 3, "day " + d);
			assertFalse(CityCalendar.holiday(d) || VoliMilitari.silenzio(d), "day " + d);
			for (double h = 0; h < 24; h += 0.05) {
				if (Poligono.aperto(d, h)) {
					assertEquals(1, Poligono.bandiera(d, h), 1e-9, "the flag is up at " + h);
				}
			}
			assertEquals(0, Poligono.bandiera(d, 8.3), "and down before");
			assertEquals(0, Poligono.bandiera(d, 12.8), "and after");
			assertTrue(Terrequiete.lavora(d, 9) && Terrequiete.lavora(d, 12.4), "somebody is there to run it");
		}
		assertTrue(days >= 28 && days <= 56, days + " mornings in seven years");
		assertTrue(Poligono.giorno(Poligono.prossimo(4)) && Poligono.prossimo(4) >= 4);
	}

	/** Six questions on the board, one right answer each; three at a time, never the same twice in a turn. */
	@Test
	void theRules() {
		assertEquals(3, Serie.REGOLE.quante);
		for (long seed = 0; seed < 40; seed++) {
			Set<String> seen = new HashSet<>();
			for (int n = 0; n < 3; n++) {
				Quesiti.Domanda q = Quesiti.di(Serie.REGOLE, seed, n);
				assertTrue(seen.add(q.testo().toString()), "twice the same");
				int right = 0;
				for (int w : q.vale()) {
					right += w > 0 ? 1 : 0;
				}
				assertEquals(1, right);
			}
		}
	}

	private static Colpo mira(int lane, boolean far, double right, double up) {
		double[] c = Tiro.centro(lane, far), p = Tiro.posto(lane);
		return Tiro.colpo(p[0], p[1], OCCHI, c[0] + right - p[0], c[1] - p[1], c[2] + up - OCCHI, lane, far);
	}

	/** The sheets the shots are counted on hang where the plan has them; the middle is worth ten, the outer circle three, the bare paper one, the air nothing. */
	@Test
	void theSheets() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		assertNotNull(field);
		for (int lane = 0; lane < CampoManovra.CORSIE; lane++) {
			for (boolean far : new boolean[] {false, true}) {
				double[] c = Tiro.centro(lane, far);
				Column at = field.plan(Terrequiete.zona().x((int) c[0], (int) Math.round(c[1])), Terrequiete.zona().z((int) c[0], (int) Math.round(c[1])), new Column());
				assertTrue(String.valueOf(at.get(1)).contains("bersaglio_carta"), "lane " + lane + (far ? " far: " : " near: ") + at.get(1));
				assertEquals(10, mira(lane, far, 0, 0).punti());
				assertEquals(10, mira(lane, far, 0.02, -0.02).punti());
				assertEquals(3, mira(lane, far, 0, Tiro.RAGGIO - 0.01).punti());
				assertEquals(1, mira(lane, far, 0, Tiro.RAGGIO + 0.02).punti());
				assertEquals(0, mira(lane, far, 0.8, 0).punti());
				assertEquals(0, mira(lane, far, 0, 2).punti());
				int before = 11;
				for (double r = 0; r < Tiro.RAGGIO; r += 0.01) {
					int now = mira(lane, far, r, 0).punti();
					assertTrue(now <= before && before - now <= 1 || before == 11, "one ring at a time");
					before = now;
				}
			}
		}
		// which way it went, for who tells
		assertEquals(0, Tiro.verso(mira(4, false, 0, 0)));
		assertEquals(1, Tiro.verso(mira(4, false, 0, 0.2)));
		assertEquals(3, Tiro.verso(mira(4, false, 0.2, 0)));
		assertEquals(5, Tiro.verso(mira(4, true, 0, -0.2)));
		assertEquals(6, Tiro.verso(mira(4, true, -0.2, -0.2)));
		assertEquals(7, Tiro.verso(mira(4, true, -0.2, 0)));
		// only ahead: neither at who is beside, nor behind, nor at the sky
		float ahead = Terrequiete.yaw(0, 1);
		assertTrue(Tiro.sicuro(ahead, 0) && Tiro.sicuro(ahead + 360, 2) && Tiro.sicuro(ahead - 20, -3));
		assertFalse(Tiro.sicuro(ahead + 45, 0) || Tiro.sicuro(ahead + 180, 0) || Tiro.sicuro(ahead - 90, 0) || Tiro.sicuro(ahead, -30) || Tiro.sicuro(ahead, 40));
		// and from every bench both sheets are within what is allowed
		for (int lane = 0; lane < CampoManovra.CORSIE; lane++) {
			for (boolean far : new boolean[] {false, true}) {
				double[] c = Tiro.centro(lane, far), p = Tiro.posto(lane);
				double flat = Math.hypot(c[0] - p[0], c[1] - p[1]);
				assertTrue(Tiro.sicuro(Terrequiete.yaw(c[0] - p[0], c[1] - p[1]), (float) -Math.toDegrees(Math.atan2(c[2] - OCCHI, flat))));
			}
		}
	}

	/** The breath: wide at first, small for some seconds, wide again; never a jump; who waits for the right moment does better than who does not. */
	@Test
	void theBreath() {
		assertEquals(0, Mira.fermezza(0));
		assertEquals(1, Mira.fermezza(2));
		assertTrue(Mira.fermezza(8) < 0.5);
		double quick = 0, steady = 0, tired = 0;
		int many = 200;
		for (long seed = 0; seed < many; seed++) {
			double[] last = Mira.respiro(0, seed * 37, false);
			double most = 0;
			for (double t = 1 / 60.0; t < 10; t += 1 / 60.0) {
				double[] now = Mira.respiro(t, seed * 37, false);
				most = Math.max(most, Math.hypot(now[0] - last[0], now[1] - last[1]));
				last = now;
			}
			assertTrue(most < 0.06, "it jumps by " + most + " degrees");
			quick += fuori(0.4, seed);
			steady += fuori(2.5, seed);
			tired += fuori(9, seed);
		}
		assertTrue(steady / many < 0.12, "steady: " + steady / many);
		assertTrue(quick > steady * 2 && tired > steady * 2, quick / many + " " + steady / many + " " + tired / many);
		// what that is worth on the two sheets, for who keeps the view on the middle and lets the breath do the rest
		int near = 0, far = 0;
		for (long seed = 0; seed < many; seed++) {
			double[] off = Mira.respiro(2.5, seed * 37, false);
			near += Tiro.vale(Math.tan(Math.toRadians(off[0])) * 26, -Math.tan(Math.toRadians(off[1])) * 26);
			far += Tiro.vale(Math.tan(Math.toRadians(off[0])) * 51, -Math.tan(Math.toRadians(off[1])) * 51);
		}
		System.out.println("poligono: near " + near / (double) many + ", far " + far / (double) many);
		assertTrue(near > far && near > 8.5 * many && far > 7 * many, near + " " + far);
	}

	private static double fuori(double t, long seed) {
		double[] at = Mira.respiro(t, seed * 37, false);
		return Math.hypot(at[0], at[1]);
	}

	/** The sheet that comes back: two drawings, as many holes as there were shots. */
	@Test
	void theSheetThatComesBack() throws Exception {
		List<Colpo> good = new ArrayList<>(), bad = new ArrayList<>();
		for (int k = 0; k < Tiro.COLPI; k++) {
			good.add(mira(3, k >= Tiro.VICINI, 0.05 * Math.cos(k * 2.1), 0.06 * Math.sin(k * 1.7)));
			bad.add(mira(3, k >= Tiro.VICINI, 0.42 * Math.cos(k * 1.3), 0.5 * Math.sin(k * 2.3)));
		}
		assertEquals(2, Tiro.voto(Tiro.punti(good)), "points " + Tiro.punti(good));
		assertEquals(0, Tiro.voto(Tiro.punti(bad)), "points " + Tiro.punti(bad));
		assertEquals(1, Tiro.voto(55));
		int none = Disegno.legge(Tiro.fogli(List.of()).testo()).size();
		assertEquals(none + 2 * Tiro.COLPI, Disegno.legge(Tiro.fogli(good).testo()).size());
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("bene", PaginaCampo.tiro(good));
		pages.put("male", PaginaCampo.tiro(bad));
		long day = Poligono.prossimo(28 * 3);
		pages.put("campo", PaginaCampo.prima(new PaginaCampo.Stato(day, 10, 3, 3 | Patentini.REGOLE, 1, false, Set.of(), null, -1, true, day, true)));
		pages.put("altro_giorno", PaginaCampo.prima(new PaginaCampo.Stato(day - 1, 10, 3, 0, 1, false, Set.of(), null, -1, false, day, false)));
		PagineScritte.scrive("poligono", pages);
		assertTrue(pages.get("campo").voci().stream().anyMatch(v -> "campo:tiro_mezzo".equals(v.azione())), "who knows the tracked one may aim it");
		assertFalse(pages.get("altro_giorno").voci().stream().anyMatch(v -> String.valueOf(v.azione()).startsWith("campo:tiro")), "not on another day");
	}

	private static double[][] bocca(int pad, float turn, float rise) {
		// a vehicle in the middle of its place, nose to the targets: across, along, over the ground
		double[] m = new Torretta(turn, rise).bocca(0, 0, 0, 0);
		// with yaw 0 it looks along z: x grows to the left of who looks, as u does the other way round
		return new double[][] {{CampoManovra.PIAZZOLE[pad] - m[0], 141.5 + m[2], m[1]}, {-m[3], m[5], m[4]}};
	}

	/** From each of the three places each of its five can be hit, by who puts the mark of the right distance on it. */
	@Test
	void theLongRange() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		assertEquals(15, Bersagli.TUTTI.size());
		for (Bersaglio b : Bersagli.TUTTI) {
			for (int k = 0; k < b.largo(); k++) {
				int x = Terrequiete.zona().x(b.u() - k, b.v()), z = Terrequiete.zona().z(b.u() - k, b.v());
				assertEquals(0, CampoManovra.quota(b.u() - k, b.v()), b.id() + " stands on level ground");
				Column c = field.plan(x, z, new Column());
				assertTrue(c.get(1) == null || c.get(1).equals(Column.AIR) || c.get(1).contains("grass") || c.get(1).contains("poppy"), b.id() + ": " + c.get(1));
			}
			double[][] zero = bocca(b.piazzola(), 0, 0);
			double du = b.mezzo() - CampoManovra.PIAZZOLE[b.piazzola()], dv = b.v() - (141.5 + Torretta.ASSE), far = Math.hypot(du, dv);
			float turn = (float) Math.toDegrees(Math.atan2(du, dv)), rise = (float) Bersagli.alzo(far - Torretta.BOCCA);
			assertTrue(Math.abs(turn) < 30 && rise > Torretta.GIU && rise < Torretta.SU, b.id() + ": " + turn + " " + rise);
			double[][] at = bocca(b.piazzola(), turn, rise);
			Fine end = Bersagli.fine(at[0], at[1], Bersagli.TUTTI);
			assertEquals(b, end.colpito(), b.id() + " from " + zero[0][0] + ": " + end);
			assertTrue(end.ticks() < 30, "in less than a second and a half");
			Fine gone = Bersagli.fine(at[0], at[1], Bersagli.TUTTI.stream().filter(o -> o != b).toList());
			assertNull(gone.colpito(), "once it is down there is only the ground behind it");
			// the marks of the sight: where a shot passes is where it is drawn
			double[] m = {at[0][0], at[0][2], at[0][1], at[1][0], at[1][2], at[1][1]}, on = Mira.dove(m, far - Torretta.BOCCA);
			assertEquals(1, on[1], 0.35, "the mark is on it");
		}
		assertEquals(2, Bersagli.voto(4));
		assertEquals(1, Bersagli.voto(2));
		assertEquals(0, Bersagli.voto(1));
	}

	/** Whatever way it points, what leaves the tube either comes down on this side of the bank or does not leave it. */
	@Test
	void nothingLeavesTheField() {
		int shot = 0, no = 0;
		for (int pad = 0; pad < 3; pad++) {
			for (float turn = -60; turn <= 60; turn += 3) {
				for (float rise = Torretta.GIU; rise <= Torretta.SU; rise += 1) {
					double[][] at = bocca(pad, turn, rise);
					Fine f = Bersagli.fine(at[0], at[1], Bersagli.TUTTI);
					if (f.dentro()) {
						shot++;
						assertTrue(f.v() < CampoManovra.BANCO_V1 && f.u() > -CampoManovra.SINISTRA && f.u() < 7, "it lands at " + f.u() + "," + f.v());
					} else {
						no++;
					}
				}
			}
		}
		assertTrue(shot > 1000 && no > 200, shot + " " + no);
		assertEquals(-1, Bersagli.piazzola(-52, 120));
		assertEquals(1, Bersagli.piazzola(-52, 141));
		assertEquals(-1, Bersagli.piazzola(-40, 141));
	}

	/** Where a thing is on the screen: what is ahead in the middle, what is on the right on the right, what is behind nowhere. */
	@Test
	void theScreen() {
		double fov = Math.toRadians(70);
		for (float yaw : new float[] {0, 90, -45, 170}) {
			double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), rx = -Math.cos(a), rz = -Math.sin(a);
			double[] on = Mira.schermo(new double[] {fx * 20, 0, fz * 20}, 0, 0, 0, yaw, 0, fov, 400, 240);
			assertEquals(200, on[0], 1e-6);
			assertEquals(120, on[1], 1e-6);
			double[] right = Mira.schermo(new double[] {fx * 20 + rx * 3, 0, fz * 20 + rz * 3}, 0, 0, 0, yaw, 0, fov, 400, 240);
			assertTrue(right[0] > 220 && Math.abs(right[1] - 120) < 1e-6);
			double[] up = Mira.schermo(new double[] {fx * 20, 3, fz * 20}, 0, 0, 0, yaw, 0, fov, 400, 240);
			assertTrue(up[1] < 100 && Math.abs(up[0] - 200) < 1e-6);
			assertNull(Mira.schermo(new double[] {-fx * 20, 0, -fz * 20}, 0, 0, 0, yaw, 0, fov, 400, 240));
			// looking down by ten degrees, what is ten degrees down is in the middle
			double[] low = Mira.schermo(new double[] {fx * 20, -20 * Math.tan(Math.toRadians(10)), fz * 20}, 0, 0, 0, yaw, 10, fov, 400, 240);
			assertEquals(120, low[1], 1e-6);
		}
	}
}
