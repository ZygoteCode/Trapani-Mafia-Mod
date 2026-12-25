package it.trapanimafia.provincia.politica;

import it.trapanimafia.civic.PianoComune;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.StatoProvincia;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The traffic plan before the elected council of Trapani (phase 19 [UL-46]): the side of the mayor and the other, never more votes than seats, near what the town would want. */
class VotoTrafficoTest {
	@Test
	void theCouncilVotes() {
		Comuni.Profilo c = Comuni.of("trapani");
		Amministrazione a = Amministrazione.di(c, StatoProvincia.nuovo(0).paesi.get("trapani"));
		assertEquals(c.consiglieri(), a.consiglio().size());
		int last = -1;
		for (int wanted = 0; wanted <= 24; wanted += 4) {
			PianoComune.Voto v = VotoTraffico.vota(a, 5, wanted, false);
			assertEquals(a.consiglio().size(), v.con() + v.contro());
			assertEquals(v.si(), v.siCon() + v.siContro());
			assertTrue(v.siCon() <= v.con() && v.siContro() <= v.contro() && v.siCon() >= 0 && v.siContro() >= 0);
			assertTrue(Math.abs(v.si() - wanted) <= 6, "wanted by " + wanted + ", voted by " + v.si());
			assertTrue(v.si() >= last - 2, "the more it is wanted, the more vote for it");
			last = v.si();
			assertEquals(v, VotoTraffico.vota(a, 5, wanted, false), "the same plan before the same council");
			assertTrue(!v.sindaco().isBlank());
		}
		assertTrue(VotoTraffico.pronto(0.5, true, true) > VotoTraffico.pronto(0.5, true, false), "the majority follows its mayor");
		assertTrue(VotoTraffico.pronto(0.5, false, true) < VotoTraffico.pronto(0.5, false, false), "and the opposition does not");
	}
}
