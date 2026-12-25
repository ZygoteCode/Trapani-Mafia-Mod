package it.trapanimafia.civic;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.RoadWalk;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Sensi;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** First the panel, then the speed camera, and the streets for one way (phase 19 [NC3-125, UL-46]). */
class VelocitaTest {
	private static CityData city;

	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
		city = CityRepository.get().data();
	}

	@AfterEach
	void asItWas() {
		Sensi.nuovi = List.of();
	}

	@Test
	void whatASpeedCosts() {
		assertEquals(0, Velocita.multa(20, 30));
		assertEquals(0, Velocita.multa(30, 30), "at the limit");
		assertEquals(0, Velocita.multa(35, 30), "within what is forgiven");
		assertEquals(4_200, Velocita.multa(35.5, 30));
		assertEquals(4_200, Velocita.multa(44, 30));
		assertEquals(17_300, Velocita.multa(46, 30));
		assertEquals(54_300, Velocita.multa(76, 30));
		assertEquals(84_500, Velocita.multa(120, 30));
	}

	@Test
	void theCamerasAreWhereOneIsToldLongBefore() {
		List<Velocita.Postazione> all = Velocita.postazioni(city);
		assertEquals(4, all.size(), "each on its street");
		long day = Velocita.dati().dal();
		List<SetUps.SetUp> before = Velocita.setUps(day - 1), on = Velocita.setUps(day);
		assertTrue(before.stream().noneMatch(s -> s.id().endsWith("cassa") || s.id().endsWith("avviso")), "first come the panels");
		for (Velocita.Postazione s : all) {
			System.out.println("autovelox: " + s.via() + " " + Math.round(s.x()) + "," + Math.round(s.z()));
			assertFalse(s.road().hasFlag(CityEnums.FLAG_ONEWAY));
			assertTrue(on.stream().anyMatch(u -> u.id().equals("velocita/" + s.id() + "/cassa")), "no room for the camera: " + s.via());
			for (int side : new int[] {1, -1}) {
				SetUps.SetUp warning = on.stream().filter(u -> u.id().equals("velocita/" + s.id() + "/" + side + "/avviso")).findFirst().orElse(null);
				assertNotNull(warning, "nobody is told on side " + side + " of " + s.via());
				double d = Math.hypot(warning.x() - s.x(), warning.z() - s.z());
				assertTrue(d > 60 && d < 90, s.via() + ": the sign is at " + d);
				assertTrue(before.stream().anyMatch(u -> u.id().equals("velocita/" + s.id() + "/" + side + "/pannello")), "no panel on side " + side + " of " + s.via());
			}
			assertEquals(30, Velocita.limite(s.x() + 40, s.z()));
		}
		assertEquals(50, Velocita.limite(-3000, -3000));
	}

	/** Whoever goes past it is seen, both ways; not who goes along the next street, nor who has just been carried far off. */
	@Test
	void whoGoesPast() {
		for (Velocita.Postazione s : Velocita.postazioni(city)) {
			for (int way : new int[] {1, -1}) {
				int seen = 0;
				double[] last = RoadWalk.along(s.road(), s.x(), s.z(), -way * s.hx(), -way * s.hz(), 30);
				for (double d = 29; d > -30; d--) {
					double[] now = RoadWalk.along(s.road(), s.x(), s.z(), -way * s.hx() * Math.signum(d == 0 ? 1 : d), -way * s.hz() * Math.signum(d == 0 ? 1 : d), Math.abs(d));
					seen += Velocita.passa(s, last[0], last[1], now[0], now[1]) ? 1 : 0;
					last = now;
				}
				assertEquals(1, seen, s.via() + ", way " + way);
			}
			assertFalse(Velocita.passa(s, s.x() - s.hx() - s.hz() * 20, s.z() - s.hz() + s.hx() * 20, s.x() + s.hx() - s.hz() * 20, s.z() + s.hz() + s.hx() * 20), "the next street");
			assertFalse(Velocita.passa(s, s.x() - s.hx() * 300, s.z() - s.hz() * 300, s.x() + s.hx(), s.z() + s.hz()), "carried here");
		}
	}

	@Test
	void whenTheyAreOnAndWhatTheyPayFor() {
		assertFalse(Velocita.accesi(0, false, 5));
		assertTrue(Velocita.accesi(0, false, 28));
		assertFalse(Velocita.accesi(4, false, 60), "a plan that does without");
		assertTrue(Velocita.accesi(64, true, 5), "a plan that wants them");
		assertEquals("buche", Velocita.destinazione(Set.of()));
		assertEquals("scuole", Velocita.destinazione(EnumSet.of(PianoTraffico.Misura.SCUOLE)));
		assertEquals(0, Velocita.umore(20, 20));
		assertEquals(2, Velocita.umore(90, 10));
		assertEquals(-2, Velocita.umore(10, 90));
		int[] calm = Velocita.firme(10, 0, 0, 0), angry = Velocita.firme(10, 9, 0, 1);
		assertTrue(calm[0] >= calm[1] && angry[1] > angry[0], "the more tickets, the more sign against");
	}

	@Test
	void whatThePanelSays() {
		assertEquals(List.of("28", "\u263A"), Pannelli.righe(28.3, 30));
		assertEquals(List.of("30", "\u263A"), Pannelli.righe(30.4, 30), "at the limit it is glad");
		assertEquals(List.of("41", "\u2639"), Pannelli.righe(41, 30));
		// a panel that looks north: who comes down from the north is read, who goes away, who is behind it or on the next street is not
		assertTrue(Pannelli.arriva(3, -30, 0, 0.4, 0, -1));
		assertFalse(Pannelli.arriva(3, -30, 0, -0.4, 0, -1));
		assertFalse(Pannelli.arriva(3, 30, 0, 0.4, 0, -1));
		assertFalse(Pannelli.arriva(20, -30, 0, 0.4, 0, -1));
		assertFalse(Pannelli.arriva(3, -90, 0, 0.4, 0, -1));
	}

	/** The streets the plan makes for one way: of the map, for both ways until then, and the cars go only one way along each. */
	@Test
	void theStreetsForOneWay() {
		List<Sensi.Nuovo> four = Velocita.dati().sensi();
		assertEquals(4, four.size());
		Set<String> names = new HashSet<>();
		for (Sensi.Nuovo n : four) {
			double long_ = 0;
			for (Road r : city.roads()) {
				if (r.name() < 0 || !n.via().equals(city.string(r.name())) || r.hasFlag(CityEnums.FLAG_ONEWAY)) {
					continue;
				}
				assertEquals(0, Sensi.di(city, r), "for both ways before the plan: " + n.via());
				int way = Sensi.di(four, n.via(), r), last = r.line().size() - 1;
				assertTrue(way == 1 || way == -1);
				assertTrue(way * ((r.line().x(last) - r.line().x(0)) * n.hx() + (r.line().z(last) - r.line().z(0)) * n.hz()) >= 0);
				long_ += Math.hypot(r.line().x(last) - r.line().x(0), r.line().z(last) - r.line().z(0)) / 10;
			}
			assertTrue(long_ > 200, n.via() + ": " + long_);
			names.add(n.via());
		}
		assertEquals(4, names.size());
		assertEquals(-four.get(0).hx(), four.get(1).hx(), "in pairs, one there and one back");
		Sensi.nuovi = four;
		long signs = Velocita.setUps(3).stream().filter(s -> s.id().startsWith("sensi/")).count();
		assertTrue(signs >= 7, "a sign at each end: " + signs);
	}
}
