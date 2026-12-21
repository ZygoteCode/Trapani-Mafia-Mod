package it.trapanimafia.provincia;

import it.trapanimafia.core.ModLang;
import it.trapanimafia.core.provincia.Comuni;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the towns say of themselves (phase 20 [PV-16, PV-29, PV-30]): every fact and every answer whole in the three languages. */
class GenteParlaTest {
	private static void whole(String text) {
		assertFalse(text.contains("trapani_mafia.") || text.isBlank() || text.matches("(?s).*%\\d?\\$?[sd].*"), text);
	}

	@Test
	void everyWordIsThere() {
		StatoProvincia s = StatoProvincia.nuovo(0);
		Set<String> kinds = new HashSet<>();
		for (String l : new String[] {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH}) {
			Racconto<String> in = Racconto.voce(l);
			for (Comuni.Profilo c : Comuni.all()) {
				for (int age = 20; age < 26; age++) {
					whole(Servizi.case_(in, s, c, age));
					whole(Servizi.servizi(in, s, c, age));
				}
			}
			for (int k = 0; k < Partiti.VOCI; k++) {
				for (String city : Demografia.METE) {
					whole(ModLang.text(l, "trapani_mafia.partiti.voce." + k, ModLang.text(l, "trapani_mafia.demografia.meta." + city), "Vita"));
				}
			}
			List<StatoProvincia.Fatto> facts = List.of(fact("nascita", "Agata", "1"), fact("nascita", "Vito", "0"), fact("famiglia_parte", "4", "torino"), fact("famiglia_torna", "18", "belgio"), fact("negozio_chiude", "merceria"),
					fact("negozio_apre", "sarta"), fact("medico_pensione", "38"), fact("medico_arriva", "1"), fact("medico_arriva", "0"), fact("sportello_chiude"), fact("sportello_riapre"), fact("scuola_pluriclasse", "44"), fact("scuola_classe", "61"),
					fact("scuola_deroga", "9"), fact("euro_bando", "4"), fact("euro_presa", "2"), fact("euro_finita", "9"), fact("euro_persa"), fact("bilancio", "2710", "4980", "2300", "0"), fact("bilancio", "2710", "2480", "300", "1"));
			for (StatoProvincia.Fatto f : facts) {
				whole(in.di(f));
				kinds.add(f.tipo());
				assertTrue(Testate.materia(f.tipo()).equals("gente"), f.tipo());
				if (l.equals(ModLang.ITALIAN)) {
					System.out.println(in.di(f));
				}
			}
			for (String shop : Demografia.BOTTEGHE) {
				whole(in.di(fact("negozio_chiude", shop)));
			}
			for (int k = 0; k < Rinascita.CHI.length; k++) {
				whole(in.di(fact("euro_finita", String.valueOf(k))));
			}
		}
		assertTrue(kinds.size() >= 17);
	}

	@Test
	void whatIsSaidOfAHouseForOneEuro() {
		String key = "trapani_mafia.euro.";
		for (String l : new String[] {ModLang.SICILIAN, ModLang.ITALIAN, ModLang.ENGLISH}) {
			for (Rinascita.Fase f : Rinascita.Fase.values()) {
				String name = f.name().toLowerCase(java.util.Locale.ROOT);
				whole(ModLang.text(l, key + "fase." + name, "500,00 €"));
				if (f != Rinascita.Fase.LIBERA && f != Rinascita.Fase.FINITA) {
					whole(ModLang.text(l, key + "sms.pagato." + name, "Via Brandi 4", "3"));
				}
				if (f.ordinal() > Rinascita.Fase.PROGETTO.ordinal() && f != Rinascita.Fase.FINITA) {
					whole(ModLang.text(l, key + "sms.pronta." + name, "Via Brandi 4", "380,00 €"));
				}
			}
			for (String when : new String[] {"prima", "cantiere", "finita", "amici"}) {
				for (int k = 0; k < 3; k++) {
					whole(ModLang.text(l, key + "vicino." + when + "." + k));
				}
			}
			for (int k = 0; k < 6; k++) {
				whole(ModLang.text(l, key + "tavola." + k, "Nicu"));
			}
			for (String one : new String[] {"mittente", "riprova", "presa", "vai_a_vederla", "una_per_volta", "rinunciato", "esci", "ci_pensano_loro", "mani_libere", "pesano", "secchio", "cassone", "nel_cassone", "sgombra", "cena_fatta", "sms.presa", "sms.persa",
					"sms.finita", "sms.cena", "opzione.vicino", "titolo", "nessuna", "riaperte", "voce", "di", "tua", "in_corso", "da_pagare", "a_mano", "scade", "portami", "prendi", "ordina", "rinuncia", "colore", "regola"}) {
				whole(ModLang.text(l, key + one, "a", "b", "c"));
			}
			whole(Racconto.voce(l).di(fact("euro_tua", "Nicu")));
		}
	}

	@Test
	void whatAHomeCosts() {
		assertTrue(Listino.prezzo("salemi") < Listino.prezzo("trapani") && Listino.prezzo("trapani") < Listino.prezzo("castellammare_del_golfo") && Listino.prezzo("castellammare_del_golfo") < Listino.prezzo("san_vito_lo_capo"));
		// all the works on an old house come to less than a house already mended, or nobody would do them
		for (int metres : new int[] {60, 110, 170}) {
			long works = 0;
			for (Rinascita.Fase f : Rinascita.Fase.values()) {
				works += Rinascita.costo(f, metres);
			}
			assertTrue(works > 30_000 && works < 130_000, metres + " m²: " + works);
		}
		Comuni.Profilo sea = Comuni.of("san_vito_lo_capo"), hill = Comuni.of("salemi");
		assertTrue(Listino.canone(sea, 16) > Listino.canone(sea, 0) * 1.6, "in August by the sea");
		assertTrue(Listino.canone(hill, 16) == Listino.canone(hill, 0), "on the hills the rent does not know the summer");
		for (Comuni.Profilo c : Comuni.all()) {
			for (int day = 0; day < 28; day++) {
				assertTrue(Listino.canone(c, day) > 0.5 && Listino.canone(c, day) < 5, c.nome());
			}
		}
	}

	private static StatoProvincia.Fatto fact(String kind, String... data) {
		return new StatoProvincia.Fatto(3, "vita", kind, List.of(data));
	}
}
