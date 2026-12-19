package it.trapanimafia.world.gen;

import it.trapanimafia.world.Materiali;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.BuildingKind;
import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.city.CityFeatures.Building;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the houses are made of: the plasters of each epoch, tufa and dressed stone, the plinths, the floors, the terraces
 * of terracotta tiles or of silver-painted bitumen.
 */
public record Palette(BlockState wall, BlockState base, BlockState floor, BlockState roof, BlockState tiles,
					  BlockState trim, boolean shutters) {

	static BlockState concrete(DyeColor c) {
		return Blocks.CONCRETE.pick(c).defaultBlockState();
	}

	static BlockState terracotta(DyeColor c) {
		return Blocks.DYED_TERRACOTTA.pick(c).defaultBlockState();
	}

	private static BlockState s(Block b) {
		return b.defaultBlockState();
	}

	// the materials of Trapani (Materiali, TF-7) as each epoch wears them (TF-4): ochre, straw and cream in the old town, with
	// a few fronts of bare tufa and some more in the medieval quarters; the pastel scratched plasters of the flats; white and
	// cream on the low houses of the villages
	private static BlockState[] walls(Epoch epoch) {
		return switch (epoch) {
			case BAROQUE -> new BlockState[] {s(Materiali.INTONACO_OCRA), s(Materiali.INTONACO_OCRA), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_PAGLIERINO),
					s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_ROSA),
					s(Materiali.INTONACO_ROSA), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_SIENA), s(Materiali.TUFO)};
			case MEDIEVAL -> new BlockState[] {s(Materiali.INTONACO_OCRA), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_CREMA),
					s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_GRIGIO), s(Materiali.INTONACO_ROSA),
					s(Materiali.TUFO), s(Materiali.TUFO)};
			case NINETEENTH -> new BlockState[] {s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_OCRA), s(Materiali.INTONACO_CREMA),
					s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_ROSA), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_GRIGIO), s(Materiali.TUFO)};
			case TWENTIETH -> new BlockState[] {s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.INTONACO_BIANCO),
					s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_ROSA), s(Materiali.INTONACO_GRIGIO), s(Materiali.INTONACO_SIENA)};
			case POSTWAR -> new BlockState[] {s(Materiali.GRAFFIATO_AVANA), s(Materiali.GRAFFIATO_AVANA), s(Materiali.GRAFFIATO_SABBIA), s(Materiali.GRAFFIATO_SABBIA),
					s(Materiali.GRAFFIATO_SALVIA), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_BIANCO),
					s(Materiali.INTONACO_GRIGIO), s(Materiali.INTONACO_ROSA), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.KLINKER)};
			case COUNCIL -> new BlockState[] {s(Materiali.INTONACO_GRIGIO), s(Materiali.GRAFFIATO_SABBIA), s(Materiali.INTONACO_CREMA), s(Materiali.CEMENTO_FACCIATA),
					s(Materiali.INTONACO_ROSA)};
			case VILLAGE -> new BlockState[] {s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_CREMA),
					s(Materiali.INTONACO_CREMA), s(Materiali.INTONACO_PAGLIERINO), s(Materiali.GRAFFIATO_AVANA), s(Materiali.INTONACO_GRIGIO), s(Materiali.INTONACO_ROSA),
					s(Materiali.INTONACO_OCRA), s(Materiali.TUFO), s(Materiali.CEMENTO_FACCIATA)};
			case COUNTRY, ERICE -> new BlockState[] {s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_CREMA), s(Materiali.TUFO), s(Materiali.TUFO)};
			case WORKS -> new BlockState[] {s(Materiali.CEMENTO_FACCIATA), s(Materiali.CEMENTO_FACCIATA), s(Materiali.INTONACO_GRIGIO), s(Materiali.INTONACO_BIANCO)};
		};
	}

	public static boolean isChurch(CityEnums.Landmark l) {
		return switch (l) {
			case CATTEDRALE_SAN_LORENZO, CHIESA_PURGATORIO, CHIESA_COLLEGIO_GESUITI, SANTUARIO_ANNUNZIATA, CHIESA_SAN_FRANCESCO,
				 CHIESA_SANT_AGOSTINO, CHIESA_SAN_DOMENICO -> true;
			default -> false;
		};
	}

	public static Palette of(Building b) {
		return of(b, (int) Math.floorMod(CityHash.mix(b.osmRef()), 256), b.epoch(), 0);
	}

	// Erice, on its mountain (TF-22): houses of grey-beige rubble stone, some plastered white or cream
	private static final BlockState[] ERICE_WALLS = {
			s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE),
			s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE), s(Materiali.PIETRA_ERICE),
			s(Materiali.INTONACO_BIANCO), s(Materiali.INTONACO_CREMA)
	};

	/**
	 * The palette of a lot of Erice, the town on the summit: its stone for walls and base, the dressed stone for the
	 * cornices, terracotta on the pitched roofs; its castles and churches of the same stone.
	 */
	public static Palette erice(Building b, int style) {
		long h = CityHash.mix(b.osmRef() * 131 + style);
		BuildingKind kind = b.kind();
		boolean monument = kind.isReligious() || kind == BuildingKind.TOWER || kind == BuildingKind.FORTIFICATION || kind == BuildingKind.CASTLE;
		BlockState wall = monument ? s(Materiali.PIETRA_ERICE) : ERICE_WALLS[(int) Math.floorMod(h, ERICE_WALLS.length)];
		boolean commercial = kind == BuildingKind.COMMERCIAL || kind == BuildingKind.RETAIL || kind == BuildingKind.OFFICE;
		return new Palette(wall, s(Materiali.PIETRA_ERICE), commercial ? s(Blocks.SMOOTH_STONE) : s(Blocks.SPRUCE_PLANKS), s(Blocks.SMOOTH_STONE),
				s(Materiali.COPPI_VECCHI), s(Materiali.PIETRA_DA_TAGLIO), !monument);
	}

	/**
	 * @param style per-lot selector, so neighbouring palazzi of one OSM block differ
	 * @param epoch when the lot was built
	 * @param lot   its number: a photograph may show the colour of some of them
	 */
	public static Palette of(Building b, int style, Epoch epoch, int lot) {
		long h = CityHash.mix(b.osmRef() * 131 + style);
		BuildingKind kind = b.kind();
		switch (b.landmark()) {
			case TORRE_DI_LIGNY, COLOMBAIA, LAZZARETTO -> {
				return new Palette(s(Materiali.TUFO), s(Blocks.STONE_BRICKS), s(Blocks.SPRUCE_PLANKS),
						s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.TUFO), false);
			}
			case PALAZZO_SENATORIO, TORRE_OROLOGIO -> {
				return new Palette(s(Materiali.PIETRA_DA_TAGLIO), s(Materiali.TUFO), s(Blocks.POLISHED_ANDESITE),
						s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.PIETRA_DA_TAGLIO), false);
			}
			case PALAZZO_GIUDECCA -> {
				return new Palette(s(Materiali.TUFO), s(Blocks.STONE_BRICKS), s(Blocks.SPRUCE_PLANKS),
						s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.PIETRA_DA_TAGLIO), false);
			}
			case MERCATO_PESCE -> {
				return new Palette(s(Materiali.INTONACO_CREMA), s(Materiali.TUFO), s(Blocks.POLISHED_ANDESITE),
						s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.PIETRA_DA_TAGLIO), false);
			}
			default -> {
			}
		}
		// churches: the tufa of the walls and the dressed stone of the fronts and cornices (no more creeper faces)
		if (isChurch(b.landmark()) || kind.isReligious()) {
			return new Palette(s(Materiali.TUFO), s(Materiali.PIETRA_DA_TAGLIO), s(Blocks.POLISHED_ANDESITE),
					s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.PIETRA_DA_TAGLIO), false);
		}
		switch (kind) {
			case TOWER, FORTIFICATION, CASTLE -> {
				return new Palette(s(Materiali.TUFO), s(Blocks.STONE_BRICKS), s(Blocks.SPRUCE_PLANKS),
						s(Blocks.SMOOTH_STONE), s(Materiali.COPPI), s(Materiali.TUFO), false);
			}
			case INDUSTRIAL, WAREHOUSE, SERVICE, GARAGE, SHED, GREENHOUSE -> {
				return new Palette(walls(Epoch.WORKS)[(int) Math.floorMod(h, 4)], s(Materiali.CEMENTO_FACCIATA), s(Blocks.SMOOTH_STONE),
						s(Materiali.TERRAZZA_GUAINA), s(Materiali.COPPI), s(Materiali.CEMENTO_FACCIATA), false);
			}
			case RUINS -> {
				return new Palette(s(Blocks.COBBLESTONE), s(Blocks.MOSSY_COBBLESTONE), s(Blocks.COARSE_DIRT),
						s(Blocks.COBBLESTONE), s(Blocks.COBBLESTONE), s(Blocks.COBBLESTONE), false);
			}
			default -> {
			}
		}
		// the council houses of a block are all of one colour
		BlockState[] walls = walls(epoch);
		BlockState wall = walls[(int) Math.floorMod(epoch == Epoch.COUNCIL ? CityHash.mix(b.osmRef()) : h, walls.length)];
		it.trapanimafia.world.city.CaseViste.Casa seen = it.trapanimafia.world.city.CaseViste.of(b.osmRef());
		if (seen != null && seen.wall(lot) != null) {
			wall = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(it.trapanimafia.core.TrapaniIds.id(seen.wall(lot))).map(Block::defaultBlockState).orElse(wall);
		}
		// the plinth: the grey stone of the old palazzi, tufa in the vicoli and in the villages, concrete under the flats
		boolean old = epoch == Epoch.BAROQUE || epoch == Epoch.MEDIEVAL || epoch == Epoch.NINETEENTH || epoch == Epoch.TWENTIETH;
		BlockState base = switch (epoch) {
			case BAROQUE, NINETEENTH -> s(Materiali.PIETRA_GRIGIA);
			case MEDIEVAL, COUNTRY, ERICE -> Math.floorMod(h >> 8, 3) == 0 ? s(Materiali.PIETRA_GRIGIA) : s(Materiali.TUFO);
			case VILLAGE, TWENTIETH -> Math.floorMod(h >> 8, 2) == 0 ? s(Materiali.PIETRA_GRIGIA) : s(Materiali.CEMENTO_FACCIATA);
			default -> s(Materiali.CEMENTO_FACCIATA);
		};
		boolean commercial = kind == BuildingKind.COMMERCIAL || kind == BuildingKind.RETAIL || kind == BuildingKind.OFFICE;
		BlockState floor = commercial || !old ? s(Blocks.SMOOTH_STONE) : s(Blocks.SPRUCE_PLANKS);
		BlockState roof = old || Math.floorMod(h >> 12, 4) == 0 ? s(Materiali.TERRAZZA_COTTO) : s(Materiali.TERRAZZA_GUAINA);
		return new Palette(wall, base, floor, roof, s(Materiali.COPPI), old ? s(Materiali.PIETRA_DA_TAGLIO) : wall, true);
	}
}
