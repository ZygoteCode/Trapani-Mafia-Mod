package it.trapanimafia.armi;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.PaginaRiscatto.Ragazzo;
import it.trapanimafia.armi.Riscatto.Passo;
import it.trapanimafia.armi.Sala.Corsia;
import it.trapanimafia.civic.CivicData;
import it.trapanimafia.civic.ConfiscationPlanner;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.Telaio;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.live.Restituiti;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The story of the room of the young: its steps, its words, the toy bow, the rooms of the town where it may be (phase 29 [AR-46]). */
class RiscattoSportivoTest {
	private static final long DAY = 28 * 3 + 1;

	@BeforeAll
	static void registries() throws Exception {
		it.trapanimafia.arredi.GameBlocks.containers();
	}

	private static Riscatto fino(Passo step) {
		Riscatto r = Riscatto.NIENTE.socio(DAY).comincia("7d3c1f7e-0000-4000-8000-000000000001", "Elio", DAY + 2);
		long day = DAY + 2;
		while (r.passo() != step) {
			r = switch (r.passo()) {
				case CANCELLO, REGOLE, STANZA, COMUNE -> r.dice(Riscatto.GIUSTA, day);
				case STUDIA -> r.passa(day += 3, false);
				case CHIAVI -> r.passa(day += 2, true);
				case SGOMBERO -> r.va(Passo.LEZIONE, day);
				case LEZIONE -> r.tira(12, day);
				case SERA -> r.dice(Riscatto.GIUSTA, day = r.giorno());
				default -> r.va(Passo.FINITO, day + 3);
			};
		}
		return r;
	}

	/** Step after step, with the right words and with the wrong ones: whatever one says, it ends well. */
	@Test
	void theStory() {
		assertFalse(Riscatto.NIENTE.inizia(DAY));
		Riscatto r = Riscatto.NIENTE.socio(DAY);
		assertSame(r, r.socio(DAY + 5), "since the first day, not the last");
		assertTrue(!r.inizia(DAY + 1) && r.inizia(DAY + 2));
		r = r.comincia("a", "Elio", DAY + 2);
		Riscatto wrong = r.dice(0, DAY + 2).dice(1, DAY + 3);
		assertTrue(wrong.passo() == Passo.CANCELLO && wrong.sbagli() == 2, "one may think it over");
		r = wrong.dice(2, DAY + 3);
		for (int k = 0; k < Riscatto.DOMANDE; k++) {
			assertEquals("regole." + k, r.domande());
			assertEquals(r.domande(), r.dice(1, DAY + 3).domande());
			r = r.dice(2, DAY + 3);
		}
		assertEquals(Passo.STUDIA, r.passo());
		assertSame(r, r.passa(DAY + 5, true));
		r = r.passa(DAY + 6, true);
		assertEquals(Passo.STANZA, r.passo());
		r = r.dice(2, DAY + 6).dice(2, DAY + 7);
		assertEquals(Passo.CHIAVI, r.passo());
		assertSame(r, r.passa(DAY + 30, false), "the town takes its time");
		r = r.passa(DAY + 9, true).va(Passo.LEZIONE, DAY + 10).tira(8, DAY + 11);
		assertTrue(r.passo() == Passo.SERA && r.punti() == 8 && r.giorno() == DAY + 13);
		assertTrue(!r.sera(DAY + 12, 20) && !r.sera(DAY + 13, 18) && r.sera(DAY + 13, 20) && !r.sera(DAY + 14, 20));
		assertEquals(26, r.tira(26, DAY + 12).tira(3, DAY + 12).punti(), "the best turn stays");
		for (int say = -1; say <= 2; say++) { // -1: nobody was there
			Riscatto end = say < 0 ? r.passa(DAY + 14, true) : r.dice(say, DAY + 13);
			assertEquals(Passo.COPPA, end.passo());
			assertEquals(say < 0 ? 0 : say == 2 ? 2 : 1, end.ascolto());
			assertTrue(!end.festa(end.giorno() + 2) && end.festa(end.giorno() + 3));
		}
		for (Passo p : Passo.values()) {
			if (p != Passo.NIENTE) {
				Riscatto at = fino(p);
				assertEquals(at, Riscatto.CODEC.parse(JsonOps.INSTANCE, Riscatto.CODEC.encodeStart(JsonOps.INSTANCE, at).getOrThrow()).getOrThrow());
				Set<Integer> order = new HashSet<>();
				for (int k : at.ordine()) {
					order.add(k);
				}
				assertEquals(Set.of(0, 1, 2), order);
			}
		}
		assertTrue(Riscatto.alCancello(DAY - DAY % 7, 17) && !Riscatto.alCancello(DAY - DAY % 7 + 6, 17) && !Riscatto.alCancello(DAY - DAY % 7, 11));
	}

