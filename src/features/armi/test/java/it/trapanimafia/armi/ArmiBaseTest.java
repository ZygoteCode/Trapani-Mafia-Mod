package it.trapanimafia.armi;

import com.google.gson.Gson;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.armi.Bersaglio.Esito;
import it.trapanimafia.armi.Catalogo.Arma;
import it.trapanimafia.armi.Catalogo.Dove;
import it.trapanimafia.armi.Catalogo.Famiglia;
import it.trapanimafia.armi.Parte.Livello;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniConfig.Weapons;
import net.minecraft.client.sounds.JOrbisAudioStream;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The switches, the catalogue, what may be before the mouth, the counts, the sounds (phase 29 [AR-1, AR-2, AR-3, AR-6, AR-7]). */
class ArmiBaseTest {
	@Test
	void theSwitches() {
		Weapons w = new Weapons();
		w.enabled = true;
		for (Parte p : Parte.values()) {
			assertEquals(p != Parte.PERSONE, p.acceso(w, false), p + " at first");
			assertFalse(p.acceso(w, true), p + " in a class");
			assertEquals(p, Parte.di(p.id()));
		}
		w.enabled = false;
		for (Parte p : Parte.values()) {
			assertFalse(p.acceso(w, false), p + " without the module");
		}
		// what one chooses when one makes a world, and what is read back; whether people may be hurt is touched by none of them
		for (boolean harm : new boolean[] {false, true}) {
			for (Livello l : Livello.values()) {
				w.harmToPeople = harm;
				l.scrivi(w);
				assertEquals(l, Livello.di(w));
				assertEquals(harm, w.harmToPeople);
				assertEquals(l == Livello.COMPLETE, Parte.PROTEZIONI.acceso(w, false));
				assertEquals(l != Livello.SPENTE, Parte.CACCIA.acceso(w, false));
			}
		}
		// a file written before this section
		TrapaniConfig old = new Gson().fromJson("{\"weapons\": {\"hunting\": false}}", TrapaniConfig.class);
		assertFalse(old.weapons.hunting);
		assertFalse(old.weapons.harmToPeople);
		assertEquals(100, old.weapons.soundPercent);
		assertFalse(new Weapons().harmToPeople, "never by itself");
		for (Parte p : Parte.values()) {
			assertEquals(p != Parte.PERSONE, p.daComando(true), "harm to people is never switched on by a command");
			assertTrue(p.daComando(false));
		}
	}

	@Test
	void theCatalogue() throws Exception {
		List<Arma> all = Catalogo.tutte();
		assertEquals(5, all.size());
		assertEquals(java.util.Set.of("arma_servizio", "fucile_nonno"), all.stream().filter(a -> !a.inVendita()).map(Arma::id).collect(java.util.stream.Collectors.toSet()), "that of who is on duty and that of the grandfather are not for sale");
		for (Arma a : all) {
			if (a.famiglia() == Famiglia.SERVIZIO) {
				assertTrue(a.colpi() == 0 && a.raggio() == 0 && a.danno() == 0 && a.dove().isEmpty(), "it does nothing at all");
				continue;
			}
			assertNotNull(Catalogo.scatola(a.scatola()), a.id());
			assertTrue(a.colpi() >= 1 && a.colpi() <= 5 && a.raggio() > 10 && a.raggio() <= 80 && a.pausa() >= 5 && a.ricarica() >= 30, a.id());
			assertTrue(a.rinculo() > 0 && a.rinculo() <= 5 && a.vista() > 0.2 && a.vista() < 1 && a.rosa() >= 0 && a.rosa() <= 8, a.id());
			assertEquals(a.famiglia() == Famiglia.CACCIA ? 1 : 0, a.danno(), a.id() + ": what is for paper does nothing to an animal");
			assertFalse(a.licenze().isEmpty(), "nothing without a paper");
			assertEquals(a.famiglia() == Famiglia.CACCIA ? Set.of(Dove.CACCIA, Dove.PIATTELLI) : Set.of(Dove.POLIGONO), new HashSet<>(a.dove()));
			assertEquals(Catalogo.CARICATORE, a.caricatore() ? a.colpi() : Catalogo.CARICATORE);
		}
		for (Catalogo.Scatola s : Catalogo.scatole()) {
			assertTrue(s.colpi() > 0 && s.colpi() <= 25 && s.tetto() >= 1 && s.tetto() <= 5 && s.prezzo() > 0, s.id());
		}
		assertFalse(Files.readString(Path.of("src/features/armi/main/resources/data/trapani_mafia/armi/catalogo.json")).contains("\"verificato\": true"), "the figures are of the game");
	}

