package it.trapanimafia.viaggi;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import it.trapanimafia.core.provincia.Fermate;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/** A ticket that has been paid for is written with the world, and read again as it was [NC3-309]. */
class BigliettoTest {
	@Test
	void whatIsPaidForStays() {
		List<Rotte.Luogo> here = java.util.Arrays.stream(Fermate.Mezzo.values()).map(m -> new Rotte.Luogo(Rotte.TRAPANI, m)).toList();
		List<String> towns = Rotte.mete(here, 30);
		assertFalse(towns.isEmpty());
		for (String town : towns) {
			Rotte.Prossima next = Rotte.prossima(here, town, 30, 8);
			if (next == null) {
				continue;
			}
			Provincia.Biglietto b = new Provincia.Biglietto(next.day(), next.corsa(), true);
			JsonElement text = Provincia.Biglietto.CODEC.encodeStart(JsonOps.INSTANCE, b).getOrThrow();
			assertEquals(b, Provincia.Biglietto.CODEC.parse(JsonOps.INSTANCE, text).getOrThrow());
		}
	}
}