	/** Who is not of age holds wood and rubber; whoever goes to the range is a grown-up; there is no money anywhere in it. */
	@Test
	void whatItIsNot() throws IOException {
		assertTrue(Riscatto.DA >= 18 && Riscatto.BIMBI_A < 18);
		for (String file : List.of("Elio", "Sala", "Riscatto", "PaginaRiscatto", "ArcoItem", "Freccia")) {
			String code = Files.readString(Path.of("src/features/armi/main/java/it/trapanimafia/armi/" + file + ".java"), StandardCharsets.UTF_8);
			assertFalse(code.contains("EconomyService") || code.contains("ArmaItem"), file);
			assertFalse(code.contains(".hurt(") || code.contains("hurtServer"), file + " would do somebody harm");
		}
		JsonObject words = lang("it_it");
		assertTrue(words.get(Elio.T + "comune.r.2").getAsString().contains("arco") && words.get(Elio.T + "comune.r.0").getAsString().contains("tiro"), "the town stamps the bows, not the other");
		CivicData.Confiscation c = new CivicData.Confiscation(1, "lot/1/0", 1, 2, "Via di prova 1", "", "", "", DAY - 9, false, false, -1).affidato(Sala.USO, "x", DAY);
		assertEquals(CivicData.Phase.CONFISCATED, CivicData.Phase.of(c, DAY));
		assertEquals(CivicData.Phase.WORKS, CivicData.Phase.of(c, DAY + 1));
		assertEquals(CivicData.Phase.OPEN, CivicData.Phase.of(c, DAY + 2));
	}

	private static JsonObject lang(String which) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/features/armi/main/lang/" + which + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	/** Every question has its three answers and what comes of each, every step its first word, in three languages. */
	@Test
	void theWords() throws IOException {
		for (String l : List.of("it_it", "en_us", "scn_it")) {
			JsonObject words = lang(l);
			for (String q : List.of("cancello", "regole.0", "regole.1", "regole.2", "stanza", "comune", "sera")) {
				for (String end : List.of("testo", "r.0", "r.1", "r.2", "no.0", "no.1", "si")) {
					assertTrue(words.has(Elio.T + q + "." + end), l + " " + q + "." + end);
				}
			}
			for (Passo p : Passo.values()) {
				if (p != Passo.NIENTE) {
					assertTrue(words.has(Elio.T + "dice." + p.id()) && words.has(Elio.T + "opzione." + p.id()), l + " " + p);
				}
			}
			for (String sms : List.of("cancello", "stanza", "assegnata", "sgombero", "lezione", "sera", "dopo.0", "dopo.1", "dopo.2", "coppa")) {
				assertTrue(words.has(Elio.T + "sms." + sms), l + " " + sms);
			}
			for (String end : List.of("via.busto_gesso", "via.poltrona_leopardo", "via.scatolone_ritratti", "via.tigre_ceramica", "restano", "vuota", "chiusa", "prima", "uno", "mani", "come", "linea", "qualcuno", "colpo", "bordo", "fuori", "totale", "giudizio.0", "giudizio.3")) {
				assertTrue(words.has(Sala.T + end), l + " " + end);
			}
		}
	}

