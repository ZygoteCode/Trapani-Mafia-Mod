package it.trapanimafia.dialogue;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** Questions written freely, in the three languages, led to what the citizen can answer now. */
class ChiediTest {
	private static final List<String> OFFERED = List.of("presentati", "voci", "notizie", "proverbio", "saluta", "chiacchiera");

	@Test
	void threeLanguagesOneAnswer() {
		assertEquals("presentati", Chiedi.match("Comu ti chiami?", OFFERED));
		assertEquals("presentati", Chiedi.match("Come si chiama, scusi?", OFFERED));
		assertEquals("presentati", Chiedi.match("What's your name?", OFFERED));
		assertEquals("voci", Chiedi.match("Chi si dici in giro?", OFFERED));
		assertEquals("proverbio", Chiedi.match("Mi dici un pruverbiu?", OFFERED));
		assertEquals("chiacchiera", Chiedi.match("Comu va? Tuttu a postu?", OFFERED));
		assertEquals("saluta", Chiedi.match("Ciao, a prossima!", OFFERED));
	}

	@Test
	void onlyWhatIsOfferedAndHonestWhenLost() {
		assertNull(Chiedi.match("Dottore, mi sento male", OFFERED), "no doctor here: not offered");
		assertNull(Chiedi.match("asdfgh qwerty", OFFERED), "not understood");
		assertEquals(" e cosi ", Chiedi.normal("È così!"), "accents and signs away");
	}
}
