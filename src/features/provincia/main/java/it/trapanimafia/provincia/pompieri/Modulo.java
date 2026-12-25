package it.trapanimafia.provincia.pompieri;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The cabin of the stations that have no building on the map (phase 26 [VF-32, VF-33]): Alcamo, Mazara, Pantelleria, the volunteers of Salemi, and every post a mayor has asked for. A prefabricated box, nine blocks by six, that one goes into:
 * two bunk beds, the lockers, the gear by the door, a desk with somebody at the radio. It is put up in the yard where the pumper waits, on level free ground ({@code moduli.json}, written by ModuloTest from the map); where there is no room
 * for it there are the board and the truck, as before.
 */
public final class Modulo {
	/** Where it stands: the column of its door, and the way the door looks: 0 north, 1 east, 2 south, 3 west; whether it is the small one, for who has no more room than that (Salemi, Partanna). */
	public record Dove(int x, int z, int way, boolean piccolo) {
		public Dove(int x, int z, int way) {
			this(x, z, way, false);
		}

		/** How long its front is, how deep it is, in blocks; the column of the front the door is in. */
		public int fronte() {
			return piccolo ? 6 : 9;
		}

		public int fondo() {
			return piccolo ? 5 : 6;
		}

		public int porta() {
			return piccolo ? 2 : 4;
		}
	}

	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

	private static Map<String, Dove> all;

	private Modulo() {
	}

	static synchronized Map<String, Dove> tutti() {
		if (all == null) {
			Map<String, Dove> out = new TreeMap<>();
			try (InputStream in = Modulo.class.getResourceAsStream("/data/trapani_mafia/pompieri/moduli.json")) {
				for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
					JsonArray v = e.getAsJsonArray();
					out.put(v.get(0).getAsString(), new Dove(v.get(1).getAsInt(), v.get(2).getAsInt(), v.get(3).getAsInt(), v.size() > 4));
				}
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			all = out;
		}
		return all;
	}

	/** Where the cabin of a station is, or null for those that have a building, or no room for it. */
	public static Dove di(Sedi.Sede s) {
		return tutti().get(s.id());
	}

	/** A column of it: {@code u} along the front, from its left end for who stands inside and looks out, {@code v} from the front back; {x, z}. */
	static int[] punto(Dove d, int u, int v) {
		int right = d.way + 1 & 3;
		return new int[] {d.x + DX[right] * (u - d.porta()) - DX[d.way] * v, d.z + DZ[right] * (u - d.porta()) - DZ[d.way] * v};
	}

