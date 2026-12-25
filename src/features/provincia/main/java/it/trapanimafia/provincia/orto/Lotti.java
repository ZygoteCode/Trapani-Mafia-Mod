package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Where the plots of a town are (phase 25 [IT-1]): some level grass at the edge of it, not far from a road; four plots, each with three rows of four beds, the tank, the box of the compost, the low fence and
 * the sign by the gap one goes in by. Pure but for the map.
 */
public final class Lotti {
	public static final int QUANTI = 4;
	/** A plot from fence to fence; the first bed from its corner; the beds are in rows with a step between them. */
	public static final int LARGO = 9, LUNGO = 8;
	static final int FILE = 3, PER_FILA = 4;
	private static final Map<String, List<int[]>> TROVATI = read();

	private Lotti() {
	}

	/**
	 * The corners of the plots of a town, the nearest to the town hall first. Looked for once on the map of the province, which takes seconds, and kept as data ({@code orto/lotti.json}, written by
	 * OrtoTest with TRAPANI_ORTI=1).
	 */
	public static List<int[]> di(Comuni.Profilo c) {
		return TROVATI.getOrDefault(c.id(), List.of());
	}

	private static Map<String, List<int[]>> read() {
		Map<String, List<int[]>> out = new java.util.HashMap<>();
		try (java.io.InputStream in = Lotti.class.getResourceAsStream("/data/trapani_mafia/orto/lotti.json")) {
			if (in == null) {
				return out;
			}
			com.google.gson.JsonObject all = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
			all.entrySet().forEach(e -> {
				List<int[]> plots = new ArrayList<>();
				e.getValue().getAsJsonArray().forEach(p -> plots.add(new int[] {p.getAsJsonArray().get(0).getAsInt(), p.getAsJsonArray().get(1).getAsInt()}));
				out.put(e.getKey(), List.copyOf(plots));
			});
			return Map.copyOf(out);
		} catch (java.io.IOException e) {
			throw new IllegalStateException("unreadable data: orto/lotti.json", e);
		}
	}

	/** All the plots of a town as they would be with nobody but the pensioners in them: for the pictures. */
	public static List<SetUps.SetUp> diTutti(Comuni.Profilo c, long day) {
		List<int[]> plots = di(c);
		List<SetUps.SetUp> out = new ArrayList<>();
		for (int k = 0; plots != null && k < plots.size(); k++) {
			out.add(lotto(c.id(), k, plots.get(k), k == 3 ? Orto.incolto(c.id(), k) : Orto.vicino(c.id(), k, day), k == 0 ? "scannaturu_fresco" : k == 1 ? "graticcio_pomodori" : "", k < 2, k == 1));
		}
		return out;
	}

	/** Looks for them round a place. */
	static List<int[]> trova(int x, int z) {
		List<int[]> out = new ArrayList<>();
		for (int pass = 0; pass < 4 && out.size() < QUANTI; pass++) { // grass first; then any field; then farther from one another
			double apart = pass < 2 ? 160 : 1_200;
			for (int r = 60; r <= 2_300 && out.size() < QUANTI; r += 14) {
				int steps = Math.max(8, r / 9);
				for (int k = 0; k < steps && out.size() < QUANTI; k++) {
					double a = k * Math.PI * 2 / steps;
					int px = x + (int) Math.round(Math.cos(a) * r), pz = z + (int) Math.round(Math.sin(a) * r);
					if (out.stream().allMatch(o -> Math.abs(o[0] - px) >= LARGO + 1 || Math.abs(o[1] - pz) >= LUNGO + 1) && (out.isEmpty() || Math.hypot(out.getFirst()[0] - px, out.getFirst()[1] - pz) < apart) && buono(px, pz, pass % 2 == 1)) {
						out.add(new int[] {px, pz});
						if (out.size() < QUANTI) { // the others beside it, if there is room
							for (int[] d : new int[][] {{LARGO + 2, 0}, {0, LUNGO + 2}, {-LARGO - 2, 0}, {0, -LUNGO - 2}, {LARGO + 2, LUNGO + 2}, {-LARGO - 2, -LUNGO - 2}}) {
								int nx = px + d[0], nz = pz + d[1];
								if (out.size() < QUANTI && out.stream().allMatch(o -> Math.abs(o[0] - nx) >= LARGO + 1 || Math.abs(o[1] - nz) >= LUNGO + 1) && buono(nx, nz, pass % 2 == 1)) {
									out.add(new int[] {nx, nz});
								}
							}
						}
					}
				}
			}
		}
		return List.copyOf(out);
	}

