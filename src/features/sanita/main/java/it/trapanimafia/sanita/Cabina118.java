package it.trapanimafia.sanita;

import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.Pieces;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The cabin of a post of the 118 (phase 27 [OS-4]): a white box with an orange foot, six blocks by five, its door open day and night, the sign over it. Inside the uniforms and the rucksacks, a stretcher folded against the wall, the desk
 * with the radio, somewhere to sit between a call and the next. Where the real posts are lodged is told by their streets; that they have a cabin is the game's.
 */
public final class Cabina118 {
	public static final int FRONTE = 6, FONDO = 5, PORTA = 2;
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final String[] NAMES = {"north", "east", "south", "west"};
	/** Where one walks inside. */
	private static final int[][] LIBERE = {{2, 1}, {3, 1}, {2, 2}, {2, 3}};

	private Cabina118() {
	}

	/** A column of it: {@code u} along the front, from its left end for who stands inside and looks out, {@code v} from the front back; {x, z}. The door is at (PORTA, 0). */
	public static int[] punto(int x, int z, int way, int u, int v) {
		int right = way + 1 & 3;
		return new int[] {x + DX[right] * (u - PORTA) - DX[way] * v, z + DZ[right] * (u - PORTA) - DZ[way] * v};
	}

	/** The rectangle it takes, with a step before the door: {x0, z0, x1, z1}. */
	public static int[] pianta(int x, int z, int way) {
		int[] a = punto(x, z, way, 0, -1), b = punto(x, z, way, FRONTE - 1, FONDO - 1);
		return new int[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
	}

	/** The columns somebody can stand on inside. */
	public static List<int[]> dentro(Postazione p) {
		List<int[]> out = new ArrayList<>();
		for (int[] c : LIBERE) {
			out.add(punto(p.x(), p.z(), p.way(), c[0], c[1]));
		}
		return out;
	}

	private static BlockState stato(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	/** Whose it is: the colour of its foot, what stands in it; {piece, u, v, up, way from the front}. */
	public enum Casa {
		POSTAZIONE("minecraft:orange_concrete", new Object[][] {{"divise_118", 3, 3, 0, 0}, {"zaini_soccorso", 1, 1, 0, 1}, {"barella_chiusa", 1, 3, 0, 0}, {"scrivania_ufficio", 4, 2, 0, 3}, {"sedia_ufficio", 3, 2, 0, 1}, {"orologio_parete", 2, 3, 2, 0}, {"insegna_118", 1, -1, 2, 0}}),
		/** The volunteers who drive people to the hospital and back (phase 27 [OS-38]). */
		VENTO("minecraft:light_blue_concrete", new Object[][] {{"appendiabiti", 3, 3, 0, 0}, {"distributore_acqua", 1, 1, 0, 1}, {"sedia_rotelle", 1, 3, 0, 0}, {"scrivania_ufficio", 4, 2, 0, 3}, {"sedia_ufficio", 3, 2, 0, 1}, {"orologio_parete", 2, 3, 2, 0}, {"insegna_vento_amico", 1, -1, 2, 0}}),
		/** The service for the addictions (phase 27 [OS-33]): a small room with two chairs, a plant, nobody at the window. */
		SERD("minecraft:lime_terracotta", new Object[][] {{"libreria_bianco", 3, 3, 0, 0}, {"distributore_acqua", 1, 1, 0, 1}, {"tavolo_bianco", 1, 3, 0, 0}, {"scrivania_ufficio", 4, 2, 0, 3}, {"sedia_ufficio", 3, 2, 0, 1}, {"orologio_parete", 2, 3, 2, 0}, {"insegna_serd", 1, -1, 2, 0}});

		private final String foot;
		private final Object[][] things;

		Casa(String foot, Object[][] things) {
			this.foot = foot;
			this.things = things;
		}
	}

	/** All of it, in the world. */
	public static Map<BlockPos, BlockState> blocchi(int x, int z, int way) {
		return blocchi(x, z, way, Casa.POSTAZIONE);
	}

	public static Map<BlockPos, BlockState> blocchi(int x, int z, int way, Casa whose) {
		int y = CityTerrain.standY(x, z), right = way + 1 & 3;
		Pieces p = new Pieces();
		BlockState white = stato("minecraft:white_concrete"), foot = stato(whose.foot), corner = stato("minecraft:smooth_quartz"), lamp = stato("trapani_mafia:plafoniera_neon"), floor = stato("minecraft:light_gray_carpet");
		for (int u = 0; u < FRONTE; u++) {
			for (int v = 0; v < FONDO; v++) {
				int[] at = punto(x, z, way, u, v);
				boolean wall = u == 0 || v == 0 || u == FRONTE - 1 || v == FONDO - 1, edge = (u == 0 || u == FRONTE - 1) && (v == 0 || v == FONDO - 1);
				p.add(corner, at[0], y + 3, at[1]);
				for (int k = 0; k < 3 && !wall; k++) {
					p.add(k == 2 && u == 2 && v == 2 ? lamp : Blocks.AIR.defaultBlockState(), at[0], y + k, at[1]);
				}
				for (int k = 0; k < 3 && wall; k++) {
					if (u == PORTA && v == 0 && k < 2) {
						continue;
					}
					boolean front = v == 0 && u == 4, side = u == FRONTE - 1 && v == 2;
					if (k > 0 && (front || side)) {
						p.add(stato("trapani_mafia:finestra_moderna_grigia[facing=" + NAMES[front ? way : right] + ",open=false,lit=false,part=" + (k - 1) + "]"), at[0], y + k, at[1]);
					} else {
						p.add(edge ? corner : k == 0 ? foot : white, at[0], y + k, at[1]);
					}
				}
			}
		}
		for (Object[] t : whose.things) {
			int[] at = punto(x, z, way, (int) t[1], (int) t[2]);
			p.add((String) t[0], at[0], y + (int) t[3], at[1], way + (int) t[4] & 3);
		}
		for (int[] free : LIBERE) {
			int[] at = punto(x, z, way, free[0], free[1]);
			p.add(floor, at[0], y, at[1]);
		}
		return p.blocks();
	}
}
