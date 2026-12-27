package it.trapanimafia.residents.model;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The looks of the citizens (NC-32): everybody has their own, the layers are all there, one dresses for what one does. */
class AspettoTest {
	private static final Path LAYERS = Path.of("src/features/residents/client/resources/assets/trapani_mafia/textures/entity/cittadino/strati");
	private static Map<String, int[]> read;

	private static Census census() {
		return CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
	}

	private static Map<String, int[]> layers() throws IOException {
		if (read == null) {
			read = new HashMap<>();
			try (var files = Files.list(LAYERS)) {
				for (Path p : files.toList()) {
					BufferedImage image = ImageIO.read(p.toFile());
					assertEquals(Tinta.WIDTH, image.getWidth(), p.toString());
					assertEquals(Tinta.HEIGHT, image.getHeight(), p.toString());
					read.put(p.getFileName().toString().replace(".png", ""), image.getRGB(0, 0, Tinta.WIDTH, Tinta.HEIGHT, null, 0, Tinta.WIDTH));
				}
			}
		}
		return read;
	}

	private static int[] picture(Aspetto look) throws IOException {
		int[] canvas = new int[Tinta.WIDTH * Tinta.HEIGHT];
		for (Aspetto.Strato layer : look.layers()) {
			assertTrue(layers().containsKey(layer.name()), "the layer " + layer.name());
			Tinta.over(canvas, layers().get(layer.name()), look, layer);
		}
		return canvas;
	}

	@Test
	void nobodyLooksLikeAnother() throws IOException {
		Set<Integer> pictures = new HashSet<>();
		Map<Parte, Integer> parts = new TreeMap<>();
		Map<String, Integer> faces = new TreeMap<>();
		List<Resident> all = census().residents().stream().toList();
		for (Resident r : all) {
			Aspetto look = Aspetto.of(Vestire.look(r, Abito.CIVILE, 12));
			int[] canvas = picture(look);
			assertTrue(pictures.add(java.util.Arrays.hashCode(canvas) * 31 + look.parts().hashCode()), r.displayName() + " has somebody's face and clothes");
			look.parts().forEach(p -> parts.merge(p, 1, Integer::sum));
			faces.merge(look.layers().get(1).name(), 1, Integer::sum);
			// no hole in the body: every pixel of the skin under the clothes is there
			for (int y = 8; y < 16; y++) {
				for (int x = 0; x < 32; x++) {
					assertEquals(255, canvas[y * Tinta.WIDTH + x] >>> 24, "the head of " + r.displayName());
				}
			}
		}
		System.out.println(all.size() + " looks, all different; faces " + faces + "; parts " + parts);
		assertEquals(20, faces.size(), "every face is somebody's");
		assertEquals(Parte.values().length - 3, parts.size(), "every part is somebody's: " + parts);
		assertFalse(parts.containsKey(Parte.FONDINA), "a holster comes with a uniform and with nothing else");
		Set<Parte> winter = new HashSet<>();
		all.forEach(r -> winter.addAll(Aspetto.of(Vestire.look(r, Abito.CIVILE, 26)).parts()));
		assertTrue(winter.containsAll(Set.of(Parte.SCIARPA, Parte.CAPPUCCIO)), "the scarf and the hood come out in winter");
	}

	@Test
	void oneIsAlwaysOneself() {
		for (Resident r : census().residents().stream().limit(300).toList()) {
			Aspetto summer = Aspetto.of(Vestire.look(r, Abito.CIVILE, 14)), winter = Aspetto.of(Vestire.look(r, Abito.CIVILE, 26)), work = Aspetto.of(Vestire.look(r, Abito.BARISTA, 14));
			assertEquals(summer, Aspetto.of(Vestire.look(r, Abito.CIVILE, 14)));
			for (Aspetto other : List.of(winter, work)) {
				assertEquals(summer.skin(), other.skin());
				assertEquals(summer.hair(), other.hair());
				assertEquals(summer.eyes(), other.eyes());
				assertEquals(summer.breadth(), other.breadth());
				// the face, the beard and the hair are the first layers
				assertEquals(summer.layers().get(1), other.layers().get(1));
				assertEquals(summer.parts().contains(Parte.NASO_LUNGO), other.parts().contains(Parte.NASO_LUNGO));
			}
			assertFalse(summer.layers().stream().anyMatch(l -> l.name().startsWith("giacca_")), "no jacket in August");
			assertTrue(work.layers().stream().anyMatch(l -> l.name().equals("divisa_barista")));
			assertFalse(work.layers().stream().anyMatch(l -> l.name().startsWith("sopra_")), "the shirt of the bar is the only one");
		}
	}