	/** The rectangle it takes, with a step before the door: {x0, z0, x1, z1}. */
	static int[] pianta(Dove d) {
		int[] a = punto(d, 0, -1), b = punto(d, d.fronte() - 1, d.fondo() - 1);
		return new int[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
	}

	/** Where somebody sits at the radio, and where they look: {x, z, x, z}. */
	static int[] radio(Dove d) {
		int[] at = d.piccolo ? punto(d, 4, 3) : punto(d, 7, 3), to = d.piccolo ? punto(d, 3, 0) : punto(d, 6, 0);
		return new int[] {at[0], at[1], to[0], to[1]};
	}

	private static BlockState stato(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	/** All of it, in the world. */
	public static Map<BlockPos, BlockState> blocchi(Dove d) {
		int y = CityTerrain.standY(d.x, d.z), way = d.way, right = way + 1 & 3, left = way + 3 & 3, wide = d.fronte(), deep = d.fondo();
		String[] names = {"north", "east", "south", "west"};
		Pieces p = new Pieces();
		BlockState white = stato("minecraft:white_concrete"), red = stato("trapani_mafia:lamiera_rossa"), corner = stato("minecraft:light_gray_concrete"), roof = stato("minecraft:light_gray_concrete"), lamp = stato("trapani_mafia:solaio_lampada"),
				carpet = stato("minecraft:gray_carpet");
		for (int u = 0; u < wide; u++) {
			for (int v = 0; v < deep; v++) {
				int[] at = punto(d, u, v);
				boolean wall = u == 0 || v == 0 || u == wide - 1 || v == deep - 1, edge = (u == 0 || u == wide - 1) && (v == 0 || v == deep - 1);
				p.add(!wall && (d.piccolo ? v == 2 && u == 2 : v == 3 && (u == 2 || u == 6)) ? lamp : roof, at[0], y + 3, at[1]);
				for (int k = 0; k < 3 && !wall; k++) { // nothing grows in there
					p.add(net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), at[0], y + k, at[1]);
				}
				for (int k = 0; k < 3 && wall; k++) {
					if (u == d.porta() && v == 0 && k < 2) {
						continue; // open: in a post nobody shuts the door
					}
					boolean front = v == 0 && (d.piccolo ? u == 4 : u == 1 || u == 2 || u == 6 || u == 7), side = (u == 0 || u == wide - 1) && (d.piccolo ? v == 2 : v == 2 || v == 3);
					if (k > 0 && (front || side)) {
						p.add(stato("trapani_mafia:finestra_moderna_grigia[facing=" + names[front ? way : u == 0 ? left : right] + ",open=false,lit=false,part=" + (k - 1) + "]"), at[0], y + k, at[1]);
					} else {
						p.add(edge ? corner : k == 0 ? red : white, at[0], y + k, at[1]);
					}
				}
			}
		}
		// along the back: the beds, the lockers, the hoses, something cold; by the door what one puts on; the desk of the radio, and before it who comes in
		Object[][] things = {{"letto_castello", 1, 4, 0, way}, {"letto_castello", 2, 4, 0, way}, {"armadietti_vvf", 3, 4, 0, way}, {"scaffale_manichette", 5, 4, 0, way}, {"frigorifero", 7, 4, 0, way}, {"divise_appese", 1, 1, 0, right},
				{"scrivania_ufficio", 6, 2, 0, way}, {"sedia_ufficio", 7, 3, 0, way}, {"estintore", 7, 1, 0, left}, {"orologio_parete", 4, 4, 2, way}, {"carta_geografica", 6, 4, 2, way}, {"gong_caserma", 7, 1, 2, left}, {"insegna_caserma", 2, -1, 2, way}};
		int[][] walked = {{2, 1}, {3, 1}, {4, 1}, {5, 1}, {6, 1}, {2, 2}, {3, 2}, {4, 2}, {5, 2}, {3, 3}, {4, 3}, {5, 3}, {6, 3}};
		if (d.piccolo) { // a bed, a desk, what one puts on: all that is needed, and nothing one trips over
			things = new Object[][] {{"letto_castello", 1, 3, 0, way}, {"divise_appese", 1, 1, 0, right}, {"scrivania_ufficio", 3, 2, 0, way}, {"sedia_ufficio", 4, 3, 0, way}, {"estintore", 4, 1, 0, left}, {"orologio_parete", 2, 3, 2, way},
					{"carta_geografica", 3, 3, 2, way}, {"insegna_caserma", 0, -1, 2, way}};
			walked = new int[][] {{2, 1}, {3, 1}, {2, 2}, {2, 3}, {3, 3}};
		}
		for (Object[] t : things) {
			int[] at = punto(d, (int) t[1], (int) t[2]);
			p.add((String) t[0], at[0], y + (int) t[3], at[1], (int) t[4]);
		}
		for (int[] free : walked) {
			int[] at = punto(d, free[0], free[1]);
			p.add(carpet, at[0], y, at[1]);
		}
		return p.blocks();
	}

	/** The columns somebody can walk on inside, and the one of the door. */
	static List<int[]> dentro(Dove d) {
		List<int[]> out = new ArrayList<>();
		out.add(punto(d, d.porta(), 0));
		for (int u = 1; u < d.fronte() - 1; u++) {
			for (int v = 1; v < d.fondo() - 1; v++) {
				out.add(punto(d, u, v));
			}
		}
		return out;
	}
}
