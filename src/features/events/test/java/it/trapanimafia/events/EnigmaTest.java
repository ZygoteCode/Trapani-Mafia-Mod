package it.trapanimafia.events;

import it.trapanimafia.factions.Profile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The riddle of the couscous: three pieces, then done, written in the profile. */
class EnigmaTest {
	@Test
	void threePiecesThenDone() {
		Profile p = Profile.NONE;
		assertEquals(-1, Enigma.pieces(p), "not started");
		p = Enigma.withPieces(p, 0);
		assertEquals(0, Enigma.pieces(p));
		p = Enigma.withPieces(p, Enigma.NEIGHBOUR | Enigma.PRIEST);
		assertEquals(5, Enigma.pieces(p));
		p = Enigma.withPieces(p, Enigma.ALL);
		assertEquals(7, Enigma.pieces(p));
		p = Enigma.withPieces(p, 8);
		assertEquals(8, Enigma.pieces(p), "solved");
		assertEquals(1, p.flags().size(), "one flag only");
	}
}
