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
		List<int[]> known = it.trapanimafia.world.Preparativi.aparte(POSTI, town, t -> {
			int[] at = Lotti.di(Comuni.of(t)).getFirst();
			CityRepository.at(at[0], at[1]); // the map must be there to look at
			return cerca(t);
		});
		return known == null ? List.of() : known;
	}

	/** Whether one knows where there is room in a town: on the thread of the game, not at the first question. */
	public static boolean noti(String town) {
		posti(town);
		return POSTI.containsKey(town);
	}

	/** The places by town, once looked for: they depend only on the map. */
	private static final Map<String, List<int[]>> POSTI = new java.util.concurrent.ConcurrentHashMap<>();
	/** How far from the plots one looks: near them first, and round the others of the town when the first has houses all about. */
	private static final int VICINO = 60, LONTANO = 150;

	private static List<int[]> cerca(String town) {
		List<int[]> out = new ArrayList<>();
		int need = Settore.del(town).size() + CONSORZIO;
		for (int far : new int[] {VICINO, LONTANO}) {
			for (int[] at : Lotti.di(Comuni.of(town))) {
				if (out.size() >= need) {
					return out;
				}
				for (int r = far == VICINO ? 11 : VICINO + 2; r <= far; r += 2) {
					int steps = far == VICINO ? 24 : 48;
					for (int k = 0; k < steps; k++) {
						int x = at[0] + 4 + (int) Math.round(r * Math.cos(k * 2 * Math.PI / steps)), z = at[1] + 4 + (int) Math.round(r * Math.sin(k * 2 * Math.PI / steps)), y = CityTerrain.groundY(x, z);
						if (CityTerrain.groundY(x + 2, z) == y && CityTerrain.groundY(x, z + 2) == y && CityTerrain.groundY(x - 2, z - 2) == y && CityTerrain.groundY(x + 2, z + 2) == y
								&& libero(town, x, z) && out.stream().allMatch(o -> accanto(town, o, x, z))) {
							out.add(new int[] {x, y + 1, z});
						}
					}
				}
			}
		}
		return out;
	}

	/** Where the map says that one of the workshops of a town is, to look for it when somebody comes near: its first place, or the first plot while the map is not there. */
	static int[] centro(String town, List<int[]> mine) {
		int[] at = mine.isEmpty() ? null : mine.getFirst();
		return at == null ? Lotti.di(Comuni.of(town)).getFirst() : new int[] {at[0], at[2]};
	}

	/** Whether two places can both be taken: apart, and when they look the same way also side by side. */
	private static boolean accanto(String town, int[] o, int x, int z) {
		int dx = Math.abs(o[0] - x), dz = Math.abs(o[2] - z), way = verso(town, x, z);
		return Math.max(dx, dz) >= 5 && (way != verso(town, o[0], o[2]) || (way % 2 == 0 ? dx : dz) >= 4);
	}

	/** The last of the places are for the shop of the farmers' consortium ({@link it.trapanimafia.provincia.attrezzi.ConsorzioAgrario}). */
	private static final int CONSORZIO = 6;

	/** Where the shop of the consortium of a town can stand: the farthest places first, that no workshop takes. */
	public static List<int[]> consorzio(String town) {
		List<int[]> all = posti(town);
		return all.subList(Math.max(Math.min(all.size(), Settore.del(town).size()), all.size() - CONSORZIO), all.size());
	}

	/** The places of a trade: each trade of the town has one of its own; when a tree is there, one of those nobody has. */
	private static List<int[]> posti(String town, Settore trade) {
		List<int[]> all = posti(town), out = new ArrayList<>();
		List<Settore> trades = Settore.del(town);
		int mine = trades.indexOf(trade);
		for (int k = 0; k < Math.max(trades.size(), all.size() - CONSORZIO) && k < all.size(); k++) {
			if (k == mine || k >= trades.size() && (k - trades.size()) % trades.size() == mine) {
				out.add(all.get(k));
			}
		}
		return out;
	}

	/** Where to look for the workshop of a trade. */
	static int[] centro(String town, Settore trade) {
		return centro(town, posti(town, trade));
	}

	/** The workshop of a trade, at the first of its places that is free. */
	public static SetUps.SetUp di(String town, Settore trade) {
		List<int[]> mine = posti(town, trade);
		return pezzo(nome(town, trade), "laboratorio_" + trade.id(), town, mine);
	}

	/** Something as large as a workshop at the first of some places that is free, its door towards the gardens. */
	public static SetUps.SetUp pezzo(String name, String piece, String town, List<int[]> spots) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] p : spots) {
			places.add(() -> new Pieces().add(piece, p[0], p[1], p[2], verso(town, p[0], p[2])).blocks());
		}
		if (places.isEmpty()) {
			places.add(Map::of);
		}
		int[] at = centro(town, spots);
		return new SetUps.SetUp(name, at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	/** Its door looks at the gardens nearest to it, where there is room: 0 north, 1 east, 2 south, 3 west. */
	public static int verso(String town, int x, int z) {
		int[] at = Lotti.di(Comuni.of(town)).stream().min(java.util.Comparator.comparingDouble(p -> Math.hypot(p[0] + 4 - x, p[1] + 4 - z))).orElseThrow();
		int dx = at[0] + Lotti.LARGO / 2 - x, dz = at[1] + Lotti.LUNGO / 2 - z;
		return Math.abs(dx) > Math.abs(dz) ? dx > 0 ? 1 : 3 : dz > 0 ? 2 : 0;
	}

	/** Whether the workshop would be neither on a garden plot nor on a road, nor in somebody's house, nor in the water. */
	static boolean libero(String town, int x, int z) {
		for (int[] plot : Lotti.di(Comuni.of(town))) {
			if (x > plot[0] - 7 && x < plot[0] + Lotti.LARGO + 6 && z > plot[1] - 6 && z < plot[1] + Lotti.LUNGO + 5) {
				return false;
			}
		}
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data != null && data.index().barriers(x - 3, z - 3, x + 3, z + 3).length > 0) {
			return false;
		}
		for (int dx = -3; data != null && dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				if (StreetLevels.pick(data.data(), data.index(), x + dx, z + dz, true).road() >= 0 || CityTerrain.built(data.data(), data.index(), x + dx, z + dz) || !CityTerrain.land(data, x + dx, z + dz)) {
					return false;
				}
			}
		}
		return true;
	}
}