	/** Where an arrow meets the straw so far away, shot from the eyes of somebody so many degrees upwards, with the string drawn all the way: how high over the floor; below zero when it has fallen before. */
	private static double alto(double far, double up, int held) {
		double v = Arco.spinta(held), y = 1.56, x = 0, vx = v * Math.cos(Math.toRadians(up)), vy = v * Math.sin(Math.toRadians(up));
		while (x < far) {
			double step = Math.min(1, (far - x) / vx);
			x += vx * step;
			y += vy * step;
			vy -= Arco.CADE;
			if (y < 0) {
				return -1;
			}
		}
		return y;
	}

	/** From any line one can hit the middle; whoever hardly draws the string sees it fall; the rings are worth less the farther out. */
	@Test
	void theBow() {
		assertEquals(0, Arco.spinta(2));
		for (int k = 5; k < 60; k++) {
			assertTrue(Arco.spinta(k) >= Arco.spinta(k - 1) && Arco.spinta(k) <= Arco.FORTE && Arco.trema(k + 40) >= Arco.trema(k));
		}
		for (double far = 3.5; far <= 8; far += 0.5) {
			double best = Double.MAX_VALUE, angle = 0;
			for (double up = -20; up < 30; up += 0.25) {
				double off = Math.abs(alto(far, up, Arco.TESO) - Arco.CENTRO);
				if (off < best) {
					best = off;
					angle = up;
				}
			}
			assertEquals(10, Arco.punti(0, best), "from " + far);
			assertTrue(Math.abs(angle) < 12, "from " + far + " one aims " + angle + " degrees up");
		}
		assertTrue(alto(6, 0, 4) < alto(6, 0, Arco.TESO) - 0.35, "hardly drawn it falls sooner");
		int before = 11;
		for (double r = 0; r < 0.6; r += 0.01) {
			int points = Arco.punti(r, 0);
			assertTrue(points <= before && Arco.punti(0, -r) == points);
			before = points;
		}
		assertEquals(0, Arco.punti(0.4, 0.1));
	}

	/** The ground floors the town could give: most of them are good for it, and in those there is a line in front of every target, room for what was left behind, and a place for everybody off the lanes. */
	@Test
	void theRooms() {
		CityRepository.Loaded city = CityRepository.get() != null ? CityRepository.get() : CityRepository.at(250, 40);
		Set<String> taken = new HashSet<>();
		List<int[]> doors = new ArrayList<>();
		int good = 0;
		for (int x = -700; x <= 2_300; x += 330) {
			for (int z = -900; z <= 400; z += 330) {
				ConfiscationPlanner.Pick pick = ConfiscationPlanner.pick(city.data(), city.index(), x, z, taken);
				if (pick == null || !taken.add(pick.key())) {
					continue;
				}
				doors.add(new int[] {pick.doorX(), pick.doorZ()});
				Restituiti.Piano plan = Restituiti.plan(city.data(), city.index(), Restituiti.of(city.data(), city.index(), pick.doorX(), pick.doorZ(), Trade.RAGAZZI));
				if (!Sala.buona(plan)) {
					continue;
				}
				good++;
				Sala.Stanza s = Sala.legge(plan);
				Set<BlockPos> straw = new HashSet<>();
				for (Corsia c : s.corsie()) {
					straw.add(c.passo(0, 0));
					assertTrue(c.linea() >= 3 && c.linea() <= 7, pick.label() + ": " + c);
					BlockPos behind = c.passo(c.linea() + 1, 0), before = c.passo(c.linea() - 2, 0);
					assertSame(c, s.dietro(behind.getX() + 0.5, c.y(), behind.getZ() + 0.5));
					assertNull(s.dietro(before.getX() + 0.5, c.y(), before.getZ() + 0.5));
					double[] at = c.da(behind.getX() + 0.5, behind.getZ() + 0.5);
					assertTrue(Math.abs(at[0] - c.linea() - 1) < 1e-9 && Math.abs(at[1]) < 1e-9);
				}
				List<BlockPos> things = Sala.posti(s);
				assertTrue(things.size() >= 2 && new HashSet<>(things).size() == things.size() && things.stream().noneMatch(straw::contains), pick.label() + ": " + things);
				assertTrue(s.gente().posts().stream().noneMatch(p -> s.corsie().stream().anyMatch(c -> Math.abs(c.da(p.x() + 0.5, p.z() + 0.5)[1]) < 0.5 && c.da(p.x() + 0.5, p.z() + 0.5)[0] > 0 && c.da(p.x() + 0.5, p.z() + 0.5)[0] < c.linea())), pick.label() + ": who teaches stands before the straw");
			}
		}
		System.out.println("sale buone: " + good + " di " + doors.size());
		assertTrue(good * 10 >= doors.size() * 4, good + " of " + doors.size());
		int[] found = Elio.scelta(city, doors);
		assertNotNull(found);
		int[] out = Elio.fuori(found);
		assertNotNull(out);
		assertFalse(CityTerrain.built(city.data(), city.index(), out[0], out[1]), "he waits outside");
	}