	/** Whether a plot fits: all level, grass, nothing built, no road through it. */
	private static boolean buono(int x, int z, boolean fields) {
		CityRepository.Loaded data = CityRepository.ready(x, z);
		if (data == null) {
			return false;
		}
		int y = CityTerrain.groundY(x, z);
		for (int dx = 0; dx <= LARGO; dx += 3) {
			for (int dz = 0; dz <= LUNGO; dz += 2) {
				if (CityTerrain.groundY(x + dx, z + dz) != y) {
					return false;
				}
			}
		}
		for (int dx = -1; dx <= LARGO + 1; dx += 2) {
			for (int dz = -1; dz <= LUNGO + 1; dz += 3) {
				if (!erba(data, x + dx, z + dz, fields) || CityTerrain.built(data.data(), data.index(), x + dx, z + dz) || !CityTerrain.land(data, x + dx, z + dz)) {
					return false;
				}
			}
		}
		CityIndex index = data.index();
		for (int k : index.roads(x - 3, z - 3, x + LARGO + 3, z + LUNGO + 3)) {
			var road = data.data().roads().get(k);
			if (road.line().distance((x + LARGO / 2) * 10, (z + LUNGO / 2) * 10) < 70 + road.widthDm() / 2.0) {
				return false;
			}
		}
		return index.barriers(x - 1, z - 1, x + LARGO + 1, z + LUNGO + 1).length == 0;
	}

	private static boolean erba(CityRepository.Loaded data, int x, int z, boolean fields) {
		Area best = null;
		for (int k : data.index().areas(x, z, x, z)) {
			Area a = data.data().areas().get(k);
			if ((best == null || a.kind().priority() > best.kind().priority()) && a.shape().containsBlock(x, z)) {
				best = a;
			}
		}
		AreaKind kind = best == null ? null : best.kind();
		return kind == AreaKind.GRASS || kind == AreaKind.MEADOW || kind == AreaKind.SCRUB || fields && (kind == null || kind == AreaKind.FARMLAND || kind == AreaKind.GARDEN);
	}

	static String nome(String town, int plot) {
		return SetUps.FAR + "orto/" + town + "/" + plot;
	}

	/** Where a bed is, from the corner of the plot. */
	static int[] cella(int k) {
		return new int[] {2 + k % PER_FILA, 1 + k / PER_FILA * 2};
	}

	/** A plot with its beds as they are. A little further on where a tree is in the way. */
	public static SetUps.SetUp lotto(String town, int plot, int[] at, List<Orto.Cella> beds, String board, boolean let) {
		return lotto(town, plot, at, beds, board, let, false);
	}

	/** @param shed whether who has it has put a shed for the tools there */
	public static SetUps.SetUp lotto(String town, int plot, int[] at, List<Orto.Cella> beds, String board, boolean let, boolean shed) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] shift : new int[][] {{0, 0}, {1, 0}, {0, 1}, {-1, 0}, {0, -1}, {2, 1}, {-2, -1}, {3, 0}, {0, 3}, {-4, 0}, {0, -4}, {6, 0}, {0, 7}, {-7, 0}, {0, -8}, {8, 8}, {-8, -8}}) {
			places.add(() -> pezzi(at[0] + shift[0], at[1] + shift[1], beds, board, let, shed).blocks());
		}
		return new SetUps.SetUp(nome(town, plot), at[0], at[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static Pieces pezzi(int x, int z, List<Orto.Cella> beds, String board, boolean let, boolean shed) {
		Pieces p = new Pieces();
		int y = CityTerrain.groundY(x, z) + 1;
		p.add("cartello_orto", x, y, z, 0); // the first block of the plot is always the sign: from it one knows the rest
		for (int k = 0; k < beds.size(); k++) {
			int[] c = cella(k);
			p.add(Orto.pezzo(beds.get(k)), x + c[0], y, z + c[1], 0);
		}
		p.add("cisterna_orto", x + 7, y, z + 1, 3).add("compostiera", x + 7, y, z + 4, 0);
		if (let) { // who has a plot has a corner for the summer: the pot on its bricks, the board for what dries
			p.add("quadara", x + 9, y, z + 5, 1);
			p.add(board.isEmpty() ? "tavolo_lungo" : board, x + 9, y, z + 2, 1);
		}
		if (shed) { // against the fence at the end, its doors on the beds
			p.add("capanno_orto", x + 8, y, z + 6, 0);
		}
		for (int k = 1; k <= LARGO; k++) {
			if (k != 1) {
				p.add("recinto_canne", x + k, y, z, 0);
			}
			p.add("recinto_canne", x + k, y, z + LUNGO - 1, 2);
		}
		return p;
	}

	/** Which bed a block of a plot is, from its first block; -1 for none. */
	static int quale(BlockPos sign, BlockPos at) {
		int dx = at.getX() - sign.getX(), dz = at.getZ() - sign.getZ();
		for (int k = 0; k < Orto.CELLE; k++) {
			int[] c = cella(k);
			if (c[0] == dx && c[1] == dz) {
				return k;
			}
		}
		return -1;
	}
}
