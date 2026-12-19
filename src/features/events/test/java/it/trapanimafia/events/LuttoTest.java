package it.trapanimafia.events;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.gen.CensusGenerator;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.PlaceBook;
import it.trapanimafia.world.CityRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mourning with respect: who dies, who is family, what the notice says, how long the mourning lasts. */
class LuttoTest {
	@Test
	void theOldestOfTheTownAndTheirFamily() {
		Census census = CensusGenerator.generate(CityRepository.get().data(), PlaceBook.get(), 42L, new TrapaniConfig().population.virtualResidents);
		Resident dead = Lutto.oldest(census);
		assertNotNull(dead, "somebody past " + Lutto.OLDEST);
		assertTrue(dead.identity().age() >= Lutto.OLDEST);
		int family = 0;
		for (Resident r : census.residents()) {
			family += Lutto.family(dead, r) ? 1 : 0;
		}
		assertFalse(Lutto.family(dead, dead), "not of their own family");
		assertTrue(family > 0, "somebody to bring the cunsolo to");
		List<String> notice = Lutto.words(dead);
		assertEquals(4, notice.size());
		assertTrue(notice.get(1).equals(dead.fullName().toUpperCase(java.util.Locale.ITALIAN)));
		assertTrue(notice.get(0).contains(dead.identity().female() ? "mancata" : "mancato"));
		System.out.println("si spegne " + dead.fullName() + ", " + dead.identity().age() + " anni; famiglia: " + family);
	}

	@Test
	void threeDaysOfMourningAndTheRegister() {
		Lutto.Data d = new Lutto.Data("x", 40, List.of(1L, 2L), List.of("p"));
		assertTrue(d.mourning(40));
		assertTrue(d.mourning(40 + Lutto.MOURNING));
		assertFalse(d.mourning(41 + Lutto.MOURNING));
		assertFalse(Lutto.Data.NONE.mourning(40));
		var json = Lutto.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Lutto.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}
}
