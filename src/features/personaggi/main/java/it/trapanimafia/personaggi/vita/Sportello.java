package it.trapanimafia.personaggi.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Trade;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The people of the antiracket desk (P-22): a lawyer, a teacher, somebody who is retired, some at a time, with the sash of the association, in the hours it is open. Who comes in to report
 * finds somebody there.
 */
public final class Sportello {
	private static final int ALL = 6, AT_ONCE = 2;
	private static Object of;
	private static List<UUID> people = List.of();

	private Sportello() {
	}

	static void register() {
		Programme.register(Sportello::duty);
	}

	/** Whether the desk is open (as {@link it.trapanimafia.world.live.LotLife} has its shutter). */
	public static boolean hours(long day, double hour) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && (hour >= 9 && hour < 13 || hour >= 16 && hour < 19);
	}

	/** Where it is, or null. */
	public static OurPlaces.Place place() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : OurPlaces.all(city.data(), city.index()).stream().filter(p -> p.trade() == Trade.ANTIRACKET).findFirst().orElse(null);
	}

	private static List<UUID> people() {
		var census = ResidentsFeature.census();
		if (census != of) {
			of = census;
			people = census == null ? List.of() : census.residents().stream().filter(Sportello::would).sorted(Comparator.comparing(Resident::id)).limit(ALL).map(Resident::id).toList();
		}
		return people;
	}

	private static boolean would(Resident r) {
		int age = r.identity().age();
		return r.alive && r.faction.isEmpty() && switch (r.profession()) {
			case AVVOCATO, INSEGNANTE -> true;
			case PENSIONATO -> age < 74;
			default -> false;
		};
	}

	/** Who is there on a day: two of them, by turns. */
	static boolean on(UUID who, long day) {
		int k = people().indexOf(who), n = people.size();
		return k >= 0 && Math.floorMod(k - day * AT_ONCE, (long) n) < AT_ONCE;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (!hours(day, hour) || !on(r.id(), day)) {
			return null;
		}
		OurPlaces.Place at = place();
		return at == null ? null : new Programme.Duty(Activity.WORK, at.doorX(), at.doorZ());
	}

	/** Whether somebody is at the desk now, for who comes to ask. */
	public static boolean serves(CittadinoEntity e) {
		return e.occasion() == Abito.VOLONTARIO_SPALLA && e.arrived();
	}

	/** Once a second: the sash on who is on duty, the leaflets in hand. */
	static void tick(long day, double hour) {
		for (UUID id : people()) {
			CittadinoEntity e = ResidentsFeature.director() == null ? null : ResidentsFeature.director().entityOf(id);
			if (e == null) {
				continue;
			}
			OurPlaces.Place at = hours(day, hour) && on(id, day) ? place() : null;
			Resident r = e.resident();
			if (at != null && r != null && r.activity == Activity.WORK && r.targetX == at.doorX() && r.targetZ == at.doorZ()) {
				boolean first = people.indexOf(id) % 2 == 0;
				CitizenAccessories.part(e, Abito.VOLONTARIO_SPALLA, null, e.arrived() ? first ? Accessorio.OPUSCOLO : Accessorio.FASCICOLO : null, null, null);
				if (e.arrived() && first && !e.speaking() && e.getRandom().nextInt(14) == 0) {
					e.gesture(Gesto.PORGE);
				}
			} else if (e.occasion() == Abito.VOLONTARIO_SPALLA) {
				CitizenAccessories.release(e);
			}
		}
	}
}
