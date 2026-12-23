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

/** Where the workshops of a town stand (phase 25 [IT-27, IT-42 to IT-47]). Pure but for the map. */
public final class Laboratorio {
	private Laboratorio() {
	}

	static String nome(String town, Settore trade) {
		return SetUps.FAR + "laboratorio/" + town + "/" + trade.id();
	}

	/** The places round the gardens where a workshop can stand, level and free, the nearest first; each with its front open: none stands before or behind another. */
	static List<int[]> posti(String town) {
		List<int[]> known = POSTI.get(town);
		if (known != null) {
			return known;
		}
		int[] at = Lotti.di(Comuni.of(town)).getFirst();
		List<int[]> found = cerca(town, at);
		if (CityRepository.ready(at[0], at[1]) != null) { // only when the map was there to look at
			POSTI.put(town, found);
		}
		return found;
	}

	/** The places by town, once looked for: they depend only on the map. */
	private static final Map<String, List<int[]>> POSTI = new java.util.concurrent.ConcurrentHashMap<>();

	private static List<int[]> cerca(String town, int[] at) {
		List<int[]> out = new ArrayList<>();
		for (int r = 11; r <= 60; r += 2) {
			for (int k = 0; k < 24; k++) {
				int x = at[0] + 4 + (int) Math.round(r * Math.cos(k * Math.PI / 12)), z = at[1] + 4 + (int) Math.round(r * Math.sin(k * Math.PI / 12)), y = CityTerrain.groundY(x, z);
				if (libero(town, x, z) && CityTerrain.groundY(x + 2, z) == y && CityTerrain.groundY(x, z + 2) == y && CityTerrain.groundY(x - 2, z - 2) == y && CityTerrain.groundY(x + 2, z + 2) == y && out.stream().allMatch(o -> accanto(town, o, x, z))) {
					out.add(new int[] {x, y + 1, z});
				}
			}
		}
		return out;
	}

	/** Whether two places can both be taken: apart, and when they look the same way also side by side. */
	private static boolean accanto(String town, int[] o, int x, int z) {
		int dx = Math.abs(o[0] - x), dz = Math.abs(o[2] - z), way = verso(town, x, z);
		return Math.max(dx, dz) >= 5 && (way != verso(town, o[0], o[2]) || (way % 2 == 0 ? dx : dz) >= 4);
	}

	/** The workshop of a trade: each trade of the town has a place of its own; when a tree is there, one of those nobody has. */
	public static SetUps.SetUp di(String town, Settore trade) {
		int[] at = Lotti.di(Comuni.of(town)).getFirst();
		List<int[]> all = posti(town);
		List<Settore> trades = Settore.del(town);
		int mine = trades.indexOf(trade);
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int k = 0; k < all.size(); k++) {
			if (k == mine || k >= trades.size() && (k - trades.size()) % trades.size() == mine) {
				int[] p = all.get(k);
				places.add(() -> new Pieces().add("laboratorio_" + trade.id(), p[0], p[1], p[2], verso(town, p[0], p[2])).blocks());
			}
		}
		if (places.isEmpty()) {
			places.add(Map::of);
		}
		return new SetUps.SetUp(nome(town, trade), at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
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
