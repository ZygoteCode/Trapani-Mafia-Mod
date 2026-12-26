package it.trapanimafia.sanita;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.sanita.MissioneSoccorso.Mezzo;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The helicopter of the rescues and the sea ambulance (phase 27 [OS-25, OS-26, OS-27]): the way they go, where they come down, when they do not leave. */
class VoloTest {
	@org.junit.jupiter.api.BeforeAll
	static void blocks() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
	}

	private static void smooth(Rotta r) {
		Rotta.Punto before = r.at(0);
		for (int t = 1; t <= r.lungo(); t++) {
			Rotta.Punto p = r.at(t);
			double step = Math.hypot(p.x() - before.x(), p.z() - before.z()), up = Math.abs(p.y() - before.y()), turn = Math.abs(((p.yaw() - before.yaw()) % 360 + 540) % 360 - 180);
			assertTrue(step <= r.velocita() + 0.05, "a leap of " + step + " at " + t);
			assertTrue(up < 0.95, "falls " + up + " at " + t);
			assertTrue(turn < 5.5, "turns " + turn + " at " + t);
			assertTrue(Math.abs(p.pitch()) < 20 && Math.abs(p.bank()) < 20 && p.giri() >= 0 && p.giri() <= 1);
			before = p;
		}
		Rotta.Punto last = r.at(r.lungo());
		assertEquals(r.bx(), last.x(), 0.01);
		assertEquals(r.bz(), last.z(), 0.01);
	}

	@Test
	void theWayIsSmooth() {
		Rotta up = new Rotta(false, 0.5, 100, 0.5, 520, 108, -40, 58, 1_000, 90, 0, true, false), down = new Rotta(false, 620, 108, 0, 0.5, 100, 0.5, 58, 2_000, 0, 90, false, true), sea = new Rotta(true, 0, 62.8, 0, -290, 62.8, 238, 0, 0, 30, 90, true, true);
		for (Rotta r : List.of(up, down, sea)) {
			smooth(r);
			assertEquals(r, Rotta.leggi(r.scritta()));
		}
		assertTrue(up.at(0).aTerra() && up.at(60).giri() > 0.3 && up.at(up.lungo()).y() > 160, "it climbs");
		assertTrue(down.at(down.lungo()).aTerra() && down.at(down.lungo()).giri() < 0.01, "the blades stop");
		assertEquals(62.8, sea.at(200).y(), 1e-6);
		assertEquals(null, Rotta.leggi("niente"));
	}

	/** The last blocks before a pad: higher than any house of the towns until it is over its own ground. */
	@Test
	void itComesDownOverTheRoofs() {
		Rotta r = new Rotta(false, 620, 8, 0, 0, 0, 0, 58, 0, 0, 90, false, true);
		for (int t = 0; t < r.lungo(); t++) {
			Rotta.Punto p = r.at(t);
			double far = Math.hypot(p.x(), p.z());
			assertTrue(far < 16 || p.y() > Math.min(28, far * 0.55), "at " + (int) far + " blocks only " + (int) p.y() + " high");
		}
	}

	@Test
	void everyPadIsOnLevelGround() {
		Set<String> names = new HashSet<>();
		it.trapanimafia.arredi.Town town = new it.trapanimafia.arredi.Town(java.util.Map.of());
		for (it.trapanimafia.world.live.SetUps.SetUp s : Piste.tutte(10)) { // on the ground as it is built, with its walls and its prickly pears
			if (!s.id().contains("/luci/")) { // of the lamps those that can
				CityRepository.Loaded d = CityRepository.over(s.x() - 24, s.z() - 24, s.x() + 24, s.z() + 24);
				assertTrue(town.ciSta(d, s.blocks().get()) || s.others().stream().anyMatch(o -> town.ciSta(d, o.get())), s.id() + " has no room");
			}
		}
		for (Piazzola p : Piazzola.tutte()) {
			assertTrue(names.add(p.id()));
			CityRepository.Loaded d = CityRepository.over(p.x() - 40, p.z() - 40, p.x() + 40, p.z() + 40);
			assertNotNull(d, p.id());
			Set<Integer> levels = new HashSet<>();
			for (int dx = -2; dx <= 2; dx++) {
				for (int dz = -2; dz <= 2; dz++) {
					assertTrue(CityTerrain.land(d.data(), p.x() + dx, p.z() + dz) && !CityTerrain.built(d.data(), d.index(), p.x() + dx, p.z() + dz), p.id() + " is not free");
					levels.add((int) CityTerrain.standY(p.x() + dx, p.z() + dz));
				}
			}
			assertEquals(1, levels.size(), p.id() + " is not level: " + levels);
			assertEquals(25, Piste.lastra(p).size(), p.id());
			// its middle is under the middle of the helicopter
			assertEquals(p.x(), Piste.lastra(p).keySet().stream().mapToInt(net.minecraft.core.BlockPos::getX).average().orElseThrow(), 0.01, p.id());
			assertEquals(p.z(), Piste.lastra(p).keySet().stream().mapToInt(net.minecraft.core.BlockPos::getZ).average().orElseThrow(), 0.01, p.id());
		}
		for (Presidio p : Presidio.tutti()) {
			assertNotNull(Piazzola.del(p), "no pad for " + p.id());
		}
		for (Piazzola.Molo m : Piazzola.moli()) { // the boat lies in the water, and sees nothing but water all the way out
			CityRepository.Loaded d = CityRepository.over(m.mare()[0] - 460, m.mare()[1] - 460, m.mare()[0] + 460, m.mare()[1] + 460);
			for (int k = 0; k <= 60; k++) {
				int x = m.mare()[0] + (m.largo()[0] - m.mare()[0]) * k / 60, z = m.mare()[1] + (m.largo()[1] - m.mare()[1]) * k / 60;
				for (int side : new int[] {-3, 0, 3}) {
					assertFalse(CityTerrain.land(d.data(), x + side, z) || CityTerrain.land(d.data(), x, z + side), m.id() + " runs aground at " + x + "," + z);
				}
			}
		}
	}

	private static long giorno(java.util.function.LongPredicate that) {
		for (long d = 0; d < 6_000; d++) {
			if (that.test(d)) {
				return d;
			}
		}
		throw new AssertionError("no such day");
	}

	@Test
	void howOneLeavesAnIsland() {
		long calm = giorno(d -> FinestraDiVolo.vento(d) == 0 && Allerte.di(d).livello() == Allerte.Livello.VERDE), gale = giorno(d -> FinestraDiVolo.vento(d) == 3);
		Condizione heart = Condizione.di("dolore_al_petto"), wrist = Condizione.di("frattura");
		Presidio trapani = Presidio.di(Presidio.TRAPANI), nagar = Presidio.di("bernardo_nagar");
		Piazzola fav = Piazzola.di("favignana"), pan = Piazzola.di("pantelleria"), lev = Piazzola.di("levanzo");
		assertEquals(Mezzo.ELICOTTERO, MissioneSoccorso.per(heart, fav.x(), fav.z(), trapani, calm, 11).mezzo());
		assertEquals(Mezzo.IDROAMBULANZA, MissioneSoccorso.per(wrist, fav.x(), fav.z(), trapani, calm, 11).mezzo());
		assertEquals(Mezzo.IDROAMBULANZA, MissioneSoccorso.per(heart, lev.x(), lev.z(), trapani, calm, 23).mezzo(), "no lamps at Levanzo: by sea");
		assertEquals(Mezzo.NAVE, MissioneSoccorso.per(heart, fav.x(), fav.z(), trapani, gale, 11).mezzo());
		assertEquals(Mezzo.AEREO, MissioneSoccorso.per(heart, pan.x(), pan.z(), trapani, gale, 11).mezzo());
		assertEquals(FinestraDiVolo.Stato.DA_LONTANO, MissioneSoccorso.per(heart, pan.x(), pan.z(), trapani, calm, 23).stato());
		assertEquals(Mezzo.NESSUNO, MissioneSoccorso.per(wrist, pan.x(), pan.z(), nagar, calm, 11).mezzo(), "the island has its own hospital");
		assertEquals(Mezzo.NESSUNO, MissioneSoccorso.per(heart, 420, 60, trapani, calm, 11).mezzo(), "in the city one goes by road");
		assertEquals(Mezzo.NESSUNO, MissioneSoccorso.per(null, 0, 0, null, 0, 0).mezzo());
		Map<Mezzo, Integer> all = new EnumMap<>(Mezzo.class);
		for (long day = 0; day < 600; day++) {
			for (double hour = 1; hour < 24; hour += 4) {
				for (Piazzola p : Piazzola.tutte()) {
					if (!p.isola().isEmpty()) {
						MissioneSoccorso m = MissioneSoccorso.per(heart, p.x(), p.z(), trapani, day, hour);
						all.merge(m.mezzo(), 1, Integer::sum);
						assertTrue(m.mezzo() != Mezzo.NESSUNO && m.minuti() > 0 && m.minuti() < 120 && m.attesa() < 100, p.id() + " " + m);
					}
				}
			}
		}
		System.out.println("dalle isole, per il cuore: " + all);
		assertTrue(all.get(Mezzo.ELICOTTERO) > all.get(Mezzo.IDROAMBULANZA) && all.containsKey(Mezzo.NAVE) && all.containsKey(Mezzo.AEREO));
	}

	@Test
	void theSleeveTurnsWithTheWind() {
		Set<Integer> ways = new HashSet<>();
		for (CityWeather.Wind w : CityWeather.Wind.values()) {
			ways.add(Piste.manica(w));
		}
		assertEquals(3, ways.size());
	}
}
