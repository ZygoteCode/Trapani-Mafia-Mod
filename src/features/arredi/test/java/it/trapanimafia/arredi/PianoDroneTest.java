package it.trapanimafia.arredi;

import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.fuoco.Evacuazione;
import it.trapanimafia.provincia.fuoco.GrandeIncendio;
import it.trapanimafia.provincia.fuoco.PianoDrone;
import it.trapanimafia.provincia.fuoco.PianoDrone.Fase;
import it.trapanimafia.provincia.fuoco.Rischio;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The drone somebody pilots over a great fire [VF-48]: over the real ground of the seven woods. */
class PianoDroneTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	private static double[] wind() {
		long day = 0;
		while (!(Rischio.di(day) >= 70 && it.trapanimafia.core.provincia.Allerte.piove(day, 14) == 0)) {
			day++;
		}
		return Rischio.vento(day);
	}

	/** Wherever one flies it, by whatever way, over mountains and cliffs: the battery is always enough to come home, it never touches anything, and never leaves the reach of its radio. */
	@Test
	void theBatteryIsAlwaysEnough() {
		double[] wind = wind();
		PianoDrone.Suolo ground = (x, z) -> CityTerrain.terrainY((int) Math.floor(x), (int) Math.floor(z)) + 1;
		int least = Integer.MAX_VALUE, back = 0, flights = 0;
		double farthest = 0;
		for (Bosco b : Bosco.tutti()) {
			CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
			GrandeIncendio.Campo c = GrandeIncendio.campo(data, b, 3, wind[0], wind[1], 7);
			for (int n = 0; n < 24; n++) {
				SplittableRandom rng = new SplittableRandom(n * 31L + b.x());
				double px = c.x() + 0.5, pz = c.z() + 0.5;
				PianoDrone d = new PianoDrone(px, ground.y(px, pz), pz, ground);
				double yaw = rng.nextDouble(360), up = 0, f = 1, r = 0;
				int t = 0, home = -1;
				while (d.fase != Fase.A_TERRA) {
					if (t % 40 == 0) { // somebody who does not know what they want: the worst of pilots
						yaw += rng.nextDouble(-70, 70);
						f = rng.nextInt(5) == 0 ? -1 : 1;
						r = rng.nextInt(-1, 2) * 0.6;
						up = rng.nextInt(-1, 2);
					}
					Fase before = d.fase;
					double y = d.y;
					d.passo(f, r, up, yaw);
					t++;
					home = before != Fase.TORNA && d.fase == Fase.TORNA ? t : home;
					assertTrue(Math.abs(d.y - y) <= PianoDrone.SALE + 1e-6 || d.fase == Fase.LIBERO && d.y > y && d.y - y < PianoDrone.SALE + 1e-6, b.id() + " jumps " + (d.y - y));
					assertTrue(d.lontano() <= PianoDrone.RAGGIO + 1e-6, b.id());
					if (d.fase == Fase.LIBERO || d.fase == Fase.TORNA) {
						assertTrue(d.quota() >= 2.5, b.id() + " " + n + ": " + d.fase + " at " + d.quota() + " of the ground");
					}
					assertTrue(PianoDrone.possibile(d.lontano(), d.y - d.y0, t), "the server believes it");
					farthest = Math.max(farthest, d.lontano());
					assertTrue(d.batteria >= 0, b.id() + " " + n + ": no battery left, " + d.fase + " at " + d.lontano());
				}
				assertEquals(px, d.x, 0.3);
				assertEquals(pz, d.z, 0.3);
				least = Math.min(least, d.batteria);
				back += home > 0 ? 1 : 0;
				flights++;
			}
		}
		System.out.printf("  drone: %d voli, rientrato da solo %d volte, batteria mai sotto %d tick, fino a %.0f blocchi%n", flights, back, least, farthest);
		assertEquals(flights, back);
	}

	/** From the post one reaches every front there is with the battery, and looks at it. */
	@Test
	void everyFrontIsWithinReach() {
		double[] wind = wind();
		PianoDrone.Suolo ground = (x, z) -> CityTerrain.terrainY((int) Math.floor(x), (int) Math.floor(z)) + 1;
		for (Bosco b : Bosco.tutti()) {
			CityRepository.Loaded data = CityRepository.at(b.x(), b.z());
			GrandeIncendio.Campo c = GrandeIncendio.campo(data, b, 3, wind[0], wind[1], 7);
			PianoDrone d = new PianoDrone(c.x() + 0.5, ground.y(c.x(), c.z()), c.z() + 0.5, ground);
			int seen = 0, held = 0, t = 0;
			StringBuilder far = new StringBuilder();
			for (int[] i : c.inneschi()) {
				far.append(' ').append(Math.round(Math.hypot(i[0] - c.x(), i[1] - c.z())));
			}
			while (d.fase != Fase.A_TERRA && t < PianoDrone.BATTERIA) {
				int[] to = c.inneschi().get(Math.min(seen, c.inneschi().size() - 1));
				double dx = to[0] - d.x, dz = to[1] - d.z, dist = Math.hypot(dx, dz), ty = ground.y(to[0], to[1]), yaw = Math.toDegrees(Math.atan2(-dx, dz)), pitch = Math.toDegrees(Math.atan2(d.y - ty, dist));
				boolean at = seen < c.inneschi().size() && PianoDrone.inquadra(d.x, d.y, d.z, yaw, pitch, to[0], ty, to[1]);
				held = at ? held + 1 : 0;
				if (held >= PianoDrone.FERMO) {
					seen++;
					held = 0;
					if (seen == c.inneschi().size()) {
						d.torna();
					}
				}
				d.passo(at ? 0 : 1, 0, d.quota() < 55 ? 1 : 0, yaw);
				t++;
			}
			long houses = Evacuazione.di(data, b.x(), b.z(), wind[0], wind[1], 9).stream().filter(h -> Math.hypot(h.x() - c.x(), h.z() - c.z()) < PianoDrone.RAGGIO + PianoDrone.VEDE).count();
			System.out.printf("  %s: fronti a%s blocchi, visti %d su %d in %d s, avanza batteria per %d s; case a portata %d%n", b.id(), far, seen, c.inneschi().size(), t / 20, d.batteria / 20, houses);
			assertEquals(c.inneschi().size(), seen, b.id());
		}
	}

	@Test
	void whatIsInTheMiddleOfThePicture() {
		assertTrue(PianoDrone.inquadra(0, 50, 0, 0, 45, 0, 0, 50));
		assertFalse(PianoDrone.inquadra(0, 50, 0, 180, 45, 0, 0, 50), "behind");
		assertFalse(PianoDrone.inquadra(0, 50, 0, 20, 45, 0, 0, 50), "beside");
		assertTrue(PianoDrone.inquadra(0, 50, 0, 90, 90, 0, 0, 0), "straight down, wherever one is turned");
		assertFalse(PianoDrone.inquadra(0, 50, 0, 0, 10, 0, 0, 284), "too far");
		assertFalse(PianoDrone.possibile(400, 0, 200));
		assertTrue(PianoDrone.possibile(190, 40, 200));
	}
}
