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

	private static StatoProvincia.Fatto fact(String kind, String... data) {
		return new StatoProvincia.Fatto(3, "vita", kind, List.of(data));
	}
}
