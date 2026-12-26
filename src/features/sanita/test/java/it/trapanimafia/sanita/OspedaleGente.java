package it.trapanimafia.sanita;

import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.sanita.Personale.Addetto;
import it.trapanimafia.sanita.Reparti.Posto;
import it.trapanimafia.sanita.Reparti.Sala;
import it.trapanimafia.world.gen.interior.Ospedale.Stanza;

import java.util.ArrayList;
import java.util.List;

/** The people of a hospital at an hour, for the pictures without the game (TRAPANI_OSPEDALE in GenteAnteprimaTest): who works there at their places, who waits on the benches. */
public final class OspedaleGente {
	public record Uno(double x, double y, double z, int way, boolean siede, Abito abito, it.trapanimafia.personaggi.Accessorio testa, Gesto gesto, int da, int a) {
	}

	private OspedaleGente() {
	}

	public static List<Uno> di(String presidio, long day, double hour) {
		Presidio p = Presidio.di(presidio);
		List<Sala> rooms = Reparti.cerca(p);
		List<Uno> out = new ArrayList<>();
		int weekday = it.trapanimafia.core.CityCalendar.weekday(day);
		for (Addetto a : Personale.tutti(rooms)) {
			if (a.ruolo().diTurno(a.numero(), hour, weekday) || a.ruolo() == Personale.Ruolo.CHIRURGO) {
				Posto at = a.posto();
				out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 0.5, at.way(), a.sala().pezzi("sedia_ufficio").stream().anyMatch(q -> q.x() == at.x() && q.z() == at.z()), a.ruolo().abito(), a.ruolo() == Personale.Ruolo.CHIRURGO ? it.trapanimafia.personaggi.Accessorio.CUFFIA_SALA : null, a.ruolo().gesto(hour), a.ruolo() == Personale.Ruolo.VOLONTARIO ? 66 : 28, a.ruolo() == Personale.Ruolo.VOLONTARIO ? 74 : 60));
			}
		}
		Sala room = rooms.stream().filter(s -> s.stanza() == Stanza.ATTESA_PS).findFirst().orElse(null);
		if (room != null) {
			List<Posto> seats = room.sedie().stream().filter(s -> !s.pezzo().isEmpty()).toList();
			int full = Math.min(TriageSala.presenti(p.id(), day, hour) + 1, Math.max(0, seats.size() - 2));
			for (int k = 0; k < full; k++) {
				Posto at = seats.get(Math.floorMod(k * 5 + (int) (day % seats.size()), seats.size()));
				Storie s = Storie.di(p.id(), day, k, Turni.estate(day));
				out.add(new Uno(at.x() + 0.5, at.y(), at.z() + 0.5, at.way(), true, s.abito, null, s.gesto, 18, 80));
			}
		}
		return out;
	}
}
