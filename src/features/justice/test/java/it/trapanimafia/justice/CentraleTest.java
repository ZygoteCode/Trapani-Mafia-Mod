package it.trapanimafia.justice;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The operations room: nobody to call when nobody serves in the police. */
class CentraleTest {
	@Test
	void noOfficersNoCall() {
		assertTrue(Centrale.officers(List.of()).isEmpty());
		assertTrue(Centrale.SERIOUS > 1, "only the serious offences make the others wait");
	}
}
