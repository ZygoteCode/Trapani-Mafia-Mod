package it.trapanimafia.provincia.impresa;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.orto.Lotti;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Where the workshop of the preserves of a town stands (phase 25 [IT-27]). Pure but for the map. */
public final class Laboratorio {
	private Laboratorio() {
	}

	static String nome(String town) {
		return SetUps.FAR + "laboratorio/" + town;
	}

	/** It stands beside the garden plots of the town, at the first place with room. */
	public static SetUps.SetUp di(String town) {
		int[] at = Lotti.di(Comuni.of(town)).getFirst();
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int r = 11; r <= 60; r += 2) {
			for (int k = 0; k < 16; k++) {
				int x = at[0] + 4 + (int) Math.round(r * Math.cos(k * Math.PI / 8)), z = at[1] + 4 + (int) Math.round(r * Math.sin(k * Math.PI / 8)), y = CityTerrain.groundY(x, z);
				if (libero(town, x, z) && CityTerrain.groundY(x + 2, z) == y && CityTerrain.groundY(x, z + 2) == y && CityTerrain.groundY(x - 2, z - 2) == y && CityTerrain.groundY(x + 2, z + 2) == y) {
					places.add(() -> new Pieces().add("laboratorio_conserve", x, y + 1, z, verso(town, x, z)).blocks());
				}
			}
		}
		if (places.isEmpty()) {
			places.add(Map::of);
		}
		return new SetUps.SetUp(nome(town), at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	/** Its door looks at the gardens, where there is room: 0 north, 1 east, 2 south, 3 west. */
	static int verso(String town, int x, int z) {
		int[] at = Lotti.di(Comuni.of(town)).getFirst();
		int dx = at[0] + Lotti.LARGO / 2 - x, dz = at[1] + Lotti.LUNGO / 2 - z;
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	/** Whether the workshop would be neither on a garden plot nor on a road. */
	static boolean libero(String town, int x, int z) {
		for (int[] plot : Lotti.di(Comuni.of(town))) {
			if (x > plot[0] - 7 && x < plot[0] + Lotti.LARGO + 6 && z > plot[1] - 6 && z < plot[1] + Lotti.LUNGO + 5) {
				return false;
			}
		}
		CityRepository.Loaded data = CityRepository.ready(x, z);
		for (int dx = -3; data != null && dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				if (StreetLevels.pick(data.data(), data.index(), x + dx, z + dz, true).road() >= 0) {
					return false;
				}
			}
		}
		return true;
	}
}
