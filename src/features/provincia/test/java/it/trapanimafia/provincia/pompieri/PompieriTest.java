package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;
import it.trapanimafia.provincia.pompieri.Lavoro.Esito;
import it.trapanimafia.provincia.pompieri.Uscite.Uscita;
import it.trapanimafia.vehicles.Opera;
import it.trapanimafia.vehicles.VehicleType;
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
			out.add(cercaSede(s, s.length > 2));
		}
		Files.writeString(Path.of("src/features/provincia/main/resources/data/trapani_mafia/pompieri/sedi.json"), "[\n" + String.join(",\n", out) + "\n]\n");
	}

	/** The line of a station in its file: its name and where the map has it, or its name and its town. */
	static String cercaSede(String[] s, boolean map) {
		{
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
			String line = String.format(java.util.Locale.ROOT, "\t[\"%s\", \"%s\", %d, %d, %.1f, %.1f, %.0f, %d, %d, %d, %s, %s]", s[0], Comuni.at(x, z).id(), map ? x : at[0], map ? z : at[1], at[0] + 0.5, at[1] + 0.5, yaw, board[0], board[1], way, map, !s[0].equals("porto") && !s[0].equals("birgi"));
			System.out.println("SEDE " + line + " a " + Math.round(best) + " blocchi");
			return line;
		}
	}

	@Test
	void theStationsAreThoseOfTheMap() {
		assertEquals(SEDI.length, Sedi.all().size());
		int towns = 0;
		for (Sedi.Sede s : Sedi.all()) {
			CityRepository.Loaded data = CityRepository.over(s.x() - 90, s.z() - 90, s.x() + 90, s.z() + 90);
			assertTrue(!s.mappa() || poi(data, s.x(), s.z()) != null, s.id());
			assertTrue(Math.hypot(s.mx() - s.x(), s.mz() - s.z()) < 80 && Math.hypot(s.bx() - s.x(), s.bz() - s.z()) < 95, s.id());
			assertEquals(s.id().equals("comando"), CityTerrain.built(data.data(), data.index(), (int) s.mx(), (int) s.mz()), "at Milo there is a garage");
			assertEquals(s.comune(), Comuni.at(s.x(), s.z()).id());
			assertTrue(Math.hypot(s.bx() - s.mx(), s.bz() - s.mz()) > 3.4);
			towns += Sedi.zona(s).size();
			assertTrue(s.territorio() || Sedi.zona(s).isEmpty(), s.id());
		}
		assertEquals(Comuni.all().size(), towns, "every town has one station that goes there");
	}

	/** The trucks go out with the calls and come back; at Milo each has its bay, and its way through the gate. */
	@Test
	void theGarageEmptiesAndFills() {
		for (Sedi.Sede s : Sedi.all()) {
			int out = 0;
			for (long day = 10; day < 40; day++) {
				List<Rimessa.Presenza> in = Rimessa.presenze(s, day);
				for (Rimessa.Presenza p : in) {
					assertTrue(p.dalle() < p.alle() && p.dalle() >= 0 && p.alle() <= 24, s.id() + " " + p);
				}
				for (double h = 0.05; h < 24; h += 0.7) { // never two trucks in one bay
					Set<String> bays = new HashSet<>();
					for (Rimessa.Presenza p : in) {
						assertTrue(h < p.dalle() || h >= p.alle() || bays.add(p.x() + "," + p.z()), s.id());
					}
				}
				List<Rimessa.Assenza> away = Rimessa.assenze(s, day);
				out += away.size();
				assertTrue(s.territorio() || away.isEmpty());
			}
			System.out.println("  uscite dalla rimessa di " + s.id() + " in 30 giorni: " + out);
		}
		Sedi.Sede milo = Sedi.di("comando");
		CityRepository.Loaded data = CityRepository.over(milo.x() - 260, milo.z() - 260, milo.x() + 260, milo.z() + 260);
		List<Flotta.Sosta> bays = new ArrayList<>(Flotta.fuori(milo));
		bays.add(new Flotta.Sosta(VehicleType.AUTOPOMPA, milo.mx(), milo.mz(), milo.yaw()));
		for (Flotta.Sosta b : bays) {
			List<double[]> way = Rimessa.via(data, milo, b);
			assertTrue(way.size() > 4 && RouteFinder.length(way) > 150, b + " " + way.size());
			assertEquals(b.x(), way.getFirst()[0]);
			for (Flotta.Sosta o : bays) {
				assertTrue(o == b || Math.abs(o.z() - b.z()) >= 5, "room to walk between one and the other");
			}
		}
	}

	/** Who is at the headquarters stands on its floor, not in a wall nor on a table; and there is always somebody to answer. */
	@Test
	void lifeAtTheStation() {
		CityRepository.Loaded data = CityRepository.over(5640, 780, 5760, 890);
		it.trapanimafia.world.gen.monument.Monument house = it.trapanimafia.world.gen.monument.Monument.all(data.data()).stream().filter(m -> m.name().equals("caserma_milo")).findFirst().orElseThrow();
		it.trapanimafia.world.gen.monument.Column c = new it.trapanimafia.world.gen.monument.Column();
		for (double h = 0; h < 24; h += 0.25) {
			Set<String> places = new HashSet<>(), columns = new HashSet<>();
			List<VitaCaserma.Chi> all = new ArrayList<>(VitaCaserma.comando(h));
			all.addAll(VitaCaserma.ponte(h));
			assertTrue(all.stream().filter(o -> o.posto().startsWith("sala/")).count() == 2);
			for (VitaCaserma.Chi o : all) {
				assertTrue(places.add(o.posto()) && columns.add(o.x() + "," + o.z()), h + " " + o);
				house.plan(o.x(), o.z(), c);
				String feet = c.get(1);
				assertTrue(feet == null || feet.equals(it.trapanimafia.world.gen.monument.Column.AIR) || feet.contains("sedia"), h + " " + o + ": " + feet);
				assertFalse(c.solid(2), h + " " + o + ": " + c.get(2));
			}
		}
		for (Sedi.Sede s : Sedi.all()) {
			Edifici.posti(s); // where one works inside is worked out aside: it may be there already or not
			for (VitaCaserma.Chi o : VitaCaserma.altre(s, 40, 8)) {
				CityRepository.Loaded there = CityRepository.over(o.x() - 20, o.z() - 20, o.x() + 20, o.z() + 20);
				boolean inside = o.posto().equals("banco") || o.posto().equals("radio");
				assertTrue(s.id().equals("comando") || (inside ? Edifici.dentro(s, o.x(), o.z()) : Posto.libero(there, o.x(), o.z())), s.id() + " " + o);
			}
			assertTrue(VitaCaserma.dentro(s, 3).stream().allMatch(o -> o.posto().equals("radio") || o.posto().equals("modulo")), "at night one listens, nobody receives");
		}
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
		String branch = "ramo_caduto";
		assertEquals(Esito.NON_ANCORA, w.aiuta(one, 0, false, false, branch));
		assertEquals(Esito.ALTRO, w.aiuta(one, 90, true, false, "estintore"));
		assertEquals(Esito.BENE, w.aiuta(one, 100, true, true, branch), "one may run to carry branches");
		assertEquals(Esito.PIANO, w.aiuta(one, 101, true, false, branch));
		long now = 200;
		for (int k = 1; k < Lavoro.MANI; k++, now += 40) {
			assertEquals(Esito.BENE, w.aiuta(one, now, true, false, branch));
		}
		assertEquals(Esito.BASTA, w.aiuta(one, now, true, false, branch));
		assertEquals(Lavoro.MANI * Lavoro.VALE, w.fatto, 1e-9);
		int alone = w.caso.secondi, left = 0;
		while (!w.finito()) {
			w.secondo();
			left++;
		}
		assertTrue(left < alone && left > alone / 4, "it helps, and does not do it all: " + left + " of " + alone);
		assertEquals(Esito.FINITO, w.aiuta(new UUID(2, 2), now + 99, true, false, branch));
		// the cat: who runs loses what was gained, but it always ends
		Lavoro cat = new Lavoro(Caso.GATTO);
		for (int k = 0; k < 20; k++) {
			cat.secondo();
		}
		assertEquals(Esito.SCAPPA, cat.aiuta(one, 5_000, true, true, "gabbietta_gatto"));
		assertEquals(20 - Lavoro.PERDE, cat.fatto, 1e-9);
		cat.fatto = 2;
		cat.corre();
		assertEquals(0, cat.fatto);
	}

	@Test
	void oneStepAfterTheOther() {
		Lavoro w = new Lavoro(Caso.INCIDENTE);
		int last = 0;
		Set<Integer> steps = new HashSet<>();
		while (!w.finito()) {
			assertTrue(w.passo() >= last && w.passo() <= last + 1);
			last = w.passo();
			steps.add(last);
			w.secondo();
		}
		assertEquals(Caso.INCIDENTE.passi.size(), steps.size());
		assertEquals(3, w.passo(), "the last step until the end");
		UUID one = new UUID(3, 3);
		w = new Lavoro(Caso.INCIDENTE);
		assertEquals(Esito.ALTRO, w.aiuta(one, 100, true, false, "barella_vvf"), "the stretcher comes last");
		assertEquals(Esito.BENE, w.aiuta(one, 100, true, false, "cono_stradale"));
		for (Caso c : Caso.values()) {
			assertEquals(c.secondi, c.passi.stream().mapToInt(Caso.Passo::secondi).sum());
			assertTrue(c == Caso.DISPERSO || c.secondi >= 25 && c.secondi <= (c == Caso.APPARTAMENTO ? 110 : c == Caso.MARE ? 90 : 75), c + " " + c.secondi);
			assertTrue(!c.mezzi.isEmpty() && c.mezzi.stream().allMatch(VehicleType::pompieri) && c.squadra() >= 3);
		}
	}

	/** Every word that may be said is there, in the three languages, whatever the step. */
	@Test
	void everyThingHasItsWords() throws IOException {
		for (String l : new String[] {"it_it", "en_us", "scn_it"}) {
			var words = com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/" + l + ".json"))).getAsJsonObject();
			for (Caso c : Caso.values()) {
				List<String> keys = new ArrayList<>();
				for (String k : new String[] {"caso.", "sede.caso.", "112.", "vicino.", "vicino_attesa.", "vigile.", "fine.", "scheda.consiglio."}) {
					keys.add(k + c.id());
				}
				for (int s = 0; s < c.passi.size(); s++) {
					keys.add("come." + c.chiave(s));
					keys.add("mano." + c.chiave(s));
					if (c.passi.size() > 1) {
						keys.add("passo." + c.chiave(s));
					}
				}
				for (String k : keys) {
					assertTrue(words.has(Pompieri.K + k), l + " " + k);
				}
			}
			for (Pompieri.Stato s : Pompieri.Stato.values()) {
				assertTrue(words.has(Pompieri.K + "scheda.stato." + s.name().toLowerCase(java.util.Locale.ROOT)), l + " " + s);
			}
			for (Sedi.Sede s : Sedi.all()) {
				assertTrue(words.has(Pompieri.K + "sede.breve." + s.id()));
				assertFalse(Flotta.di(s).isEmpty(), s.id());
			}
		}
	}

	@Test
	void theFormOfTheCall() throws IOException {
		CityRepository.Loaded data = CityRepository.get();
		int[] at = data.streetMidpoint("Via Trenta Gennaio");
		Posto p = Posto.cerca(data, Caso.INCIDENTE, at[0], at[1], new int[] {5738, 825}, 5);
		assertNotNull(p);
		for (int id = 1; id < 30; id++) {
			for (int q = 0; q < Scheda112.DOMANDE.size(); q++) {
				int good = 0;
				Set<Integer> shown = new HashSet<>();
				for (int k = 0; k < Scheda112.RISPOSTE; k++) {
					good += Scheda112.utile(id, q, k) ? 1 : 0;
					shown.add(Scheda112.posto(id, q, k));
				}
				assertEquals(1, good);
				assertEquals(Scheda112.RISPOSTE, shown.size());
			}
		}
		assertTrue(Uscite.attesa(0) - Scheda112.DOMANDE.size() * Scheda112.VALE > 0);
		Sedi.Sede s = Sedi.di("comando");
		it.trapanimafia.realestate.compra.PagineScritte.scrive("vvf_scheda", Map.of("domanda", Scheda112.di(4, p, "trapani", s, Pompieri.Stato.CHIAMATI, 0, 0), "dopo", Scheda112.di(4, p, "trapani", s, Pompieri.Stato.IN_ARRIVO, 3, 2)));
		Set<String> plates = new HashSet<>();
		Sedi.all().forEach(o -> Flotta.di(o).forEach(m -> assertTrue(plates.add(m.targa()), m.targa())));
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
		var page = PaginaSede.di(s, day, 24.5, Map.of(Uscite.nome(day, one.comune().id(), one.uscita().numero()), "Alex"), new PaginaSede.Chi(null, "a", false, "corso"), List.of(VehicleType.AUTOPOMPA, VehicleType.AUTOSCALA), null);
		assertTrue(page.voci().size() < it.trapanimafia.realestate.compra.Pagina.MASSIMO);
		it.trapanimafia.realestate.compra.PagineScritte.scrive("vvf_sede", Map.of("comando", page, "marsala", PaginaSede.di(Sedi.di("marsala"), 40, 11, Map.of(), new PaginaSede.Chi(new Volontario(2, 39, 0), "a", false, "corso"), List.of(), null),
				"castelvetrano", PaginaSede.di(Sedi.di("castelvetrano"), 41, 11, Map.of(), new PaginaSede.Chi(new Volontario(4, 39, 13), "a", false, null), List.of(), null)));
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
			// the middle of Favignana is its pier: the village is behind it
			int[] at = town.equals("trapani") ? CityRepository.get().streetMidpoint("Via Trenta Gennaio") : town.equals("favignana") ? new int[] {-16630, 9328} : Piazze.centro(town);
			long begun = System.nanoTime();
			CityRepository.Loaded data = CityRepository.over(at[0] - 100, at[1] - 100, at[0] + 100, at[1] + 100);
			Sedi.Sede s = Sedi.vicina(at[0], at[1]);
			for (Caso c : Caso.values()) {
				if (c.dove == Caso.Dove.CAMPO || c.dove == Caso.Dove.MOLO || c.dove == Caso.Dove.RIVA) {
					continue; // not in the middle of a town: theAnimalsHaveTheirPlaces
				}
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
					List<Scena.Cosa> things = Scena.tutte(p);
					Scena.cose("a", things).forEach(o -> assertTrue(names.add(o.id()), who));
					for (int n1 = 0; n1 < c.passi.size(); n1++) { // what a step asks for is there while it lasts
						int step = n1;
						double part = c.passi.subList(0, n1).stream().mapToInt(Caso.Passo::secondi).sum() / (double) c.secondi;
						assertTrue(things.stream().anyMatch(o -> o.pezzo().equals(c.passi.get(step).pezzo()) && o.ci(true, false, step, part)), who + " " + step);
					}
					assertTrue(things.stream().noneMatch(o -> o.dal() >= 0 && o.ci(false, false, 0, 0)), "nothing of the crew before the crew");
					for (int k = 0; k < c.squadra(); k++) {
						int[] man = Scena.squadra(p, k);
						assertTrue(Posto.libero(data, man[0], man[1]), who + " " + k);
					}
					if (c == Caso.CORNICIONE || c == Caso.ALBERO) { // the ladder gets there
						double[] stop = Convoglio.sosta(p, 0), to = Scena.mira(p);
						Opera o = Opera.verso(c.mezzi.getFirst(), stop[0], CityTerrain.streetStandY(stop[0], stop[1]), stop[1], (float) stop[2], to[0], to[1], to[2], 0);
						assertTrue(o.allunga() < 1 && o.alza() < 75.9, who + " " + o);
					}
				}
				few += here == 0 ? 1 : 0;
				said.append(here == 0 ? " " + town + "/" + c.id() : "");
			}
			System.out.println("    " + town + " " + at[0] + "," + at[1] + ": " + (System.nanoTime() - begun) / 1_000_000 / (3 * Caso.values().length) + " ms a ricerca");
		}
		System.out.println("  posti " + found + " su " + asked + "; nessuno:" + said);
		assertTrue(found > asked * 0.75, found + " of " + asked);
		assertTrue(few <= 11, "" + said); // no lifts in Erice, no high houses in Gibellina
	}

	/** The well, the horse and the hedgehog are at the edges of the towns, the gull by the sea: there is room for each, for the crew, and a way for the trucks. */
	@Test
	void theAnimalsHaveTheirPlaces() {
		Map<Caso, Integer> found = new EnumMap<>(Caso.class), towns = new EnumMap<>(Caso.class);
		for (String town : new String[] {"trapani", "marsala", "salemi", "partanna", "castellammare_del_golfo", "valderice", "mazara_del_vallo", "favignana"}) {
			int[] mid = town.equals("favignana") ? new int[] {-16630, 9328} : Piazze.centro(town);
			Sedi.Sede s = Sedi.vicina(mid[0], mid[1]);
			for (Caso c : Caso.values()) {
				if (c.dove != Caso.Dove.CAMPO && c.dove != Caso.Dove.MOLO) {
					continue;
				}
				int here = 0;
				for (int k = 0; k < 14; k++) {
					double a = k * 0.9, far = c.dove == Caso.Dove.MOLO ? 60 + k * 45 : 260 + k * 70;
					int x = (int) (mid[0] + Math.cos(a) * far), z = (int) (mid[1] + Math.sin(a) * far);
					CityRepository.Loaded data = CityRepository.over(x - 100, z - 100, x + 100, z + 100);
					Posto p = data == null ? null : Posto.cerca(data, c, x, z, new int[] {s.x(), s.z()}, k * 31L);
					if (p == null) {
						continue;
					}
					here++;
					String who = town + " " + c + " " + p.x() + "," + p.z();
					if (System.getenv("TRAPANI_CASA") != null) {
						System.out.println("ANIMALE vvf/" + c.id() + "/" + x + "/" + z + "/" + k * 31 + " a " + p.x() + "," + p.z());
					}
					for (int m = 0; m < c.squadra(); m++) {
						int[] man = Scena.squadra(p, m);
						assertTrue(Posto.libero(data, man[0], man[1]), who);
					}
					List<Scena.Cosa> things = Scena.tutte(p);
					for (int n = 0; n < c.passi.size(); n++) {
						int step = n;
						double part = c.passi.subList(0, n).stream().mapToInt(Caso.Passo::secondi).sum() / (double) c.secondi;
						assertTrue(things.stream().anyMatch(o -> o.pezzo().equals(c.passi.get(step).pezzo()) && o.ci(true, false, step, part)), who + " " + step);
					}
					double[] stop = Convoglio.sosta(p, 0);
					assertTrue(Math.hypot(stop[0] - p.x(), stop[1] - p.z()) < 34, who + " stops at " + Math.hypot(stop[0] - p.x(), stop[1] - p.z()));
				}
				found.merge(c, here, Integer::sum);
				towns.merge(c, here > 0 ? 1 : 0, Integer::sum);
			}
		}
		System.out.println("  animali: posti " + found + ", in quanti paesi su 8 " + towns);
		towns.forEach((c, n) -> assertTrue(n >= (c == Caso.GABBIANO || c == Caso.CAVALLO ? 4 : 6), c + " in " + n));
	}

	/** Whoever has been saved has a place: the vet, the shelter, a home, or where it lives. */
	@Test
	void whereTheAnimalsGo() throws IOException {
		var words = com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/features/provincia/main/lang/it_it.json"))).getAsJsonObject();
		List<Ospiti.Ospite> all = List.of();
		Caso[] kinds = java.util.Arrays.stream(Caso.values()).filter(c -> c.animale() && c != Caso.SCIAME).toArray(Caso[]::new);
		for (int k = 1; k <= 40; k++) {
			Caso c = kinds[k % kinds.length];
			all = Ospiti.aggiungi(all, new Ospiti.Ospite(k, c.id(), 0, String.valueOf(Ospiti.nome(k)), "salemi", 10 + k, k % 3 == 0 ? "Alex" : "", k % 11 == 0 ? "io" : "", k % 11 == 0 ? "Io" : ""));
			assertTrue(all.size() <= Ospiti.TANTI);
		}
		assertEquals(3, all.stream().filter(o -> o.padrone().equals("io")).count(), "who has a home is never forgotten");
		for (Ospiti.Ospite o : all) {
			for (long day = o.giorno(); day < o.giorno() + 3; day++) {
				String where = o.dove(day);
				assertTrue(where.equals("casa") || words.has(Pompieri.K + "ospiti.dove." + where), where);
				assertTrue(!o.cercaCasa() || !o.padrone().isEmpty() || where.equals(day == o.giorno() ? "veterinario" : "rifugio"));
			}
			assertTrue(words.has(Pompieri.K + (o.cercaCasa() ? "ospiti.nome." + o.nome() : "ospiti.specie." + o.specie())), o.toString());
		}
		for (int k = 0; k < Ospiti.NOMI; k++) {
			assertTrue(words.has(Pompieri.K + "ospiti.nome." + k));
		}
		for (Caso c : Caso.values()) {
			assertTrue(!c.piano() || c == Caso.GATTO || words.has(Pompieri.K + "scappa." + c.id()), c.id());
		}
		List<Ospiti.Ospite> some = List.of(new Ospiti.Ospite(5, "pozzo", 0, "2", "salemi", 41, "Alex", "", ""), new Ospiti.Ospite(4, "gatto", 1, "0", "trapani", 40, "", "", ""), new Ospiti.Ospite(3, "cavallo", 0, "3", "partanna", 38, "Alex", "", ""),
				new Ospiti.Ospite(2, "gatto", 2, "6", "marsala", 30, "", "io", "Alex"), new Ospiti.Ospite(1, "gabbiano", 0, "7", "trapani", 28, "", "", ""));
		it.trapanimafia.realestate.compra.PagineScritte.scrive("vvf_ospiti", Map.of("con", PaginaOspiti.di(some, 41, "io", true), "senza", PaginaOspiti.di(some, 41, "altri", false)));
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
