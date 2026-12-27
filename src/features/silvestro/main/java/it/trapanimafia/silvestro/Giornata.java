package it.trapanimafia.silvestro;

import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.SanSilvestro.Fase;
import it.trapanimafia.events.TeleDrepano;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How a town lives those two days (phase 31 [CB-14, CB-16, CB-37]): on the thirty-first everybody shops in the morning, the fish first, then home to cook, and nobody in the streets while somebody speaks on television; on the first it is
 * silent until ten, and then there is a long lunch. Asked after everything else one has to do. Pure but for the map.
 */
final class Giornata {
	private static final Set<PoiKind> SPESA = EnumSet.of(PoiKind.FISHMONGER, PoiKind.BAKERY, PoiKind.PASTRY, PoiKind.GREENGROCER, PoiKind.BUTCHER, PoiKind.SUPERMARKET, PoiKind.MARKETPLACE);
	/** The shops one goes to from a door: their columns. */
	private static final Map<Long, List<int[]>> VICINI = new ConcurrentHashMap<>();

	private Giornata() {
	}

	static void clear() {
		VICINI.clear();
	}

	static void register() {
		Programme.register(Giornata::va);
		Paesani.register(Giornata::va);
	}

	private static List<int[]> negozi(int x, int z) {
		return VICINI.computeIfAbsent((long) (x >> 5) << 32 | (z >> 5) & 0xFFFFFFFFL, k -> {
			CityRepository.Loaded l = CityRepository.ready(x, z);
			return l == null ? List.of() : Luoghi.vicini(l, x, z, 650, SPESA::contains).stream().filter(p -> p.building() >= 0).limit(9).map((Poi p) -> new int[] {p.blockX(), p.blockZ()}).toList();
		});
	}

	/** Who works while the others get ready: they do as on any day. */
	private static boolean lavora(Resident r) {
		return switch (r.profession().schedule()) {
			case SHIFT, SHOP, SHOP_EARLY, BAKERY, MARKET, RESTAURANT, CHURCH, FISHING, CASERMA -> true;
			default -> r.profession().lawEnforcement();
		};
	}

	static Programme.Duty va(Resident r, long day, double hour) {
		Fase f = SanSilvestro.di(day);
		if (f != Fase.SILVESTRO && f != Fase.PRIMO) {
			return null;
		}
		int age = r.identity().age();
		long own = CityHash.mix(r.id().getLeastSignificantBits() ^ day * 409);
		int roll = (int) Math.floorMod(own, 100L), x = r.home().doorX(), z = r.home().doorZ();
		double late = (own >>> 8 & 63) / 63.0;
		if (f == Fase.PRIMO) {
			double h = SanSilvestro.daMezzanotte(day, hour);
			if (!lavora(r) && hour >= 2.4 && hour < 9.3 + 1.6 * late) {
				return new Programme.Duty(Activity.SLEEP, x, z); // three hours later than on any other day
			}
			return hour >= 12.6 && hour < 15.4 && !lavora(r) ? new Programme.Duty(Activity.LUNCH, x, z) : Double.isNaN(h) || h > 0.9 || age < 6 ? null : new Programme.Duty(Activity.HOME, x, z);
		}
		if (hour >= TeleDrepano.DISCORSO - 0.05 && hour < TeleDrepano.FINE_DISCORSO && !lavora(r) && roll < 88) {
			return new Programme.Duty(Activity.HOME, x, z); // ten minutes in which there is nobody about
		}
		if (lavora(r)) {
			return null;
		}
		if (hour >= 8.2 && hour < 12.9 && age >= 18 && roll < 70) { // two shops, one after the other, and a word with whoever is in the queue
			List<int[]> shops = negozi(x, z);
			double at = 8.2 + 2.2 * late, second = at + 0.9 + 0.5 * ((own >>> 15 & 31) / 31.0);
			if (!shops.isEmpty() && (hour >= at && hour < at + 0.7 || hour >= second && hour < second + 0.7)) {
				int[] one = shops.get((int) Math.floorMod((own >>> 21) + (hour >= second ? 3 : 0), (long) shops.size()));
				return new Programme.Duty(Activity.VISIT, one[0], one[1]);
			}
		}
		if (hour >= 14 && hour < 17 && age >= 18 && roll < 62 && r.profession().schedule() != Profession.Schedule.STUDENT) {
			return new Programme.Duty(Activity.HOME, x, z); // it takes an afternoon
		}
		return hour >= 19.8 && hour < 22 && roll < 85 || hour >= 22 && age >= 6 ? new Programme.Duty(Activity.HOME, x, z) : null; // at table, and awake until midnight
	}
}
