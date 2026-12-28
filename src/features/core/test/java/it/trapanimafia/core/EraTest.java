package it.trapanimafia.core;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.CRC32;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The change of era (phase 32-bis [NC2-29]): the copy is made once and whole, whenever the computer goes off, and nobody moves the ground without saying so. */
class EraTest {
	private static final Path ROOT = Path.of(System.getProperty("user.dir")), GROUND = ROOT.resolve(Path.of("src", "features", "world", "main", "resources", "data", "trapani_mafia")),
			SIGNS = ROOT.resolve(Path.of("src", "features", "core", "main", "resources", "sessione", "terreno.txt"));

	private static Map<String, Path> world(Path dir) throws IOException {
		Map<String, Path> from = new LinkedHashMap<>();
		from.put("giocatori", Files.createDirectories(dir.resolve("players/data")));
		from.put("progressi", dir.resolve("players/advancements")); // a world that has none
		from.put("mondo", Files.createDirectories(dir.resolve("data/minecraft")).getParent());
		for (int k = 0; k < 6; k++) {
			Files.writeString(from.get("giocatori").resolve("giocatore" + k + ".dat"), "casa, soldi, amici " + k);
		}
		Files.writeString(from.get("mondo").resolve("minecraft/chunks.dat"), "il mondo");
		return from;
	}

	private static long files(Path dir) throws IOException {
		try (Stream<Path> all = Files.walk(dir)) {
			return all.filter(Files::isRegularFile).count();
		}
	}

	@Test
	void theCopyIsWholeWheneverTheLightGoes(@TempDir Path dir) throws IOException {
		Map<String, Path> from = world(dir.resolve("mondo"));
		for (int stop = 1; stop <= 7; stop++) {
			Path to = dir.resolve("ere" + stop);
			int[] n = {0};
			int at = stop;
			// the light goes after some files: no sign, and the work is still to be done
			assertThrows(IOException.class, () -> Era.copia(from, to, () -> {
				if (++n[0] == at) {
					throw new IOException("al buio");
				}
			}));
			assertFalse(Files.exists(to.resolve(Era.FATTO)));
			// the world opens again: all of it, and the sign
			assertTrue(Era.copia(from, to, () -> { }));
			assertTrue(Files.exists(to.resolve(Era.FATTO)));
			assertEquals(8, files(to));
			for (int k = 0; k < 6; k++) {
				assertEquals("casa, soldi, amici " + k, Files.readString(to.resolve("giocatori/giocatore" + k + ".dat")));
			}
			assertEquals("il mondo", Files.readString(to.resolve("mondo/minecraft/chunks.dat")));
		}
	}

	@Test
	void theSecondTimeNothingIsTouched(@TempDir Path dir) throws IOException {
		Map<String, Path> from = world(dir.resolve("mondo"));
		Path to = dir.resolve("ere");
		assertTrue(Era.copia(from, to, () -> { }));
		assertFalse(Era.copia(from, to, () -> { }));
		// a world brought back from an older copy, or played on: another copy beside the first, which stays as it is
		Path zero = from.get("giocatori").resolve("giocatore0.dat");
		Files.writeString(zero, "dopo il cambio");
		Files.setLastModifiedTime(zero, java.nio.file.attribute.FileTime.fromMillis(Files.getLastModifiedTime(to.resolve(Era.FATTO)).toMillis() + 5_000));
		assertTrue(Era.copia(from, to, () -> { }));
		assertEquals("casa, soldi, amici 0", Files.readString(to.resolve("giocatori/giocatore0.dat")));
		assertEquals("dopo il cambio", Files.readString(dir.resolve("ere-2/giocatori/giocatore0.dat")));
		assertEquals("dopo il cambio", Files.readString(zero));
	}

	/** Somebody, or a world, that keeps things: without the game nobody does it for them. */
	private static final class Finto implements AttachmentTarget {
		private final Map<AttachmentType<?>, Object> kept = new java.util.HashMap<>();

