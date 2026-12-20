package it.trapanimafia.events;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The music that follows what happens: the right piece at the right moment, and every piece there to be played. */
class ColonnaTest {
	@Test
	void theRightPieceAtTheRightMoment() {
		assertEquals(Colonna.Brano.INSEGUIMENTO, Colonna.pick(3, true, 20, true, true), "a chase comes first");
		assertEquals(Colonna.Brano.TARANTELLA, Colonna.pick(0, true, 20, true, true), "the evening of a feast");
		assertEquals(Colonna.Brano.MARINA, Colonna.pick(0, false, 20, true, true), "the evening by the sea");
		assertEquals(Colonna.Brano.NOTTE, Colonna.pick(0, false, 1, false, true), "the night outdoors");
		assertNull(Colonna.pick(0, false, 11, true, true), "the morning: the game's own music");
		assertNull(Colonna.pick(0, true, 20, true, false), "indoors: nothing of ours");
		assertNull(Colonna.pick(1, false, 15, false, true), "one star is not a chase");
	}

	@Test
	void everyPieceIsThere() throws Exception {
		Path dir = Path.of("src/features/events/client/resources/assets/trapani_mafia/sounds/musica");
		String table = Files.readString(Path.of("src/features/personaggi/client/resources/assets/trapani_mafia/sounds.json"));
		for (String name : new String[] {"tarantella", "marina", "notte", "inseguimento", "sigla_radio"}) {
			assertTrue(Files.size(dir.resolve(name + ".ogg")) > 20_000, name + " is missing or empty");
			assertTrue(table.contains("\"musica_" + name + "\""), name + " is not in sounds.json");
		}
	}
}
