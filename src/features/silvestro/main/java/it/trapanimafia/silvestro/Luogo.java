package it.trapanimafia.silvestro;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/**
 * What a point of the map is for somebody who has a match in his hand (phase 31 [CB-8, CB-23, CB-32]): near a church, a hospital or a school nothing that bangs, among dry grass and trees nothing at all, by a petrol station nothing at all.
 * From the map alone. Pure.
 */
final class Luogo {
	enum Che {
		LIBERO, CHIESA, OSPEDALE, SCUOLA, CAMPOSANTO, SECCO, CARBURANTE, ACQUA;

		String key() {
			return "trapani_mafia.silvestro.dove." + name().toLowerCase(Locale.ROOT);
		}
	}

	/** How far one keeps from each, in blocks: what bangs, and what only gives light. */
	private static final int OSPEDALE = 70, CHIESA = 26, SCUOLA = 18, BENZINA = 40, LUCE = 3;
	/** What burns: fields, orchards, scrub, woods. A lawn does not. */
	private static final Set<AreaKind> SECCHE = EnumSet.of(AreaKind.FARMLAND, AreaKind.VINEYARD, AreaKind.ORCHARD, AreaKind.OLIVE_GROVE, AreaKind.CITRUS_GROVE, AreaKind.MEADOW, AreaKind.SCRUB, AreaKind.FOREST, AreaKind.WETLAND);
	/** Where there is nobody about: no house as far as this. */
	static final int ISOLATO = 60;

	private Luogo() {
	}

	private static double lontano(Building b, int x, int z) {
		return b.shape().containsBlock(x, z) ? 0 : b.shape().distanceToEdge(x * 10 + 5, z * 10 + 5) / 10;
	}

	/** What is in the way there of something that bangs, or that does not. */
	static Che di(double px, double pz, boolean bangs) {
		int x = (int) Math.floor(px), z = (int) Math.floor(pz);
		CityRepository.Loaded l = CityRepository.at(x, z);
		if (l == null || !l.data().landMask().isLand(x, z)) {
			return Che.ACQUA;
		}
		for (int a : l.index().areas(x, z, x, z)) {
			var area = l.data().areas().get(a);
			if ((area.kind() == AreaKind.CEMETERY || SECCHE.contains(area.kind())) && area.shape().containsBlock(x, z)) {
				return area.kind() == AreaKind.CEMETERY ? Che.CAMPOSANTO : Che.SECCO;
			}
		}
		int reach = bangs ? OSPEDALE : BENZINA;
		Che found = Che.LIBERO;
		for (int b : l.index().buildings(x - reach, z - reach, x + reach, z + reach)) {
			Building house = l.data().buildings().get(b);
			BuildingKind k = house.kind();
			if (k == BuildingKind.HOSPITAL && lontano(house, x, z) < (bangs ? OSPEDALE : LUCE)) {
				return Che.OSPEDALE;
			}
			if (k.isReligious() && lontano(house, x, z) < (bangs ? CHIESA : LUCE)) {
				found = Che.CHIESA;
			} else if (found == Che.LIBERO && k == BuildingKind.SCHOOL && lontano(house, x, z) < (bangs ? SCUOLA : LUCE)) {
				found = Che.SCUOLA;
			}
		}
		for (int p : l.index().pois(x - reach, z - reach, x + reach, z + reach)) {
			Poi one = l.data().pois().get(p);
			double far = Math.hypot(one.blockX() - x, one.blockZ() - z);
			if (one.kind() == PoiKind.FUEL && far < BENZINA) {
				return Che.CARBURANTE;
			}
			if (bangs && one.kind() == PoiKind.HOSPITAL && far < OSPEDALE) {
				return Che.OSPEDALE;
			}
			if (bangs && found == Che.LIBERO && one.kind() == PoiKind.PLACE_OF_WORSHIP && far < CHIESA) {
				found = Che.CHIESA;
			}
		}
		return found;
	}

	/** Whether there is no house about. */
	static boolean isolato(double px, double pz) {
		int x = (int) Math.floor(px), z = (int) Math.floor(pz);
		CityRepository.Loaded l = CityRepository.at(x, z);
		if (l == null) {
			return true;
		}
		for (int b : l.index().buildings(x - ISOLATO, z - ISOLATO, x + ISOLATO, z + ISOLATO)) {
			if (lontano(l.data().buildings().get(b), x, z) < ISOLATO) {
				return false;
			}
		}
		return true;
	}
}
