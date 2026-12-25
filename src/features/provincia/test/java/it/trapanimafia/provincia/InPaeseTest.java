package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.guide.Facciate;
import it.trapanimafia.world.guide.Facciate.Fronte;
import it.trapanimafia.world.signals.Premises;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the comune does and does not do, seen from the street (phase 20 [PV-32, PV-33, PV-41]): the bags, the public work, the room of the council. */
class InPaeseTest {
	private static StatoProvincia.Paese paese(double decoro, int fermi) {
		StatoProvincia.Paese p = new StatoProvincia.Paese();
		p.decoro = decoro;
		p.rifiuti = fermi;
		return p;
	}

	@Test
	void theBags() {
		assertEquals(0, OpereInStrada.sporco(paese(74, 0)), "a clean town has none");
		assertTrue(OpereInStrada.sporco(paese(30, 3)) > OpereInStrada.sporco(paese(50, 0)) && OpereInStrada.sporco(paese(4, 5)) <= 36);
		StatoProvincia s = StatoProvincia.nuovo(0);
		int[] at = Piazze.centro("alcamo");
		List<Fronte> fronts = Facciate.del(CityRepository.at(at[0], at[1]), AcquaInPaese::paese, at[0] - 64, at[1] - 64, 128);
		s.paesi.get("alcamo").decoro = 80;
		assertTrue(OpereInStrada.sacchi(s, fronts, 3).isEmpty());
		s.paesi.get("alcamo").decoro = 20;
		s.paesi.get("alcamo").rifiuti = 4;
		int bags = OpereInStrada.sacchi(s, fronts, 3).size();
		System.out.println("alcamo: " + bags + " porte con i sacchi su " + fronts.size());
		assertTrue(bags > fronts.size() * 0.2 && bags < fronts.size() * 0.5, "a third of the doors");
	}

	@Test
	void everyTownHasAPlaceForItsWork() {
		List<String> none = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue;
			}
			Fronte f = OpereInStrada.trova(c.id(), Opere.Tipo.SCUOLA), g = OpereInStrada.trova(c.id(), Opere.Tipo.PIAZZA);
			if (f == null) {
				none.add(c.id());
				continue;
			}
			assertEquals(c.id(), f.paese());
			assertTrue(f.colonne().size() >= 6 && g != null, c.id());
			for (Opere.Fase phase : Opere.Fase.values()) {
				Opere.Opera o = new Opere.Opera();
				o.fase = phase;
				o.fino = 40;
				int things = OpereInStrada.cose(f, o, 40).size();
				assertEquals(phase == Opere.Fase.LAVORI || phase == Opere.Fase.FERMA || phase == Opere.Fase.COLLAUDO, things > 0, c.id() + " " + phase);
			}
		}
		System.out.println("senza un posto per l'opera: " + none);
		assertTrue(none.size() <= 3, none.toString());
	}

	@Test
	void theRoomsOfTheCouncils() {
		int rooms = 0;
		List<String> none = new ArrayList<>();
		for (Comuni.Profilo c : Comuni.all()) {
			if (c.id().equals("trapani")) {
				continue; // Palazzo D'Ali is a building of its own
			}
			Premises.Place a = AulaConsiliare.trova(c.id());
			if (a.posts().isEmpty()) {
				none.add(c.id());
				continue;
			}
			rooms++;
			assertTrue(a.guests().size() >= 4, c.id() + ": seats " + a.guests().size());
			System.out.println("aula di " + c.id() + ": banco " + a.posts().size() + ", posti " + a.guests().size() + " a " + a.posts().getFirst());
		}
		System.out.println("senza aula: " + none);
		assertTrue(rooms >= 10, "town halls with a room for the council: " + rooms);
	}
}
