package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.arredi.GameBlocks;
import it.trapanimafia.quotidiano.motori.Libretto.Carta;
import it.trapanimafia.quotidiano.motori.Rifornimento.Passo;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.vehicles.Carburante;
import it.trapanimafia.vehicles.Danni;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pump, the papers, the check-up, the garage (phase 32 [AD-15, AD-16, AD-17, AD-20, NC3-123, NC3-124]). */
class MotoriTest {
	@BeforeAll
	static void load() throws Exception {
		GameBlocks.containers();
	}

	@Test
	void oneGestureAtATime() {
		for (long asked : new long[] {0, 1_000, 2_000}) {
			Rifornimento r = new Rifornimento(31.4, 197, asked, false);
			assertEquals("prima_tappo", r.tocca(true));
			assertNull(r.tocca(false));
			assertEquals("prima_erogatore", r.tocca(false));
			assertNull(r.tocca(true));
			assertNull(r.tocca(true), "back on its hook, on second thoughts");
			assertNull(r.tocca(true));
			assertEquals(0, r.costo());
			assertNull(r.tocca(false));
			int ticks = 0;
			while (!r.tick()) {
				ticks++;
				assertTrue(asked == 0 || r.costo() <= asked, "never more than was asked for");
				assertTrue(r.litri() <= 31.4 + 1e-9);
				assertTrue(ticks < 2_000, "it stops");
			}
			assertEquals(asked == 0 ? Math.round(31.4 * 197) : asked, r.costo());
			assertEquals(r.costo() / 197.0, r.litri(), 0.02);
			assertNull(r.tocca(true));
			assertEquals("prima_chiudi", r.tocca(true));
			assertNull(r.tocca(false));
			assertEquals(Passo.FATTO, r.passo());
		}
	}

	@Test
	void whoGoesOffPaysForWhatHasRun() {
		Rifornimento r = new Rifornimento(30, 200, 0, false);
		r.tocca(false);
		r.tocca(true);
		r.tocca(false);
		for (int k = 0; k < 40; k++) {
			r.tick();
		}
		long then = r.costo();
		assertTrue(then > 0 && r.fuori());
		r.tronca();
		assertFalse(r.scorre());
		assertFalse(r.tick());
		assertEquals(then, r.costo());
	}

	@Test
	void byHandItDoesNotStopByItself() {
		Rifornimento r = new Rifornimento(30, 200, 1_000, true);
		r.tocca(false);
		r.tocca(true);
		r.tocca(false);
		int ticks = 0;
		while (r.costo() < 1_000) {
			r.tick();
			ticks++;
		}
		assertTrue(ticks > 60 && ticks < 400, "between three seconds and twenty: " + ticks);
		r.tick();
		r.tick();
		assertTrue(r.costo() > 1_000);
		assertNull(r.tocca(false)); // the trigger
		long stopped = r.costo();
		r.tick();
		assertEquals(stopped, r.costo());
		assertEquals(100, InTurno.conto(1_000, 1_000)[0]);
		assertEquals(50, InTurno.conto(1_000, 1_000 + InTurno.GIUSTO)[0]);
		assertEquals(0, InTurno.conto(1_000, 1_000 + InTurno.GIUSTO)[1]);
		assertEquals(65, InTurno.conto(1_000, 1_100)[1]);
		assertEquals(0, InTurno.conto(1_000, 700)[0] + InTurno.conto(1_000, 700)[1]);
	}

	@Test
	void theWayRoundAVehicle() {
		for (VehicleType kind : new VehicleType[] {VehicleType.MOTORINO, VehicleType.UTILITARIA, VehicleType.CAMION}) {
			for (float yaw : new float[] {0, 37, 90, 211}) {
				Giro g = new Giro(100.5, -40.25, yaw, kind.width(), Giro.lungo(kind));
				for (double s = 0; s < g.intero(); s += 0.31) {
					double[] at = g.punto(s), map = g.mondo(at[0], at[1]), back = g.suo(map[0], map[1]);
					assertEquals(at[0], back[0], 1e-6);
					assertEquals(at[1], back[1], 1e-6);
					double found = g.vicino(at[0], at[1]), off = Math.abs(found - s);
					assertTrue(Math.min(off, g.intero() - off) < 1e-6, "the point nearest to a point of the way is that point");
				}
				double long_ = new Traccia(g.strada(0.4, g.intero() * 0.7)).lunga();
				assertEquals(g.intero() * 0.3 + 0.4, long_, 1e-6, "round the shorter side");
			}
		}
	}

	@Test
	void whoComesToThePump() {
		for (long day = 0; day < 60; day++) {
			for (int n = 0; n < InTurno.CLIENTI; n++) {
				int[] c = Cliente.chi(day, n);
				assertTrue(c[2] >= 500 && c[2] <= 5_000, "a sum one asks for: " + c[2]);
				assertTrue(c[2] <= c[3] / 10.0 * Carburante.price(day) + 500, "and that goes in");
			}
		}
	}

