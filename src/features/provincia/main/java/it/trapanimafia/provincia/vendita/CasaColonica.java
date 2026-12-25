package it.trapanimafia.provincia.vendita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.provincia.podere.Particella;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * The farmhouse with the rooms to let (phase 25 [IT-33]): a low house of tufa, three rooms in a row each with its door on the yard, the old tiles, the pergola and the long table under it. Where it can
 * stand on each farm that is for sale is found once on the map ({@link #trova}, CampagnaInPaeseTest writes podere/case.json) and kept as data. Pure but for the map.
 */
public final class CasaColonica {
	/** How wide it is, how deep, how deep the pergola before it, and the bare yard before the pergola. */
	public static final int LARGA = 13, FONDA = 5, PERGOLA = 3, AIA = 2;
	/** How far the ground under it can go up and down. */
	private static final int PENDIO = 2;
	private static final Map<String, List<int[]>> POSTI = read();

	private CasaColonica() {
	}

	private static Map<String, List<int[]>> read() {
		Map<String, List<int[]>> out = new TreeMap<>();
		try (var in = CasaColonica.class.getResourceAsStream("/data/trapani_mafia/podere/case.json")) {
			if (in != null) {
				JsonObject all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : all.entrySet()) {
					List<int[]> some = new ArrayList<>();
					for (JsonElement one : e.getValue().getAsJsonArray()) {
						JsonArray a = one.getAsJsonArray();
						some.add(new int[] {a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()});
					}
					out.put(e.getKey(), some);
				}
			}
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return out;
	}

	/** Where it can stand on a farm: the left corner of its front, seen from inside, and the way it looks; empty where there is no room. */
	public static List<int[]> posti(String farm) {
		return POSTI.getOrDefault(farm, List.of());
	}

	/** A column of the house: so many steps along the front, so many out of it (the front wall is 0, the pergola from 1, the rooms below 0). */
	private static BlockPos cella(int x, int z, int way, int along, int out) {
		Direction front = Pieces.way(way);
		return new BlockPos(x, 0, z).relative(front.getClockWise(), along).relative(front, out);
	}

	/** The highest ground under it: there is the yard, and the floor is a step up. */
	private static int cortile(int x, int z, int way) {
		int top = Integer.MIN_VALUE;
		for (int u = -1; u <= LARGA; u++) {
			for (int f = 1 - FONDA; f <= PERGOLA + AIA; f++) {
				BlockPos c = cella(x, z, way, u, f);
				top = Math.max(top, CityTerrain.groundY(c.getX(), c.getZ()));
			}
		}
		return top;
	}

	// ------------------------------------------------------------------ looking for its place

	/** The places about the gate where it could stand as far as the map knows, the best first: level, free, rather on one's own land and looking at the road. The trees one sees only on the ground. */
	public static List<int[]> trova(Particella p) {
		CityRepository.Loaded data = CityRepository.ready(p.cx(), p.cz());
		if (data == null) {
			return List.of();
		}
		Polygon2 land = p.bordi();
		CityLocator.StreetHit road = CityLocator.nearestStreet(data, p.cx(), p.cz(), 70);
		List<double[]> all = new ArrayList<>();
		for (int dx = -46; dx <= 46; dx += 2) {
			for (int dz = -46; dz <= 46; dz += 2) {
				if (Math.hypot(dx, dz) > 46) {
					continue;
				}
				for (int way = 0; way < 4; way++) {
					int x = p.cx() + dx, z = p.cz() + dz;
					BlockPos middle = cella(x, z, way, LARGA / 2, 0);
					double gate = Math.hypot(middle.getX() - p.cx(), middle.getZ() - p.cz());
					if (gate < 13 || !piano(x, z, way) || !libero(data, x, z, way)) {
						continue;
					}
					boolean mine = land != null && land.containsBlock(middle.getX(), middle.getZ());
					Direction front = Pieces.way(way);
					double looks = road == null ? 0 : front.getStepX() * (road.x() - middle.getX()) + front.getStepZ() * (road.z() - middle.getZ());
					all.add(new double[] {gate + (mine ? 0 : 14) + (looks > 0 ? 0 : 8), x, z, way});
				}
			}
		}
		all.sort(java.util.Comparator.comparingDouble(a -> a[0]));
		return all.stream().map(a -> new int[] {(int) a[1], (int) a[2], (int) a[3]}).toList();
	}

	private static boolean piano(int x, int z, int way) {
		int low = Integer.MAX_VALUE, high = Integer.MIN_VALUE;
		for (int u : new int[] {-1, LARGA, LARGA / 2, 3, 9}) { // the corners first: most places are given up there
			for (int f : new int[] {1 - FONDA, PERGOLA + AIA, 0}) {
				BlockPos c = cella(x, z, way, u, f);
				int y = CityTerrain.groundY(c.getX(), c.getZ());
				low = Math.min(low, y);
				high = Math.max(high, y);
				if (high - low > PENDIO) {
					return false;
				}
			}
		}
		for (int u = -1; u <= LARGA; u++) {
			for (int f = 1 - FONDA; f <= PERGOLA + AIA; f++) {
				BlockPos c = cella(x, z, way, u, f);
				int y = CityTerrain.groundY(c.getX(), c.getZ());
				low = Math.min(low, y);
				high = Math.max(high, y);
			}
		}
		return high - low <= PENDIO;
	}

	private static boolean libero(CityRepository.Loaded data, int x, int z, int way) {
		for (int u = -2; u <= LARGA + 1; u += u == -2 ? 1 : 2) {
			for (int f = -FONDA; f <= PERGOLA + AIA + 1; f += 2) {
				BlockPos c = cella(x, z, way, u, f);
				if (!CityTerrain.land(data, c.getX(), c.getZ()) || CityTerrain.built(data.data(), data.index(), c.getX(), c.getZ()) || StreetLevels.pick(data.data(), data.index(), c.getX(), c.getZ(), true).road() >= 0) {
					return false;
				}
			}
		}
		return true;
	}

	// ------------------------------------------------------------------ building it

	/** How it is: how many of its rooms have been furnished, whether the works are over, whether the plate with the code is up. */
	public record Aspetto(int camere, boolean finita, boolean targa) {
	}

	public static String nome(String farm) {
		return SetUps.FAR + "casa_colonica/" + farm;
	}

	/** The house of a farm at the first of its places that is free; null where there is none. */
	public static SetUps.SetUp cosa(String farm, Aspetto how) {
		List<int[]> spots = posti(farm);
		if (spots.isEmpty()) {
			return null;
		}
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] s : spots) {
			places.add(() -> blocchi(s[0], s[1], s[2], how));
		}
		return new SetUps.SetUp(nome(farm), spots.getFirst()[0], spots.getFirst()[1], 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static final class Opera {
		final Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
		final int x, z, way, base;

		Opera(int x, int z, int way) {
			this.x = x;
			this.z = z;
			this.way = way;
			this.base = cortile(x, z, way);
		}

		BlockPos at(int along, int out, int up) {
			return cella(x, z, way, along, out).atY(base + up);
		}

		void mette(Block b, int along, int out, int up) {
			mette(b.defaultBlockState(), along, out, up);
		}

		void mette(BlockState s, int along, int out, int up) {
			blocks.put(at(along, out, up), s);
		}

		void pezzo(String id, int along, int out, int up, int turn) {
			BlockPos c = at(along, out, up);
			blocks.putAll(new Pieces().add(id, c.getX(), c.getY(), c.getZ(), way + turn & 3).blocks());
		}

		/** What is missing between the ground and the yard. */
		void riempie(Block b, int along, int out) {
			BlockPos c = cella(x, z, way, along, out);
			for (int y = CityTerrain.groundY(c.getX(), c.getZ()) + 1; y <= base; y++) {
				blocks.put(c.atY(y), b.defaultBlockState());
			}
		}
	}

	/** All its blocks. The first one is always the corner of the front wall, so that who asks where it stands knows. */
	public static Map<BlockPos, BlockState> blocchi(int x, int z, int way, Aspetto how) {
		Opera o = new Opera(x, z, way);
		Direction front = Pieces.way(way), back = front.getOpposite(), right = front.getClockWise();
		int walls = how.finita ? 4 : 3;
		o.mette(Materiali.TUFO, 0, 0, 1);
		for (int u = 0; u < LARGA; u++) {
			for (int f = 1 - FONDA; f <= 0; f++) {
				o.riempie(Materiali.TUFO, u, f);
				boolean outside = u == 0 || u == LARGA - 1 || f == 0 || f == 1 - FONDA, between = u % 4 == 0;
				for (int up = 2; up <= (f == 0 || f == 1 - FONDA ? 4 : f == -2 ? 6 : 5) && how.finita && !outside && !between; up++) {
					o.mette(Blocks.AIR, u, f, up); // the room itself: whatever grew there is gone
				}
				o.mette(outside || between ? Materiali.TUFO : Pieces.block("pavimento_cotto"), u, f, 1);
				for (int up = 2; up <= walls && (outside || between); up++) {
					o.mette(Materiali.TUFO, u, f, up);
				}
			}
		}
		if (how.finita) {
			pergola(o, how); // it has empty cells of its own: the steps of the doors come after
		}
		for (int room = 0; room < 3; room++) {
			int m = 2 + room * 4;
			// the door, its step, the window behind
			BlockState door = Materiali.PORTA_VERDE.defaultBlockState().setValue(DoorBlock.FACING, back);
			o.mette(how.finita ? door.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER) : Blocks.AIR.defaultBlockState(), m, 0, 2);
			o.mette(how.finita ? door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER) : Blocks.AIR.defaultBlockState(), m, 0, 3);
			o.riempie(Materiali.TUFO, m, 1);
			o.mette(Pieces.block("tufo_scala").defaultBlockState().setValue(StairBlock.FACING, back), m, 1, 1);
			BlockState pane = Blocks.GLASS_PANE.defaultBlockState();
			boolean alongX = right.getAxis() == Direction.Axis.X;
			pane = pane.setValue(alongX ? IronBarsBlock.EAST : IronBarsBlock.NORTH, true).setValue(alongX ? IronBarsBlock.WEST : IronBarsBlock.SOUTH, true);
			o.mette(how.finita ? pane : Blocks.AIR.defaultBlockState(), m, 1 - FONDA, 3);
		}
		if (!how.finita) {
			for (int[] c : new int[][] {{0, 2}, {4, 2}, {8, 1}, {12, 2}}) {
				o.riempie(Pieces.block("battuto"), c[0], c[1]);
			}
			o.pezzo("cumulo_terra", 0, 2, 1, 0);
			o.pezzo("betoniera", 4, 2, 1, 0);
			o.pezzo("pallet", 8, 1, 1, 0);
			o.pezzo("sacchi_calce", 12, 2, 1, 0);
			return o.blocks;
		}
		tetto(o, front, back);
		String[] beds = {"letto_ferro_crema", "letto_ferro_azzurro", "letto_ferro_bordeaux"}, pictures = {"quadro_maiolica_melograno", "quadro_maiolica_palma", "quadro_maiolica_sole"};
		for (int room = 0; room < 3; room++) {
			int u = 1 + room * 4;
			if (room >= how.camere) {
				o.pezzo("scatoloni", u, 2 - FONDA, 2, 0);
				continue;
			}
			o.pezzo(beds[room], u, 2 - FONDA, 2, 0);
			o.pezzo("comodino_noce", u + 2, 2 - FONDA, 2, 0);
			o.pezzo(pictures[room], u, 2 - FONDA, 4, 0);
			o.pezzo("lavabo", u, -1, 2, 1);
			o.pezzo("appendiabiti", u + 2, -1, 2, 3);
			o.pezzo("lanterna_a_muro", u + 2, 3 - FONDA, 4, 3);
		}
		return o.blocks;
	}

	/** Old tiles on two slopes, the gables of tufa under them. */
	private static void tetto(Opera o, Direction front, Direction back) {
		Block step = Pieces.block("coppi_vecchi_scala"), slab = Pieces.block("coppi_vecchi_lastra");
		for (int u = 0; u < LARGA; u++) {
			o.mette(step.defaultBlockState().setValue(StairBlock.FACING, back), u, 0, 5);
			o.mette(step.defaultBlockState().setValue(StairBlock.FACING, front), u, 1 - FONDA, 5);
			o.mette(step.defaultBlockState().setValue(StairBlock.FACING, back), u, -1, 6);
			o.mette(step.defaultBlockState().setValue(StairBlock.FACING, front), u, 2 - FONDA, 6);
			o.mette(slab, u, -2, 7);
			if (u % 4 == 0) {
				for (int f = 2 - FONDA; f <= -1; f++) {
					o.mette(Materiali.TUFO, u, f, 5);
				}
				o.mette(Materiali.TUFO, u, -2, 6);
			}
		}
	}

	/** Where one can sit at the long table: along the front, out of it, towards which side. */
	private static final int[][] SEDIE = {{3, 3, 2}, {5, 3, 2}, {6, 3, 2}, {7, 3, 2}, {3, 1, 0}, {4, 1, 0}, {5, 1, 0}, {7, 1, 0}, {8, 1, 0}};

	private static void pergola(Opera o, Aspetto how) {
		for (int u = 0; u < LARGA; u++) {
			for (int f = 1; f <= PERGOLA; f++) {
				o.riempie(Pieces.block("battuto"), u, f);
				o.mette(Blocks.AIR, u, f, 1);
				o.mette(Blocks.AIR, u, f, 2);
				boolean post = f == PERGOLA && u % 4 == 0;
				if (post) {
					o.pezzo("palo_pergola", u, f, 1, 0);
				}
				o.pezzo(post ? "pergolato_palo" : "pergolato", u, f, 3, 0);
			}
		}
		for (int u = 0; u < LARGA; u++) {
			for (int f = PERGOLA + 1; f <= PERGOLA + AIA; f++) { // the yard: no vines, no bushes
				o.riempie(Pieces.block("battuto"), u, f);
				o.mette(Blocks.AIR, u, f, 1);
				o.mette(Blocks.AIR, u, f, 2);
			}
		}
		for (int u = 3; u <= 7; u += 2) {
			o.pezzo("tavolata_sagra", u, 2, 1, 0);
		}
		for (int[] s : SEDIE) {
			o.pezzo("sedia_impagliata", s[0], s[1], 1, s[2]);
		}
		o.pezzo("vaso_gerani", 0, 1, 1, 0);
		o.pezzo("vaso_basilico", 12, 1, 1, 0);
		o.pezzo("lanterna_a_muro", 4, 1, 2, 0);
		o.pezzo("lanterna_a_muro", 8, 1, 2, 0);
		if (how.targa) {
			o.pezzo("targa_cin", 1, 1, 2, 0);
		}
		o.riempie(Pieces.block("battuto"), LARGA, PERGOLA);
		o.pezzo("cartello_agriturismo", LARGA, PERGOLA, 1, 0);
	}

	/** The chairs of the long table of a house that stands with its corner there. */
	public static List<Premises.Spot> sedie(int x, int z, int way) {
		int y = cortile(x, z, way) + 1;
		List<Premises.Spot> out = new ArrayList<>();
		for (int[] s : SEDIE) {
			BlockPos c = cella(x, z, way, s[0], s[1]);
			out.add(new Premises.Spot(c.getX(), y, c.getZ(), way + s[2] & 3, true));
		}
		return out;
	}
}
