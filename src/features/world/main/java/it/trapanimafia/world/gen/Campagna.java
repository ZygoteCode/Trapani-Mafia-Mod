package it.trapanimafia.world.gen;

import it.trapanimafia.world.Colture;
import it.trapanimafia.world.ColturaBlock;
import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.Verde;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.city.TreeKind;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * The country of the province (phase 20 [PV-2]): what the ground of a column is made of outside the towns, what grows on it, which tree stands there. The vineyards, the olive
 * groves and the orchards are those of the technical map, in rows along their longest side; between them, by what the satellites saw ({@link Suolo}), the ploughed land in
 * fields of wheat, sulla, melons and tomatoes, the pastures, the maquis with its rocks and its prickly pears, the woods.
 * <p>
 * Pure function of the dataset and of the place, but for the month ({@link Colture#month}): the plants are laid as they are in it.
 */
public final class Campagna {
	/** What a piece of land is used for. */
	public enum Uso {
		VIGNA, ALBERELLO, ULIVETO, FRUTTETO, AGRUMETO, GRANO, SULLA, MELONI, POMODORI, MAGGESE, INCOLTO, PASCOLO, MACCHIA, BOSCO, NUDO, PALUDE, GIARDINO, SOLARE, CAVA;

		boolean ploughed() {
			return this == VIGNA || this == MELONI || this == POMODORI || this == MAGGESE;
		}
	}

	/** South of here is only Pantelleria, with its lava, its little bushes of zibibbo and its walls of black stone. */
	private static final int PANTELLERIA = 100_000;
	/** Blocks between two rows of vines, two olives, two trees of an orchard, two bushes. */
	private static final int VINES = 3, OLIVES = 8, FRUITS = 6, BUSHES = 3;

	/** Which way the rows of every field go: 1 along x, 2 along z, 0 for what is no field. */
	private static final Derivato<byte[]> WAYS = new Derivato<>((data, index) -> ways(data));

	private final CityData data;
	private final byte[] ways;
	private final boolean island;

	Campagna(CityData data) {
		this.data = data;
		this.ways = WAYS.of(data);
		this.island = data.regionMinZ() > PANTELLERIA;
	}

	private static byte[] ways(CityData data) {
		byte[] out = new byte[data.areas().size()];
		for (int a = 0; a < out.length; a++) {
			Area area = data.areas().get(a);
			if (!area.kind().grove() && area.kind() != AreaKind.FARMLAND) {
				continue;
			}
			// the way of the sides, the long ones more than the short ones: a side and the one across it speak for two ways at once, so by the double of the angle
			double c = 0, s = 0;
			Polygon2 p = area.shape();
			int[] xs = p.ringX(0), zs = p.ringZ(0);
			for (int i = 0, j = xs.length - 1; i < xs.length; j = i++) {
				double dx = xs[i] - xs[j], dz = zs[i] - zs[j], length = Math.hypot(dx, dz);
				if (length > 0) {
					double angle = 2 * Math.atan2(dz, dx);
					c += length * length * Math.cos(angle);
					s += length * length * Math.sin(angle);
				}
			}
			out[a] = (byte) (Math.abs(Math.atan2(s, c)) < Math.PI / 2 ? 1 : 2);
		}
		return out;
	}

	// ------------------------------------------------------------------ what the land is

	/** A value from 0 to 1 that changes slowly. */
	private static double slow(int x, int z, int cell, int salt) {
		int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
		double tx = (x - cx * cell) / (double) cell, tz = (z - cz * cell) / (double) cell;
		tx = tx * tx * (3 - 2 * tx);
		tz = tz * tz * (3 - 2 * tz);
		return (corner(cx, cz, salt) * (1 - tx) + corner(cx + 1, cz, salt) * tx) * (1 - tz) + (corner(cx, cz + 1, salt) * (1 - tx) + corner(cx + 1, cz + 1, salt) * tx) * tz;
	}

	private static double corner(int cx, int cz, int salt) {
		return (CityHash.at(cx, cz, salt) & 0xFFFF) / 65535.0;
	}

	/** A field of the ploughed land: what it is by its number, how many blocks from its border, whether its furrows go along x. */
	private record Campo(int seed, int border, boolean alongX, boolean head) {
	}

	private static Campo field(int x, int z) {
		int bx = Math.floorDiv(x, 512), bz = Math.floorDiv(z, 512);
		boolean turned = (CityHash.at(bx, bz, 0xF1E1) & 1) == 1;
		int u = turned ? z : x, v = turned ? x : z, high = 48 + CityHash.at(bx, bz, 0xF1E2) % 24;
		int row = Math.floorDiv(v, high), inV = Math.floorMod(v, high), wide = 66 + CityHash.at(row, bx * 31 + bz, 0xF1E3) % 58, shift = CityHash.at(row, bx * 31 + bz, 0xF1E4) % wide;
		int col = Math.floorDiv(u + shift, wide), inU = Math.floorMod(u + shift, wide);
		int edge = Math.min(Math.min(Math.floorMod(x, 512), 511 - Math.floorMod(x, 512)), Math.min(Math.floorMod(z, 512), 511 - Math.floorMod(z, 512)));
		return new Campo(CityHash.at(col * 7919 + bx, row * 6007 + bz, 0xF1E5), Math.min(edge, Math.min(Math.min(inV, high - 1 - inV), Math.min(inU, wide - 1 - inU))), !turned, inV == 0);
	}

	/**
	 * What the land of a column is used for.
	 *
	 * @param kind   what the map says of it, or null
	 * @param steep  whether the ground climbs too much for a plough
	 * @param houses whether there are houses round about
	 */
	Uso use(int x, int z, AreaKind kind, boolean steep, boolean houses) {
		if (kind != null) {
			switch (kind) {
				case VINEYARD -> {
					return island ? Uso.ALBERELLO : Uso.VIGNA;
				}
				case OLIVE_GROVE -> {
					return Uso.ULIVETO;
				}
				case ORCHARD -> {
					return Uso.FRUTTETO;
				}
				case CITRUS_GROVE -> {
					return Uso.AGRUMETO;
				}
				case FARMLAND -> {
					return steep ? Uso.PASCOLO : crop(x, z);
				}
				case MEADOW, GRASS -> {
					return Uso.PASCOLO;
				}
				case SCRUB -> {
					return Uso.MACCHIA;
				}
				case FOREST -> {
					return Uso.BOSCO;
				}
				case WETLAND -> {
					return Uso.PALUDE;
				}
				case SOLAR -> {
					return Uso.SOLARE;
				}
				case QUARRY -> {
					return Uso.CAVA;
				}
				default -> {
				}
			}
		}
		// the cells of the satellites are square: their edges go where they like
		int jx = x + (int) Math.round(18 * (slow(x, z, 23, 0x501) - 0.5)), jz = z + (int) Math.round(18 * (slow(x, z, 23, 0x502) - 0.5));
		return switch (Suolo.at(jx, jz)) {
			// what the satellite takes for a wood in the plain is an olive grove, planted after the map was drawn
			case BOSCO -> houses ? Uso.GIARDINO : !steep && !island && low(x, z, 230) ? Uso.ULIVETO : Uso.BOSCO;
			case MACCHIA -> Uso.MACCHIA;
			case SEMINATIVO -> houses ? Uso.GIARDINO : steep ? Uso.PASCOLO : crop(x, z);
			case ABITATO -> Uso.GIARDINO;
			case NUDO -> Uso.NUDO;
			case PALUDE -> Uso.PALUDE;
			default -> houses ? Uso.GIARDINO : slow(x, z, 90, 0x503) > 0.66 ? Uso.MACCHIA : Uso.PASCOLO;
		};
	}

	private Uso crop(int x, int z) {
		Campo f = field(x, z);
		if (f.border == 0) {
			return Uso.INCOLTO;
		}
		int h = f.seed % 100;
		if (island) {
			return h < 30 ? Uso.ALBERELLO : h < 60 ? Uso.INCOLTO : Uso.MACCHIA;
		}
		return h < 44 ? Uso.GRANO : h < 58 ? Uso.SULLA : h < 65 ? low(x, z, 160) ? Uso.MELONI : Uso.GRANO : h < 70 ? low(x, z, 260) ? Uso.POMODORI : Uso.SULLA : h < 88 ? Uso.MAGGESE : Uso.INCOLTO;
	}

	private static boolean low(int x, int z, double metres) {
		TerrainModel t = TerrainModel.get();
		return t == null || !(t.heightAt(x + 0.5, z + 0.5) > metres);
	}

	/** Whether the earth is the red one, on the calcarenite of the plain to the south-west, under the limestone of the north and on the islands; brown on the clay of the hills. */
	private boolean red(int x, int z) {
		if (island) {
			return false;
		}
		double edge = 60 * (slow(x, z, 170, 0x504) - 0.5);
		boolean plain = z > 14_000 && low(x, z, 190 + edge), north = z < -800 && x > 9_000 || z < 3_000 && x < 40_000 && x > 26_000 && low(x, z, 160 + edge), islands = x < -9_000;
		return plain || north || islands;
	}

	private BlockState earth(int x, int z, boolean ploughed, boolean alongX) {
		boolean red = red(x, z);
		if (!ploughed) {
			return (red ? Colture.TERRA_ROSSA : Colture.TERRA_BRUNA).defaultBlockState();
		}
		return (red ? Colture.TERRA_ROSSA_ARATA : Colture.TERRA_BRUNA_ARATA).defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
	}

	private static final BlockState GRASS = Blocks.GRASS_BLOCK.defaultBlockState(), COARSE = Blocks.COARSE_DIRT.defaultBlockState(), GRAVEL = Blocks.GRAVEL.defaultBlockState();

	/** The block of the ground. {@code a} is the area of the map the column is in, or -1. */
	BlockState ground(int x, int z, Uso use, int a) {
		int h = CityHash.at(x, z, 0x510) % 1000;
		return switch (use) {
			case VIGNA -> earth(x, z, true, a < 0 || ways[a] == 1);
			case MELONI, POMODORI, MAGGESE -> earth(x, z, true, a >= 0 && ways[a] > 0 ? ways[a] == 1 : field(x, z).alongX);
			case ALBERELLO, GRANO -> earth(x, z, false, true);
			case ULIVETO, FRUTTETO, AGRUMETO -> slow(x, z, 7, 0x511) > 0.52 || h < 60 ? GRASS : earth(x, z, false, true);
			case SULLA -> h < 700 ? GRASS : earth(x, z, false, true);
			case INCOLTO -> h < 120 ? COARSE : GRASS;
			case PASCOLO -> h < 14 ? COARSE : GRASS;
			case MACCHIA -> slow(x, z, 9, 0x512) > 0.74 ? rock(x, z) : h < 90 ? COARSE : GRASS;
			case BOSCO -> h < 300 ? Blocks.PODZOL.defaultBlockState() : h < 380 ? COARSE : GRASS;
			case NUDO -> h < 180 ? GRAVEL : rock(x, z);
			case PALUDE -> h < 420 ? Blocks.MUD.defaultBlockState() : GRASS;
			case GIARDINO -> h < 40 ? COARSE : GRASS;
			case SOLARE -> h < 260 ? GRAVEL : GRASS;
			case CAVA -> h < 720 ? Colture.PERLATO.defaultBlockState() : GRAVEL;
		};
	}

	/** The rock that comes out of the ground: calcarenite in the plain and by the sea, the grey limestone of the mountains, the lava of Pantelleria. */
	private BlockState rock(int x, int z) {
		return island ? Blocks.BASALT.defaultBlockState() : low(x, z, 150) ? Materiali.CALCARENITE.defaultBlockState() : Materiali.ROCCIA_ERICE.defaultBlockState();
	}

	// ------------------------------------------------------------------ what stands on it

	/** What grows on the ground of a column, or stands on it, or null for nothing. */
	BlockState plant(int x, int z, Uso use, int a) {
		int h = CityHash.at(x, z, 0x520), k = h % 1000;
		switch (use) {
			case VIGNA -> {
				boolean alongX = a < 0 || ways[a] == 1;
				int along = alongX ? x : z, across = alongX ? z : x;
				if (Math.floorMod(across, VINES) != 0 || k < 18 || a >= 0 && edge(a, x, z) < 1.6) {
					return null;
				}
				return Colture.VITE.now().setValue(ColturaBlock.Vite.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z).setValue(ColturaBlock.Vite.PALO, Math.floorMod(along, 4) == 0)
						.setValue(ColturaBlock.Vite.NERA, Math.floorMod(CityHash.mix(a), 4) == 0);
			}
			case ALBERELLO -> {
				return Math.floorMod(x, BUSHES) == 1 && Math.floorMod(z, BUSHES) == 1 && (a < 0 || edge(a, x, z) >= 1) ? Colture.ALBERELLO.now() : null;
			}
			case GRANO -> {
				return k < 985 ? Colture.GRANO.now() : k < 993 ? Blocks.POPPY.defaultBlockState() : null;
			}
			case SULLA -> {
				return k < 860 ? Colture.SULLA.now() : null;
			}
			case MELONI -> {
				boolean alongX = field(x, z).alongX;
				return Math.floorMod(alongX ? z : x, 3) == 0 && Math.floorMod(alongX ? x : z, 2) == 0 ? Colture.MELONE.now() : null;
			}
			case POMODORI -> {
				return Math.floorMod(field(x, z).alongX ? z : x, 2) == 0 && k < 950 ? Colture.POMODORO.now() : null;
			}
			case ULIVETO, FRUTTETO, AGRUMETO, SOLARE -> {
				if (use == Uso.SOLARE) {
					return Math.floorMod(z, 4) == 0 && (a < 0 || edge(a, x, z) >= 1) ? Colture.PANNELLO_SOLARE.defaultBlockState() : null;
				}
				return k < 60 ? grass(k) : null;
			}
			case INCOLTO -> {
				BlockState wall = wall(x, z);
				return wall != null ? wall : k < 9 ? Colture.FICODINDIA.now() : k < 12 ? Colture.AGAVE.defaultBlockState() : k < 330 ? grass(k) : null;
			}
			case PASCOLO -> {
				return k < 2 ? Colture.FICODINDIA.now() : k < 3 ? Colture.AGAVE.defaultBlockState() : k < 7 ? rock(x, z) : k < 13 ? flower(h) : k < 135 ? grass(k) : null;
			}
			case MACCHIA -> {
				return k < 5 ? Colture.FICODINDIA.now() : k < 7 ? Colture.AGAVE.defaultBlockState() : k < 21 ? Verde.PALMA_NANA.part(0, Direction.from2DDataValue(h >> 12 & 3)) : k < 105 ? bush(x, z, h) : k < 114 ? rock(x, z)
						: k < 230 ? grass(k) : k < 234 ? flower(h) : null;
			}
			case BOSCO -> {
				return k < 40 ? bush(x, z, h) : k < 130 ? grass(k) : k < 230 ? Blocks.LEAF_LITTER.defaultBlockState() : null;
			}
			case NUDO -> {
				return k < 10 ? rock(x, z) : k < 30 ? Blocks.SHORT_DRY_GRASS.defaultBlockState() : null;
			}
			case PALUDE -> {
				return k < 330 ? Colture.CANNA.defaultBlockState() : k < 520 ? grass(k) : null;
			}
			case GIARDINO -> {
				return k < 4 ? Verde.PALMA_NANA.part(0, Direction.from2DDataValue(h >> 12 & 3)) : k < 6 ? Colture.FICODINDIA.now() : k < 16 ? flower(h) : k < 150 ? grass(k) : null;
			}
			case MAGGESE -> {
				return k < 25 ? Blocks.SHORT_DRY_GRASS.defaultBlockState() : null;
			}
			default -> {
				return null;
			}
		}
	}

	/** The grass of the fields: green from the first rains to April, yellow after. */
	private static final Derivato<Campagna> KEPT = new Derivato<>((data, index) -> new Campagna(data));

	/** Whether sheep can graze in a column: open country with grass or thin maquis on it, no house, road or water near; never in the city's own data. */
	public static boolean grass(CityData data, it.trapanimafia.world.CityIndex index, int x, int z) {
		if (data.city() || !data.landMask().isLand(x, z) || index.buildings(x - 6, z - 6, x + 6, z + 6).length > 0 || it.trapanimafia.world.Beaches.sand(data, x, z) || Abitato.of(data).hamlet(x, z)) {
			return false;
		}
		AreaKind kind = null;
		for (int a : index.areas(x, z, x, z)) {
			Area area = data.areas().get(a);
			if (area.shape().containsBlock(x, z) && (kind == null || area.kind().ordinal() > kind.ordinal())) {
				kind = area.kind();
			}
		}
		if (kind != null && kind != AreaKind.MEADOW && kind != AreaKind.GRASS && kind != AreaKind.SCRUB && kind != AreaKind.FARMLAND) {
			return false;
		}
		Uso use = KEPT.of(data, index).use(x, z, kind, false, false);
		return use == Uso.PASCOLO || use == Uso.INCOLTO || use == Uso.MACCHIA;
	}

	/**
	 * A column of the country for who looks at it from above (phase 26 [VF-48]).
	 *
	 * @param area   what the map says of it, or null
	 * @param uso    what it is used for; null for what is no country: the water, the squares, the gardens of the town
	 * @param albero the tree whose trunk stands there, or null; {@code rossa} whether its earth is the red one
	 */
	public record Colonna(AreaKind area, Uso uso, TreeKind albero, boolean rossa) {
	}

	/** What a column is, as the generator plants it: the streets, the houses and what is under the sea are for the caller to look for first. */
	public static Colonna colonna(CityData data, it.trapanimafia.world.CityIndex index, int x, int z, boolean steep) {
		int a = -1;
		for (int k : index.areas(x, z, x, z)) {
			if (data.areas().get(k).shape().containsBlock(x, z) && (a < 0 || data.areas().get(k).kind().ordinal() > data.areas().get(a).kind().ordinal())) {
				a = k;
			}
		}
		AreaKind kind = a < 0 ? null : data.areas().get(a).kind();
		Abitato lived = Abitato.of(data);
		boolean plain = kind == null || kind == AreaKind.RESIDENTIAL;
		if (plain && (data.city() || lived.town(x, z)) || !plain && !kind.grove() && kind != AreaKind.FARMLAND && kind != AreaKind.MEADOW && kind != AreaKind.GRASS && kind != AreaKind.SCRUB && kind != AreaKind.FOREST
				&& kind != AreaKind.WETLAND && kind != AreaKind.SOLAR && kind != AreaKind.QUARRY) {
			return new Colonna(kind, null, null, false);
		}
		Campagna c = KEPT.of(data, index);
		Uso use = c.use(x, z, kind, steep, lived.hamlet(x, z));
		return new Colonna(kind, use, c.tree(x, z, use, kind != null && (kind.grove() || kind == AreaKind.FARMLAND || kind == AreaKind.SOLAR) ? a : -1), c.red(x, z));
	}

	/**
	 * How well what grows in a column burns in the dry season, 0 to 100 (phase 20 [PV-15]). Nought for the houses and what is near them, the streets, the water, the ploughed land, the
	 * gardens, the parks, the cemeteries: what must never burn.
	 *
	 * @param ripe whether the wheat stands ripe or has just been cut
	 */
	public static int fuel(CityData data, it.trapanimafia.world.CityIndex index, int x, int z, boolean ripe) {
		if (!data.landMask().isLand(x, z) || index.buildings(x - 8, z - 8, x + 8, z + 8).length > 0 || it.trapanimafia.world.Beaches.sand(data, x, z) || Abitato.of(data).hamlet(x, z)) {
			return 0;
		}
		for (int r : index.roads(x - 8, z - 8, x + 8, z + 8)) {
			var road = data.roads().get(r);
			if (road.kind().carriesCars() && road.line().distance(x * 10.0 + 5, z * 10.0 + 5) < road.widthDm() / 2.0 + 12) {
				return 0;
			}
		}
		AreaKind kind = null;
		for (int a : index.areas(x, z, x, z)) {
			Area area = data.areas().get(a);
			if (area.shape().containsBlock(x, z) && (kind == null || area.kind().ordinal() > kind.ordinal())) {
				kind = area.kind();
			}
		}
		if (kind != null && kind != AreaKind.FARMLAND && kind != AreaKind.MEADOW && kind != AreaKind.GRASS && kind != AreaKind.SCRUB && kind != AreaKind.FOREST && kind != AreaKind.WETLAND && !kind.grove()
				|| kind == null && data.city()) {
			return 0;
		}
		return switch (KEPT.of(data, index).use(x, z, kind, false, false)) {
			case MACCHIA -> 90;
			case BOSCO -> 78;
			case INCOLTO -> 74;
			case PASCOLO -> 62;
			case GRANO -> ripe ? 85 : 8;
			case PALUDE -> 34;
			case SULLA -> 26;
			case ULIVETO -> 20;
			case FRUTTETO, AGRUMETO -> 7;
			case VIGNA, ALBERELLO -> 4;
			default -> 0;
		};
	}

	private static BlockState grass(int k) {
		double m = Colture.month();
		boolean green = m >= 11 || m < 5;
		return (k % 11 == 0 ? green ? Blocks.FERN : Blocks.TALL_DRY_GRASS : green ? Blocks.SHORT_GRASS : k % 3 == 0 ? Blocks.SHORT_DRY_GRASS : Blocks.SHORT_GRASS).defaultBlockState();
	}

	private static BlockState flower(int h) {
		return switch (h >> 10 & 3) {
			case 0 -> Blocks.POPPY.defaultBlockState();
			case 1 -> Blocks.OXEYE_DAISY.defaultBlockState();
			case 2 -> Blocks.DANDELION.defaultBlockState();
			default -> Blocks.ALLIUM.defaultBlockState();
		};
	}

	/** A bush of the maquis: they grow in patches, here the lentisk, there the thyme, there the spurge. */
	private static BlockState bush(int x, int z, int h) {
		double patch = slow(x, z, 31, 0x521) + ((h >> 11 & 15) - 7.5) / 30;
		return patch < 0.4 ? Colture.TIMO.now() : patch < 0.72 ? Colture.LENTISCO.defaultBlockState() : Colture.EUFORBIA.now();
	}

	/** Whether the dry-stone wall between two fields passes here: along the head of a field in three, where there are stones to clear, with a gap for the tractor. */
	private boolean stones(int x, int z) {
		Campo f = field(x, z);
		return f.head && f.seed % 3 == 0 && (island || red(x, z)) && Math.floorMod(f.alongX ? x : z, 41) > 3;
	}

	private BlockState wall(int x, int z) {
		return stones(x, z) ? joined(stones(x, z - 1), stones(x + 1, z), stones(x, z + 1), stones(x - 1, z)) : null;
	}

	/** A piece of dry-stone wall that goes on where there is more of it. */
	BlockState joined(boolean north, boolean east, boolean south, boolean west) {
		BlockState wall = (island ? Colture.MURETTO_SECCO_LAVICO : Colture.MURETTO_SECCO).defaultBlockState();
		boolean straight = north && south && !east && !west || east && west && !north && !south;
		return wall.setValue(WallBlock.NORTH, side(north)).setValue(WallBlock.EAST, side(east)).setValue(WallBlock.SOUTH, side(south)).setValue(WallBlock.WEST, side(west)).setValue(WallBlock.UP, !straight);
	}

	private static WallSide side(boolean on) {
		return on ? WallSide.LOW : WallSide.NONE;
	}

	/** How far a column is from the edge of an area, in blocks. */
	private double edge(int a, int x, int z) {
		return data.areas().get(a).shape().distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10;
	}

	/** The tree whose trunk stands in a column, or null. The groves have theirs in rows, the rest here and there. */
	TreeKind tree(int x, int z, Uso use, int a) {
		int h = CityHash.at(x, z, 0x530), k = h % 10_000;
		return switch (use) {
			case ULIVETO -> planted(x, z, a, OLIVES) ? TreeKind.OLIVO : null;
			case AGRUMETO -> planted(x, z, a, FRUITS) ? TreeKind.AGRUMI : null;
			case FRUTTETO -> planted(x, z, a, FRUITS) ? switch ((int) Math.floorMod(CityHash.mix(a + 77), 4)) {
				case 0 -> TreeKind.OLIVO;
				case 1 -> TreeKind.LATIFOGLIA;
				default -> TreeKind.AGRUMI;
			} : null;
			case BOSCO -> k < 210 ? k < 130 ? TreeKind.PINO : k < 170 ? TreeKind.CONIFERA : k < 195 ? TreeKind.LATIFOGLIA : TreeKind.CIPRESSO : null;
			case MACCHIA -> k < 26 ? k < 16 ? TreeKind.OLIVO : TreeKind.LATIFOGLIA : null;
			case PASCOLO -> k < 9 ? k < 6 ? TreeKind.OLIVO : TreeKind.LATIFOGLIA : null;
			case INCOLTO -> k < 70 ? k < 50 ? TreeKind.OLIVO : TreeKind.LATIFOGLIA : null;
			case GIARDINO -> k < 80 ? k < 32 ? TreeKind.AGRUMI : k < 54 ? TreeKind.OLIVO : k < 62 ? TreeKind.PHOENIX_CANARIENSIS : k < 68 ? TreeKind.PINO : k < 74 ? TreeKind.WASHINGTONIA : TreeKind.OLEANDRO : null;
			default -> null;
		};
	}

	/** Whether a tree of a grove stands here: one for each square of the grid, a hand off its middle, never at the edge of the field. */
	private boolean planted(int x, int z, int a, int step) {
		int cx = Math.floorDiv(x, step), cz = Math.floorDiv(z, step), h = CityHash.at(cx, cz, 0x531);
		return Math.floorMod(x, step) == step / 2 + h % 2 && Math.floorMod(z, step) == step / 2 + (h >> 4) % 2 && h % 23 != 0 && (a < 0 || edge(a, x, z) > 1.5);
	}

	/** How high a tree of the country grows: those of the fields are pruned, so that one can pick from them. */
	static int height(TreeKind kind, Uso use, int usual) {
		return switch (use) {
			case ULIVETO -> Math.min(usual, 5);
			case FRUTTETO, AGRUMETO -> Math.min(usual, 4);
			default -> usual;
		};
	}
}