	@Test
	void thePapersRunOut() {
		for (int k = 0; k < 200; k++) {
			Libretto l = Libretto.nuovo(new UUID(k * 7_919L, k * 104_729L + 3), 50);
			assertTrue(l.restano(Carta.REVISIONE, 50) >= 8 && l.restano(Carta.REVISIONE, 50) <= 28, "the first check-up is not far: " + l.restano(Carta.REVISIONE, 50));
			assertFalse(l.scaduta(Carta.POLIZZA, 50 + 14));
			assertTrue(l.scaduta(Carta.POLIZZA, 50 + 15));
		}
		Libretto l = Libretto.nuovo(new UUID(1, 2), 0);
		int told = 0;
		for (long day = 0; day < 40; day++) {
			for (Carta c : Carta.values()) {
				for (int which = l.avviso(c, day); which >= 0; which = l.avviso(c, day)) {
					l = l.avvisata(c, which);
					told++;
				}
			}
		}
		assertEquals(9, told, "three notices for each of the three, once");
		assertEquals(40 + 56, l.rinnovata(Carta.REVISIONE, 40).revisione());
		assertEquals(40 + 14, l.rinnovata(Carta.POLIZZA, 40).polizza());
		assertEquals(l.bollo() + 28, l.rinnovata(Carta.BOLLO, 40).bollo(), "a tax forgets nothing");
		assertFalse(l.fermata(true).rinnovata(Carta.POLIZZA, 40).fermo());
		long before = 0;
		for (int merit = 1; merit <= 18; merit++) {
			long now = Libretto.premio(VehicleType.UTILITARIA, merit);
			assertTrue(now > before, "the worse the class the dearer");
			before = now;
		}
		assertEquals(24_000, Libretto.premio(VehicleType.UTILITARIA, 14));
		assertEquals(51 * 258, Libretto.tassa(VehicleType.UTILITARIA, false));
		assertTrue(Libretto.tassa(VehicleType.UTILITARIA, true) > Libretto.tassa(VehicleType.UTILITARIA, false));
		assertFalse(Libretto.serve(VehicleType.MOTORINO, Carta.BOLLO));
	}

	@Test
	void theCheckUp() {
		assertEquals(Prova.Esito.REGOLARE, Prova.esito(Prova.freni(18, 100), 100));
		assertEquals(Prova.Esito.RIPETERE, Prova.esito(Prova.freni(18, 30), 30));
		assertEquals(Prova.Esito.RIPETERE, Prova.esito(Prova.freni(70, 100), 100), "a foot asleep");
		int before = 100;
		for (int state = 100; state >= 0; state -= 5) {
			int now = Prova.freni(20, state);
			assertTrue(now <= before);
			before = now;
			assertEquals(Prova.esito(now, state) == Prova.Esito.REGOLARE, Prova.difetti(now, state).isEmpty(), "what is wrong is written, and nothing else: " + state);
		}
	}

	@Test
	void theMechanicSharesOutTheWork() {
		for (int state = 0; state < 100; state++) {
			for (int k = 0; k < 12; k++) {
				UUID id = new UUID(k, 77);
				List<Guasti.Voce> all = Guasti.diagnosi(id, state);
				assertEquals(100 - state, Guasti.punti(all), "all of it, and no more");
				assertEquals(Danni.repair(state), Guasti.costo(all), "for what the garage has always asked");
				assertEquals(all.size(), all.stream().map(Guasti.Voce::pezzo).distinct().count());
				assertTrue(all.stream().allMatch(v -> v.punti() > 0));
				assertEquals(all, Guasti.diagnosi(id, state), "he does not change his mind");
				List<Guasti.Voce> few = Guasti.urgenti(all, state);
				assertTrue(state + Guasti.punti(few) >= Guasti.INDISPENSABILE || few.size() == all.size());
				assertTrue(Guasti.minuti(all) <= all.stream().mapToInt(Guasti.Voce::minuti).sum());
			}
		}
		for (long seed = 0; seed < 300; seed++) {
			int[] q = Officina.domanda(seed);
			assertEquals(3, java.util.Set.of(q[1], q[2], q[3]).size(), "three different tools");
			assertTrue(q[0] == q[1] || q[0] == q[2] || q[0] == q[3], "and one of them is the right one");
		}
	}

	/** The pages, for whoever wants to look at them (build/pagine). */
	@Test
	void whatOneReads() throws Exception {
		Map<String, Pagina> out = new LinkedHashMap<>();
		out.put("pompa", AllaPompa.foglio(27.3, 197, true, 8_000));
		out.put("notte", AllaPompa.foglio(5, 197, false, 1_500));
		out.put("officina", Officina.foglio(Component.literal("Utilitaria"), Guasti.diagnosi(new UUID(3, 9), 38), 38));
		PagineScritte.scrive("motori", out);
		assertEquals(3, out.get("pompa").voci().stream().filter(v -> v.azione().startsWith("pompa:solo/")).count());
		assertEquals(1, out.get("notte").voci().stream().filter(v -> v.azione().startsWith("pompa:solo/")).count(), "ten euros' worth does not go in: only the full tank");
		assertNotNull(out.get("officina"));
	}
}
