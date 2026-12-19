package it.trapanimafia.personaggi.giornale;

import it.trapanimafia.personaggi.capi.Capo;
import it.trapanimafia.phone.NewsDesk;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The photographs of the Gazzetta: they are all there, of the right size, and they go with headlines that exist. */
class FotoTest {
	private static final Path PICTURES = Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/textures/gui/gazzetta");
	private static final String NEWS = "trapani_mafia.news.";

	@Test
	void everyPhotographIsThere() throws IOException {
		Set<String> there = new TreeSet<>();
		try (var files = Files.list(PICTURES)) {
			for (Path p : files.toList()) {
				BufferedImage image = ImageIO.read(p.toFile());
				assertEquals(160, image.getWidth(), p.toString());
				assertEquals(90, image.getHeight(), p.toString());
				there.add(p.getFileName().toString().replace(".png", ""));
			}
		}
		assertEquals(Foto.all(), there);
	}

	@Test
	void aHeadlineHasItsOwn() {
		assertEquals("gerlando", Foto.of(NEWS + "15", false));
		assertEquals("cannolo", Foto.of(NEWS + "16", true));
		assertEquals("sciopero", Foto.of(NEWS + "special.sciopero", false));
		assertNull(Foto.of(NEWS + "special.memoria", false), "the day of the memory has no staged photograph");
		assertNull(Foto.of(NEWS + "special.memoria_domani", false));
		for (Capo who : Capo.values()) {
			assertTrue(Foto.all().contains(Foto.of(who)));
		}
		int with = 0;
		for (int n = 1; n <= NewsDesk.HEADLINES; n++) {
			String photo = Foto.of(NEWS + n, true);
			assertTrue(photo == null || !Set.of("gerlando", "saro", "ninni", "concetta").contains(photo), "no bosses at school");
			with += Foto.of(NEWS + n, false) == null ? 0 : 1;
		}
		assertTrue(with >= 15, with + " of the ordinary headlines");
	}

	@Test
	void thePhotographIsNotReadAsWords() {
		assertEquals("trapani_mafia.news.province.ally|a|b", NewsDesk.words("trapani_mafia.news.province.ally|a|b#saro"));
		assertEquals("saro", NewsDesk.photo("trapani_mafia.news.province.ally|a|b#saro"));
		assertNull(NewsDesk.photo("trapani_mafia.news.1"));
		assertNull(NewsDesk.photo("trapani_mafia.news.1#../../x"), "only names of pictures");
		NewsDesk.photographer(h -> Foto.of(h, false));
		long photos = 0;
		for (long day = 0; day < 28; day++) {
			assertEquals(NewsDesk.headlines(day, 5), NewsDesk.printed(day, 5).stream().map(NewsDesk::words).toList());
			photos += NewsDesk.printed(day, 5).stream().anyMatch(h -> NewsDesk.photo(h) != null) ? 1 : 0;
		}
		assertNotNull(NewsDesk.printed(1, 5));
		assertTrue(photos >= 27, "a front page without a photograph on " + (28 - photos) + " days of 28");
	}
}
