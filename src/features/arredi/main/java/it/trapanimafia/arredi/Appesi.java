package it.trapanimafia.arredi;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * The pieces that hang before the walls of the houses: pipes, plaques, balconies, signs. Where a wall runs askew they are drawn on its true line, not on the grid (phase 32-bis [NC2-12]), and what one
 * bumps into has to be where one sees it: the world, which knows the line, says how.
 */
public final class Appesi {
	/** What one bumps into in the cell of a piece, given the piece's own shape. */
	@FunctionalInterface
	public interface Urto {
		VoxelShape di(BlockGetter level, BlockPos pos, BlockState state, VoxelShape own);
	}

	/** The pieces that hang so near to the wall that nobody can stand behind them, down in the street too. */
	private static final List<String> CHIUDONO = List.of("pluviale", "lesena", "targa_", "citofono", "lanterna_a_muro", "lanterna_braccio", "insegna_", "croce_farmacia", "tubo_gas", "cassetta_lettere");
	private static final List<String> ALTRI = List.of("soletta_balcone", "lastra_balcone", "marcapiano", "ringhiera", "parapetto", "timpano", "condizionatore", "tenda_sole", "stendibiancheria", "serranda",
			"statua_nicchia", "vaso_gerani", "mensola", "fioriera_balcone");
	/** Those that stop the rain, as they did when their shape was the same everywhere. */
	private static final List<String> PIENI = List.of("pluviale", "lesena", "ringhiera", "parapetto", "soletta_balcone", "lastra_balcone", "condizionatore", "serranda", "marcapiano_", "timpano_morana");

	private static volatile Urto urto = (level, pos, state, own) -> own;

	private Appesi() {
	}

	private static boolean uno(List<String> of, String name) {
		for (String s : of) {
			if (name.startsWith(s)) {
				return true;
			}
		}
		return false;
	}

	/** Whether a piece of this mod hangs before a wall, by its name. */
	public static boolean e(String name) {
		return chiude(name) || uno(ALTRI, name);
	}

	/** Whether nobody can stand between a piece and its wall. */
	public static boolean chiude(String name) {
		return uno(CHIUDONO, name);
	}

	/** The properties of a piece about to be made: where one bumps into those that hang depends on the place. */
	static BlockBehaviour.Properties segna(String name, BlockBehaviour.Properties properties) {
		return !e(name) ? properties : uno(PIENI, name) ? properties.dynamicShape().forceSolidOn() : properties.dynamicShape();
	}

	public static void urto(Urto how) {
		urto = how;
	}

	static VoxelShape urto(BlockGetter level, BlockPos pos, BlockState state, VoxelShape own) {
		return urto.di(level, pos, state, own);
	}
}
