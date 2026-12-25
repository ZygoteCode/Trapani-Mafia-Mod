package it.trapanimafia.world.live.mare;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.Porti;
import it.trapanimafia.world.live.Flotta;
import it.trapanimafia.world.live.mare.Uscite.Barca;
import it.trapanimafia.world.live.mare.Viaggio.Stato;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The trawlers that leave their moorings (phase 20 [PV-22]): on the water all the way, never one through another, in port when the calendar of the fleet says so. */
class UsciteTest {
	private static final String MAZARA = "mazara_del_vallo";

	private static boolean land(double x, double z) {
		CityRepository.Loaded l = CityRepository.at((int) Math.floor(x), (int) Math.floor(z));
		return l != null && l.data().landMask().isLand((int) Math.floor(x), (int) Math.floor(z));
	}

	@Test
	void everyBoatHasItsWayToTheSea() {
		int boats = 0, ways = 0;
		List<String> aground = new ArrayList<>();
		for (String town : Porti.all().stream().filter(p -> p.pescherecci() > 0).map(Porti.Porto::comune).distinct().toList()) {
			long t0 = System.nanoTime();
			Uscite.barche(town);
			System.out.printf("vie tracciate in %d ms%n", (System.nanoTime() - t0) / 1_000_000);
			for (Barca b : Uscite.barche(town)) {
				boats++;
				Porti.Porto p = Porti.at((int) b.posto().x(), (int) b.posto().z());
				if (b.out() == null) {
					System.out.println("  senza via: " + p.id() + " " + b);
					continue;
				}
				ways++;
				Rotta out = b.out();
				Rotta.Punto end = out.at(out.duration());
				int near = 999;
				for (int r = 0; r < 400 && near == 999; r += 10) {
					for (int a = 0; a < 360; a += 15) {
						if (land(end.x() + r * Math.cos(Math.toRadians(a)), end.z() + r * Math.sin(Math.toRadians(a)))) {
							near = r;
							break;
						}
					}
				}
				System.out.printf("  %s gruppo %d: %.0f m in %.1f ore, finisce a %.0f,%.0f, terra a %d; parte alle %.1f, torna alle %.1f%n", p.id(), b.gruppo(), out.length(), out.duration() / 1000, end.x(), end.z(), near,
						b.parte(), b.torna());
				assertTrue(b.parte() > 1 && b.parte() + out.duration() / 1000 < b.torna() - out.duration() / 1000 + 1.5 && b.torna() < 21, "hours of " + p.id() + ": " + b.parte() + ", " + b.torna());
				int hits = 0;
				for (double t = 0; t < out.duration(); t += 6) {
					Rotta.Punto at = out.at(t);
					double rad = Math.toRadians(at.yaw()), fx = -Math.sin(rad), fz = Math.cos(rad);
					for (double a : new double[] {-10, 0, 10}) {
						hits += land(at.x() + fx * a, at.z() + fz * a) ? 1 : 0;
					}
				}
				if (hits > 0) {
					aground.add(p.id() + " " + (int) b.posto().x() + "," + (int) b.posto().z() + " x" + hits);
				}
			}
		}
		System.out.println(boats + " pescherecci, " + ways + " vie, a terra: " + aground);
		assertTrue(boats >= 40 && ways >= boats * 0.95, ways + " ways for " + boats);
		assertTrue(aground.size() <= boats / 12, "aground: " + aground);
	}

	@Test
	void noneThroughAnother() {
		List<Barca> boats = Uscite.barche(MAZARA);
		int moving = 0, touching = 0, most = 0;
		double nearest = 1e9;
		Map<String, Integer> kinds = new java.util.TreeMap<>();
		for (long day = 0; day < 24; day++) {
			for (double clock = Navigazione.clock(day, 0); clock < Navigazione.clock(day, 24); clock += 20) {
				List<Stato> now = new ArrayList<>();
				int go = 0;
				for (Barca b : boats) {
					Stato s = Uscite.dove(b, clock);
					if (s != null) {
						now.add(s);
						go += s.phase() != Viaggio.Fase.FERMA ? 1 : 0;
					}
				}
				most = Math.max(most, go);
				for (Stato a : now) {
					if (a.phase() == Viaggio.Fase.FERMA) {
						continue;
					}
					moving++;
					for (Stato b : now) {
						if (a != b) {
							double d = Math.hypot(a.x() - b.x(), a.z() - b.z());
							nearest = Math.min(nearest, d);
							if (touch(a, b)) {
								touching++;
								kinds.merge(a.phase() + " " + b.phase() + " " + (int) (a.x() / 60) * 60 + "," + (int) (a.z() / 60) * 60, 1, Integer::sum);
							}
						}
					}
				}
			}
		}
		System.out.printf("in 24 giorni: %d momenti in viaggio, %d scafi che si toccano, il più vicino a %.1f, al massimo %d insieme%n", moving, touching, nearest, most);
		kinds.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).limit(25).forEach(e -> System.out.println("   tocca " + e));
		assertTrue(touching * 100 <= moving * 2, touching + " of " + moving + " through another boat");
	}

	private static boolean touch(Stato a, Stato b) {
		if (Math.hypot(a.x() - b.x(), a.z() - b.z()) > 24) {
			return false;
		}
		double rad = Math.toRadians(b.yaw()), ex = -Math.sin(rad), ez = Math.cos(rad);
		for (double s = -10; s <= 10; s += 2.5) {
			double[] p = a.point(s, 0);
			double dx = p[0] - b.x(), dz = p[1] - b.z();
			if (Math.abs(dx * ex + dz * ez) < 12 && Math.abs(dx * -ez + dz * ex) < 5) {
				return true;
			}
		}
		return false;
	}

	@Test
	void inPortWhenTheFleetIs() {
		List<Barca> boats = Uscite.barche(MAZARA);
		int[] of = new int[4];
		boats.forEach(b -> of[b.gruppo() + 1]++);
		System.out.println("gruppi " + of[1] + " " + of[2] + " " + of[3] + ", in giornata " + of[0]);
		for (long day = 0; day < 60; day++) {
			double noon = Navigazione.clock(day, 12), night = Navigazione.clock(day, 23);
			int out = 0;
			for (Barca b : boats) {
				if (b.gruppo() >= 0) {
					assertEquals(Flotta.inMare(b.gruppo(), day), !Uscite.ferma(b, night), "the night of day " + day);
					if (Flotta.rientra(b.gruppo(), day)) {
						assertFalse(Uscite.ferma(b, noon), "at noon it is still coming home");
					}
				} else {
					assertTrue(Uscite.ferma(b, night), "home every evening");
				}
				if (Flotta.fermo(day) && !Flotta.rientra(Math.max(0, b.gruppo()), day)) {
					assertTrue(Uscite.ferma(b, noon), "nobody fishes on day " + day);
				}
				out += Uscite.ferma(b, noon) ? 0 : 1;
				if (Uscite.ferma(b, night)) {
					assertEquals(Viaggio.Fase.FERMA, Uscite.dove(b, night).phase());
				}
			}
			if (day < 10) {
				System.out.println("giorno " + day + ": fuori a mezzogiorno " + out + " su " + boats.size());
			}
		}
		Barca first = boats.getFirst();
		assertEquals(first, Uscite.sopra((int) Math.floor(first.posto().x()), (int) Math.floor(first.posto().z())), "whose deck it is");
		assertNotNull(first.molo());
	}
}
