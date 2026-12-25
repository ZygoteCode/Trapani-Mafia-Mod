package it.trapanimafia.realestate.compra;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.realestate.uso.Mercato;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The official areas, the agencies and the relief that is lost (phase 21 [CI-37, CI-48, CI-50]). */
class QuotazioniTest {
	@Test
	void theAreasAreWhereTheirNamesSay() {
		assertEquals("B1", Quotazioni.zona(-430, 130).id(), "the cathedral");
		assertEquals("B4", Quotazioni.zona(1_000, -180).id(), "Via Fardella");
		assertEquals("C1", Quotazioni.zona(900, 150).id(), "Via Virgilio");
		assertEquals("D2", Quotazioni.zona(900, -900).id(), "the seafront");
		assertEquals("D1", Quotazioni.zona(2_000, 1_200).id(), "to the south");
		assertEquals("E2", Quotazioni.zona(2_982, 2_379).id(), "Xitta");
		assertEquals("E3", Quotazioni.zona(-286, 6_339).id(), "Salinagrande");
		// the proportions of the Agency: the old town a ninth more than the average, once what its rents already add is taken off
		assertEquals(825 / 742.0, Quotazioni.prezzo(-430, 130) * Quotazioni.STORICO, 1e-9);
		assertTrue(Quotazioni.prezzo(-286, 6_339) < Quotazioni.prezzo(1_000, -180));
		assertTrue(Quotazioni.macroarea("isole") > 2 && Quotazioni.macroarea("valle_del_belice") < 0.75);
		for (String id : List.of("b1", "b4", "c1", "d1", "d2", "e2", "e3")) {
			assertNotEquals("trapani_mafia.compra.zona." + id, ModLang.text(ModLang.SICILIAN, "trapani_mafia.compra.zona." + id));
		}
	}

	@Test
	void whatHappensMovesThePricesALittle() {
		double was = Mercato.indice(500, 100, 40);
		Mercato.fatti = (x, z, day) -> 3;
		assertEquals(was + Mercato.FATTI, Mercato.indice(500, 100, 40), 1e-9, "never more than so much");
		Mercato.fatti = (x, z, day) -> 0;
	}

	@Test
	void theHonestOnesHaveMoreStars() {
		assertEquals(5, Agenzie.Elenco.TUTTE.size());
		for (Agenzie.Agenzia a : Agenzie.Elenco.TUTTE) {
			for (Agenzie.Agenzia b : Agenzie.Elenco.TUTTE) {
				if (a.onesta() > b.onesta()) {
					assertTrue(Agenzie.Elenco.voto(Agenzie.Elenco.TUTTE.indexOf(a), List.of()) > Agenzie.Elenco.voto(Agenzie.Elenco.TUTTE.indexOf(b), List.of()));
				}
			}
			double v = Agenzie.Elenco.voto(Agenzie.Elenco.TUTTE.indexOf(a), List.of());
			assertTrue(v >= 2 && v <= 4.7, a.nome() + " " + v);
			assertTrue(Agenzie.Elenco.voto(Agenzie.Elenco.TUTTE.indexOf(a), List.of(5, 5, 5, 5)) >= v, "the votes of the players count");
		}
		long day = 0;
		while (CityCalendar.weekday(day) != 1 || CityCalendar.holiday(day)) {
			day++;
		}
		assertTrue(Agenzie.Elenco.aperta(day, 10) && !Agenzie.Elenco.aperta(day, 14) && Agenzie.Elenco.aperta(day, 18));
		assertFalse(Agenzie.Elenco.aperta(day + 5, 10), "not on a Sunday");
	}

	@Test
	void whoSellsTooEarlyGivesBackTheDifferenceAndThreeTenths() {
		long price = 300_000;
		long less = Imposte.di(price, false, false).registro() - Imposte.di(price, true, false).registro();
		assertEquals(less * 13 / 10, Imposte.decadenza(price));
		assertEquals(0, Imposte.decadenza(20_000), "where both pay the least there is, there is no difference");
	}
}
