package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Who has to leave home for some hours when a wood burns near by (phase 26 [VF-13]): the houses the wind blows the smoke to, one after the other; somebody will not come at once, each for a reason of their own, and what convinces one
 * does not convince another. Nobody is left behind. Pure.
 */
public final class Evacuazione {
	/** Why somebody does not want to come; what one may say, by the same names, is what convinces them. */
	public enum Perche {
		/** They come at once; the hens in the yard; the medicines; the house that is all they have. */
		SUBITO, GALLINE, MEDICINE, CASA
	}

	/** A door: where, the way out of it, why who is behind it does not come. */
	public record Casa(int x, int z, int wx, int wz, Perche perche) {
	}

	/** How far from the fire houses are told; how many doors there are at the most, how far one from the other. */
	static final int LONTANO = 1_300, PORTE = 6, FRA_LORO = 18;

	private Evacuazione() {
	}

	public static List<Casa> di(CityRepository.Loaded data, int x, int z, double wx, double wz, long seed) {
		record Una(Casa casa, double cost) {
		}
		List<Una> all = new ArrayList<>();
		for (int b : data.index().buildings(x - LONTANO, z - LONTANO, x + LONTANO, z + LONTANO)) {
			Building house = data.data().buildings().get(b);
			for (Lot l : house.lots()) {
				if (l.doorX() == Integer.MIN_VALUE) {
					continue;
				}
				double dx = l.doorX() - x, dz = l.doorZ() - z, far = Math.hypot(dx, dz);
				if (far > LONTANO) {
					continue;
				}
				double with = (dx * wx + dz * wz) / Math.max(1, far);
				all.add(new Una(new Casa(l.doorX(), l.doorZ(), 0, 0, Perche.SUBITO), far - 500 * with));
			}
		}
		all.sort(Comparator.comparingDouble(Una::cost));
		List<Casa> out = new ArrayList<>();
		for (Una u : all) {
			Casa c = u.casa;
			if (out.size() >= PORTE) {
				break;
			}
			if (out.stream().anyMatch(o -> Math.hypot(o.x - c.x, o.z - c.z) < FRA_LORO)) {
				continue;
			}
			int[] side = CityTerrain.doorSide(data.data(), data.index(), c.x, c.z);
			if (side == null || !CityTerrain.land(data, side[0], side[1])) {
				continue;
			}
			long h = CityHash.mix(seed ^ c.x * 31L ^ c.z * 131_071L);
			// two in five come at once
			Perche why = Math.floorMod(h, 5L) < 2 ? Perche.SUBITO : Perche.values()[1 + (int) Math.floorMod(h >>> 8, 3L)];
			out.add(new Casa(c.x, c.z, side[0] - c.x, side[1] - c.z, why));
		}
		return List.copyOf(out);
	}

	/** Whether something that is said convinces somebody. */
	public static boolean convince(Casa c, Perche said) {
		return c.perche == Perche.SUBITO || c.perche == said;
	}

	/** Where they are waited for: the square of the comune. */
	public static String raccolta(String comune) {
		return Comuni.of(comune).nome();
	}
}
