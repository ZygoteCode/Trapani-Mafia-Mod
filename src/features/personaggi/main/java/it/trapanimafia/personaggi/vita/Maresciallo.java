package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Ruoli;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.world.signals.Premises;

/**
 * Maresciallo Lo Cascio (P-20) in his office at the station of the Compagnia ({@link Ruoli}): office hours and not shifts, the desk at the back that nobody else takes, a file in his hand or
 * the cup of coffee. What he says to who works for the State is up to the missions and to the investigations.
 */
public final class Maresciallo {
	private Maresciallo() {
	}

	static void register() {
		Programme.register(Maresciallo::duty);
		Seating.desk(Maresciallo::desk);
	}

	/** Whether he is in his office: morning and late afternoon, on Sundays and holidays the morning only. */
	public static boolean hours(long day, double hour) {
		return CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) ? hour >= 9 && hour < 12.5 : hour >= 7.8 && hour < 13.5 || hour >= 15.6 && hour < 20.2;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!ResidentsFeature.maresciallo(r) || !r.work().hasPlace()) {
			return null;
		}
		if (hours(day, hour)) {
			return new Programme.Duty(Activity.WORK, r.work().x(), r.work().z());
		}
		Activity home = hour < 6.6 || hour >= 23 ? Activity.SLEEP : hour >= 13.5 && hour < 15.6 ? Activity.LUNCH : Activity.HOME;
		return new Programme.Duty(home, r.home().doorX(), r.home().doorZ());
	}

	/** The desk farthest from the counter at the door. */
	private static Seating.Desk desk(Premises.Place place) {
		Resident chief = ResidentsFeature.role(Ruoli.MARESCIALLO);
		Premises.Spot spot = chief == null || place.ref() == 0 || place.ref() != chief.work().poiRef() ? null : last(place);
		return spot == null ? null : new Seating.Desk(chief.id(), spot);
	}

	/** The post farthest from the first one, which is that of who keeps the door; null where there is no other. */
	public static Premises.Spot last(Premises.Place place) {
		Premises.Spot door = place.posts().isEmpty() ? null : place.posts().getFirst(), best = null;
		double far = 0;
		for (Premises.Spot s : place.posts()) {
			double d = Math.hypot(s.x() - door.x(), s.z() - door.z());
			if (d > far) {
				far = d;
				best = s;
			}
		}
		return best;
	}

	/** Once a second: his uniform, the cap only on the way, the file or the coffee once he is there. */
	static void tick(long time) {
		Resident chief = ResidentsFeature.role(Ruoli.MARESCIALLO);
		CittadinoEntity e = chief == null || ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(chief.id());
		if (e == null) {
			return;
		}
		if (e.activity() != Activity.WORK) {
			if (e.occasion() == Abito.MARESCIALLO) {
				CitizenAccessories.release(e);
			}
			return;
		}
		long beat = Math.floorMod(time / 20 / 12, 5L);
		boolean coffee = beat == 3;
		if (!e.inPlace()) {
			CitizenAccessories.part(e, Abito.MARESCIALLO, Accessorio.BERRETTO_CARABINIERE, null, null, null);
		} else {
			CitizenAccessories.part(e, Abito.MARESCIALLO, null, coffee ? Accessorio.TAZZINA : Accessorio.FASCICOLO, null, coffee || e.speaking() ? null : Gesto.TAMBURELLA);
			if (beat == 1 && time / 20 % 12 == 2 && !e.speaking()) {
				e.gesture(Gesto.LEVA_OCCHIALI);
			}
		}
	}
}
