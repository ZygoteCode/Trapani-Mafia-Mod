package it.trapanimafia.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** A file is written whole or not at all, and the one before is kept [NC3-342]. */
class ScritturaTest {
	@Test
	void wholeAndWithACopy(@TempDir Path dir) throws Exception {
		Path f = dir.resolve("un/posto/dati.txt");
		Scrittura.testo(f, "uno");
		assertEquals("uno", Files.readString(f));
		assertFalse(Files.exists(Scrittura.copia(f)), "nothing before");
		Scrittura.testo(f, "due, con la à");
		assertEquals("due, con la à", Files.readString(f));
		assertEquals("uno", Files.readString(Scrittura.copia(f)));
		assertFalse(Files.exists(f.resolveSibling("dati.txt.nuovo")), "nothing left behind");
	}
}
