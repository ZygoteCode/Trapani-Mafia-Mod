package it.trapanimafia.world.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.world.gen.CityHash;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The materials four metres wide (phase 32-bis [NC2-15]): the plaster of a wall, the asphalt of a street have one drawing for sixteen blocks (tools/gen_materiali_larghi.py), and each block shows its
 * own sixteenth by where it stands. The models are those of always: where a face wears the small drawing of a material, here it takes the wide one.
 */
public final class Larghi {
	/** The materials that have a wide drawing; and those whose squares come all as often, where the others keep what the eye would know again for one square out of five. */
	public static final List<String> NOMI = List.of("intonaco_bianco", "intonaco_crema", "intonaco_grigio", "intonaco_ocra", "intonaco_paglierino", "intonaco_rosa", "intonaco_siena", "intonaco_scrostato",
			"graffiato_avana", "graffiato_sabbia", "graffiato_salvia", "tufo", "asfalto", "battuto", "cemento_facciata", "lastre_grigie", "lastre_banchina", "marciapiede", "marciapiede_rosso", "basole",
			"basole_diagonale", "autobloccanti", "ciottoli");
	private static final List<String> PARI = List.of("intonaco_scrostato");

	record Largo(TextureAtlasSprite small, TextureAtlasSprite[] squares, boolean even) {
	}

	/** What is known of the sheet of the blocks: another one comes with every reload of the resources. */
	record Foglio(TextureAtlasSprite sign, SpriteFinder finder, Map<TextureAtlasSprite, Largo> wide) {
	}

	/** One of them, to see whether the sheet is still the same. */
	private static final net.minecraft.resources.Identifier SEGNO = TrapaniIds.id("block/larghi/" + NOMI.getFirst());
	private static volatile Foglio foglio;

	private Larghi() {
	}

	/** Whether a block may wear one of them. */
	static boolean tocca(BlockState state) {
		var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		if (!id.getNamespace().equals("trapani_mafia")) {
			return false;
		}
		String path = id.getPath();
		return path.equals("cuneo") || path.equals("rivestimento") || NOMI.stream().anyMatch(path::startsWith);
	}

	private static TextureAtlas atlas() {
		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS);
	}

	/** The sheet as it is now; null when one does not want the wide drawings. */
	static Foglio ora() {
		if (!TrapaniConfig.get().graphics.wideMaterials) {
			return null;
		}
		TextureAtlas atlas = atlas();
		TextureAtlasSprite sign = atlas.getSprite(SEGNO);
		Foglio f = foglio;
		if (f == null || f.sign != sign) {
			Map<TextureAtlasSprite, Largo> wide = new IdentityHashMap<>();
			for (String name : NOMI) {
				List<TextureAtlasSprite> squares = new ArrayList<>();
				for (String ending : new String[] {"", "_b", "_c", "_d"}) {
					TextureAtlasSprite s = atlas.getSprite(TrapaniIds.id("block/larghi/" + name + ending));
					if (s != atlas.missingSprite()) {
						squares.add(s);
					}
				}
				for (String ending : new String[] {"", "_b", "_c"}) {
					TextureAtlasSprite s = atlas.getSprite(TrapaniIds.id("block/materiali/" + name + ending));
					if (s != atlas.missingSprite() && !squares.isEmpty()) {
						wide.put(s, new Largo(s, squares.toArray(TextureAtlasSprite[]::new), PARI.contains(name)));
					}
				}
			}
			foglio = f = new Foglio(sign, atlas.spriteFinder(), wide);
		}
		return f;
	}

	/**
	 * Which sixteenth of the drawing a face of a block shows: its column (0-3, from the left of who looks at the face) and its row (from the top, or from the north on the ground) times four. Next to a
	 * block there is always the next piece, whatever the wall does.
	 */
	public static int cella(Direction face, int x, int y, int z) {
		int across = switch (face) {
			case NORTH -> -1 - x;
			case SOUTH, UP, DOWN -> x;
			case WEST -> z;
			case EAST -> -1 - z;
		};
		int down = switch (face) {
			case UP -> z;
			case DOWN -> -1 - z;
			default -> -1 - y;
		};
		return (across & 3) | (down & 3) << 2;
	}

	/** Which of the squares of a material a face takes: the same for all its sixteen pieces, also where the wall goes up the grid by steps. */
	public static int quale(Direction face, int x, int y, int z, int squares, boolean even) {
		if (squares < 2) {
			return 0;
		}
		boolean flat = face.getAxis().isVertical(), alongX = face.getAxis() == Direction.Axis.Z;
		int across = flat || alongX ? x >> 2 : z >> 2, down = flat ? z >> 2 : y >> 2, far = flat ? y >> 5 : (alongX ? z : x) >> 5;
		int h = CityHash.at(across * 31 + far * 7, down * 17 + face.ordinal(), 3215);
		return even ? Math.floorMod(h, squares) : Math.floorMod(h, 5) != 0 ? 0 : 1 + Math.floorMod(h >> 4, squares - 1);
	}

	/** Gives a face the wide drawing of what it wears. */
	static boolean allarga(MutableQuadView q, BlockPos pos, Foglio now) {
		Largo l = now.wide.get(now.finder.find(q));
		if (l == null) {
			return true;
		}
		Direction face = q.lightFace();
		int cell = cella(face, pos.getX(), pos.getY(), pos.getZ()), column = cell & 3, row = cell >> 2;
		TextureAtlasSprite from = l.small, to = l.squares[quale(face, pos.getX(), pos.getY(), pos.getZ(), l.squares.length, l.even)];
		float wide = (to.getU1() - to.getU0()) / 4, high = (to.getV1() - to.getV0()) / 4;
		for (int i = 0; i < 4; i++) {
			float u = (q.u(i) - from.getU0()) / (from.getU1() - from.getU0()), v = (q.v(i) - from.getV0()) / (from.getV1() - from.getV0());
			q.uv(i, to.getU0() + (column + u) * wide, to.getV0() + (row + v) * high);
		}
		return true;
	}
}
