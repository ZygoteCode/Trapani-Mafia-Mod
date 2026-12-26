package it.trapanimafia.forze;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.forze.Corso.Genere;
import it.trapanimafia.forze.Corso.Ramo;
import it.trapanimafia.forze.Corso.Tappa;
import it.trapanimafia.forze.PaginaCorso.Perche;
import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.forze.Quesiti.Serie;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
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

/** The two courses: eight steps each, a step a day, sheets, the sea (phase 28 [FA-49]). */
class CarrieraVoloTest {
	private static JsonObject it() throws Exception {
		return JsonParser.parseString(Files.readString(Path.of("src/features/forze/main/lang/it_it.json"))).getAsJsonObject();
	}

	/** Eight steps; one a day; who fails stays where they are; what the course is for comes only after the last one. */
	@Test
	void theSteps() {
		for (Ramo r : Ramo.values()) {
			assertEquals(8, Corso.tappe(r).size());
			assertEquals(8, Corso.tappe(r).stream().map(Tappa::id).distinct().count());
			assertEquals(Genere.PORTE, Corso.tappe(r).getLast().genere(), "one ends at the controls");
			Corso c = Corso.NIENTE;
			long day = 100;
			assertTrue(c.puo(day));
			Corso bad = c.provata(r, day, 0);
			assertEquals(0, bad.fatte(r));
			assertFalse(bad.puo(day) || !bad.puo(day + 1), "not twice in a day, even when it went badly");
			for (int k = 0; k < 8; k++) {
				assertFalse(c.finito(r));
				assertNotNull(c.ora(r));
				c = c.provata(r, day++, 1 + k % 2);
				assertEquals(k + 1, c.fatte(r));
				assertEquals(0, c.fatte(r == Ramo.VOLO ? Ramo.MARE : Ramo.VOLO), "the other course goes its own way");
			}
			assertTrue(c.finito(r));
			assertNull(c.ora(r));
			assertEquals(8, c.provata(r, day, 2).fatte(r));
		}
	}

	private static void parole(JsonObject it, Component c) {
		if (c.getContents() instanceof TranslatableContents t) {
			assertTrue(it.has(t.getKey()), t.getKey());
		}
	}

	/** Every sheet has one right answer, words for all it says, and is not the same twice in a sitting. */
	@Test
	void theSheets() throws Exception {
		JsonObject it = it();
		for (Serie s : List.of(Serie.CIELO, Serie.STRUMENTI, Serie.VENTI, Serie.NODI, Serie.CARTA, Serie.GUARDIA)) {
			assertTrue(it.has("trapani_mafia.forze.concorsi.serie." + s.id()));
			int[] where = new int[3];
			for (long seed = 0; seed < 120; seed++) {
				Set<String> seen = new HashSet<>();
				for (int n = 0; n < s.quante; n++) {
					Quesiti.Domanda q = Quesiti.di(s, seed, n);
					int right = 0;
					for (int k = 0; k < q.vale().length; k++) {
						right += q.vale()[k] > 0 ? 1 : 0;
						where[k] += q.vale()[k] > 0 ? 1 : 0;
					}
					assertEquals(1, right, s + " " + seed);
					assertEquals(q.risposte().size(), q.vale().length);
					assertEquals(3, q.risposte().stream().map(Object::toString).distinct().count(), s + " " + seed + ": two answers are the same");
					assertTrue(seen.add(q.testo().toString() + (q.disegno() == null ? "" : q.disegno().testo())), s + ": twice the same");
					assertTrue(s == Serie.CIELO || q.disegno() != null);
					q.testo().forEach(c -> parole(it, c));
					q.risposte().forEach(c -> parole(it, c));
				}
			}
			assertTrue(where[0] > 0 && where[1] > 0 && where[2] > 0 || s == Serie.STRUMENTI, s + ": the right one is always in the same place");
		}
		for (Ramo r : Ramo.values()) {
			for (Tappa t : Corso.tappe(r)) {
				assertTrue(it.has(PaginaCorso.K + r.id() + "." + t.id()) && it.has(PaginaCorso.K + r.id() + "." + t.id() + ".testo"), r + " " + t.id());
			}
		}
	}

