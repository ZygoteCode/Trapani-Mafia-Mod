package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.Traslochi;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

import java.util.Comparator;
import java.util.Set;
import java.util.UUID;

/**
 * Somebody of the barracks is moved elsewhere (phase 28 [FA-24]): about three in a hundred a year, the boxes on the pavement and the van before the door as for everybody who leaves ({@link Traslochi}); their house is free for who comes. Those
 * who arrive from other places in uniform are among the newcomers of the town already. Pure.
 */
final class Trasferimenti {
	/** On the second of the two days of the year on which somebody leaves always, on the first one year in five. */
	private static final int SEMPRE = 27, OGNI = 5;

	private Trasferimenti() {
	}

	static void register() {
		Traslochi.comandato = Trasferimenti::comandato;
	}

	/** Who has the order on a day: young, on their own, with no family of a player; null when nobody has. */
	static Resident comandato(Census census, long day, Set<UUID> kept) {
		if (CityCalendar.cycleDay(day) != SEMPRE && Math.floorMod(CityHash.mix(day * 0x7A5FL), (long) OGNI) != 0) {
			return null;
		}
		return census.residents().stream().filter(r -> r.alive && r.profession() == Profession.MILITARE && r.identity().age() >= 21 && r.identity().age() <= 42 && r.home() != null && r.family().spouse() == null && r.family().children().isEmpty() && !kept.contains(r.id())
				&& !census.roles().containsValue(r.id())).min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x3D17L))).orElse(null);
	}
}
