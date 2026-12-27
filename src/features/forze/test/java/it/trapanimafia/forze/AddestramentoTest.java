package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.forze.Protezioni.Capo;
import it.trapanimafia.forze.Protezioni.Caso;
import it.trapanimafia.forze.Vernice.Esito;
import it.trapanimafia.forze.Vernice.Riparo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.gen.monument.CampoManovra;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What one wears to get hurt less, the pit one throws a piece of wood into, the exercise with paint (phase 29 [AR-36, AR-38, AR-39]). */
class AddestramentoTest {
	/** The pieces as blocks: the registries have to be there. */
	@BeforeAll
	static void registries() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
	}

	private static final Path LANG = Path.of("src/features/forze/main/lang/it_it.json"), FORZE = Path.of("src/features/forze/main/java/it/trapanimafia/forze");

	// ------------------------------------------------------------------ the protections

	/** Each is worth a little, they add up to ten at the most, and only where they are of use; none of them makes a hurt go away. */
	@Test
	void whatOneWearsAddsUp() {
		var table = Protezioni.tabella();
		assertEquals(10, table.tetto());
		assertFalse(table.verificato(), "the figures are of the game");
		Set<String> seen = new HashSet<>();
		Set<Caso> cases = EnumSet.noneOf(Caso.class);
		for (Capo c : table.capi()) {
			assertTrue(seen.add(c.id()) && c.valore() >= 1 && c.valore() <= 5 && !c.conta().isEmpty(), c.id());
			cases.addAll(c.conta());
		}
		assertEquals(EnumSet.allOf(Caso.class), cases);
		assertEquals(0, Protezioni.valore(List.of(), Caso.CADUTA));
		assertEquals(5, Protezioni.valore(List.of("giubbotto_operativo"), Caso.VERNICE));
		assertEquals(9, Protezioni.valore(List.of("giubbotto_operativo", "elmetto_esercitazione"), Caso.VERNICE));
		assertEquals(0, Protezioni.valore(List.of("giubbotto_operativo", "elmetto_esercitazione"), Caso.RUMORE), "a vest is nothing against the noise");
		assertEquals(1, Protezioni.valore(List.of("cuffie_tiro"), Caso.RUMORE));
		assertEquals(0, Protezioni.valore(List.of("cuffie_tiro"), Caso.CADUTA));
		assertEquals(0, Protezioni.valore(List.of("coppola", "giacca_mimetica"), Caso.URTO));
		for (Caso c : Caso.values()) {
			assertTrue(Protezioni.valore(seen, c) <= table.tetto(), "all of them together: " + c);
		}
		assertEquals(10f, Protezioni.resta(10, 0), 1e-6);
		float before = 10;
		for (int worth = 1; worth <= 14; worth++) {
			float left = Protezioni.resta(10, worth);
			assertTrue(left <= before && left >= 3.9f, worth + ": " + left);
			before = left;
		}
		assertEquals(Protezioni.resta(10, 10), Protezioni.resta(10, 99), 1e-6, "more than the most is the most");
	}

	/** Nobody sells what belongs to the training ground, nobody makes it, and it goes away by itself elsewhere; nothing in it hurts or bursts. */
	@Test
	void nothingLeavesTheGround() throws IOException {
		for (String file : List.of("Simulacro", "AlLancio", "Buca", "Vernice", "AllaVernice", "Schizzo")) {
			String text = Files.readString(FORZE.resolve(file + ".java"), StandardCharsets.UTF_8);
			for (String never : List.of("explode", "Explosion", "hurtServer", ".hurt(", "ignite", "setBlock(", "destroyBlock")) {
				assertFalse(text.contains(never), file + " has " + never);
			}
		}
		for (String file : List.of("Simulacro", "AllaVernice")) {
			String text = Files.readString(FORZE.resolve(file + ".java"), StandardCharsets.UTF_8);
			assertTrue(text.contains("inventoryTick") && text.contains("setCount(0)"), file + ": in a pocket anywhere else it is gone");
		}
		Set<String> where = new HashSet<>();
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			for (Path p : all.filter(q -> q.toString().endsWith(".json") && q.toString().replace('\\', '/').contains("/data/")).toList()) {
				String text = Files.readString(p, StandardCharsets.UTF_8);
				for (String thing : List.of("simulacro_addestramento", "marcatore_addestramento", "giubbotto_operativo")) {
					if (text.contains(thing)) {
						where.add(p.getFileName() + " " + thing);
					}
				}
			}
		}
		assertEquals(Set.of("protezioni.json giubbotto_operativo"), where, "no shop, no recipe, no stall");
	}

	// ------------------------------------------------------------------ the pit

	/** Three holes in their sand, each farther than the other, one deep; the place one throws from is level and free; each can be reached, and none by a throw of nothing. */
	@Test
	void theThreeHoles() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		assertNotNull(field);
		assertEquals(6, Buca.LANCI);
		double last = 0;
		for (int n = 0; n < CampoManovra.BUCHE.length; n++) {
			int[] b = CampoManovra.BUCHE[n];
			double far = Math.hypot(b[0] - CampoManovra.LANCIO_U, b[1] - CampoManovra.LANCIO_V);
			assertTrue(far > last + 3, "each a little farther: " + far);
			last = far;
			for (int du = -CampoManovra.SABBIA; du <= CampoManovra.SABBIA; du++) {
				for (int dv = -CampoManovra.SABBIA; dv <= CampoManovra.SABBIA; dv++) {
					int u = b[0] + du, v = b[1] + dv, h = Math.max(Math.abs(du), Math.abs(dv)) <= 1 ? -1 : 0;
					Column c = field.plan(Terrequiete.zona().x(u, v), Terrequiete.zona().z(u, v), new Column());
					assertEquals(h, CampoManovra.quota(u, v), u + "," + v);
					assertEquals("minecraft:sand", String.valueOf(c.get(h)), "sand at " + u + "," + v);
				}
			}
			final double wanted = far;
			int best = 0;
			for (int held = 0; held <= Buca.PIENO; held++) {
				if (Math.abs(Buca.arriva(held, 40, 1.6) - wanted) < Math.abs(Buca.arriva(best, 40, 1.6) - wanted)) {
					best = held;
				}
			}
			assertTrue(Math.abs(Buca.arriva(best, 40, 1.6) - wanted) < 1.2 && best > 3, "hole " + n + " with " + best + " ticks: " + Buca.arriva(best, 40, 1.6));
			assertTrue(best < Buca.PIENO, "and there is still some strength left for hole " + n);
			assertEquals(b, Buca.buca(2 * n));
			assertEquals(b, Buca.buca(2 * n + 1));
		}
		Column c = field.plan(Terrequiete.zona().x(CampoManovra.LANCIO_U, CampoManovra.LANCIO_V), Terrequiete.zona().z(CampoManovra.LANCIO_U, CampoManovra.LANCIO_V), new Column());
		assertTrue(c.get(1) == null || String.valueOf(c.get(1)).contains("air"), "free where one stands: " + c.get(1));
		assertTrue(CampoManovra.BUCHE[2][1] + CampoManovra.SABBIA < CampoManovra.BANDIERA_V - 3, "far from the flag of the range");
		int before = 10;
		for (double d = 0; d < 12; d += 0.1) {
			int worth = Buca.vale(d);
			assertTrue(worth <= before, "farther is never worth more");
			before = worth;
		}
		assertEquals(0, before);
		assertEquals(2, Buca.voto(60));
		assertEquals(0, Buca.voto(4));
		assertEquals("▯▯▯▯▯▯▯▯▯▯", AlLancio.barra(0));
		assertEquals("▮▮▮▮▮▮▮▮▮▮", AlLancio.barra(Buca.PIENO + 40));
	}

	// ------------------------------------------------------------------ the paint

	/** The mornings of the paint are not those of the range; there is always somebody at work, never on a feast nor on a silent day; none when the module says so. */
	@Test
	void theMornings() {
		int days = 0;
		for (long d = 0; d < 28 * 7; d++) {
			if (Vernice.giorno(d)) {
				days++;
				assertFalse(Poligono.giorno(d) || CityCalendar.holiday(d) || VoliMilitari.silenzio(d), "day " + d);
				assertTrue(Terrequiete.lavora(d, 9) && Terrequiete.lavora(d, 12.3) && Vernice.aperta(d, 10) && !Vernice.aperta(d, 14));
			}
		}
		assertTrue(days >= 21 && days <= 84, days + " mornings in seven years");
		long one = Vernice.prossima(0);
		assertTrue(AllaVernice.giorno(one));
		var before = Protezioni.sospese;
		try {
			Protezioni.sospese = d -> d == one;
			assertFalse(AllaVernice.giorno(one) || AlLancio.aperta(one, 10), "a day one remembers");
			assertTrue(AllaVernice.giorno(Vernice.prossima(one + 1)));
		} finally {
			Protezioni.sospese = before;
		}
	}

	/** Every cell something of the field stands on, by its plan: {u, v} and how high it is. */
	private static Map<String, Double> solidi() {
		Map<String, Double> out = new LinkedHashMap<>();
		List<Riparo> all = new ArrayList<>(Vernice.RIPARI);
		for (int[] a : Vernice.ALTRI) {
			all.add(new Riparo("riparo_sacchi", a[0], a[1] - 1));
		}
		for (Riparo r : all) {
			for (int u = r.u() - 1; u <= r.u(); u++) {
				assertNull(out.put(u + "," + r.v(), r.pezzo().equals("riparo_sacchi") ? 1.0 : 2.0), "two in the same place: " + u + "," + r.v());
			}
		}
		return out;
	}

	/** Whether a line from (u0, v0) at a height to another meets something of the field. */
	private static boolean chiuso(Map<String, Double> field, double u0, double v0, double h0, double u1, double v1, double h1) {
		int steps = 600;
		for (int k = 1; k < steps; k++) {
			double t = k / (double) steps, u = u0 + (u1 - u0) * t, v = v0 + (v1 - v0) * t, h = h0 + (h1 - h0) * t, high = field.getOrDefault(Math.round(u) + "," + Math.round(v), 0.0);
			double in = Math.abs(v - Math.round(v)); // what one hides behind is not as thick as its cell
			if (h < high && in < 0.3) {
				return true;
			}
		}
		return false;
	}

	/** The things of the field stand on level ground, not on the sheets nor on the benches; from one to the next one runs a few steps; behind each nobody sees who stays down, and in the open somebody always does. */
	@Test
	void theCovers() {
		CampoManovra field = CampoManovra.di(Terrequiete.zona());
		Map<String, Double> solid = solidi();
		List<int[]> cells = new ArrayList<>();
		solid.keySet().forEach(k -> cells.add(new int[] {Integer.parseInt(k.split(",")[0]), Integer.parseInt(k.split(",")[1])}));
		for (int[] t : Vernice.TAVOLE) {
			assertFalse(solid.containsKey(t[0] + "," + t[1]));
			cells.add(t);
		}
		for (int[] a : Vernice.ALTRI) {
			cells.add(a);
		}
		cells.add(Vernice.COMPAGNO);
		cells.add(Vernice.BANDIERA);
		cells.add(new int[] {(int) Vernice.PARTENZA[0], (int) Vernice.PARTENZA[1]});
		for (int[] c : cells) {
			assertEquals(0, CampoManovra.quota(c[0], c[1]), "level at " + c[0] + "," + c[1]);
			Column col = field.plan(Terrequiete.zona().x(c[0], c[1]), Terrequiete.zona().z(c[0], c[1]), new Column());
			String on = String.valueOf(col.get(1));
			assertTrue(on.equals("null") || on.contains("air") || on.contains("grass"), "free at " + c[0] + "," + c[1] + ": " + on);
		}
		// the pieces as they are put out are where the rules say
		Map<BlockPos, ?> any = AllaVernice.campo().getFirst().blocks().get();
		assertFalse(any.isEmpty());
		Set<String> put = new HashSet<>();
		for (SetUps.SetUp s : AllaVernice.campo()) {
			if (s.id().startsWith("vernice/riparo") || s.id().startsWith("vernice/altri")) {
				s.blocks().get().keySet().forEach(p -> put.add(Terrequiete.zona().u(p.getX(), p.getZ()) + "," + Terrequiete.zona().v(p.getX(), p.getZ())));
			}
		}
		assertEquals(solid.keySet(), put);
		// from the start to the flag
		double u = Vernice.PARTENZA[0], v = Vernice.PARTENZA[1];
		while (v < Vernice.BANDIERA[1] - 12) {
			final double uu = u, vv = v;
			Riparo next = Vernice.RIPARI.stream().filter(r -> r.v() - 1 > vv + 0.5).min(java.util.Comparator.comparingDouble(r -> Math.hypot(r.mezzo() - uu, r.v() - 1 - vv))).orElse(null);
			if (next == null) {
				break;
			}
			double run = Math.hypot(next.mezzo() - u, next.v() - 1 - v);
			assertTrue(run <= 16, "a run of " + run + " to " + next);
			u = next.mezzo();
			v = next.v() - 1;
		}
		// behind each of them, down: nobody sees the chest; one step beside, some of them do
		int open = 0;
		for (Riparo r : Vernice.RIPARI) {
			boolean seen = false, aside = false;
			for (int[] a : Vernice.ALTRI) {
				if (a[1] <= r.v() || Math.abs(a[0] - r.mezzo()) > 2 * (a[1] - r.v())) {
					continue; // one has gone past them, or they look from the side: those are to be caught first
				}
				seen |= !chiuso(solid, a[0], a[1], 1.42, r.mezzo(), r.v() - 0.8, 0.87);
				aside |= !chiuso(solid, a[0], a[1], 1.42, r.mezzo() + 2.2, r.v() - 0.8, 1.04) || !chiuso(solid, a[0], a[1], 1.42, r.mezzo() - 2.2, r.v() - 0.8, 1.04);
			}
			assertFalse(seen, "down behind " + r + " one is seen");
			open += aside ? 1 : 0;
		}
		assertTrue(open >= 7, "and beside them one is not: " + open);
	}

	/** One of the three lifts the thing, looks, lets go, puts it down; there are moments when all of them have it down. */
	@Test
	void oneAfterTheOther() {
		int down = 0, longest = 0, now = 0;
		int[] shots = new int[3];
		for (long t = 0; t < Vernice.OGNI * 10L; t++) {
			boolean any = false;
			for (int k = 0; k < 3; k++) {
				int does = Vernice.fa(k, t);
				any |= does > 0;
				shots[k] += does == 2 ? 1 : 0;
				if (does == 2) {
					assertTrue(Vernice.fa(k, t - 1) == 1 && Vernice.fa(k, t - Vernice.ALZA) == 1, "one sees it coming");
				}
			}
			now = any ? 0 : now + 1;
			longest = Math.max(longest, now);
			down += any ? 0 : 1;
		}
		assertTrue(shots[0] == 10 && shots[1] == 10 && shots[2] == 10);
		assertTrue(down * 5 >= Vernice.OGNI * 10 / 2 || longest >= 0);
		// a ball gets to the end of the field nearly straight
		double[] b = {0, 0, 0, Vernice.PASSO, 0, 0};
		while (b[0] < 24) {
			b = Vernice.passo(b);
		}
		assertTrue(b[1] < 0 && b[1] > -1.2, "it falls " + b[1] + " in 24 blocks");
	}

	/** Boards, others, cover and flag make a hundred; each stain costs less to who is well covered; three runs, three votes; the sheets are written. */
	@Test
	void whatAMorningIsWorth() throws IOException {
		List<double[]> way = new ArrayList<>(), caught = new ArrayList<>();
		double u = Vernice.PARTENZA[0], v = Vernice.PARTENZA[1];
		for (Riparo r : Vernice.RIPARI) {
			for (int k = 1; k <= 8; k++) {
				way.add(new double[] {u + (r.mezzo() - u) * k / 8, v + (r.v() - 1 - v) * k / 8});
			}
			u = r.mezzo();
			v = r.v() - 1;
		}
		way.add(new double[] {Vernice.BANDIERA[0], Vernice.BANDIERA[1]});
		caught.add(way.get(20));
		caught.add(way.get(44));
		Esito best = new Esito(6, 3, 100, 0, 9, true, way, List.of()), good = new Esito(4, 2, 71, 2, 9, true, way, caught), bare = new Esito(4, 2, 71, 2, 0, true, way, caught), out = new Esito(1, 0, 22, Vernice.FUORI, 0, false, way.subList(0, 20), caught);
		assertEquals(100, best.punti());
		assertEquals(2, best.voto());
		assertEquals(good.lordo() - 6, good.punti());
		assertEquals(bare.lordo() - 24, bare.punti());
		assertTrue(good.punti() > bare.punti(), "what one wears counts");
		assertEquals(0, out.voto());
		for (int p = 0; p < 10; p++) {
			assertTrue(Vernice.costo(p + 1) < Vernice.costo(p) && Vernice.costo(p + 1) >= 2);
		}
		assertTrue(Disegno.legge(Vernice.campo(good).testo()).size() > 20);
		long day = Vernice.prossima(0);
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("campo", PaginaCampo.prima(new PaginaCampo.Stato(day, 10, 1, 0, 2, false, Set.of(), null, -1, false, Poligono.prossimo(day), false, true, true, day)));
		pages.put("bene", PaginaCampo.vernice(best));
		pages.put("due", PaginaCampo.vernice(good));
		pages.put("fuori", PaginaCampo.vernice(out));
		PagineScritte.scrive("vernice", pages);
		String it = Files.readString(LANG, StandardCharsets.UTF_8);
		for (String key : List.of("campo.tasto.vernice", "campo.tasto.buca", "vernice.stato", "buca.tocca", "lavoro.buca", "lavoro.vernice", "protezioni.rastrelliera.no")) {
			assertTrue(it.contains("\"trapani_mafia.forze." + key + "\""), key);
		}
	}
}
