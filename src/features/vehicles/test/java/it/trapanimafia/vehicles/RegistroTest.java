package it.trapanimafia.vehicles;

import com.mojang.serialization.JsonOps;
import it.trapanimafia.vehicles.Registro.Mezzo;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Where the vehicles have been left [NC3-126, NC3-347]. */
class RegistroTest {
	private static final UUID A = new UUID(1, 2), B = new UUID(3, 4);

	@Test
	void whatIsWorthWriting() {
		Mezzo m = new Mezzo(A, B, "utilitaria", 3, 100, 200, 20, 100, 5, Registro.STRADA);
		assertTrue(m.diverso(null));
		assertFalse(m.diverso(m));
		assertFalse(new Mezzo(A, B, "utilitaria", 3, 101, 201, 19.6f, 100, 6, Registro.STRADA).diverso(m), "a step and a sip of petrol are nothing");
		assertTrue(new Mezzo(A, B, "utilitaria", 3, 108, 200, 20, 100, 5, Registro.STRADA).diverso(m));
		assertTrue(new Mezzo(A, B, "utilitaria", 3, 100, 200, 18, 100, 5, Registro.STRADA).diverso(m));
		assertTrue(new Mezzo(A, B, "utilitaria", 3, 100, 200, 20, 88, 5, Registro.STRADA).diverso(m));
		assertTrue(m.a(Registro.DEPOSITERIA).diverso(m));
		assertEquals(VehicleType.UTILITARIA, m.kind());
	}

	@Test
	void itIsKeptWithTheWorld() {
		Registro.Dati d = new Registro.Dati(List.of(new Mezzo(A, B, "motorino", 0, -5, 7, -1, 40, 9, Registro.OFFICINA)), List.of(B));
		var json = Registro.Dati.CODEC.encodeStart(JsonOps.INSTANCE, d).getOrThrow();
		assertEquals(d, Registro.Dati.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
	}
}