	@Test
	void oneDressesForWhatOneDoes() throws IOException {
		assertEquals(Abito.POLIZIA, Vestire.per(Profession.POLIZIOTTO, Activity.WORK, false, 40, 1));
		assertEquals(Abito.CIVILE, Vestire.per(Profession.POLIZIOTTO, Activity.PASSEGGIATA, false, 40, 1), "off duty in their own clothes");
		assertEquals(Abito.PRETE, Vestire.per(Profession.PRETE, Activity.PASSEGGIATA, false, 60, 1));
		assertEquals(Abito.MARE_DONNA, Vestire.per(Profession.COMMERCIANTE, Activity.MARE, true, 40, 1));
		assertEquals(Abito.MARE_BIMBI, Vestire.per(Profession.STUDENTE, Activity.MARE, true, 9, 1));
		assertEquals(Abito.SCOLARO, Vestire.per(Profession.STUDENTE, Activity.SCHOOL, true, 8, 1));
		assertEquals(Abito.CIVILE, Vestire.per(Profession.STUDENTE, Activity.SCHOOL, true, 16, 1));
		// every dress has its layers, for everybody who may wear it
		for (Abito dress : Abito.values()) {
			for (int k = 0; k < 24; k++) {
				Aspetto look = Aspetto.of(Aspetto.number(k % 2 == 0, 8 + k * 3, k * 7919, dress, k % 3 * 120, k));
				int[] canvas = picture(look);
				assertNotEquals(0, canvas[24 * Tinta.WIDTH + 24] >>> 24, "a body under " + dress);
				assertTrue(look.parts().containsAll(dress.parts()), "the parts of " + dress);
			}
		}
	}

	@Test
	void theBodyHasEveryPart() throws IOException {
		String mesh = Files.readString(Path.of("src/features/residents/client/java/it/trapanimafia/residents/client/CittadinoMesh.java"));
		for (Parte p : Parte.values()) {
			for (String bone : p.bones()) {
				assertTrue(mesh.contains("\"" + bone + "\""), "the bone " + bone);
			}
		}
		assertTrue(mesh.contains("LayerDefinition.create(mesh, " + Tinta.WIDTH + ", " + Tinta.HEIGHT + ")"), "the sheet of the body is that of the layers");
	}

	@Test
	void theHandsPassGentlyFromOneThingToAnother() {
		Gesti hands = new Gesti();
		int number = Gesti.keep(0, Gesto.LEGGE);
		hands.take(number, 100);
		assertEquals(Gesto.LEGGE, hands.habit());
		assertEquals(0, hands.passage(100));
		assertEquals(1, hands.passage(120));
		number = Gesti.once(number, Gesto.SALUTA);
		hands.take(number, 200);
		assertEquals(Gesto.LEGGE, hands.habit(), "the newspaper stays there");
		assertEquals(Gesto.SALUTA, hands.act(210));
		assertEquals(1, hands.weight(215));
		assertEquals(0, hands.weight(200 + Gesto.SALUTA.ticks()));
		// the same greeting again is another greeting
		int again = Gesti.once(number, Gesto.SALUTA);
		assertNotEquals(number, again);
		hands.take(again, 300);
		assertEquals(Gesto.SALUTA, hands.act(301));
		// what was done before the body was there is over
		Gesti late = new Gesti();
		late.take(again, 0);
		assertEquals(null, late.act(1));
		assertEquals(1, late.passage(1));
		// busy hands do not talk, free ones do
		hands.speak(400, 500);
		assertEquals(0, hands.talk(450));
		hands.take(Gesti.keep(again, Gesto.MANI_DIETRO), 420);
		assertEquals(1, hands.talk(450));
		assertEquals(0, hands.talk(500));
	}

	/** The hair goes with the skin: nobody with a dark skin is born with fair hair, and among the fair ones many are. */
	@Test
	void theHairGoesWithTheSkin() {
		int[] fair = new int[4];
		for (int shades = 0; shades < 4; shades++) {
			for (int who = 0; who < 4_000; who++) {
				Aspetto a = Aspetto.of(Aspetto.withSkin(Aspetto.number(who % 2 == 0, 20 + who % 10, who * 7_919, Abito.CIVILE, 120, 0), shades));
				int light = (a.hair() >> 16 & 255) + (a.hair() >> 8 & 255) + (a.hair() & 255);
				fair[shades] += light > 330 ? 1 : 0;
				if (shades == 1 || shades == 2) {
					assertTrue(light < 230, "a dark skin and light hair: " + Integer.toHexString(a.skin()) + " " + Integer.toHexString(a.hair()));
				}
			}
		}
		assertTrue(fair[3] > fair[0] * 2, "the fair ones: " + fair[3] + " of 4000, those of here " + fair[0]);
	}

	/** There are more dresses than six bits can count (phase 27): each comes back as it was, with the same person in it. */
	@Test
	void everyDressComesBack() {
		assertTrue(Abito.values().length > 64);
		Resident r = census().residents().stream().findFirst().orElseThrow();
		Aspetto plain = Aspetto.of(Vestire.look(r, Abito.CIVILE, 14));
		for (Abito a : Abito.values()) {
			Aspetto look = Aspetto.of(Aspetto.withSkin(Aspetto.number(false, 40, 12_345, a, 14, 3), 2));
			for (String layer : a.layers()) {
				assertTrue(look.layers().stream().anyMatch(l -> l.name().equals(layer)), a + ": " + layer);
			}
			assertEquals(plain.eyes(), Aspetto.of(Vestire.look(r, a, 14)).eyes(), a.name());
		}
	}
}