	/** The buoys are in the water, one can go from each to the next without touching land, there is room between them; the mooring is in the water and the bosun is not. */
	@Test
	void theHarbour() {
		var land = CityRepository.get().data().landMask();
		assertFalse(land.isLand((int) Math.floor(Porte.ORMEGGIO[0]), (int) Math.floor(Porte.ORMEGGIO[1])));
		assertTrue(land.isLand(Corsi.NOSTROMO[0], Corsi.NOSTROMO[1]) && land.isLand(Corsi.NOSTROMO[0], Corsi.NOSTROMO[1] - 2));
		assertTrue(Math.hypot(Porte.ORMEGGIO[0] - Corsi.NOSTROMO[0], Porte.ORMEGGIO[1] - Corsi.NOSTROMO[1]) < 9, "one gets in from where the bosun is");
		for (String id : new String[] {"uscita", "ritorno"}) {
			Percorso c = Porte.di(id);
			double[] last = {Porte.ORMEGGIO[0], Porte.ORMEGGIO[1]};
			double long_ = 0;
			for (Porta p : c.porte()) {
				double a = Math.toRadians(p.yaw()), rx = -Math.cos(a), rz = -Math.sin(a);
				for (int s = -1; s <= 1; s += 2) {
					double bx = p.x() + rx * p.raggio() * s, bz = p.z() + rz * p.raggio() * s;
					assertFalse(land.isLand((int) Math.floor(bx), (int) Math.floor(bz)), id + ": a buoy on land at " + bx + "," + bz);
				}
				double dx = p.x() - last[0], dz = p.z() - last[1], len = Math.hypot(dx, dz);
				for (double t = 0; t <= len; t += 1) {
					for (int s = -1; s <= 1; s++) {
						double x = last[0] + dx * t / len - dz / len * 2.4 * s, z = last[1] + dz * t / len + dx / len * 2.4 * s;
						assertFalse(land.isLand((int) Math.floor(x), (int) Math.floor(z)), id + ": land on the way at " + (int) x + "," + (int) z);
					}
				}
				for (var road : CityRepository.get().data().roads()) { // and clear of the jetties, that are not land
					if (road.kind() != it.trapanimafia.world.city.CityEnums.RoadKind.PIER) {
						continue;
					}
					for (int i = 1; i < road.line().size(); i++) {
						double ax = road.line().x(i - 1) / 10.0, az = road.line().z(i - 1) / 10.0, bx = road.line().x(i) / 10.0, bz = road.line().z(i) / 10.0, long1 = Math.hypot(bx - ax, bz - az);
						for (double k = 0; k <= long1; k += 0.5) {
							double x = ax + (bx - ax) * k / long1, z = az + (bz - az) * k / long1, t = Math.clamp(((x - last[0]) * dx + (z - last[1]) * dz) / (len * len), 0, 1);
							assertTrue(Math.hypot(last[0] + dx * t - x, last[1] + dz * t - z) > road.widthDm() / 20.0 + 2, id + ": a jetty on the way at " + (int) x + "," + (int) z);
						}
					}
				}
				long_ += len;
				last = new double[] {p.x(), p.z()};
			}
			assertTrue(long_ / 7.6 * 20 < c.tempo() * 0.75, id + ": " + long_ + " blocks in " + c.tempo() + " ticks");
		}
		double swim = 0;
		for (int k = 0; k < Nuoto.BOE.length; k++) {
			int[] b = Nuoto.BOE[k];
			for (int dx = -2; dx <= 2; dx++) {
				assertFalse(land.isLand(b[0] + dx, b[1]), "a buoy on land: " + b[0] + "," + b[1]);
			}
			swim += k == 0 ? 0 : Math.hypot(b[0] - Nuoto.BOE[k - 1][0], b[1] - Nuoto.BOE[k - 1][1]);
		}
		assertTrue(land.isLand(Nuoto.SPIAGGIA[0], Nuoto.SPIAGGIA[1]));
		assertTrue(swim > 60 && swim / 2.2 * 20 < Nuoto.BASTA && swim / 5.6 * 20 < Nuoto.BENE, swim + " blocks");
	}

	@Test
	void theirSheets() throws Exception {
		Map<String, Pagina> pages = new LinkedHashMap<>();
		pages.put("volo", PaginaCorso.pagina(Ramo.VOLO, new Corso(4, 0, 10), Perche.SI, 1));
		pages.put("mare", PaginaCorso.pagina(Ramo.MARE, new Corso(0, 6, 10), Perche.DOMANI, 1));
		pages.put("finito", PaginaCorso.pagina(Ramo.VOLO, new Corso(8, 0, 10), Perche.SI, 1));
		int n = 0;
		for (Serie s : List.of(Serie.STRUMENTI, Serie.VENTI, Serie.NODI, Serie.CARTA, Serie.GUARDIA)) {
			for (int k = 0; k < (s == Serie.STRUMENTI ? 4 : s == Serie.CARTA ? 2 : 1); k++) {
				pages.put("foglio" + n++, PaginaConcorsi.quesito(s, Quesiti.di(s, 5 + k, k), k));
			}
		}
		assertTrue(pages.get("volo").voci().stream().anyMatch(v -> "corso:volo:prova".equals(v.azione())));
		assertTrue(pages.get("mare").voci().stream().noneMatch(v -> String.valueOf(v.azione()).startsWith("corso:")));
		assertTrue(pages.get("finito").voci().stream().anyMatch(v -> "corso:volo:turno".equals(v.azione())));
		PagineScritte.scrive("corsi", pages);
	}
}
