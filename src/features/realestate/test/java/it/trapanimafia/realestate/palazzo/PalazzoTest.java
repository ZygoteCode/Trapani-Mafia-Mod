package it.trapanimafia.realestate.palazzo;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.realestate.abitare.Condominio;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The building seen from the stairs (phase 21 [CI-20, CI-22, CI-27]). */
class PalazzoTest {
	private static final String QUI = "lot/4711";

	/** Four years of a manager: one who looks at the desk every morning, one who never does. */
	@Test
	void whoLooksAfterItStaysAndWhoDoesNotGoes() {
		int stayed = 0, gone = 0;
		for (int b = 0; b < 40; b++) {
			String building = QUI + b, key = building + "/0";
			for (int units : new int[] {4, 10, 24}) {
				Gestione good = Gestione.nuova("io", "Io", units, 0), lazy = good;
				for (long day = 1; day <= 112 && good != null; day++) {
					good = good.fino(building, day, d -> Condominio.assemblea(key, d - 1)).gestione();
					for (int k = 0; good != null && k < good.spese().size(); k++) {
						good = good.paga(k);
					}
					for (Gestione.Avviso a : Gestione.Avviso.values()) {
						for (int k = 0; good != null && k < good.morosi().size(); k++) {
							good = good.sollecita(building, k, a, day).gestione();
						}
					}
					assertTrue(good == null || good.fondo() >= 0);
				}
				for (long day = 1; day <= 112 && lazy != null; day++) {
					lazy = lazy.fino(building, day, d -> Condominio.assemblea(key, d - 1)).gestione();
				}
				stayed += good != null ? 1 : 0;
				gone += lazy == null ? 1 : 0;
			}
		}
		System.out.println("amministratori: chi ci sta dietro resta " + stayed + " su 120, chi non fa niente va via " + gone + " su 120");
		assertTrue(stayed >= 112, "" + stayed);
		assertTrue(gone >= 112, "" + gone);
	}

	@Test
	void oneAsksPolitelyFirst() {
		Gestione g = new Gestione("io", "Io", 12, 0, 50_000, List.of(), List.of(new Gestione.Moroso(7, 3_300, 0, 0)), 60, 10);
		assertFalse(g.puo(0, Gestione.Avviso.DECRETO, 11), "the judge only after the letter");
		Gestione.Passo step = g.sollecita(QUI, 0, Gestione.Avviso.RACCOMANDATA, 11);
		if (!step.gestione().morosi().isEmpty()) {
			assertFalse(step.gestione().puo(0, Gestione.Avviso.DECRETO, 11), "not on the same day");
			assertTrue(step.gestione().puo(0, Gestione.Avviso.DECRETO, 12));
			assertTrue(step.gestione().sollecita(QUI, 0, Gestione.Avviso.DECRETO, 12).gestione().morosi().isEmpty(), "the judge is always enough");
		}
	}

	@Test
	void aVoiceGrowsAndDies() {
		Voci.Voce v = new Voci.Voce(Voci.Fatto.RUMORE, 100, false);
		int last = 0;
		for (long day = 100; day <= 110; day++) {
			int now = Voci.versione(v, 42, day);
			assertTrue(now >= last && now <= 2, "it only grows");
			last = now;
		}
		assertEquals(2, last);
		assertEquals(-1, Voci.versione(v, 42, 111));
		List<Voci.Voce> all = Voci.aggiunge(Voci.aggiunge(List.of(), Voci.Fatto.RUMORE, 100), Voci.Fatto.FAVORE, 101);
		assertEquals(2, all.size());
		assertEquals(1, Voci.danno(all, 106));
		all = Voci.smentisce(all, all.getLast());
		assertEquals(0, Voci.danno(all, 106));
		assertEquals(Voci.Fatto.FAVORE, Voci.racconta(all, 5, 102).che());
		assertNull(Voci.racconta(all, 5, 130));
	}

	@Test
	void everythingIsWritten() {
		for (String language : new String[] {ModLang.ITALIAN, ModLang.ENGLISH, ModLang.SICILIAN}) {
			for (Voci.Fatto f : Voci.Fatto.values()) {
				for (int k = 0; k < 3; k++) {
					String key = "trapani_mafia.palazzo.voce." + f.key() + "." + k;
					assertNotEquals(key, ModLang.text(language, key));
				}
			}
			for (Gestione.Voce v : Gestione.Voce.values()) {
				for (String key : new String[] {"trapani_mafia.palazzo.spesa." + v.key(), "trapani_mafia.palazzo.sms.scaduta." + v.key()}) {
					assertNotEquals(key, ModLang.text(language, key));
				}
			}
			for (Portineria.Caso c : Portineria.Caso.values()) {
				String key = "trapani_mafia.portineria." + c.key();
				assertNotEquals(key, ModLang.text(language, key));
				for (int k = 0; k < 3; k++) {
					assertNotEquals(key + "." + k, ModLang.text(language, key + "." + k));
					assertNotEquals(key + ".esito." + k, ModLang.text(language, key + ".esito." + k));
				}
			}
		}
		for (long day = 0; day < 60; day++) {
			assertEquals(Portineria.QUANTI, new HashSet<>(Portineria.mattina(QUI, day)).size());
		}
	}
}
