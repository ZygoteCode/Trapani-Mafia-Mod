package it.trapanimafia.provincia.podere;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * What stands on a small piece of land (phase 25 [IT-16]): its board, the posts of its corners, the holes that wait, and the trees as they are: a young plant on its cane, a small tree, then a trunk with its
 * crown of leaves, green, bare, in flower or with its fruit. Pure but for the ground.
 */
public final class Chioma {
	private Chioma() {
	}

	private static String nome(Appezzamento a, String what) {
		return SetUps.FAR + "frutteto/" + a.id() + "/" + what;
	}

	/** All of it. @param f the orchard, or null while the land is for sale */
	public static List<SetUps.SetUp> cose(Appezzamento a, Frutteto f, long day) {
		List<SetUps.SetUp> out = new ArrayList<>();
		int way = a.cz() < a.z() ? 0 : a.cz() >= a.z() + Frutteto.LUNGO ? 2 : a.cx() < a.x() ? 3 : 1; // the board looks at the road
		out.add(uno(a, f == null ? "cartello_terra_vendesi" : "cartello_terra_nome", a.cx(), a.cz(), way, 2));
		for (int[] c : new int[][] {{0, 0}, {Frutteto.LARGO, 0}, {0, Frutteto.LUNGO}, {Frutteto.LARGO, Frutteto.LUNGO}}) {
			out.add(uno(a, "paletto_confine", a.x() + c[0], a.z() + c[1], 0, 1));
		}
		for (int k = 0; f != null && k < Frutteto.POSTI; k++) {
			int[] at = Frutteto.posto(k);
			Albero tree = f.piante.get(k);
			out.add(tree == null ? uno(a, "buca_albero", a.x() + at[0], a.z() + at[1], k % 4, 0) : albero(a, k, tree.aspetto(day)));
		}
		return out;
	}

	private static SetUps.SetUp uno(Appezzamento a, String piece, int x, int z, int way, int shift) {
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int d = 0; d <= shift; d++) {
			for (int[] s : d == 0 ? new int[][] {{0, 0}} : new int[][] {{d, 0}, {-d, 0}, {0, d}, {0, -d}}) {
				places.add(() -> new Pieces().add(piece, x + s[0], CityTerrain.groundY(x + s[0], z + s[1]) + 1, z + s[1], way).blocks());
			}
		}
		return new SetUps.SetUp(nome(a, piece + "/" + (x - a.x()) + "." + (z - a.z())), x, z, 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	/** One tree at its place; a hand further on when there is a stone. */
	public static SetUps.SetUp albero(Appezzamento a, int place, String look) {
		int[] at = Frutteto.posto(place);
		int x = a.x() + at[0], z = a.z() + at[1];
		List<Supplier<Map<BlockPos, BlockState>>> places = new ArrayList<>();
		for (int[] s : new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
			places.add(() -> blocchi(look, x + s[0], CityTerrain.groundY(x + s[0], z + s[1]) + 1, z + s[1], CityHash.mix(x * 31L + z)));
		}
		return new SetUps.SetUp(nome(a, place + "/" + look), x, z, 0, 24, places.getFirst(), List.copyOf(places.subList(1, places.size())));
	}

	private static BlockState foglia(Block b) {
		return b.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	/** The leaves of a species as they are. @param some a number that says which of them have the fruit, or the flower, and which are only green */
	private static BlockState foglie(Specie s, String how, long some) {
		boolean plain = Math.floorMod(some, 10L) < 3;
		if (how.equals("spoglio")) {
			return foglia(Verde.FRUTTETO.get("rami"));
		}
		if (s == Specie.ARANCIO || s == Specie.LIMONE) {
			return foglia(how.equals("frutti") && !plain ? s == Specie.LIMONE ? Verde.FRUTTETO.get("limone") : Verde.FOGLIE_AGRUMI : how.equals("fiori") && !plain ? Verde.FOGLIE_AGRUMI_ZAGARA : Verde.FOGLIE_AGRUMI_VERDI);
		}
		Block dressed = how.equals("frutti") ? Verde.FRUTTETO.get(s.id() + "_frutto") : how.equals("fiori") ? Verde.FRUTTETO.get(s.id() + "_fiore") : null;
		// the almond flowers before it has a single leaf
		return foglia(dressed != null && (!plain || s == Specie.MANDORLO && how.equals("fiori")) ? dressed : Verde.FRUTTETO.get(s.id()));
	}

	/** The blocks of a tree. @param look its species, its age from 1 to 4, how it is, as {@link Albero#aspetto} says it */
	public static Map<BlockPos, BlockState> blocchi(String look, int x, int y, int z, long seed) {
		String[] w = look.split("/");
		Specie s = Specie.di(w[0]);
		int age = Integer.parseInt(w[1]), way = (int) Math.floorMod(seed, 4L);
		String how = w[2];
		Pieces p = new Pieces();
		if (age <= 2) {
			return p.add((age == 1 ? "piantina_" : "alberello_") + s.id(), x, y, z, way).blocks();
		}
		if (s == Specie.FICODINDIA) {
			return p.add("ficodindia_" + age + (how.equals("frutti") ? "_frutti" : ""), x, y, z, way).blocks();
		}
		if (s == Specie.CAPPERO) {
			return p.add("cappero_" + how, x, y, z, way).blocks();
		}
		int trunk = s == Specie.GELSO ? age : s == Specie.MANDORLO ? age - 1 : 2, wide = age == 4 ? 2 : 1;
		for (int k = 0; k < trunk; k++) {
			p.add("tronco_frutto", x, y + k, z, way);
		}
		int layers = age == 4 ? 4 : 3;
		for (int k = 0; k < layers; k++) {
			// round: narrower at the top, with its corners cut
			int r = k == layers - 1 ? Math.max(0, wide - 1) : wide;
			for (int dx = -r; dx <= r; dx++) {
				for (int dz = -r; dz <= r; dz++) {
					long h = CityHash.mix(seed * 7 + dx * 131L + dz * 17L + k * 1_009L);
					boolean corner = Math.abs(dx) == r && Math.abs(dz) == r && r > 0, edge = Math.max(Math.abs(dx), Math.abs(dz)) == r && r == 2;
					if (corner && (r == 2 || k == 0 || k == layers - 1 || Math.floorMod(h, 3L) == 0) || edge && (k == 0 || k == layers - 2) && Math.floorMod(h, 3L) == 0) {
						continue;
					}
					p.add(foglie(s, how, h >>> 8), x + dx, y + trunk + k, z + dz);
				}
			}
			if (k < layers - 2) { // the trunk goes on inside the crown
				p.add("tronco_frutto", x, y + trunk + k, z, way);
			}
		}
		return p.blocks();
	}
}
