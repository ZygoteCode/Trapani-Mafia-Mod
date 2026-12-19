package it.trapanimafia.world.signals;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.List;

/** The balconies of a house where somebody can look out on the street, read from the same plan the generator builds. Pure; a large building takes some tenths of a second. */
public final class Balconi {
	private Balconi() {
	}

	/** Where one stands on the balconies of a lot over the street, the lowest first: the cell of the feet, and the way one looks out. */
	public static List<Spot> of(CityData data, CityIndex index, int b, int lot) {
		List<Spot> out = new ArrayList<>();
		Building bd = data.buildings().get(b);
		House house = Facades.grammar(bd.kind()) ? Houses.of(data, index, b) : null;
		if (house == null) {
			return out;
		}
		int ground = CityTerrain.lotY(data, index, b, lot);
		for (Fronts.Front f : house.fronts.all) {
			if (f.lot != lot || f.yard) {
				continue;
			}
			Facades.Sheet sheet = house.sheet(f);
			for (int c = 0; c < f.length(); c++) {
				for (int y = 3; y < sheet.out[c].length - 1; y++) {
					// the middle of the balcony, where the railing has no end
					if (slab(sheet.out[c][y]) && sheet.out[c][y + 1] != null && (sheet.out[c][y + 1].contains("est=false,ovest=false") || c == f.door)) {
						int way = f.side.dz < 0 ? 0 : f.side.dx > 0 ? 1 : f.side.dz > 0 ? 2 : 3;
						out.add(new Spot(f.x(c) + f.side.dx, ground + y + 1, f.z(c) + f.side.dz, way, false));
					}
				}
			}
		}
		out.sort(java.util.Comparator.comparingInt(Spot::y).thenComparingInt(Spot::x).thenComparingInt(Spot::z));
		return out;
	}

	private static boolean slab(String piece) {
		return piece != null && (piece.startsWith("trapani_mafia:lastra_balcone") || piece.startsWith("trapani_mafia:soletta_balcone"));
	}
}
