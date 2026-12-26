package it.trapanimafia.forze;

import it.trapanimafia.forze.Pilotaggio.Assetto;
import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The jet of who is learning: how it goes, where it may, the rings, the target (phase 28 [FA-45]). */
class VoloTest {
	private static Assetto inizio(double[] at) {
		return new Assetto(at[0], at[1], at[2], (float) at[3], 0, 0, 1.8);
	}

	/** Whatever one does with the stick it stays over its piece of sea, between its two heights, at a pace it may have; and it never jumps. */
	@Test
	void whereItMayGo() {
		SplittableRandom rng = new SplittableRandom(28);
		for (int flight = 0; flight < 60; flight++) {
			Assetto a = inizio(Porte.di(flight % 2 == 0 ? "primo" : "naviga").inizio());
			float yaw = a.yaw(), pitch = 0;
			int gas = 0;
			for (int t = 0; t < 4_000; t++) {
				if (t % 60 == 0) {
					yaw = rng.nextInt(360) - 180;
					pitch = rng.nextInt(181) - 90;
					gas = rng.nextInt(3) - 1;
				}
				Assetto b = Pilotaggio.dopo(a, yaw, pitch, gas);
				double step = Math.sqrt(Math.pow(b.x() - a.x(), 2) + Math.pow(b.y() - a.y(), 2) + Math.pow(b.z() - a.z(), 2));
				assertTrue(step <= Pilotaggio.FORTE + 0.01, "it jumps by " + step);
				assertTrue(b.passo() >= Pilotaggio.PIANO && b.passo() <= Pilotaggio.FORTE);
				assertTrue(b.y() >= Pilotaggio.BASSO - 2 && b.y() <= Pilotaggio.ALTO + 2, "at " + b.y());
				assertTrue(b.x() > Pilotaggio.X0 - 260 && b.x() < Pilotaggio.X1 + 260 && b.z() > Pilotaggio.Z0 - 260 && b.z() < Pilotaggio.Z1 + 260, "it is at " + b.x() + "," + b.z());
				assertTrue(Math.abs(Inseguimento.gradi(b.yaw() - a.yaw())) < 4 && Math.abs(b.pitch() - a.pitch()) < 2 && Math.abs(b.roll()) <= 67);
				assertTrue(b.motore() >= 1 && b.motore() <= 10);
				a = b;
			}
		}
	}

	/** Under it there is the sea and nobody's house: a rock at the most, far below. */
	@Test
	void overTheSea() {
		var land = CityRepository.get().data().landMask();
		int some = 0, all = 0;
		for (int x = (int) Pilotaggio.X0 - 260; x <= Pilotaggio.X1 + 260; x += 40) {
			for (int z = (int) Pilotaggio.Z0 - 260; z <= Pilotaggio.Z1 + 260; z += 40) {
				all++;
				some += land.isLand(x, z) ? 1 : 0;
			}
		}
		assertTrue(some * 1000 < all, some + " of " + all + " over land");
		for (Percorso c : Porte.tutti()) {
			for (Porta p : c.porte()) {
				if (!p.acqua()) {
					assertTrue(Pilotaggio.dentro(p.x(), p.z()) && p.y() - p.raggio() > Pilotaggio.BASSO + 4 && p.y() + p.raggio() < Pilotaggio.ALTO, c.id() + " at " + p);
				}
			}
		}
		for (double t = 0; t < 8_000; t += 20) {
			double[] at = Porte.bersaglio(t);
			assertTrue(Pilotaggio.dentro(at[0], at[2]) && at[1] > Pilotaggio.BASSO + 60 && at[1] < Pilotaggio.ALTO - 60);
		}
	}