	/** Words one does not find in the module: makers, models, measures, how anything is made; and none of the organisations. In small letters. */
	private static final List<String> MAI = List.of("beretta", "benelli", "franchi", "glock", "colt ", "walther", "browning", "winchester", "remington", "heckler", "kalashnikov", "calibro", "millimetri", "grammatura", "polvere da sparo", "polvere nera", "innesc", "detonat", "esplosiv", "tritolo",
			"silenziator", "canna mozza", "canne mozze", "lupara", "velocità iniziale", "joule", "balistic", "ricaricare in casa", "matricola abrasa", "clandestin", "mercato nero", "cosa nostra", "mafios");
	private static final Pattern MISURA = Pattern.compile("\\b\\d+([.,x]\\d+)? ?(mm|cal\\b|calibre|gauge|grani\\b|joule)|\\b(9x19|7[.,]62|5[.,]56)|(?<![a-z])(\\.22|\\.45)\\b", Pattern.CASE_INSENSITIVE);

	@Test
	void nothingOneCouldLearnFrom() throws Exception {
		int n = 0;
		try (Stream<Path> own = Files.walk(Path.of("src", "features", "armi", "main"))) {
			for (Path p : (Iterable<Path>) own.filter(p -> p.toString().endsWith(".json") && (p.toString().contains("lang") || p.toString().contains("data")))::iterator) {
				String text = Files.readString(p).toLowerCase(java.util.Locale.ROOT);
				for (String w : MAI) {
					assertFalse(text.contains(w), p.getFileName() + ": " + w);
				}
				var m = MISURA.matcher(p.endsWith("tavole.json") ? "" : text); // those are the corners of the drawings
				assertFalse(m.find(), () -> p.getFileName() + ": a measure");
				n++;
			}
		}
		assertTrue(n >= 4, "files looked at: " + n);
	}

	@Test
	void nobodyIsEverShotAt() {
		for (boolean people : new boolean[] {false, true}) {
			assertEquals(people ? Esito.REATO : Esito.BLOCCATO, Bersaglio.esito(Bersaglio.PERSONA, people));
			assertEquals(Esito.BLOCCATO, Bersaglio.esito(Bersaglio.DI_CASA, people), "nor anybody's dog");
			assertEquals(Esito.COLPO, Bersaglio.esito(Bersaglio.SELVAGGINA, people));
			assertEquals(Esito.COLPO, Bersaglio.esito(Bersaglio.SAGOMA, people));
			assertEquals(Esito.REATO, Bersaglio.esito(Bersaglio.PROTETTO, people));
			assertEquals(Esito.VUOTO, Bersaglio.esito(Bersaglio.NIENTE, people));
		}
		// the safety: before the mouth, beside it, behind who aims, too far
		double[] eye = {0, 1.6, 0}, look = {0, 0, 1};
		for (Arma a : Catalogo.tutte()) {
			if (!a.inVendita()) {
				continue;
			}
			double reach = a.raggio() * Sicura.OLTRE, wide = a.rosa() / 2 + Sicura.MARGINE;
			assertTrue(Sicura.davanti(eye, look, new double[] {0, 1, 10}, 0.9, reach, wide), a.id());
			assertTrue(Sicura.davanti(eye, look, new double[] {0.6, 1, a.raggio()}, 0.9, reach, wide), "at its full reach");
			assertTrue(Sicura.davanti(eye, look, new double[] {0, 1, a.raggio() * 1.4}, 0.9, reach, wide), "behind what one aims at");
			assertFalse(Sicura.davanti(eye, look, new double[] {0, 1, -4}, 0.9, reach, wide), "who stands behind");
			assertFalse(Sicura.davanti(eye, look, new double[] {8, 1, 10}, 0.9, reach, wide), "who stands well beside");
			assertFalse(Sicura.davanti(eye, look, new double[] {0, 1, reach + 5}, 0.9, reach, wide));
			// it is always wider than what comes out: nobody can be in what opens and not be seen
			for (double far = 2; far < a.raggio(); far += 3) {
				for (double deg = 0; deg <= a.rosa() / 2; deg += 0.5) {
					assertTrue(Sicura.davanti(eye, look, new double[] {Math.tan(Math.toRadians(deg)) * far, 1.6, far}, 0.3, reach, wide), a.id() + " " + far + " " + deg);
				}
			}
		}
	}

