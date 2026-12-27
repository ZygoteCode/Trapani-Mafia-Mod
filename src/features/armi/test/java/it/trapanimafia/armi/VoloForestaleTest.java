package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.armi.VoloForestale.Visto;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.sanita.Giro;
import it.trapanimafia.sanita.Rotta;
import it.trapanimafia.sanita.Tragitto;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The helicopter of the foresters: how it flies, on which days, what it sees, in which words (phase 29 [AR-44]). */
class VoloForestaleTest {
	private static final String T = "trapani_mafia.armi.dallalto.";

	@BeforeAll
	static void registries() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
	}

	/** It passes over somebody, goes round the point it has been sent to, never jumps and never turns on the spot; it leans inwards while it turns and not before. */
	@Test
	void theWayRound() {
		for (int hand : new int[] {1, -1}) {
			for (double turns : new double[] {1, 1.5}) {
				Giro way = Giro.sopra(100, 40, 160, 100, 90, 44, hand, 150, 120, turns, 5000);
				assertEquals(way, Tragitto.leggi(way.scritta()));
				double over = Double.MAX_VALUE, round = 0;
				Rotta.Punto before = null;
				for (int t = 0; t <= way.lungo(); t++) {
					Rotta.Punto p = way.at(t);
					double from = Math.hypot(p.x() - 160, p.z() - 100);
					over = Math.min(over, Math.hypot(p.x() - 100, p.z() - 40));
					assertTrue(from > 43.9, "never nearer to the middle than the circle: " + from);
					assertTrue(p.y() >= 90 - 1e-6 && p.y() <= 99 + 1e-6 && p.giri() == 1 && !p.aTerra());
					if (before != null) {
						assertTrue(Math.hypot(p.x() - before.x(), p.z() - before.z()) < 1.6, "a jump at " + t);
						double turn = net.minecraft.util.Mth.wrapDegrees(p.yaw() - before.yaw());
						assertTrue(Math.abs(turn) < 2.2, "it turns by " + turn + " in a tick");
						assertTrue(Math.abs(turn) < 0.01 || Math.signum(turn) == hand, "always the same way round");
						assertTrue(Math.abs(turn) < 0.01 || Math.signum(p.bank()) == hand, "it leans into the turn");
						assertTrue(Math.abs(p.bank() - before.bank()) < 2 && Math.abs(p.y() - before.y()) < 0.3);
						// it goes where it looks
						double a = Math.toRadians(p.yaw()), ahead = -Math.sin(a) * (p.x() - before.x()) + Math.cos(a) * (p.z() - before.z());
						assertTrue(ahead > 1.5, "it flies sideways at " + t);
						round += Math.abs(turn);
					}
					before = p;
				}
				assertEquals(360 * turns, round, 1.5);
				assertTrue(over < 1, "over the head of who is there: " + over);
				assertEquals(0, way.at(0).bank(), 0.01);
				Rotta.Punto then = way.at(way.visto());
				assertEquals(44, Math.hypot(then.x() - 160, then.z() - 100), 1e-6, "it says what it has seen while it is still going round");
			}
		}
		assertNull(Tragitto.leggi("g;1;2"));
		assertNull(Tragitto.leggi("g;a;b;c;d;e;f;g;h;i;l"));
		Rotta old = new Rotta(false, 1, 2, 3, 4, 5, 6, 40, 100, 0, 90, true, false);
		assertEquals(old, Tragitto.leggi(old.scritta()));
	}

	/** In the season, one morning out of three more or less, never on a day one remembers. */
	@Test
	void theMornings() {
		int season = 0, out = 0;
		for (long d = 0; d < 28 * 40; d++) {
			season += Calendario.stagione(d) ? 1 : 0;
			if (VoloForestale.vola(d)) {
				out++;
				assertTrue(Calendario.stagione(d) && !Ricordi.chiuso(d) && !CityCalendar.solemn(d), "day " + d);
				double h = VoloForestale.ora(d);
				assertTrue(h >= 7.5 && h <= 11, "at " + h);
			}
		}
		assertTrue(out * 100 > season * 22 && out * 100 < season * 42, out + " of " + season);
		Map<Visto, Integer> seen = new EnumMap<>(Visto.class);
		for (long s = 0; s < 2_000; s++) {
			seen.merge(VoloForestale.visto(s), 1, Integer::sum);
		}
		assertEquals(Visto.values().length, seen.size());
		assertTrue(seen.get(Visto.VERDURA) + seen.get(Visto.NIENTE) > 500, "often it is nothing at all: " + seen);
	}

	@Test
	void whichSideAndHowFar() {
		assertEquals("nord", VoloForestale.verso(0, -50));
		assertEquals("est", VoloForestale.verso(50, 3));
		assertEquals("sud", VoloForestale.verso(-4, 50));
		assertEquals("ovest", VoloForestale.verso(-50, -5));
		assertEquals("nord_est", VoloForestale.verso(40, -44));
		assertEquals("sud_ovest", VoloForestale.verso(-40, 44));
		assertEquals("sud_est", VoloForestale.verso(40, 44));
		assertEquals("nord_ovest", VoloForestale.verso(-40, -44));
		assertEquals(90, VoloForestale.passi(87.4));
		assertEquals(10, VoloForestale.passi(2));
		for (long seed = 0; seed < 300; seed++) {
			int[] at = VoloForestale.posto(seed, 1000.5, -2000.5, (x, z) -> true);
			double far = Math.hypot(at[0] + 0.5 - 1000.5, at[1] + 0.5 + 2000.5);
			assertTrue(far > VoloForestale.d("raggio") + 15 && far < VoloForestale.d("lontano") + 2, "at " + far);
			assertNull(VoloForestale.posto(seed, 0, 0, (x, z) -> false));
		}
	}

	/** From up there one sees where somebody is and what they hold, not what they have in their wallet; with the gun in its case there is nothing to see. */
	@Test
	void whatIsSeenOfSomebody() {
		assertEquals(Set.of("riserva"), VoloForestale.male(Zone.Che.RISERVA, Calendario.Perche.SI, true));
		assertEquals(Set.of("giorno"), VoloForestale.male(Zone.Che.LIBERA, Calendario.Perche.GIORNO, true));
		assertEquals(Set.of("riserva", "stagione"), VoloForestale.male(Zone.Che.RISERVA, Calendario.Perche.STAGIONE, true));
		assertEquals(Set.of(), VoloForestale.male(Zone.Che.LIBERA, Calendario.Perche.SI, true));
		assertEquals(Set.of(), VoloForestale.male(Zone.Che.STRADE, Calendario.Perche.SI, true));
		for (Zone.Che where : Zone.Che.values()) {
			for (Calendario.Perche day : Calendario.Perche.values()) {
				assertEquals(Set.of(), VoloForestale.male(where, day, false), where + " " + day);
			}
		}
	}

	/** The three things stand whole, with their middle where they were seen, whichever way they are turned. */
	@Test
	void theThings() {
		CityRepository.at(24357, 23222);
		for (Visto v : Visto.values()) {
			if (v.pezzo == null) {
				continue;
			}
			for (int way = 0; way < 4; way++) {
				SetUps.SetUp s = DallAlto.cosa("prova", v, 24357, 23222, way, 8);
				Set<BlockPos> all = new HashSet<>(s.blocks().get().keySet());
				assertEquals(v.largo() * (v.largo() > 1 ? 2 : 1), all.size(), v + " " + way);
				BlockPos middle = new BlockPos(24357, CityTerrain.standY(24357, 23222), 23222);
				assertTrue(all.contains(middle), v + " " + way + " has no middle at " + middle + ": " + all);
				assertTrue(all.stream().allMatch(b -> b.distManhattan(middle) <= 2));
			}
		}
	}

	/** Whatever it may see has its words in three languages; it only ever looks. */
	@Test
	void theWords() throws IOException {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		for (Visto v : Visto.values()) {
			if (v.pezzo != null) {
				pages.put(v.id(), PaginaGuardia.dallalto(v, false, false));
				assertTrue(pages.get(v.id()).id().length() <= 32);
			}
		}
		pages.put("detto", PaginaGuardia.dallalto(Visto.RETE, true, true));
		pages.put("volontario", PaginaGuardia.dallalto(Visto.CAPANNO, false, true));
		PagineScritte.scrive("dallalto", pages);
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = JsonParser.parseString(Files.readString(Path.of("src/features/armi/main/lang/" + l + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
			for (Visto v : Visto.values()) {
				assertTrue(words.has(T + "visto." + v.id()), l + " " + v);
				if (v != Visto.NIENTE) {
					String said = words.get(T + "visto." + v.id()).getAsString();
					assertTrue(said.contains("%1$s") && said.contains("%2$s") && words.has(T + "resta." + v.id()), l + " " + v);
				}
				if (v.pezzo != null) {
					for (String end : List.of("titolo.", "testo.", "fatto.")) {
						assertTrue(words.has(T + end + v.id()), l + " " + end + v);
					}
				}
			}
			for (int k = 0; k < 8; k++) {
				double a = k * Math.PI / 4;
				assertTrue(words.has(T + "verso." + VoloForestale.verso(Math.sin(a), -Math.cos(a))), l);
			}
			for (String end : List.of("tu", "volontario", "verdura.0", "verdura.1", "verdura.2", "segnala", "detto", "tuo", "nota")) {
				assertTrue(words.has(T + end), l + " " + end);
			}
		}
		assertNotNull(DallAlto.class);
		assertFalse(VoloForestale.d("quota") < 25, "it never comes down among the people");
	}
}
