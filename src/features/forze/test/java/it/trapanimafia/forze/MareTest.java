package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.mare.Nave;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ship of the navy at the quay, and one can really walk all over her (phase 28 [FA-39]). */
class MareTest {
	/** Three times a year, never with a cruise ship nor in the maestrale, at the quay from the morning; nobody goes aboard at lunch. */
	@Test
	void whenSheIsIn() {
		assertFalse(NaveInPorto.verificato());
		int days = 0;
		for (long day = 0; day < 28 * 40; day++) {
			boolean in = NaveInPorto.oggi(day);
			days += in ? 1 : 0;
			if (in) {
				assertTrue(DailyEvents.of(day) != DailyEvents.Event.CROCIERA && CityWeather.of(day) != CityWeather.Wind.MAESTRALE && !CityCalendar.solemn(day));
				assertFalse(NaveInPorto.oggi(day + 1), "one day at a time");
				assertTrue(NaveInPorto.visite(day, 10) && NaveInPorto.visite(day, 16) && !NaveInPorto.visite(day, 13) && !NaveInPorto.visite(day, 20));
				Navigazione.MARINA = NaveInPorto::oggi;
				Viaggio v = Navigazione.marina(day);
				assertNotNull(v);
				Viaggio.Stato s = v.at(Navigazione.clock(day, 12));
				assertEquals(Viaggio.Fase.FERMA, s.phase());
				assertEquals(Nave.ZEFIRA, s.ship());
				assertTrue(Navigazione.at(Navigazione.clock(day, 12)).stream().anyMatch(q -> q.ship() == Nave.ZEFIRA));
			}
		}
		assertTrue(days >= 90 && days <= 120, days + " days in forty years");
	}

	/** Her places and those of the world are the same places. */
	@Test
	void herPlaces() {
		for (double[] at : new double[][] {{0, 0}, {-3.4, -12}, {2, 20}, {-1, -25}}) {
			double[] w = Bordo.punto(at[0], at[1]), back = Bordo.nave(w[0], w[1]);
			assertEquals(at[0], back[0], 1e-9);
			assertEquals(at[1], back[1], 1e-9);
		}
		double[] left = Bordo.punto(-20, 0), bow = Bordo.punto(0, 20), mid = Bordo.punto(0, 0);
		assertTrue(left[1] < mid[1], "the quay is on her left");
		assertTrue(bow[0] > mid[0], "her bow looks east");
		assertEquals(1, Bordo.verso(0));
		assertEquals(2, Bordo.verso(1));
		var land = CityRepository.get().data().landMask();
		int wet = 0, dry = 0;
		for (double a = -26; a <= 26; a += 1) {
			for (double r = -4.4; r <= 4.4; r += 1) {
				double[] w = Bordo.punto(r, a);
				if (land.isLand((int) Math.floor(w[0]), (int) Math.floor(w[1]))) {
					dry++;
				} else {
					wet++;
				}
			}
		}
		assertEquals(0, dry, "all of her is in the water: " + wet);
		double[] g = Bordo.passerella(), foot = Bordo.punto(g[2] - 0.5, g[0]);
		assertTrue(land.isLand((int) Math.floor(foot[0]), (int) Math.floor(foot[1])), "the foot of the gangway is on the quay");
		assertEquals(64, CityTerrain.standY((int) Math.floor(foot[0]), (int) Math.floor(foot[1])));
	}

