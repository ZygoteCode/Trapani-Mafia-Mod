package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.pompieri.Rapporto.Natura;
import it.trapanimafia.provincia.pompieri.SantaBarbara.Momento;
import it.trapanimafia.realestate.compra.PagineScritte;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.monument.Column;
import it.trapanimafia.world.gen.monument.Monument;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Santa Barbara and the open day (phase 26 [VF-43, VF-44]). */
class SantaBarbaraTest {
	/** It comes in December and once a cycle; its parts follow each other; the figures of the year add up. */
	@Test
	void theDayAndItsFigures() throws java.io.IOException {
		int days = 0, open = 0;
		for (long day = 0; day < 112; day++) {
			if (SantaBarbara.giorno(day)) {
				days++;
				assertEquals(12, Tempo.mese(day));
				assertTrue(CityCalendar.weekday(day) < 6 && !CityCalendar.solemn(day), "not on a Sunday nor on a day of the whole town");
				Momento last = Momento.NIENTE;
				for (double h = 6; h < 15.7; h += 0.05) {
					Momento m = SantaBarbara.momento(day, h);
					assertTrue(m.ordinal() >= last.ordinal() && m.ordinal() <= last.ordinal() + 1, last + " then " + m + " at " + h);
					last = m;
				}
				assertEquals(Momento.PRANZO, last);
				// the wreath waits long enough for somebody to walk with it: an hour is fifty seconds
				assertTrue((SantaBarbara.POSA - SantaBarbara.CORONA) * 50 > 45);
				assertTrue(SantaBarbara.resta(day + 1) && !SantaBarbara.resta(day + SantaBarbara.RESTA) && !SantaBarbara.resta(day));
				SantaBarbara.Bilancio b = SantaBarbara.bilancio(day);
				assertEquals(b.chiamate(), b.per().values().stream().mapToInt(Integer::intValue).sum());
				assertTrue(b.chiamate() > 300 && b.chiamate() < 1_500, "" + b.chiamate());
				assertEquals(b.di(Natura.ANIMALE), b.animali());
				for (Natura n : Natura.values()) {
					assertTrue(b.di(n) > 0 || n == Natura.ACQUA, n + " in a whole year");
				}
				System.out.println("  Santa Barbara, giorno " + day + ": " + b.chiamate() + " chiamate " + b.per());
				PaginaFesta.bilancio(b).forEach(PagineScritte::testo);
				if (day < 28) {
					PagineScritte.scrive("vvf_bilancio", Map.of("bilancio", PaginaFesta.pagina(b)));
				}
			} else {
				assertEquals(Momento.NIENTE, SantaBarbara.momento(day, 11.5));
			}
			if (PorteAperte.giorno(day)) {
				open++;
				assertEquals(5, CityCalendar.weekday(day), "a Saturday");
				assertTrue(!CityCalendar.solemn(day) && PorteAperte.aperto(day, 10) && !PorteAperte.aperto(day, 15));
			}
		}
		assertEquals(4, days);
		assertEquals(4, open);
	}

	/** Everybody has a place of their own, on free ground: in the yard, in the hall, at the stands. */
	@Test
	void everybodyHasTheirPlace() {
		CityRepository.Loaded data = CityRepository.over(5640, 780, 5760, 890);
		Monument house = Monument.all(data.data()).stream().filter(m -> m.name().equals("caserma_milo")).findFirst().orElseThrow();
		Column c = new Column();
		List<int[]> yard = new ArrayList<>(List.of(SantaBarbara.ATTESA, SantaBarbara.POSATA));
		for (int k = 0; k < 11; k++) {
			yard.add(SantaBarbara.schiera(k));
		}
		for (int k = 0; k < 8; k++) {
			yard.add(SantaBarbara.famiglie(k));
		}
		Set<String> taken = new HashSet<>();
		for (int[] at : yard) {
			assertTrue(taken.add(at[0] + "," + at[1]), at[0] + "," + at[1] + " twice");
			house.plan(at[0], at[1], c);
			assertTrue((c.get(1) == null || c.get(1).equals(Column.AIR)) && at[0] >= 5716 && at[0] < 5740 && at[1] > 806, at[0] + "," + at[1] + ": " + c.get(1));
		}
		// nobody of them on the way of the trucks out of the first door
		for (int[] at : yard) {
			double line = 815.5 + Math.max(0, at[0] - 5726) / 12.0 * 10.5;
			assertTrue(at[1] < line - 0.4 || at[0] < 5726, "in the way at " + at[0] + "," + at[1]);
		}
		house.plan(SantaBarbara.STELE[0], SantaBarbara.STELE[1], c);
		assertTrue(c.get(1).contains("stele_caduti"), c.get(1));
		for (long turn = 0; turn < 8; turn++) {
			Set<String> there = new HashSet<>();
			int aiming = 0;
			for (int k = 0; k < PorteAperte.BAMBINI; k++) {
				int[] at = PorteAperte.bambino(k, turn);
				assertTrue(there.add(at[0] + "," + at[1]), "two children in one place at turn " + turn);
				aiming += PorteAperte.alLancio(k, turn) ? 1 : 0;
				assertTrue(Math.hypot(at[0] - PorteAperte.CATASTA[0], at[1] - PorteAperte.CATASTA[1]) > 6, "far from the fire");
				house.plan(at[0], at[1], c);
				assertTrue((c.get(1) == null || c.get(1).equals(Column.AIR)) && at[0] >= 5714, at[0] + "," + at[1]);
			}
			assertEquals(1, aiming, "one at a time");
			for (int k = 0; k < PorteAperte.GENITORI; k++) {
				int[] at = PorteAperte.genitore(k);
				assertTrue(there.add(at[0] + "," + at[1]), "a parent on a child at turn " + turn + ": " + at[0] + "," + at[1]);
			}
			for (int k = 0; k < 3; k++) {
				int[] at = PorteAperte.vigile(k);
				assertTrue(there.add(at[0] + "," + at[1]), "a fireman on somebody at turn " + turn + ": " + at[0] + "," + at[1]);
			}
		}
	}

	@Test
	void theWords() {
		for (String key : new String[] {"barbara.messa", "barbara.attesa", "barbara.corona", "barbara.non_tu", "barbara.porta", "barbara.meta", "barbara.posata", "barbara.silenzio", "barbara.ricordo", "barbara.pranzo", "aperte.casetta", "aperte.spenta", "aperte.spenta_ancora", "aperte.tavolo",
				"aperte.cappellino_piano", "aperte.cappellino.1", "aperte.cappellino.2", "aperte.cappellino.3", "aperte.cappellino.4", "aperte.cappellino.5", "aperte.cappellini", "aperte.cappellini_fatto", "bilancio.tasto"}) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable(Pompieri.K + key));
		}
		for (String key : new String[] {"santa_barbara", "porte_aperte", "porte_aperte_domani"}) {
			PagineScritte.testo(net.minecraft.network.chat.Component.translatable("trapani_mafia.news.special." + key));
		}
	}
}
