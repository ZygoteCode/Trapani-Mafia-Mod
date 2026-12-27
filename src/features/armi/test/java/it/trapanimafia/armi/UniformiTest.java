package it.trapanimafia.armi;

import it.trapanimafia.core.TrapaniConfig.Weapons;
import it.trapanimafia.residents.model.Abito;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The holster of who keeps order (phase 29 [AR-37]): a part of the clothes, shut; and nobody who lives in the province ever aims at anybody. */
class UniformiTest {
	private static final Path STRATI = Path.of("src/features/residents/client/resources/assets/trapani_mafia/textures/entity/cittadino/strati");
	/** Where it is painted on the sheet of the body (tools/sarto.py). */
	private static final int U = 64, V = 40, LARGO = 10, ALTO = 9;

	private static boolean dipinta(String layer) throws IOException {
		BufferedImage img = ImageIO.read(STRATI.resolve(layer + ".png").toFile());
		for (int y = V; y < V + ALTO; y++) {
			for (int x = U; x < U + LARGO; x++) {
				if (img.getRGB(x, y) >>> 24 != 0) {
					return true;
				}
			}
		}
		return false;
	}

	/** Those who have one have it painted, and nobody else has a stroke of it: not the municipal police, not the foresters, not the soldiers in the streets. */
	@Test
	void whoHasOne() throws IOException {
		Set<Abito> have = EnumSet.noneOf(Abito.class);
		for (Abito a : Abito.values()) {
			boolean painted = false;
			for (String layer : a.layers()) {
				painted |= dipinta(layer);
			}
			assertEquals(Fondina.ha(a), painted, a + ": the part and the picture of it go together");
			if (Fondina.ha(a)) {
				have.add(a);
			}
		}
		assertTrue(have.containsAll(Set.of(Abito.POLIZIA, Abito.CARABINIERI, Abito.FINANZA)), "" + have);
		assertFalse(have.contains(Abito.VIGILE) || have.contains(Abito.FORESTALE) || have.contains(Abito.GUARDIA_VENATORIA) || have.contains(Abito.MIMETICA) || have.contains(Abito.CIVILE), "" + have);
	}

	/** Its switch, and that of the whole module. */
	@Test
	void itsSwitch() {
		Weapons w = new Weapons();
		w.enabled = true;
		w.holsters = true;
		assertTrue(Parte.FODERI.acceso(w, false));
		assertFalse(Parte.FODERI.acceso(w, true), "not in a class");
		w.holsters = false;
		assertFalse(Parte.FODERI.acceso(w, false));
		w.holsters = true;
		w.enabled = false;
		assertFalse(Parte.FODERI.acceso(w, false));
	}

	/**
	 * Who lives in the province aims at sheets of paper, at clays, and with a toy full of paint on the training ground, and nowhere else: nothing makes an officer lift anything. The shot belongs to who plays: the code that lets one go takes a player and nobody else.
	 */
	@Test
	void nobodyEverAims() throws IOException {
		Set<String> aim = new TreeSet<>(), shoot = new TreeSet<>();
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			for (Path p : all.filter(q -> q.toString().endsWith(".java") && !q.toString().replace('\\', '/').contains("/test/")).toList()) {
				String text = Files.readString(p, StandardCharsets.UTF_8);
				if (text.contains("Gesto.MIRA")) {
					aim.add(p.getFileName().toString());
				}
				if (text.contains("Sparo.lascia(")) {
					shoot.add(p.getFileName().toString());
				}
			}
		}
		assertEquals(Set.of("LineaDiTiro.java", "Sezione.java", "Ventobasso.java", "AllaVernice.java"), aim, "at paper, at clays, and with the toy of the exercise");
		String shot = Files.readString(Path.of("src/features/armi/main/java/it/trapanimafia/armi/Sparo.java"), StandardCharsets.UTF_8);
		assertTrue(shot.contains("static void lascia(ServerPlayer p"), "a shot is of who plays");
		assertFalse(shot.contains("CittadinoEntity"), "and of nobody who lives here");
		assertEquals(Set.of("ArmiFeature.java"), shoot, "only what comes from the button of a player");
		for (String key : List.of("chiedi", "0", "1", "2", "3", "4")) {
			assertTrue(Files.readString(Path.of("src/features/armi/main/lang/it_it.json"), StandardCharsets.UTF_8).contains("\"" + Fondina.K + key + "\""), key);
		}
		assertEquals(5, Fondina.RISPOSTE);
	}
}
