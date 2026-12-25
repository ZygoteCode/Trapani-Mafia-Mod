package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Ricostruzione.Fase;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Pieces;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * A carpenter's shed (phase 26 [VF-47]): brick piers, plaster, iron windows and a roof of red sheets; as the fire has left it, with its front still standing; with the works going on. The column of the left corner of its front
 * for who stands inside and looks out, and the way the front looks: 0 north, 1 east, 2 south, 3 west. Pure but for the blocks.
 */
public record Capannone(String comune, int x, int z, int way) {
	public static final int FRONTE = 11, FONDO = 8, ALTO = 4, PORTA_DA = 4, PORTA_A = 6;
	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};
	private static final String[] VERSI = {"north", "east", "south", "west"};
	/** The three things one takes a picture of: the rafter, the sheets, what was in stock. */
	private static final int[][] MUCCHI = {{2, 4}, {8, 5}, {5, 6}};

	/** A column of it: {@code u} along the front, {@code v} from the front back; {x, z}. */
	public int[] punto(int u, int v) {
		int right = way + 1 & 3;
		return new int[] {x + DX[right] * u - DX[way] * v, z + DZ[right] * u - DZ[way] * v};
	}

	/** The rectangle between two of its columns: {x0, z0, x1, z1}. */
	public int[] tra(int u0, int v0, int u1, int v1) {
		int[] a = punto(u0, v0), b = punto(u1, v1);
		return new int[] {Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
	}

	/** Where the owner stands, where the mason works. */
	int[] davanti() {
		return punto(3, -3);
	}

	int[] muratore() {
		return punto(5, 3);
	}

	/** Which of the three things a block belongs to, or -1. */
	int mucchio(BlockPos pos) {
		int best = -1;
		double near = 1.8;
		for (int k = 0; k < MUCCHI.length; k++) {
			int[] at = punto(MUCCHI[k][0], MUCCHI[k][1]);
			double far = Math.hypot(at[0] - pos.getX(), at[1] - pos.getZ());
			if (far < near) {
				near = far;
				best = k;
			}
		}
		return best;
	}

	private static BlockState stato(String text) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, text, false).blockState();
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalArgumentException(text, e);
		}
	}

	private static int dado(int u, int v, int k) {
		return (int) Math.floorMod(CityHash.mix(u * 73_856_093L ^ v * 19_349_663L ^ k * 83_492_791L), 100L);
	}

	/** How much the roof rises over the top of the walls, in half blocks. */
	private static int falda(int u) {
		return Math.min(u, FRONTE - 1 - u);
	}

	/** How high the wall of a column stands after the fire: the front is whole, the rest is not, but where a rafter leans on it. */
	private static int resta(int u, int v) {
		if (v == 0 || v == 3 || v == 5 && u == FRONTE - 1 || v == 4 && u == 0) {
			return ALTO;
		}
		return v == FONDO - 1 ? 2 + (dado(u, 3, 1) + dado(u + 1, 3, 1)) / 90 : 3 + dado(u, v, 2) / 60;
	}

	/** All of it, in the world. @param step how far the works are, 0 to 3 */
	public Map<BlockPos, BlockState> blocchi(Fase f, int step) {
		int y = CityTerrain.streetY(x, z) + 1, left = way + 3 & 3, right = way + 1 & 3;
		String across = way % 2 == 0 ? "x" : "z";
		Pieces p = new Pieces();
		boolean burnt = f == Fase.BRUCIATO, works = f == Fase.CANTIERE, whole = !burnt && !works;
		BlockState foot = stato("trapani_mafia:cemento_vista"), pier = stato("trapani_mafia:mattoni_rossi"), plaster = stato("trapani_mafia:intonaco_scrostato"), sheet = stato("trapani_mafia:lamiera_rossa"),
				low = stato("trapani_mafia:lamiera_rossa_lastra[type=bottom]"), high = stato("trapani_mafia:lamiera_rossa_lastra[type=top]"), black = stato("minecraft:blackstone"), grey = stato("minecraft:cobbled_deepslate"),
				charred = stato("minecraft:basalt[axis=" + across + "]"), rafter = stato("minecraft:spruce_log[axis=" + across + "]"), dust = stato("minecraft:light_gray_carpet"), ash = stato("minecraft:gray_carpet"), coal = stato("minecraft:black_carpet"),
				air = Blocks.AIR.defaultBlockState();
		int bricks = !works ? ALTO : step == 0 ? 1 : step == 1 ? 2 : ALTO;
		for (int u = 0; u < FRONTE; u++) {
			for (int v = 0; v < FONDO; v++) {
				int[] at = punto(u, v);
				boolean side = u == 0 || u == FRONTE - 1, back = v == FONDO - 1, front = v == 0, wall = side || back || front, door = front && u >= PORTA_DA && u <= PORTA_A;
				boolean post = side && (front || back || v == 4) || front && (u == PORTA_DA - 1 || u == PORTA_A + 1) || back && u == 5;
				if (!wall) { // nothing grows in there
					p.add(burnt ? dado(u, v, 5) < 45 ? coal : ash : dust, at[0], y, at[1]);
					for (int k = 1; k < ALTO; k++) {
						p.add(air, at[0], y + k, at[1]);
					}
					continue;
				}
				int stands = burnt ? resta(u, v) : post && works ? Math.min(ALTO, bricks + 1) : bricks;
				for (int k = 0; k < stands; k++) {
					if (door && k < 3) {
						p.add(k == 0 ? burnt ? ash : dust : air, at[0], y + k, at[1]);
						continue;
					}
					boolean pane = !post && k == 2 && (side && (v == 2 || v == 6) || back && (u == 2 || u == 3 || u == 7 || u == 8));
					if (pane) {
						if (burnt || works && step < 3) {
							p.add(air, at[0], y + k, at[1]); // a hole
						} else {
							p.add("finestra_ferro", at[0], y + k, at[1], front ? way : back ? way + 2 & 3 : u == 0 ? left : right);
						}
						continue;
					}
					BlockState skin = k == 0 ? foot : post || door || works && (step < 3 || dado(u, v, 6) < 34) ? pier : plaster;
					if (burnt && k > 0 && !front && k >= stands - 1) {
						skin = dado(u, v, k) < 62 ? black : grey;
					}
					p.add(skin, at[0], y + k, at[1]);
				}
				if (door && stands < ALTO) { // still to be built: one goes in all the same
					p.add(dust, at[0], y, at[1]);
				}
			}
		}
		for (int u = 0; u < FRONTE; u++) { // the gables, and the two sides of the roof
			int rise = falda(u), up = rise / 2;
			for (int v = -1; v < FONDO; v++) {
				int[] at = punto(u, v);
				boolean gable = v == 0 || v == FONDO - 1;
				for (int k = 0; k < up && (gable && (whole || works && step >= 2 || burnt && v == 0)); k++) {
					p.add(plaster, at[0], y + ALTO + k, at[1]);
				}
				if (whole || works && step == 3 && v < 4) {
					p.add(rise % 2 == 0 ? low : gable ? sheet : high, at[0], y + ALTO + up, at[1]);
				}
			}
		}
		if (burnt) { // two rafters are left, each on its wall
			for (int k = 0; k < 4; k++) {
				int[] a = punto(k, 3), b = punto(FRONTE - 1 - k, 5);
				p.add(charred, a[0], y + ALTO, a[1]).add(charred, b[0], y + ALTO, b[1]);
			}
		} else if (works && step == 3) {
			for (int u = 0; u < FRONTE; u++) {
				for (int v : new int[] {4, 6}) {
					int[] at = punto(u, v);
					p.add(rafter, at[0], y + ALTO, at[1]);
				}
			}
		}
		for (int u = PORTA_DA; u <= PORTA_A; u++) { // nor before the door
			for (int v = -3; v < 0; v++) {
				int[] at = punto(u, v);
				p.add(air, at[0], y, at[1]).add(air, at[0], y + 1, at[1]);
			}
		}
		Object[][] things = burnt
				? new Object[][] {{"trave_caduta", 1, 4, 0, way}, {"lamiere_cadute", 7, 5, 0, way}, {"fascine_bruciate", 5, 6, 0, way}, {"lamiere_cadute", 8, 2, 0, right}, {"fuliggine", 4, -1, 3, way}, {"insegna_falegname", 7, -1, 3, way},
						{"nastro_vvf", 4, -2, 0, way}, {"nastro_vvf", 6, -2, 0, way}, {"cartello_riapro", 1, -1, 0, way}}
				: works ? new Object[][] {{"bancale_mattoni", 8, 3, 0, way}, {"bancale_mattoni", 2, 5, 0, way}, {"betoniera", 8, 5, 0, way}, {"catasta_tavole", 5, 6, 0, way}, {"carriola_ferma", 2, 2, 0, left}, {"cartello_riapro", 1, -1, 0, way}}
						: new Object[][] {{"insegna_falegname", 4, -1, 4, way}, {"sega_banco", 6, 3, 0, way}, {"banco_ascia", 1, 6, 0, way}, {"catasta_tavole", 8, 6, 0, way}, {"porte_finite", 4, 6, 0, way}, {"pannello_attrezzi", 1, 4, 1, right},
								{"estintore_muro", 9, 1, 0, left}, {"plafoniera_neon", 3, 3, 3, way}, {"plafoniera_neon", 7, 3, 3, way}, {"sedia_bistrot", 8, -1, 0, way}};
		for (Object[] t : things) {
			int[] at = punto((int) t[1], (int) t[2]);
			p.add((String) t[0], at[0], y + (int) t[3], at[1], (int) t[4]);
		}
		if (whole || works && step == 3) { // the leaf slides to the left of the opening, along its rail
			for (int u = 1; u <= PORTA_A; u++) {
				int[] at = punto(u, -1);
				p.add("rotaia_portone", at[0], y + 3, at[1], way);
				for (int k = 0; k < 3 && u <= 3 && whole; k++) {
					p.add("scorrevole_ruggine", at[0], y + k, at[1], way);
				}
			}
		}
		for (int u = PORTA_A + 1; u < FRONTE && works && step > 0; u++) { // the scaffolding, on one side of the front
			int[] at = punto(u, -1);
			int up = Math.min(ALTO, step + 2);
			for (int k = 0; k < up; k++) {
				p.add(stato("trapani_mafia:ponteggio[facing=" + VERSI[way] + ",tratto=" + (k == 0 ? "base" : k == up - 1 ? "capitello" : "fusto") + "]"), at[0], y + k, at[1]);
			}
		}
		return p.blocks();
	}
}