		@Override
		@SuppressWarnings("unchecked")
		public <A> A getAttached(AttachmentType<A> type) {
			return (A) kept.get(type);
		}

		@Override
		@SuppressWarnings("unchecked")
		public <A> A setAttached(AttachmentType<A> type, A value) {
			return (A) (value == null ? kept.remove(type) : kept.put(type, value));
		}

		@Override
		public <A> A removeAttached(AttachmentType<A> type) {
			return setAttached(type, null);
		}
	}

	/** Of what one has only the places go, once: the money stays, and of a list of names and walls the names. */
	@Test
	void onlyThePlacesGo() {
		AttachmentType<List<Long>> bins = Era.luogo(AttachmentRegistry.create(TrapaniIds.id("prova_mastelli"), b -> b.persistent(Codec.LONG.listOf())));
		AttachmentType<List<String>> notices = Era.luogo(AttachmentRegistry.create(TrapaniIds.id("prova_avvisi"), b -> b.persistent(Codec.STRING.listOf())), all -> all.stream().filter(s -> !s.startsWith("muro")).toList());
		AttachmentType<Integer> money = AttachmentRegistry.create(TrapaniIds.id("prova_soldi"), b -> b.persistent(Codec.INT));
		assertTrue(Era.legati().contains(TrapaniIds.id("prova_mastelli")) && !Era.legati().contains(TrapaniIds.id("prova_soldi")));
		Finto who = new Finto();
		assertEquals(0, Era.azzera(who));
		who.setAttached(bins, List.of(12L, 13L));
		who.setAttached(notices, List.of("Santina", "muro 4", "Rosario"));
		who.setAttached(money, 250_00);
		assertEquals(2, Era.azzera(who));
		assertEquals(null, who.getAttached(bins));
		assertEquals(List.of("Santina", "Rosario"), who.getAttached(notices));
		assertEquals(250_00, who.getAttached(money));
		assertEquals(0, Era.azzera(who));
	}

	/** A city whose pieces are there keeps what stands in it; one whose folder is empty, or gone, has no ground any more. */
	@Test
	void theGroundIsThereOrIsNot(@TempDir Path dir) throws IOException {
		Path regions = dir.resolve("dimensions/trapani_mafia/trapani/region");
		assertFalse(Era.qualcosa(regions));
		Files.createDirectories(regions);
		assertFalse(Era.qualcosa(regions));
		Files.writeString(regions.resolve("r.0.0.mca"), "un pezzo di Corso");
		assertTrue(Era.qualcosa(regions));
	}

	private static String sign(Path dir) throws IOException {
		CRC32 crc = new CRC32();
		try (Stream<Path> all = Files.walk(dir)) {
			for (Path p : all.filter(f -> f.toString().endsWith(".tpcd") || f.toString().endsWith(".tpth")).sorted().toList()) {
				crc.update(p.getFileName().toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
				crc.update(Files.readAllBytes(p));
			}
		}
		return Long.toHexString(crc.getValue());
	}

	/**
	 * The map and the terrain are those of this era. When they are made again somebody has to look: if the ground or the houses have moved, {@code Era.ADESSO} goes up by one; if they have not (a name, a
	 * tree) it stays; in both cases {@code TRAPANI_ERA=1} writes the sign again.
	 */
	@Test
	void theGroundIsThatOfThisEra() throws IOException {
		String now = "era " + Era.ADESSO + " citta " + sign(GROUND.resolve("city")) + " provincia " + sign(GROUND.resolve("provincia"));
		if (System.getenv("TRAPANI_ERA") != null) {
			Files.writeString(SIGNS, now + "\n");
		}
		assertEquals(Files.readString(SIGNS).strip(), now, "the map has been made again: has the ground moved? then Era.ADESSO one more; and TRAPANI_ERA=1 writes the sign");
	}
}