	/** From the quay, without a jump, one gets to everybody of the crew and to everything there is to see; and nowhere does one fall into the sea. */
	@Test
	void oneWalksAllOverHer() {
		Map<BlockPos, Integer> hard = Bordo.duro();
		Map<Long, List<double[]>> columns = new HashMap<>();
		hard.forEach((at, shape) -> {
			double[] y = shape == 0 ? new double[] {0, 1} : shape == 8 ? new double[] {0.875, 1} : shape == 9 ? new double[] {0, 1.5} : new double[] {0, shape / 8.0};
			columns.computeIfAbsent(key(at.getX(), at.getZ()), k -> new ArrayList<>()).add(new double[] {at.getY() + y[0], at.getY() + y[1]});
		});
		double[] g = Bordo.passerella(), foot = Bordo.punto(g[2] - 0.6, g[0]);
		int fx = (int) Math.floor(foot[0]), fz = (int) Math.floor(foot[1]);
		var land = CityRepository.get().data().landMask();
		ArrayDeque<double[]> todo = new ArrayDeque<>();
		Set<String> seen = new HashSet<>();
		todo.add(new double[] {fx, 64, fz});
		seen.add(fx + ",64.0," + fz);
		Set<String> reached = new HashSet<>();
		int sea = 0;
		while (!todo.isEmpty()) {
			double[] at = todo.poll();
			reached.add((int) at[0] + "," + Math.round(at[1]) + "," + (int) at[2]);
			for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
				int x = (int) at[0] + d[0], z = (int) at[2] + d[1];
				double[] here = Bordo.nave(x + 0.5, z + 0.5);
				if (Math.abs(here[1]) > 28 || here[0] < g[2] - 2) {
					continue;
				}
				double next = floor(columns.get(key(x, z)), land.isLand(x, z), at[1]);
				if (Double.isNaN(next)) {
					continue; // a wall
				}
				if (next < 63) {
					double[] was = Bordo.nave(at[0] + 0.5, at[2] + 0.5);
					if (at[1] > 64.01) { // off the edge of the quay one can always go
						sea++;
						System.out.printf("overboard from %.1f %.1f at %.2f%n", was[0], was[1], at[1]);
					}
					continue;
				}
				if (seen.add(x + "," + next + "," + z)) {
					todo.add(new double[] {x, next, z});
				}
			}
		}
		Set<String> missing = new TreeSet<>();
		for (VisitaNave.Marinaio m : VisitaNave.EQUIPAGGIO) {
			BlockPos at = Bordo.piedi(m.destra(), m.avanti(), m.h());
			if (at == null || !reached.contains(at.getX() + "," + at.getY() + "," + at.getZ())) {
				missing.add(m.id() + " " + at);
			}
		}
		for (double[] p : VisitaNave.PASSEGGIO) {
			BlockPos at = Bordo.piedi(p[0], p[1], (int) p[2]);
			if (at == null || !reached.contains(at.getX() + "," + at.getY() + "," + at.getZ())) {
				missing.add(p[0] + " " + p[1] + " " + p[2] + " " + at);
			}
		}
		System.out.printf("aboard: %d hard blocks, %d places one gets to, %d ways into the sea%n", hard.size(), reached.size(), sea);
		assertTrue(missing.isEmpty(), "one does not get to " + String.join("; ", missing));
		assertEquals(0, sea, "nobody falls overboard");
		assertTrue(reached.size() > 330);
	}

	private static long key(int x, int z) {
		return (long) x << 32 | z & 0xFFFFFFFFL;
	}

	/** Where the feet are in the next column for who comes from a height: at most a step up, any way down; NaN where it is shut. */
	private static double floor(List<double[]> solid, boolean land, double from) {
		List<double[]> all = new ArrayList<>(solid == null ? List.of() : solid);
		all.add(new double[] {0, land ? 64 : 62});
		double best = Double.NaN;
		for (double[] s : all) {
			double top = s[1];
			if (top <= from + 0.6 && (Double.isNaN(best) || top > best)) {
				boolean room = all.stream().noneMatch(o -> o[1] > top + 1e-6 && o[0] < top + 1.8 && o[1] > top);
				if (room) {
					best = top;
				}
			}
		}
		// what one would bump into at the height one comes from
		double feet = Double.isNaN(best) ? from : Math.max(best, from);
		boolean shut = all.stream().anyMatch(o -> o[1] > feet + 1e-6 && o[0] < feet + 1.8 && o[1] > from + 0.6);
		return shut ? Double.NaN : best;
	}

	/** The queue on the quay, the walk aboard, the questions of the sea. */
	@Test
	void theVisit() {
		Set<String> places = new HashSet<>();
		var land = CityRepository.get().data().landMask();
		for (int k = 0; k < VisitaNave.CODA; k++) {
			double[] at = VisitaNave.coda(k);
			assertTrue(land.isLand((int) Math.floor(at[0]), (int) Math.floor(at[1])), "in the queue and not in the water: " + k);
			assertTrue(places.add((int) Math.floor(at[0]) + "," + (int) Math.floor(at[1])), "one on top of the other: " + k);
		}
		for (Serie s : new Serie[] {Serie.FONDALE, Serie.ORIZZONTE, Serie.PESCA}) {
			for (long seed = 0; seed < 60; seed++) {
				for (int n = 0; n < s.quante; n++) {
					Quesiti.Domanda q = Quesiti.di(s, seed, n);
					assertEquals(3, q.risposte().size());
					Set<String> said = new HashSet<>();
					int right = 0;
					for (int k = 0; k < 3; k++) {
						String text = PagineScritte.testo(q.risposte().get(k));
						assertFalse(text.isBlank());
						assertTrue(said.add(text), s + " says the same twice: " + text);
						right += q.vale()[k] == 2 ? 1 : 0;
					}
					assertEquals(1, right, s + " " + seed + " " + n);
				}
			}
		}
		for (QuesitiMare.Pesce f : QuesitiMare.PESCI) {
			assertTrue(f.minimo() >= 9 && f.minimo() <= 25, f.id());
			assertFalse(PagineScritte.testo(Component.translatable("trapani_mafia.forze.quesito.pesce." + f.id())).isBlank());
		}
		for (int stop = 0; stop < VisitaNave.TAPPE; stop++) {
			for (int n = 0; n < VisitaNave.Giro.battute(stop); n++) {
				assertFalse(PagineScritte.testo(Component.translatable(VisitaNave.K + "dice." + VisitaNave.EQUIPAGGIO.get(stop).id() + "." + n)).isBlank());
			}
			assertFalse(PagineScritte.testo(Component.translatable(VisitaNave.K + "tappa." + VisitaNave.EQUIPAGGIO.get(stop).id())).isBlank());
		}
		for (var e : Map.of("gente", 6, "bimbo", 4, "equipaggio", 7).entrySet()) {
			for (int k = 0; k < e.getValue(); k++) {
				assertFalse(PagineScritte.testo(Component.translatable(VisitaNave.K + e.getKey() + "." + k)).isBlank());
			}
		}
	}

	/** Whether a point of the harbour is on one of its wooden piers, or beside it. */
	private static boolean sulPontile(double x, double z, double beside) {
		var city = CityRepository.get();
		for (int k : city.index().roads((int) x - 8, (int) z - 8, (int) x + 8, (int) z + 8)) {
			var road = city.data().roads().get(k);
			var l = road.line();
			for (int i = 1; road.kind() == it.trapanimafia.world.city.CityEnums.RoadKind.PIER && i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0, az = l.z(i - 1) / 10.0, bx = l.x(i) / 10.0, bz = l.z(i) / 10.0, len = Math.max(1e-6, (bx - ax) * (bx - ax) + (bz - az) * (bz - az)), t = Math.clamp(((x - ax) * (bx - ax) + (z - az) * (bz - az)) / len, 0, 1);
				if (Math.hypot(ax + (bx - ax) * t - x, az + (bz - az) * t - z) < beside + road.widthDm() / 20.0) {
					return true;
				}
			}
		}
		return false;
	}

	/** Who needs the coast guard, how often, and that the launch gets to them and back without touching land. */
	@Test
	void theLaunch() {
		int summer = 0, bathing = 0, other = 0, rest = 0;
		Set<GuardiaCostiera.Caso> kinds = new HashSet<>();
		for (long day = 1; day < 28 * 60; day++) {
			GuardiaCostiera.Intervento i = GuardiaCostiera.di(day);
			boolean season = DailyEvents.bathing(day);
			summer += season ? 1 : 0;
			rest += season ? 0 : 1;
			if (i != null) {
				bathing += season ? 1 : 0;
				other += season ? 0 : 1;
				kinds.add(i.caso());
				assertTrue(CityWeather.of(day) != CityWeather.Wind.MAESTRALE && i.ora() >= 8.5 && i.ora() < 14);
				assertTrue(season || i.caso() == GuardiaCostiera.Caso.TARTARUGA || i.caso() == GuardiaCostiera.Caso.BOA, "nobody surfs in January");
			}
		}
		System.out.printf("the coast guard goes out %d%% of the days of summer and %d%% of the others%n", bathing * 100 / summer, other * 100 / rest);
		assertEquals(4, kinds.size());
		assertTrue(bathing * 100 / summer > 30 && other * 100 / rest < 25);
		var data = CityRepository.get().data();
		Set<String> wrong = new TreeSet<>();
		for (int zone = 0; zone < GuardiaCostiera.zone().size(); zone++) {
			for (GuardiaCostiera.Caso c : GuardiaCostiera.Caso.values()) {
				GuardiaCostiera.Stato s = new GuardiaCostiera.Stato(c.ordinal(), zone, 100_000, 100_800);
				double[] t = GuardiaCostiera.tempi(s);
				if (c == GuardiaCostiera.Caso.GOMMONE) {
					System.out.printf("%s: there in %.0f minutes, home in %.0f%n", GuardiaCostiera.zone().get(zone).id(), (t[1] - s.chiamata()) * 0.06, (t[3] - s.chiamata()) * 0.06);
				}
				assertTrue(t[0] < t[1] && t[1] < t[2] && t[2] < t[3] && t[3] < t[4]);
				assertTrue(t[1] - s.chiamata() < 5_600, "not for ever: " + (t[1] - s.chiamata()));
				Viaggio.Stato before = null;
				double[] who = null;
				for (double at = s.da(); at < t[4]; at += 2) {
					Viaggio.Stato b = GuardiaCostiera.barca(s, at);
					if (before != null) {
						assertTrue(Math.hypot(b.x() - before.x(), b.z() - before.z()) < 2 * Nave.MOTOVEDETTA.cruise * 1.2, "it does not jump");
					}
					before = b;
					if (data.landMask().isLand((int) Math.floor(b.x()), (int) Math.floor(b.z()))) {
						wrong.add(GuardiaCostiera.zone().get(zone).id() + " aground at " + (int) b.x() + " " + (int) b.z());
					}
					if (at % 10 == 0 && sulPontile(b.x(), b.z(), 3.2)) {
						wrong.add(GuardiaCostiera.zone().get(zone).id() + " into a pier at " + (int) b.x() + " " + (int) b.z());
					}
					double[] w = GuardiaCostiera.chi(s, at);
					if (w != null && data.landMask().isLand((int) Math.floor(w[0]), (int) Math.floor(w[1]))) {
						wrong.add(c + " aground at " + (int) w[0] + " " + (int) w[1]);
					}
					if (w != null && who != null && at < t[2]) {
						assertTrue(Math.hypot(w[0] - who[0], w[1] - who[1]) < 1);
					}
					who = w;
				}
				double[] there = GuardiaCostiera.chi(s, t[1] + 5);
				Viaggio.Stato near = GuardiaCostiera.barca(s, t[1] + 5);
				double apart = Math.hypot(there[0] - near.x(), there[1] - near.z());
				assertTrue(apart > 5 && apart < 24, "beside them: " + apart);
				assertTrue(GuardiaCostiera.rientrati(s, t[3] + 10) && !GuardiaCostiera.rientrati(s, t[3] - 10));
			}
		}
		assertTrue(wrong.isEmpty(), String.join("; ", wrong));
		assertTrue(GuardiaCostiera.daChiamare(new GuardiaCostiera.Stato(0, 0, 500, -1), 600));
		for (double[] at : new double[][] {{5, 1.6}, {-3, 1.6}, {-6, 1.4}, {-9.2, 1.4}, {-7, 2.4}, {-5, 2.6}}) {
			int[] q = InMare.banchina(at[0], at[1]);
			assertTrue(data.landMask().isLand(q[0], q[1]), "on the quay: " + q[0] + " " + q[1]);
		}
	}

	/** The pages of the app, and every line somebody can say. */
	@Test
	void theWords() throws java.io.IOException {
		Map<String, it.trapanimafia.realestate.compra.Pagina> all = new java.util.LinkedHashMap<>();
		all.put("mare", PaginaMare.mare(8, 10, 8));
		all.put("domani", PaginaMare.mare(9, 10, 18));
		all.put("chiama", PaginaMare.chiama());
		all.put("misure", PaginaMare.misure());
		all.put("fondale", PaginaConcorsi.quesito(Serie.FONDALE, Quesiti.di(Serie.FONDALE, 7, 0), 0));
		all.put("orizzonte", PaginaConcorsi.quesito(Serie.ORIZZONTE, Quesiti.di(Serie.ORIZZONTE, 5, 1), 1));
		all.put("pesca", PaginaConcorsi.quesito(Serie.PESCA, Quesiti.di(Serie.PESCA, 11, 2), 2));
		PagineScritte.scrive("mare", all);
		Map<String, Integer> many = new HashMap<>(Map.of("pesce.fine", 3, "bimbo", 3, "salvi.gommone", 3, "salvi.surf", 3, "centro", 4, "guardia", 7, "bagna.fine", 3, "cima.fine", 3));
		many.forEach((key, n) -> {
			for (int k = 0; k < n; k++) {
				assertFalse(PagineScritte.testo(Component.translatable(InMare.K + key + "." + k)).isBlank());
			}
		});
		for (GuardiaCostiera.Caso c : GuardiaCostiera.Caso.values()) {
			assertFalse(PagineScritte.testo(Component.translatable(InMare.K + "caso." + c.id())).isBlank());
		}
		for (String key : List.of("sms.gia", "sms.niente", "sms.niente.ancora", "sms.partono", "sms.partono.lo_stesso", "chiedi.cima", "chiedi.bagna", "chiedi.segnala", "chiedi.salvi", "chiedi.centro", "chiedi.guardia", "chiedi.pesce")) {
			assertFalse(PagineScritte.testo(Component.translatable(InMare.K + key, "x", 3)).isBlank());
		}
	}
}
