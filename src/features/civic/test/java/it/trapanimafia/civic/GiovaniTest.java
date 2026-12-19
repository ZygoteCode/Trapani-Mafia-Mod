package it.trapanimafia.civic;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.residents.gen.Quartiere;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The young between the organisations and the alternatives: risk by quarter, services, the memory project. */
class GiovaniTest {
	@Test
	void whereWorkIsScarceTheRiskIsHigh() {
		assertTrue(Giovani.risk(Quartiere.CAPPUCCINELLI, 0) > Giovani.risk(Quartiere.BORGO, 0), "less work, more risk");
		assertEquals("alto", Giovani.level(Giovani.risk(Quartiere.FONTANELLE_SUD, 0)));
		assertTrue(Giovani.risk(Quartiere.FONTANELLE_SUD, 3) < Giovani.risk(Quartiere.FONTANELLE_SUD, 0), "every service lowers it");
		assertEquals("basso", Giovani.level(Giovani.risk(Quartiere.FONTANELLE_SUD, 4)), "an after-school club, a library, a gym and a youth centre");
		assertTrue(Giovani.risk(Quartiere.BORGO, 10) > 0, "never nothing at all");
	}

	@Test
	void whoTookPartInTheProjectIsHardlyApproached() {
		assertEquals(40, Giovani.weight(40, 0));
		assertEquals(8, Giovani.weight(40, 1));
		assertEquals(0, Giovani.weight(40, 2), "with a player who told them the story, never");
	}

	@Test
	void theRegisterKeepsTheStrongerMark() {
		UUID a = UUID.randomUUID(), b = UUID.randomUUID();
		Giovani.Data d = Giovani.Data.EMPTY.took(List.of(a, b), 2).took(List.of(a), 1);
		assertEquals(2, d.memory().get(a.toString()));
		var json = Giovani.Data.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Giovani.Data.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}
}
