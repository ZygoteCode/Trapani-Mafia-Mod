package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.Lavoro.Esito;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.route.RouteFinder;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The fire brigade (phase 26): the calls of the days, the stations, the places, the help. */
class PompieriTest {
	private static final String[][] SEDI = {{"comando", "5738", "825"}, {"porto", "214", "450"}, {"birgi", "-2050", "12643"}, {"marsala", "-6667", "24690"}, {"castelvetrano", "22798", "39870"},
			{"alcamo"}, {"mazara", "mazara_del_vallo"}, {"pantelleria"}, {"salemi"}};

	private static Poi poi(CityRepository.Loaded data, int x, int z) {
		for (int p : data.index().pois(x - 40, z - 40, x + 40, z + 40)) {
			Poi poi = data.data().pois().get(p);
			if (poi.kind() == PoiKind.FIRE_STATION && Math.hypot(poi.blockX() - x, poi.blockZ() - z) < 40) {
				return poi;
			}
		}
		return null;
	}

	/** Level free ground, off the streets where cars go: a yard, a pavement, bare earth. */
	private static boolean yard(CityRepository.Loaded data, int x, int z, int w, int l) {
		CityLocator.StreetHit near = Posto.via(data, x, z, 30);
		return (near == null || near.distance() > near.road().widthDm() / 20.0 + Math.min(w, l) + 0.8) && OpenGround.level(data.data(), data.index(), x - w, z - l, x + w, z + l, OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE;
	}

	/** Looks by each station for the ground where a pumper waits and for the board, and writes them; only when asked. */
	@Test
	void theStations() throws IOException {
		if (System.getenv("TRAPANI_SEDI") == null) {
			return;
		}
		List<String> out = new ArrayList<>();
		for (String[] s : SEDI) {
			boolean map = s.length > 2;
			int[] mid = map ? null : Piazze.centro(s[s.length - 1]);
			int x = map ? Integer.parseInt(s[1]) : mid[0], z = map ? Integer.parseInt(s[2]) : mid[1], reach = map ? 70 : 340;
			CityRepository.Loaded data = CityRepository.over(x - reach - 20, z - reach - 20, x + reach + 20, z + reach + 20);
			double best = Double.MAX_VALUE;
			int[] at = null;
			boolean along = false;
			for (int dx = -reach; dx <= reach; dx++) {
				for (int dz = -reach; dz <= reach; dz++) {
					double far = Math.hypot(dx, dz);
					for (int turn = 0; turn < 2 && far < best && (map || far > 90); turn++) { // not in the middle of the square
						int w = turn == 0 ? 2 : 5, l = turn == 0 ? 5 : 2;
						if (yard(data, x + dx, z + dz, w, l) && (map || Comuni.at(x + dx, z + dz) == Comuni.of(s[s.length - 1]))) {
							best = far;
							at = new int[] {x + dx, z + dz};
							along = turn == 1;
						}
					}
				}
			}
			assertNotNull(at, s[0]);
			// it looks at the street; the board by its side, away from the wheels
			CityLocator.StreetHit hit = Posto.via(data, at[0], at[1], 90);
			double sx = hit.x() - at[0], sz = hit.z() - at[1];
			float yaw = along ? sx > 0 ? -90 : 90 : sz > 0 ? 0 : 180;
			int[] board = null;
			int way = Scena.verso(Posto.quattro(sx, sz)[0], Posto.quattro(sx, sz)[1]);
			for (int r = 4; r < 30 && board == null; r++) {
				for (int k = 0; k < 24 && board == null; k++) {
					int bx = at[0] + (int) Math.round(Math.cos(k * Math.PI / 12) * r), bz = at[1] + (int) Math.round(Math.sin(k * Math.PI / 12) * r);
					boolean clear = along ? Math.abs(bz - at[1]) > 3 : Math.abs(bx - at[0]) > 3;
					if (clear && yard(data, bx, bz, 1, 1)) {
						board = new int[] {bx, bz};
					}
				}
			}
			assertNotNull(board, s[0]);
			out.add(String.format(java.util.Locale.ROOT, "\t[\"%s\", \"%s\", %d, %d, %.1f, %.1f, %.0f, %d, %d, %d, %s, %s]", s[0], Comuni.at(x, z).id(), map ? x : at[0], map ? z : at[1], at[0] + 0.5, at[1] + 0.5, yaw, board[0], board[1], way, map, !s[0].equals("porto") && !s[0].equals("birgi")));
			System.out.println("SEDE " + out.getLast() + " a " + Math.round(best) + " blocchi");
		}
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/sedi.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	@Test
	void theStationsAreThoseOfTheMap() {
		assertEquals(SEDI.length, Sedi.all().size());
		int towns = 0;
		for (Sedi.Sede s : Sedi.all()) {
			CityRepository.Loaded data = CityRepository.over(s.x() - 90, s.z() - 90, s.x() + 90, s.z() + 90);
			assertTrue(!s.mappa() || poi(data, s.x(), s.z()) != null, s.id());
			assertTrue(Math.hypot(s.mx() - s.x(), s.mz() - s.z()) < 80 && Math.hypot(s.bx() - s.x(), s.bz() - s.z()) < 95, s.id());
			assertFalse(CityTerrain.built(data.data(), data.index(), (int) s.mx(), (int) s.mz()));
			assertEquals(s.comune(), Comuni.at(s.x(), s.z()).id());
			assertTrue(Math.hypot(s.bx() - s.mx(), s.bz() - s.mz()) > 3.4);
			towns += Sedi.zona(s).size();
			assertTrue(s.territorio() || Sedi.zona(s).isEmpty(), s.id());
		}
		assertEquals(Comuni.all().size(), towns, "every town has one station that goes there");
	}

	@Test
	void theCallsOfTheYear() {
		Map<Caso, Integer> all = new EnumMap<>(Caso.class);
		int days = 280, wind = 0, rain = 0;
		Map<String, Integer> towns = new TreeMap<>();
		for (long day = 0; day < days; day++) {
			Tempo.Giorno w = Tempo.di(day);
			wind += w.vento() == CityWeather.Wind.MAESTRALE ? 1 : 0;
			rain += w.pioggia() >= Uscite.CANTINE ? 1 : 0;
			for (Comuni.Profilo c : Comuni.all()) {
				double last = 0;
				for (Uscita u : Uscite.del(day, c)) {
					all.merge(u.caso(), 1, Integer::sum);
					towns.merge(c.id(), 1, Integer::sum);
					assertTrue(u.ora() >= Uscite.DALLE && u.ora() <= Uscite.ALLE && u.ora() > last, c.id() + " " + u);
					last = u.ora();
					assertTrue(u.caso() != Caso.RAMO || w.vento() == CityWeather.Wind.MAESTRALE);
					assertTrue(u.caso() != Caso.CANTINA || w.pioggia() >= Uscite.CANTINE);
				}
				assertEquals(Uscite.del(day, c), Uscite.del(day, c), "the same for everybody");
			}
		}
		System.out.println("  " + all + ", maestrale " + wind + ", nubifragi " + rain + " giorni su " + days + "; al giorno: Trapani " + towns.get("trapani") / (double) days + ", Marsala " + towns.get("marsala") / (double) days + ", Poggioreale "
				+ towns.getOrDefault("poggioreale", 0) / (double) days);
		assertEquals(Caso.values().length, all.size(), "each of them happens");
		assertTrue(towns.get("trapani") > days * 1.4 && towns.get("trapani") < days * 4);
		assertTrue(towns.get("poggioreale") > days * 0.15 && towns.get("poggioreale") < days * 0.9);
		for (double km = 0; km < 120; km += 3) {
			assertTrue(Uscite.attesa(km) >= 16 && Uscite.attesa(km) <= 60);
		}
	}

	@Test
	void theShiftsGoRound() {
		for (long day = 4; day < 40; day++) {
			// who has worked by day works the night of the day after, then rests
			assertEquals(Uscite.turno(day, false), Uscite.turno(day + 1, true));
			assertEquals(Uscite.turno(day, false), Uscite.turno(day + 4, false));
			assertTrue(Uscite.turno(day, false) != Uscite.turno(day, true));
		}
	}

	@Test
	void aHandAndTheReasonsWhyNot() {
		UUID one = new UUID(1, 1);
		Lavoro w = new Lavoro(Caso.RAMO);
		assertEquals(Esito.NON_ANCORA, w.aiuta(one, 0, false, false));
		assertEquals(Esito.BENE, w.aiuta(one, 100, true, true), "one may run to carry branches");
		assertEquals(Esito.PIANO, w.aiuta(one, 101, true, false));
		long now = 200;
		for (int k = 1; k < Lavoro.MANI; k++, now += 40) {
			assertEquals(Esito.BENE, w.aiuta(one, now, true, false));
		}
		assertEquals(Esito.BASTA, w.aiuta(one, now, true, false));
		assertEquals(Lavoro.MANI * Lavoro.VALE, w.fatto, 1e-9);
		int alone = w.caso.secondi, left = 0;
		while (!w.finito()) {
			w.secondo();
			left++;
		}
		assertTrue(left < alone && left > alone / 4, "it helps, and does not do it all: " + left + " of " + alone);
		assertEquals(Esito.FINITO, w.aiuta(new UUID(2, 2), now + 99, true, false));
		// the cat: who runs loses what was gained, but it always ends
		Lavoro cat = new Lavoro(Caso.GATTO);
		for (int k = 0; k < 20; k++) {
			cat.secondo();
		}
		assertEquals(Esito.SCAPPA, cat.aiuta(one, 5_000, true, true));
		assertEquals(20 - Lavoro.PERDE, cat.fatto, 1e-9);
		cat.fatto = 2;
		cat.corre();
		assertEquals(0, cat.fatto);
	}

	@Test
	void whatTheBoardSays() throws IOException {
		Sedi.Sede s = Sedi.di("comando");
		long day = 33;
		var before = PaginaSede.registro(s, day, 9);
		var after = PaginaSede.registro(s, day, 24.5);
		assertTrue(after.size() > before.size(), "the register grows during the day");
		for (int k = 1; k < after.size(); k++) {
			assertTrue(after.get(k - 1).uscita().ora() >= after.get(k).uscita().ora(), "the last first");
		}
		PaginaSede.Riga one = after.getFirst();
		var page = PaginaSede.di(s, day, 24.5, Map.of(Uscite.nome(day, one.comune().id(), one.uscita().numero()), "Alex"), new PaginaSede.Chi(null, "a", false, "corso"));
		assertTrue(page.voci().size() < it.trapanimafia.realestate.compra.Pagina.MASSIMO);
		it.trapanimafia.realestate.compra.PagineScritte.scrive("vvf_sede", Map.of("comando", page, "marsala", PaginaSede.di(Sedi.di("marsala"), 40, 11, Map.of(), new PaginaSede.Chi(new Volontario(2, 39, 0), "a", false, "corso")),
				"castelvetrano", PaginaSede.di(Sedi.di("castelvetrano"), 41, 11, Map.of(), new PaginaSede.Chi(new Volontario(4, 39, 13), "a", false, null))));
	}

	@Test
	void theCourseOfTheVolunteers() {
		Volontario.Regole r = Volontario.regole();
		assertTrue(Volontario.domande() >= r.lezioni() && r.paga() > 0 && r.dalle() < r.alle());
		Volontario v = Volontario.ISCRITTO;
		Set<Integer> asked = new HashSet<>();
		long day = 3;
		for (; !v.abilitato(); day++) {
			assertTrue(v.lezione(day));
			int q = v.domanda("somebody");
			assertEquals(v, new Volontario(v.lezioni(), v.ultima(), v.interventi()));
			// wrong the first time: the same question tomorrow, and the lesson does not count
			Volontario wrong = v.risponde(false, day);
			assertFalse(wrong.lezione(day));
			assertEquals(q, wrong.domanda("somebody"));
			assertEquals(v.lezioni(), wrong.lezioni());
			int good = 0;
			for (int k = 1; k <= Volontario.RISPOSTE; k++) {
				good += Volontario.giusta(q, k) ? 1 : 0;
			}
			assertEquals(1, good);
			assertTrue(asked.add(q), "never one that has gone well");
			v = v.risponde(true, day);
			assertFalse(v.lezione(day));
		}
		assertEquals(3 + r.lezioni(), day);
		assertFalse(v.caposquadra());
		for (int k = 0; k < r.caposquadra(); k++) {
			v = v.intervenuto();
		}
		assertTrue(v.caposquadra());
	}

	/** From each station that goes to the towns there is where to go. */
	@Test
	void theShiftHasItsCalls() {
		for (Sedi.Sede s : Sedi.all()) {
			if (!s.territorio()) {
				continue;
			}
			int found = 0;
			double far = 0;
			for (int n = 0; n < 6; n++) {
				Posto p = TurnoRicerca.cerca(s, 30 + n, n * 991L + 5);
				if (p != null) {
					found++;
					far += s.km(p.x(), p.z()) / 6;
				}
			}
			System.out.println("  turno a " + s.id() + ": " + found + " chiamate su 6, in media a " + Math.round(far * 1000) + " blocchi");
			assertTrue(found >= 5, s.id() + " " + found);
		}
	}

	/** In the city and in some of the towns a place is found for each thing, and a way for the pumper that ends there. */
	@Test
	void thereIsAPlaceAndAWay() {
		String[] towns = {"trapani", "marsala", "erice", "salemi", "castellammare_del_golfo", "gibellina", "favignana", "custonaci"};
		int asked = 0, found = 0, few = 0;
		StringBuilder said = new StringBuilder();
		for (String town : towns) {
			int[] at = town.equals("trapani") ? CityRepository.get().streetMidpoint("Via Trenta Gennaio") : Piazze.centro(town);
			long begun = System.nanoTime();
			CityRepository.Loaded data = CityRepository.over(at[0] - 100, at[1] - 100, at[0] + 100, at[1] + 100);
			Sedi.Sede s = Sedi.vicina(at[0], at[1]);
			for (Caso c : Caso.values()) {
				int here = 0;
				for (int n = 0; n < 3; n++) {
					asked++;
					Posto p = Posto.cerca(data, c, at[0] + n * 40 - 40, at[1] + n * 25 - 25, new int[] {s.x(), s.z()}, n * 77L + c.ordinal());
					if (p == null) {
						continue;
					}
					found++;
					here++;
					String who = town + " " + c + " " + p.x() + "," + p.z();
					assertEquals(1, Math.abs(p.wx()) + Math.abs(p.wz()), who);
					List<double[]> way = p.arrivo();
					double long_ = RouteFinder.length(way);
					assertTrue(way.size() >= 2 && long_ > 24 && long_ < 640, who + " " + long_);
					double[] end = way.getLast();
					assertEquals(end[0], p.stop()[0], 1e-9);
					assertTrue(Math.hypot(end[0] - p.x(), end[1] - p.z()) < 26, who + " stops " + Math.hypot(end[0] - p.x(), end[1] - p.z()));
					assertEquals(1, Math.hypot(p.stop()[2], p.stop()[3]), 1e-6);
					assertTrue(RouteFinder.length(p.partenza()) > 60, who);
					if (c.dove == Caso.Dove.PORTA) {
						assertFalse(CityTerrain.built(data.data(), data.index(), p.x() + p.wx(), p.z() + p.wz()), who);
					}
					Set<String> names = new HashSet<>();
					Scena.cose("a", Scena.durante(p)).forEach(o -> assertTrue(names.add(o.id()), who));
				}
				few += here == 0 ? 1 : 0;
				said.append(here == 0 ? " " + town + "/" + c.id() : "");
			}
			System.out.println("    " + town + " " + at[0] + "," + at[1] + ": " + (System.nanoTime() - begun) / 1_000_000 / 18 + " ms a ricerca");
		}
		System.out.println("  posti " + found + " su " + asked + "; nessuno:" + said);
		assertTrue(found > asked * 0.75, found + " of " + asked);
		assertTrue(few <= 8, "" + said);
	}

	@Test
	void whoGoesTheSameWayGivesWay() {
		int[] w = Posto.quattro(-3, 2);
		assertEquals(-1, w[0]);
		assertEquals(0, w[1]);
		List<double[]> way = new ArrayList<>(List.of(new double[] {0, 0}, new double[] {50, 0}, new double[] {100, 0}));
		Posto.arriva(way, 80, 0.5); // the bend of the map is beyond the point
		assertEquals(80, way.getLast()[0]);
		assertEquals(80, RouteFinder.length(way), 1);
		assertEquals(71.5, RouteFinder.length(Posto.accorcia(way, 8.5)), 1);
	}
}
