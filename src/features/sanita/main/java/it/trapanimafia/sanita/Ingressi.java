package it.trapanimafia.sanita;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * What one sees of a hospital before going in (phase 27 [OS-14, OS-15, OS-16]): over each door a canopy as deep as the pavement allows, with the name of the hospital, or the red board of the emergency
 * room; where the street runs right under the wall the board alone; beside it the tall sign with the directions. The emergency room of Trapani has its own, built with it.
 */
public final class Ingressi {
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	/** The canopy: its first and last column, from the door to the right of who comes out. */
	private static final int U0 = -3, U1 = 4;

	private Ingressi() {
	}

	/** All of them: they stand day and night. */
	public static List<SetUps.SetUp> tutti() {
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Presidio p : Presidio.tutti()) {
			out.add(uno("118/ingresso/" + p.id(), p, p.ingresso(), "insegna_osp_" + p.id(), 6, "acciaio_blu"));
			if (!p.id().equals(Presidio.TRAPANI)) {
				out.add(uno("118/pronto/" + p.id(), p, p.ps(), "insegna_pronto", 5, "lamiera_rossa"));
			}
		}
		return out;
	}

	private static SetUps.SetUp uno(String id, Presidio p, int[] door, String sign, int wide, String rim) {
		// where a lamp or a tree is in the way the canopy is less deep; where it does not fit at all the board is on the wall, or where the wall runs askew on two posts beside the way in
		List<java.util.function.Supplier<Map<BlockPos, BlockState>>> less = new ArrayList<>();
		for (int deep = door[3] - 1; deep >= 3; deep--) {
			int d = deep;
			less.add(() -> blocchi(p, door, d, sign, wide, rim));
		}
		less.add(() -> blocchi(p, door, 0, sign, wide, rim));
		for (int v = 4; v >= 2; v--) {
			for (int u : new int[] {0, 4, -4, 7, -7, 10, -10}) {
				int row = v;
				less.add(() -> pali(p, door, u, row, sign, wide, rim));
			}
		}
		return new SetUps.SetUp(id, door[0], door[1], 0, 24, () -> blocchi(p, door, door[3], sign, wide, rim), List.copyOf(less));
	}

	/** The floor inside a door: where one stands on it. */
	public static int piano(Presidio p, int[] door) {
		CityRepository.Loaded d = CityRepository.at(door[0], door[1]);
		if (d != null) {
			for (int b : d.index().buildings(door[0], door[1], door[0], door[1])) {
				if (p.edifici().contains(d.data().buildings().get(b).osmRef())) {
					return CityTerrain.lotY(d.data(), d.index(), b, 0) + 1;
				}
			}
		}
		return CityTerrain.standY(door[0] + DX[door[2]] * 2, door[1] + DZ[door[2]] * 2);
	}

	private static BlockState blocco(String id) {
		Block b = Pieces.block(id);
		return (b == Blocks.AIR ? BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("minecraft:" + id)) : b).defaultBlockState();
	}

	/** A column before a door: {@code u} to the right of who comes out, {@code v} away from the wall. */
	static int[] punto(int[] door, int u, int v) {
		int way = door[2], right = way + 1 & 3;
		return new int[] {door[0] + DX[right] * u + DX[way] * v, door[1] + DZ[right] * u + DZ[way] * v};
	}

	/** The board on two posts, {@code u} columns to the right of the door and {@code v} from the wall. */
	private static Map<BlockPos, BlockState> pali(Presidio p, int[] door, int u, int v, String sign, int wide, String rim) {
		Pieces out = new Pieces();
		CityRepository.Loaded d = CityRepository.at(door[0], door[1]);
		int first = u - (wide - 1) / 2, floor = piano(p, door);
		BlockState steel = blocco("acciaio_bianco"), edge = blocco(rim);
		for (int k = -1; k <= wide; k++) {
			int[] at = punto(door, first + k, v);
			if (d == null || CityTerrain.built(d.data(), d.index(), at[0], at[1])) {
				return Map.of();
			}
			out.add(edge, at[0], floor + 3, at[1]);
			for (int y = CityTerrain.standY(at[0], at[1]); y < floor + 3 && (k == -1 || k == wide); y++) {
				out.add(steel, at[0], y, at[1]);
			}
		}
		int[] board = punto(door, first, v + 1);
		out.add(sign, board[0], floor + 3, board[1], door[2]);
		return out.blocks();
	}

	static Map<BlockPos, BlockState> blocchi(Presidio p, int[] door, int deep, String sign, int wide, String rim) {
		Pieces out = new Pieces();
		CityRepository.Loaded d = CityRepository.at(door[0], door[1]);
		int way = door[2], floor = piano(p, door), first = -(wide - 1) / 2;
		if (deep < 3) { // the board on the wall, over the door
			int[] at = punto(door, first, 1);
			out.add(sign, at[0], floor + 4, at[1], way);
			return out.blocks();
		}
		BlockState steel = blocco("acciaio_bianco"), edge = blocco(rim), lamp = Blocks.SEA_LANTERN.defaultBlockState();
		for (int u = U0; u <= U1; u++) {
			for (int v = -1; v <= deep; v++) { // the first two rows go into the steps of a slanting wall
				int[] at = punto(door, u, v);
				if (d == null || CityTerrain.built(d.data(), d.index(), at[0], at[1])) {
					continue;
				}
				boolean border = u == U0 || u == U1 || v == deep;
				out.add(border ? edge : (u == -1 || u == 2) && v == Math.max(1, deep / 2) ? lamp : steel, at[0], floor + 3, at[1]);
				if (v == deep && (u == U0 || u == U1)) {
					for (int y = Math.min(CityTerrain.standY(at[0], at[1]), floor); y < floor + 3; y++) {
						out.add(steel, at[0], y, at[1]);
					}
				}
			}
		}
		int[] board = punto(door, first, deep + 1);
		out.add(sign, board[0], floor + 3, board[1], way);
		if (sign.startsWith("insegna_osp_")) {
			int[] at = punto(door, U1 + 2, deep);
			out.add("totem_ospedale", at[0], CityTerrain.standY(at[0], at[1]), at[1], way);
		}
		return out.blocks();
	}
}
