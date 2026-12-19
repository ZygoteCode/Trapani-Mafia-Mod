package it.trapanimafia.justice;

import it.trapanimafia.factions.Profile;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The collaborator's programme, as the flags of the profile keep it. */
class ProgrammaTest {
	private static Profile with(String... flags) {
		return new Profile(true, "", "", 0, Map.of(), 0, List.of(), "", List.of(flags));
	}

	@Test
	void theDayItBeganIsReadFromTheFlags() {
		assertEquals(-1, Programma.in(with()));
		assertEquals(37, Programma.in(with("collaboratore_giustizia", "programma_dal:37", "verbale_da_rendere")));
		assertEquals(-1, Programma.in(with("programma_dal:37", "benefici_revocati")), "who lost the benefits is no longer in it");
		assertEquals(-1, Programma.in(with("programma_dal:boh")));
	}

	@Test
	void flagsComeOffOneByOne() {
		Profile p = with("a", "programma_dal:3", "b");
		assertEquals(List.of("a", "b"), p.withoutFlag("programma_dal:3").flags());
		assertEquals(p, p.withoutFlag("c"));
	}
}
