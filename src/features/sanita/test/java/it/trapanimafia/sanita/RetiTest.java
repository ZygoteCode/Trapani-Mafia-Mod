package it.trapanimafia.sanita;

import it.trapanimafia.sanita.Percorso.Fase;
import it.trapanimafia.sanita.Percorso.Tappa;
import it.trapanimafia.sanita.Personale.Addetto;
import it.trapanimafia.sanita.Personale.Ruolo;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.sanita.ReteTempo.Esito;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The heart, a stroke, a grave accident, an operation (phase 27 [OS-20, OS-22, OS-23, OS-24]): the minutes, the rooms, the way to Palermo. */
class RetiTest {
	@Test
	void theMinutesCount() {
		assertTrue(ReteTempo.conta(Condizione.di("dolore_al_petto")) && ReteTempo.conta(Condizione.di("ictus")) && ReteTempo.conta(Condizione.di("trauma")));
		assertFalse(ReteTempo.conta(Condizione.di("frattura")) || ReteTempo.conta(null) || ReteTempo.conta(Condizione.di("febbre")));
		assertEquals(Esito.PRESTO, ReteTempo.esito(ReteTempo.minuti(0.2, 7, 14)));
		assertEquals(Esito.TARDI, ReteTempo.esito(ReteTempo.minuti(3, 7, 14)));
		int before = 0;
		for (int m = 5; m < 400; m += 5) { // whoever comes later is never kept for less, and nobody for more than five days
			int days = ReteTempo.esito(m).giorni;
			assertTrue(days >= before && days <= 5);
			before = days;
			assertEquals(12, ReteTempo.barra(m).length());
		}
	}

	@Test
	void onToPalermo() {
		Condizione c = Condizione.di("trauma");
		List<Fase> here = Percorso.di(c, true).stream().map(Tappa::fase).toList(), there = Percorso.di(c, true, true).stream().map(Tappa::fase).toList();
		assertTrue(here.contains(Fase.OPERAZIONE) && !here.contains(Fase.TRASFERIMENTO));
		assertTrue(there.contains(Fase.TRASFERIMENTO) && !there.contains(Fase.OPERAZIONE) && there.getLast() == Fase.RICOVERO);
		for (Presidio p : Presidio.tutti()) {
			int m = ReteTempo.palermo(p);
			System.out.println(p.id() + " Palermo " + m + " minuti");
			assertTrue(m >= 35 && m <= 110, p.id() + " " + m);
		}
	}

	@Test
	void somebodyInTheTheatreAndABedByTheMonitors() {
		for (String id : List.of(Presidio.TRAPANI, Presidio.MARSALA)) {
			Presidio p = Presidio.di(id);
			List<Sala> rooms = Reparti.cerca(p);
			List<Addetto> all = Personale.tutti(rooms);
			assertTrue(all.stream().anyMatch(a -> a.ruolo() == Ruolo.CHIRURGO), id);
			assertTrue(all.stream().filter(a -> a.ruolo() == Ruolo.CHIRURGO).noneMatch(a -> a.ruolo().diTurno(0, 11, 2)), "nobody waits in a theatre for no reason");
			assertTrue(rooms.stream().anyMatch(s -> s.stanza() == Stanza.UTIC && !s.pezzi("letto_ospedale").isEmpty()), id + " has no bed by the monitors");
		}
		assertTrue(Reparti.cerca(Presidio.di(Presidio.TRAPANI)).stream().anyMatch(s -> s.stanza() == Stanza.STROKE));
		assertTrue(Reparti.cerca(Presidio.di("vittorio_emanuele")).stream().anyMatch(s -> s.stanza() == Stanza.EMODINAMICA), "Castelvetrano mends hearts");
	}
}
