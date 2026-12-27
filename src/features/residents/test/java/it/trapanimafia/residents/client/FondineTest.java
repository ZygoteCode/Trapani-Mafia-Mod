package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Parte;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Where holsters are not to be seen (phase 29 [AR-37]) the same body is drawn without its own. */
class FondineTest {
	@Test
	void withoutIt() {
		Set<Parte> officer = Set.of(Parte.ORECCHIE, Parte.NASO, Parte.FONDINA), other = Set.of(Parte.ORECCHIE, Parte.BORSA);
		assertSame(officer, CittadinoRenderer.visibili(officer, true));
		assertEquals(Set.of(Parte.ORECCHIE, Parte.NASO), CittadinoRenderer.visibili(officer, false));
		assertSame(other, CittadinoRenderer.visibili(other, false));
		assertFalse(CittadinoRenderer.visibili(Abito.POLIZIA.parts(), false).contains(Parte.FONDINA));
	}
}