	@Test
	void theCounts() {
		Carica c = Carica.NUOVA.matricola(412_07).custodia(false).colpi(2);
		assertEquals("TP 0412-07", c.scritta());
		c = c.parte().parte();
		assertEquals(0, c.colpi());
		assertEquals(2, c.vuoti(), "the empty ones stay in the barrels until one opens them");
		assertEquals(0, c.parte().colpi(), "never less than nothing");
		assertEquals(0, c.senzaVuoti().vuoti());
		assertEquals(0, c.colpi(2).custodia(true).colpi(), "it goes in its case empty");
		assertTrue(c.caricatore(true, 5).caricatore() && c.caricatore(true, 5).colpi() == 5);
		assertEquals(c, Carica.CODEC.parse(JsonOps.INSTANCE, Carica.CODEC.encodeStart(JsonOps.INSTANCE, c).getOrThrow()).getOrThrow());
	}

	@Test
	void whoHearsIt() {
		assertEquals(0, Rumore.sente(false, false, false, 5).quale());
		assertEquals(1, Rumore.sente(true, false, false, 5).quale());
		assertEquals(2, Rumore.sente(true, false, true, 5).quale(), "with something over the ears");
		assertTrue(Rumore.sente(true, false, true, 1).forte() < Rumore.sente(true, false, false, 1).forte());
		assertEquals(2, Rumore.sente(true, false, false, 300).quale(), "in the country one hears them of a morning, muffled");
		assertNull(Rumore.sente(true, false, false, 500));
		assertNull(Rumore.sente(false, true, false, 60), "the range is under the ground");
		assertTrue(Rumore.sente(false, true, false, 10).forte() < 0.25);
		double before = 2;
		for (double far = 0; far < Rumore.LONTANO_CACCIA; far += 7) {
			Rumore.Sentito s = Rumore.sente(true, false, false, far);
			assertTrue(s.forte() >= 0 && s.forte() <= 1 && (s.quale() == 1 ? s.forte() <= before : true), "at " + far);
			before = s.quale() == 1 ? s.forte() : 2;
		}
	}

	/** Every sound of the module: short, not at the ceiling, not silent; and made here, as the register of where things come from says. */
	@Test
	void theSounds() throws Exception {
		Path folder = Path.of("src/features/armi/client/resources/assets/trapani_mafia/sounds/armi");
		String table = Files.readString(Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/sounds.json")), made = Files.readString(Path.of("tools/gen_suoni.py"));
		int n = 0;
		try (Stream<Path> all = Files.list(folder)) {
			for (Path p : (Iterable<Path>) all::iterator) {
				String name = p.getFileName().toString().replace(".ogg", "");
				float[] peak = {0};
				double[] sum = {0};
				int[] count = {0};
				float rate;
				try (InputStream in = Files.newInputStream(p); JOrbisAudioStream s = new JOrbisAudioStream(in)) {
					rate = s.getFormat().getSampleRate();
					assertEquals(1, s.getFormat().getChannels(), name + ": heard from where it is");
					while (s.readChunk(v -> {
						peak[0] = Math.max(peak[0], Math.abs(v));
						sum[0] += v * v;
						count[0]++;
					})) {
					}
				}
				double seconds = count[0] / rate;
				assertTrue(seconds > 0.1 && seconds < 3.1, name + ": " + seconds + " s");
				assertTrue(peak[0] > 0.3 && peak[0] < 0.995, name + ": " + peak[0]);
				assertTrue(Math.sqrt(sum[0] / count[0]) > 0.004, name + " is nearly silent");
				assertTrue(table.contains("trapani_mafia:armi/" + name + "\""), name + " is in no event");
				assertTrue(made.contains("def " + name + "("), name + " was not made here");
				n++;
			}
		}
		assertEquals(49, n);
	}
}