	/** Looking at a thing: yaw and pitch of the eyes, as the game has them. */
	private static float[] occhi(Assetto a, double x, double y, double z) {
		double dx = x - a.x(), dy = y - a.y(), dz = z - a.z();
		return new float[] {(float) Math.toDegrees(Math.atan2(-dx, dz)), (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)))};
	}

	/** Somebody who looks at the next ring, and nothing else, goes through all of them in the time there is. */
	@Test
	void theRings() {
		for (String id : new String[] {"primo", "naviga", "esame"}) {
			Percorso c = Porte.di(id);
			assertEquals(id.equals("esame"), c.segue());
			for (int gas = 0; gas <= 1; gas++) {
				Assetto a = inizio(c.inizio());
				int gate = 0, took = 0, t = 0;
				while (gate < c.porte().size() && t++ < c.tempo()) {
					Porta p = c.porte().get(gate);
					float[] e = occhi(a, p.x(), p.y(), p.z());
					Assetto b = Pilotaggio.dopo(a, e[0], e[1], gas);
					if (Porte.passa(p, new double[] {a.x(), a.y(), a.z()}, new double[] {b.x(), b.y(), b.z()})) {
						took++;
						gate++;
					} else if (Porte.persa(p, b.x(), b.z())) {
						gate++;
					}
					a = b;
				}
				System.out.println("volo " + id + (gas > 0 ? " a tutto motore" : "") + ": " + took + " of " + c.porte().size() + " in " + t + " ticks of " + c.tempo());
				assertTrue(took >= c.porte().size() - gas, id + ": " + took + " taken");
				assertTrue(t < c.tempo() * 0.8, id + " in " + t);
				if (id.equals("primo")) {
					assertTrue(t > AlSimulatore.MINIMO, "nobody is quicker than what is believed at the simulator: " + t);
				}
			}
		}
	}

	/** The target can be kept before the nose for as long as one has to, by who comes up behind it and looks at it; not by who goes straight on. */
	@Test
	void theTarget() {
		Assetto a = inizio(Porte.dietro()), still = a;
		int kept = 0, none = 0, t = 0;
		while (kept < Porte.SEGUE && t < Porte.di("esame").tempo() * 6 / 10) {
			double[] g = Porte.bersaglio(t++);
			double far = Math.sqrt(Math.pow(g[0] - a.x(), 2) + Math.pow(g[1] - a.y(), 2) + Math.pow(g[2] - a.z(), 2));
			float[] e = occhi(a, g[0], g[1], g[2]);
			a = Pilotaggio.dopo(a, e[0], e[1], far > 60 ? 1 : far < 40 ? -1 : 0);
			kept += Porte.segue(new double[] {a.x(), a.y(), a.z()}, a.verso(), Porte.bersaglio(t)) ? 1 : 0;
			still = Pilotaggio.dopo(still, still.yaw(), 0, 0);
			none += Porte.segue(new double[] {still.x(), still.y(), still.z()}, still.verso(), Porte.bersaglio(t)) ? 1 : 0;
		}
		System.out.println("bersaglio: " + kept + " in " + t + " ticks, going straight on " + none);
		assertEquals(Porte.SEGUE, kept, "after " + t);
		assertTrue(none < kept / 2);
		double[] p = Porte.bersaglio(100), q = Porte.bersaglio(101);
		double pace = Math.sqrt(Math.pow(q[0] - p[0], 2) + Math.pow(q[1] - p[1], 2) + Math.pow(q[2] - p[2], 2));
		assertTrue(pace > Pilotaggio.PIANO && pace < Pilotaggio.FORTE - 0.3, "it can be followed: " + pace);
	}

	@Test
	void throughAndPast() {
		Porta p = new Porta(0, 100, 0, 0, 10, false); // one goes through it towards the south
		assertTrue(Porte.passa(p, new double[] {2, 101, -1}, new double[] {2, 101, 1}));
		assertFalse(Porte.passa(p, new double[] {2, 101, 1}, new double[] {2, 101, -1}), "the wrong way round");
		assertFalse(Porte.passa(p, new double[] {16, 101, -1}, new double[] {16, 101, 1}), "beside it");
		assertFalse(Porte.passa(p, new double[] {0, 120, -1}, new double[] {0, 120, 1}), "over it");
		assertTrue(Porte.persa(p, 0, 60));
		assertFalse(Porte.persa(p, 0, -60) || Porte.persa(p, 0, 20));
	}
}