	/** Who leans on the gate does so outside, on the pavement, and so do the boys. */
	@Test
	void theGate() {
		Telaio t = Sezione.telaio();
		assertNotNull(t);
		List<int[]> all = new ArrayList<>(List.of(Elio.BIMBI));
		all.add(Elio.CANCELLO);
		Set<String> feet = new HashSet<>();
		int level = CityTerrain.standY(t.x(Elio.CANCELLO[0], Elio.CANCELLO[1]), t.z(Elio.CANCELLO[0], Elio.CANCELLO[1]));
		for (int[] at : all) {
			int x = t.x(at[0], at[1]), z = t.z(at[0], at[1]);
			CityRepository.Loaded l = CityRepository.at(x, z);
			assertTrue(at[1] < 0, "outside");
			assertTrue(feet.add(x + "," + z));
			assertFalse(CityTerrain.built(l.data(), l.index(), x, z));
			assertTrue(Math.abs(CityTerrain.standY(x, z) - level) <= 1, at[0] + "," + at[1] + " at " + CityTerrain.standY(x, z) + ", he at " + level);
		}
	}

	/** The cup is for who has picked up most arrows, never for who has most points. */
	@Test
	void theCup() {
		for (long seed = 0; seed < 200; seed++) {
			List<Ragazzo> all = PaginaRiscatto.torneo(seed);
			assertEquals(6, all.stream().map(Ragazzo::nome).distinct().count());
			assertNotEquals(all.getFirst(), PaginaRiscatto.vince(all));
			assertTrue(all.stream().allMatch(r -> r.punti() > 0 && r.punti() <= 30));
		}
	}

	@Test
	void thePages() throws IOException {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("cancello", PaginaRiscatto.domanda(fino(Passo.CANCELLO), -1));
		pages.put("cancello_no", PaginaRiscatto.domanda(fino(Passo.CANCELLO), 0));
		pages.put("regole", PaginaRiscatto.domanda(fino(Passo.REGOLE), -1));
		pages.put("stanza", PaginaRiscatto.domanda(fino(Passo.STANZA), -1));
		pages.put("comune", PaginaRiscatto.domanda(fino(Passo.COMUNE), 1));
		pages.put("sera", PaginaRiscatto.domanda(fino(Passo.SERA), -1));
		pages.put("coppa", PaginaRiscatto.coppa(fino(Passo.COPPA), 7));
		pages.values().forEach(p -> assertTrue(p.id().length() <= 32));
		PagineScritte.scrive("riscatto", pages);
	}
}
