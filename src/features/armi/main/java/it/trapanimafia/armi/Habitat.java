package it.trapanimafia.armi;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.Campagna;

/** What a piece of country is for an animal (phase 29 [AR-23]): the names are those of {@code armi/fauna.json}. Pure, but for the map it reads. */
final class Habitat {
	private Habitat() {
	}

	/** The habitat of a column, or null where nobody of them lives: a town, a road, the water. */
	static String di(int x, int z) {
		CityRepository.Loaded l = CityRepository.at(x, z);
		if (l == null || !l.data().landMask().isLand(x, z) || CityTerrain.built(l.data(), l.index(), x, z)) {
			return null;
		}
		for (int w : l.index().roads(x - 3, z - 3, x + 3, z + 3)) {
			var way = l.data().roads().get(w);
			if (way.kind().carriesCars() && way.line().distance(x * 10 + 5, z * 10 + 5) < way.widthDm() / 2.0 + 15) {
				return null;
			}
		}
		boolean steep = Math.abs(CityTerrain.terrainY(x - 6, z) - CityTerrain.terrainY(x + 6, z)) + Math.abs(CityTerrain.terrainY(x, z - 6) - CityTerrain.terrainY(x, z + 6)) > 6;
		Campagna.Uso use = Campagna.colonna(l.data(), l.index(), x, z, steep).uso();
		if (use == null) {
			return null;
		}
		String out = switch (use) {
			case BOSCO -> "bosco";
			case ULIVETO, FRUTTETO, AGRUMETO -> "oliveto";
			case GRANO, MAGGESE, VIGNA, ALBERELLO, MELONI, POMODORI -> "stoppie";
			case PASCOLO, SULLA -> "prato";
			case INCOLTO, MACCHIA -> "macchia";
			case NUDO -> "rocce";
			default -> null;
		};
		return steep && out != null && !out.equals("bosco") && !out.equals("oliveto") ? "rocce" : out;
	}
}
