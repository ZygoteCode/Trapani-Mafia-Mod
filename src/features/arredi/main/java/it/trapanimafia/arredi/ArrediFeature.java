package it.trapanimafia.arredi;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.ToIntFunction;

/**
 * The furniture of Trapani (docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md), modelled in Blockbench on real measures:
 * every piece is a block that faces whoever places it, with an item in the creative tab and a collision shape that
 * follows its real volume. The first six are the bar: a pot of geraniums, the rush-seat chair, the marble table,
 * the counter in Perlato di Sicilia, the lever espresso machine and the pastry display. Then the street and the sea:
 * the wall lantern of the old town, the pharmacy cross, the fish counter, the fish crate and the bollard; and the
 * first pieces bigger than a block, the historic lamp post and the bench of the Villa; the balcony (slab and
 * goose-breast railing), the window shutters and the shop's rolling shutter, which open and close.
 */
public final class ArrediFeature implements ModInitializer {
	public static Block VASO_GERANI, SEDIA_IMPAGLIATA, TAVOLINO_BAR, BANCONE_BAR, MACCHINA_CAFFE_LEVA, VETRINA_DOLCI, LANTERNA_A_MURO,
			CROCE_FARMACIA, BANCO_PESCE, CASSETTA_PESCE, BITTA, LAMPIONE_STORICO, PANCHINA_VILLA, RINGHIERA_PETTO_OCA, LASTRA_BALCONE,
			PERSIANA, SERRANDA, PORTONE_PALAZZO, RINGHIERA_BALCONE, LAMPIONE_MODERNO, PALETTO, CESTINO_RIFIUTI, LAMPIONE_GRANDE, SERBATOIO_TETTO, ANTENNA_TETTO, STENDIBIANCHERIA, FONTANA_VENERE;
	/** The ornaments of the monuments (TF-19): statue, eagle, urn, rose window and the four dials with moving hands. */
	public static Block STATUA_NICCHIA, AQUILA_PIETRA, URNA_PIETRA, ROSONE, QUADRANTE_ORE, QUADRANTE_DATA, QUADRANTE_SOLE, QUADRANTE_LUNA, OROLOGIO_STAZIONE, FONTANA_SATURNO,
			FONTANA_TRITONE, STATUA_RE, BUSTO_PIETRA;
	/** The salt pans (TF-22): the shaft of a mill with its turning wheel, the sluice gate, the wheelbarrow and the shovel of the salt makers, the little piles they leave in the basins. */
	public static Block PALE_MULINO, PARATOIA, CARRIOLA_SALE, PALA_SALE, MUCCHIO_SALE;
	/** The port (TF-21): coiled rope, tyre fender, fish trap, heap of nets, anchor, fishing lamp; the gozzi, one kind for each colour. */
	public static Block CIMA_AVVOLTA, PARABORDO, NASSA, RETE_PESCA, ANCORA, LAMPARA;
	public static final List<net.minecraft.world.entity.EntityType<GozzoEntity>> GOZZI = new ArrayList<>();
	/** The fronts of the houses (TF-5, TF-6, TF-8): windows with their shutters in three paints, sliding ones of the flats, shop windows... */
	public static Block FINESTRA_INFERRIATA, FINESTRA_SCALA, SOLETTA_BALCONE, LESENA, MARCAPIANO, TIMPANO, TIMPANO_CURVO, PLUVIALE, CONDIZIONATORE,
			FERRI_ATTESA, STENDITOIO_TERRAZZA, PILASTRO_PORTICO, PONTEGGIO, PONTEGGIO_TELO, ARGANO_PONTEGGIO, FUNE_ARGANO, BETONIERA;
	public static final List<Block> FINESTRE = new ArrayList<>(), PORTEFINESTRE = new ArrayList<>(), RINGHIERE = new ArrayList<>(), TENDE_SOLE = new ArrayList<>();
	public static BlockEntityType<QuadranteEntity> QUADRANTE;
	public static BlockEntityType<PaleMulinoEntity> PALE;
	/** The words on the boards, the plaques and the poles (Scritto). */
	public static BlockEntityType<ScrittaEntity> SCRITTA;
	/** Where the statues and the fountains of free faces are drawn. */
	public static BlockEntityType<StatuaEntity> STATUA;
	public static BlockEntityType<VetrinaEntity> VETRINA;
	private static final List<Block> ALL = new ArrayList<>();

	@Override
	public void onInitialize() {
		VASO_GERANI = arredo("vaso_gerani", Block.box(5, 0, 5, 11, 9, 11), BlockSoundSets.STONE, 0.6f);
		SEDIA_IMPAGLIATA = arredo("sedia_impagliata", Shapes.or(Block.box(4.6, 0, 4.6, 11.4, 7.5, 11.4),
				Block.box(4.6, 7.5, 10.6, 11.4, 14.9, 11.4)), BlockSoundSets.WOOD, 1.0f);
		TAVOLINO_BAR = arredo("tavolino_bar", Shapes.or(Block.box(3.2, 11.4, 3.2, 12.8, 12, 12.8),
				Block.box(7.5, 0, 7.5, 8.5, 11.4, 8.5), Block.box(4.4, 0, 4.4, 11.6, 1.2, 11.6)), BlockSoundSets.STONE, 1.5f);
		BANCONE_BAR = arredo("bancone_bar", Block.box(0, 0, 2.4, 16, 17.6, 13), BlockSoundSets.WOOD, 2.0f);
		// sits on the counter: its feet are 1.6 px up, on the marble top that rises into this cell
		MACCHINA_CAFFE_LEVA = arredo("macchina_caffe_leva", Block.box(2.5, 1.6, 3.8, 13.5, 10.2, 13.2), BlockSoundSets.METAL, 2.0f);
		VETRINA_DOLCI = arredo("vetrina_dolci", Block.box(0, 0, 1.6, 16, 20, 14.2), BlockSoundSets.GLASS, 1.5f);
		// the lanes of the old town: an iron arm on the wall behind (south) and a lantern that lights the street
		LANTERNA_A_MURO = arredo("lanterna_a_muro", Shapes.or(Block.box(6.4, 6, 15.4, 9.6, 14.4, 16), Block.box(7.6, 12.4, 6.6, 8.4, 13.2, 15.4),
				Block.box(4.8, 1.4, 3.8, 11.2, 12.4, 10.2)), BlockSoundSets.LANTERN, 1.0f, 15);
		// the green LED cross of the pharmacies, flag-like, perpendicular to the wall behind (south)
		CROCE_FARMACIA = arredo("croce_farmacia", Block.box(7, 2.5, 2.5, 9, 13.5, 16), BlockSoundSets.METAL, 1.0f, 12);
		// the fish market: the sloping counter with crushed ice and the catch of the day, the polystyrene crate, and
		// the cast-iron bollard of the quays
		BANCO_PESCE = arredo("banco_pesce", Shapes.or(Block.box(0, 0, 0.9, 16, 14, 15.5), Block.box(0, 14, 14.3, 16, 15.6, 15.5)),
				BlockSoundSets.METAL, 2.0f);
		CASSETTA_PESCE = arredo("cassetta_pesce", Block.box(3, 0, 5, 13, 3, 11), BlockSoundSets.WOOL, 0.4f);
		BITTA = arredo("bitta", Block.box(4.4, 0, 4.4, 11.6, 8, 11.6), BlockSoundSets.IRON, 4.0f);
		// the cast-iron bollard at the edges of the pavements and the mouths of the pedestrian streets, and the green
		// cast-iron litter bin beside benches and stops
		PALETTO = arredo("paletto", Block.box(6.6, 0, 6.6, 9.4, 14.6, 9.4), BlockSoundSets.IRON, 3.0f);
		CESTINO_RIFIUTI = arredo("cestino_rifiuti", Block.box(4.7, 0, 4.7, 11.3, 13.8, 11.3), BlockSoundSets.METAL, 2.0f);
		// the water tank of the Sicilian terraces (E-32): white ribbed plastic on a galvanised frame, a metre and a half
		SERBATOIO_TETTO = arredo("serbatoio_tetto", Block.box(0.5, 0, 0.5, 15.5, 16, 15.5), BlockSoundSets.STONE, 1.5f);
		// the clothes rack under the windows of the vicoli (E-34): iron brackets on the wall (south), three cords, the washing
		// (a click, the rain or the maestrale take it in: "open" is the bare rack)
		STENDIBIANCHERIA = register("stendibiancheria", BlockSoundSets.WOOL, 0.5f, p -> new ApribileBlock(p, Block.box(0.8, 4, 6, 15.4, 14, 16), SoundEvents.BUNDLE_REMOVE_ONE, SoundEvents.BUNDLE_INSERT));
		// bigger than a block (MultiArredoBlock; keep the parts in step with MULTI in tools/sync_arredi.py):
		// the cast-iron lamp post of the old town, four metres and its lantern, lit at the top only
		VoxelShape shaft = Block.box(6.4, 0, 6.4, 9.6, 16, 9.6);
		LAMPIONE_STORICO = multi("lampione_storico", new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}}, BlockSoundSets.METAL, 3.0f, 15,
				Shapes.or(Block.box(4.5, 0, 4.5, 11.5, 11, 11.5), Block.box(6.4, 11, 6.4, 9.6, 16, 9.6)), shaft, shaft,
				Shapes.or(shaft, Block.box(4, 11.4, 7.6, 12, 12, 8.4)), Block.box(4.4, 0, 4.4, 11.6, 15.4, 11.6));
		// the galvanised steel pole of the new city, eight metres, its arm and lamp reaching out over the street in
		// front (north, for the pole facing north)
		VoxelShape pole = Block.box(6.9, 0, 6.9, 9.1, 16, 9.1);
		LAMPIONE_MODERNO = multiLit("lampione_moderno", new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {0, 6}, {0, 7}},
				BlockSoundSets.METAL, 3.0f, aTerra(partsLight(15, 7), 3), Shapes.or(Block.box(5.5, 0, 5.5, 10.5, 4, 10.5), pole), pole, pole, pole, pole, pole, pole,
				Shapes.or(Block.box(7.1, 0, 7.1, 8.9, 11, 8.9), Block.box(5.6, 7.4, 0, 10.4, 10.2, 8.9)));
		// the great lamp standard of the harbour quays (E-03), ten metres of green cast iron: moulded base, fluted shaft
		// with rings, four arms with hanging lanterns and a lantern on top; the lanterns light the quay (parts 7 and 8)
		VoxelShape wide = Block.box(5.6, 0, 5.6, 10.4, 16, 10.4), slim = Block.box(6, 0, 6, 10, 16, 10);
		LAMPIONE_GRANDE = multiLit("lampione_grande", new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}, {0, 4}, {0, 5}, {0, 6}, {0, 7}, {0, 8}, {0, 9}},
				BlockSoundSets.METAL, 3.5f, aTerra(partsLight(15, 7, 8), 4),
				Shapes.or(Block.box(2, 0, 2, 14, 11.5, 14), Block.box(4, 11.5, 4, 12, 16, 12)),
				Shapes.or(Block.box(3.5, 0, 3.5, 12.5, 5.5, 12.5), Block.box(5, 5.5, 5, 11, 8, 11), Block.box(5.6, 8, 5.6, 10.4, 16, 10.4)),
				wide, wide, slim, slim, slim, Shapes.or(Block.box(6.3, 0, 6.3, 9.7, 14, 9.7), Block.box(5.5, 14, 5.5, 10.5, 16, 10.5)),
				Shapes.or(Block.box(3.5, 0, 3.5, 12.5, 5, 12.5), Block.box(4.4, 5, 4.4, 11.6, 16, 11.6)), Block.box(4.4, 0, 4.4, 11.6, 8, 11.6));
		// the fountain of the Venere Anadiomene in Piazza Mercato del Pesce (TF-19), five metres of cast iron on a step of
		// stone: four basins under the lions' masks of the pedestal, the draped figure on top
		FONTANA_VENERE = fountain("fontana_venere", 5, BlockSoundSets.METAL, 3.5f,
				new double[][] {{0.5, 1.7, 0.1, 0.5, 1, -0.3}, {0.9, 1.7, 0.5, 1.3, 1, 0.5}, {0.5, 1.7, 0.9, 0.5, 1, 1.3}, {0.1, 1.7, 0.5, -0.3, 1, 0.5}},
				Block.box(0, 0, 0, 16, 16, 16), Block.box(0, 0, 0, 16, 16, 16), Block.box(1, 0, 1, 15, 16, 15),
				Shapes.or(Block.box(0, 0, 0, 16, 2, 16), Block.box(3.5, 2, 3.5, 12.5, 16, 12.5)), Block.box(4, 0, 4, 12, 14, 12));
		// the ornaments of the monuments (TF-19), in pale stone: a plain draped figure with a book for the niches and the
		// balustrades, the eagle of Palazzo Senatorio with its staff, the urns, the rose window with its twelve columns
		STATUA_NICCHIA = multi("statua_nicchia", new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.STONE, 2.0f, 0,
				Shapes.or(Block.box(3, 0, 3, 13, 4, 13), Block.box(4, 4, 4, 12, 16, 12)), Block.box(4, 0, 4, 12, 13, 12));
		AQUILA_PIETRA = arredo("aquila_pietra", Shapes.or(Block.box(4, 0, 4, 12, 4, 12), Block.box(0, 4, 5, 16, 16, 11)), BlockSoundSets.STONE, 2.0f);
		URNA_PIETRA = arredo("urna_pietra", Block.box(3.4, 0, 3.4, 12.6, 16, 12.6), BlockSoundSets.STONE, 1.5f);
		VoxelShape rose = Block.box(0, 0, 1, 16, 16, 9);
		ROSONE = multi("rosone", QuadranteBlock.PARTS, BlockSoundSets.STONE, 2.0f, 0, rose, rose, rose, rose, rose, rose, rose, rose, rose);
		// and the four dials: the hours and the date of Palazzo Senatorio, lit at night; the sun and the moon of 1596 of the
		// Torre dell'Orologio, carved in the wall
		QUADRANTE_ORE = dial("quadrante_ore", QuadranteTime.ORE, 9, 9);
		QUADRANTE_DATA = dial("quadrante_data", QuadranteTime.DATA, 9, 9);
		QUADRANTE_SOLE = dial("quadrante_sole", QuadranteTime.SOLE, 12, 0);
		QUADRANTE_LUNA = dial("quadrante_luna", QuadranteTime.LUNA, 12, 0);
		// the clock of the railway station, half as wide
		OROLOGIO_STAZIONE = dial("orologio_stazione", QuadranteTime.ORE, QuadranteBlock.SMALL, 4, 9);
		QUADRANTE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrapaniIds.id("quadrante"),
				new BlockEntityType<>(QuadranteEntity::new, java.util.Set.of(QUADRANTE_ORE, QUADRANTE_DATA, QUADRANTE_SOLE, QUADRANTE_LUNA, OROLOGIO_STAZIONE)));
		// the fountains of Saturno and of the Triton (TF-19), water running from shell to shell and from the mouths of the sea
		// horses; the king of the square that has his name; the busts on their pillars along the avenues of the Villa
		VoxelShape shaft3 = Block.box(3, 0, 3, 13, 16, 13), bowl = Block.box(0, 0, 0, 16, 16, 16);
		FONTANA_SATURNO = fountain("fontana_saturno", 5, BlockSoundSets.STONE, 3.0f,
				new double[][] {{0.5, 2.7, -0.4, 0.5, 1.6, -0.6}, {1.4, 2.7, 0.5, 1.5, 1.6, 0.5}, {-0.4, 2.7, 0.5, -0.5, 1.6, 0.5}, {0.5, 1.5, -0.8, 0.5, 0.9, -1},
						{1.7, 1.5, 0.5, 1.9, 0.9, 0.5}, {-0.7, 1.5, 0.5, -0.9, 0.9, 0.5}},
				shaft3, bowl, bowl, shaft3, Block.box(4, 0, 4, 12, 16, 12));
		FONTANA_TRITONE = fountain("fontana_tritone", 4, BlockSoundSets.STONE, 3.0f,
				new double[][] {{1.4, 1.8, -0.9, 1.9, 0, -2.6}, {-0.4, 1.8, -0.9, -0.9, 0, -2.6}, {0.7, 3.4, 0, 0.6, 0.6, -2.2}, {1.8, 1.2, 1.6, 3, 0, 2.6}, {-0.8, 1.2, 1.6, -2, 0, 2.6}},
				bowl, bowl, Block.box(3, 0, 3, 13, 16, 13), Block.box(5, 0, 4, 11, 7, 11));
		STATUA_RE = multi("statua_re", new int[][] {{0, 0}, {0, 1}, {0, 2}, {0, 3}}, BlockSoundSets.STONE, 2.5f, 0,
				Shapes.or(Block.box(0, 0, 0, 16, 9, 16), Block.box(1, 9, 1, 15, 16, 15)), Block.box(1, 0, 1, 15, 15, 15), Block.box(3, 0, 3, 13, 16, 12),
				Block.box(3, 0, 4, 13, 14, 12));
		BUSTO_PIETRA = multi("busto_pietra", new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.STONE, 2.0f, 0, Block.box(4, 0, 4, 12, 16, 12),
				Block.box(4, 0, 4, 12, 15, 12));
		// the salt pans (TF-22): the wheel of the mills on its shaft, the sluices between the basins, the tools of the harvest
		PALE_MULINO = register("pale_mulino", BlockSoundSets.WOOD, 3.0f, p -> new PaleMulinoBlock(p, Block.box(5.4, 5.4, 0, 10.6, 10.6, 16)));
		PALE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrapaniIds.id("pale_mulino"),
				new BlockEntityType<>(PaleMulinoEntity::new, java.util.Set.of(PALE_MULINO)));
		PARATOIA = register("paratoia", BlockSoundSets.WOOD, 2.0f, p -> new ParatoiaBlock(p, Shapes.or(Block.box(1, 0, 6.4, 3.4, 16, 9.6),
				Block.box(12.6, 0, 6.4, 15, 16, 9.6), Block.box(3.4, 0, 7.2, 12.6, 8, 8.8), Block.box(0.4, 15.2, 6.8, 15.6, 17.4, 9.2))));
		CARRIOLA_SALE = arredo("carriola_sale", Shapes.or(Block.box(2.2, 5.2, 2, 13.8, 12, 15), Block.box(3.2, 0, 12, 12.8, 5.2, 13.2),
				Block.box(7, 0, 0, 9, 6, 2.6)), BlockSoundSets.WOOD, 1.0f);
		PALA_SALE = arredo("pala_sale", Shapes.or(Block.box(3.4, 0, 5.6, 12.6, 2, 11), Block.box(6.4, 2, 6, 9.6, 16, 11)), BlockSoundSets.WOOD, 0.5f);
		MUCCHIO_SALE = arredo("mucchio_sale", Shapes.or(Block.box(1, 0, 1, 15, 3, 15), Block.box(3.4, 3, 3.4, 12.6, 6, 12.6), Block.box(5.6, 6, 5.6, 10.4, 9, 10.4)),
				BlockSoundSets.SAND, 0.4f);
		// the port (TF-21): what lies on the quays and on the pontoons, and the tyres on their faces
		CIMA_AVVOLTA = arredo("cima_avvolta", Block.box(2.4, 0, 2.4, 13.6, 2.6, 13.6), BlockSoundSets.WOOL, 0.3f);
		PARABORDO = arredo("parabordo", Block.box(2.4, 2.4, 12.6, 13.6, 13.6, 15.8), BlockSoundSets.WOOL, 0.8f);
		NASSA = arredo("nassa", Block.box(3.6, 0, 3.6, 12.4, 10.2, 12.4), BlockSoundSets.SCAFFOLDING, 0.4f);
		RETE_PESCA = arredo("rete_pesca", Shapes.or(Block.box(1.2, 0, 1.6, 14.6, 3, 14.2), Block.box(4, 3, 4, 12, 6, 12)), BlockSoundSets.WOOL, 0.4f);
		ANCORA = arredo("ancora", Shapes.or(Block.box(6.6, 0.2, 0, 9.4, 2.4, 16), Block.box(1.6, 0.8, 13, 14.4, 2.6, 15), Block.box(0, 0.2, 0, 16, 2.4, 5)),
				BlockSoundSets.ANVIL, 3.0f);
		LAMPARA = arredo("lampara", Shapes.or(Block.box(5, 0, 5, 11, 9.2, 11), Block.box(4, 9.2, 4, 12, 11.6, 12)), BlockSoundSets.LANTERN, 0.8f, 14);
		for (String colour : GozzoEntity.COLOURS) {
			gozzo("gozzo_" + colour);
		}
		// the aerial of the terraces (E-33): a galvanised mast with two Yagi aerials and a satellite dish, two blocks
		VoxelShape mast = Block.box(7.4, 0, 7.4, 8.6, 16, 8.6);
		ANTENNA_TETTO = multi("antenna_tetto", new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.METAL, 1.0f, 0,
				Shapes.or(Block.box(5, 0, 5, 11, 0.8, 11), mast), Block.box(7.4, 0, 7.4, 8.6, 15, 8.6));
		// the bench of the Villa, green cast iron and chestnut slats, two blocks long (the second to the east of the
		// first, for the bench facing north)
		PANCHINA_VILLA = multi("panchina_villa", new int[][] {{0, 0}, {1, 0}}, BlockSoundSets.WOOD, 1.5f, 0,
				Shapes.or(Block.box(1.4, 0, 3, 16, 8, 12.8), Block.box(1.4, 8, 11, 16, 15, 13.6), Block.box(1.4, 8, 3.6, 3, 11.4, 11.4)),
				Shapes.or(Block.box(0, 0, 3, 14.6, 8, 12.8), Block.box(0, 8, 11, 14.6, 15, 13.6), Block.box(13, 8, 3.6, 14.6, 11.4, 11.4)));
		// the balconies of the old town: the slab on its carved corbels against the wall (south), and above it the
		// wrought-iron railing whose bars swell outwards like a goose's breast
		LASTRA_BALCONE = arredo("lastra_balcone", Shapes.or(Block.box(0, 13.3, 6, 16, 16, 16), Block.box(2, 5, 8, 4, 13.3, 16),
				Block.box(12, 5, 8, 14, 13.3, 16)), BlockSoundSets.STONE, 2.5f);
		RINGHIERA_PETTO_OCA = arredo("ringhiera_petto_oca", Block.box(0, 0, 3.3, 16, 16.2, 8), BlockSoundSets.METAL, 2.0f);
		// the railing of a balcony one block wide, the swelling front and the two sides back to the wall: the
		// balconies of the generated city
		RINGHIERA_BALCONE = arredo("ringhiera_balcone", Shapes.or(Block.box(0, 0, 3.3, 16, 16.2, 8), Block.box(0, 0, 8, 0.6, 16.2, 16),
				Block.box(15.4, 0, 8, 16, 16.2, 16)), BlockSoundSets.METAL, 2.0f);
		// the green louvred shutters of a window (two blocks tall) and the galvanised rolling shutter of a shop
		// (three blocks tall), both against the wall behind them: a right click opens and closes them
		VoxelShape leaves = Block.box(0, 0, 15, 16, 16, 16);
		PERSIANA = openable("persiana", new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.WOOD, 1.0f,
				SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundEvents.WOODEN_TRAPDOOR_CLOSE,
				new VoxelShape[] {leaves, leaves}, new VoxelShape[] {leaves, leaves});
		VoxelShape sheet = Block.box(0, 0, 13.5, 16, 16, 16);
		VoxelShape guides = Shapes.or(Block.box(0, 0, 13.5, 1, 16, 16), Block.box(15, 0, 13.5, 16, 16, 16));
		SERRANDA = openable("serranda", new int[][] {{0, 0}, {0, 1}, {0, 2}}, BlockSoundSets.METAL, 3.0f,
				SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE,
				new VoxelShape[] {sheet, sheet, Shapes.or(Block.box(0, 0, 13.5, 16, 12, 16), Block.box(0, 12, 10.5, 16, 16, 16))},
				new VoxelShape[] {guides, guides, Shapes.or(Block.box(0, 0, 13.5, 1, 12, 16), Block.box(15, 0, 13.5, 16, 12, 16),
						Block.box(0, 10.8, 10.5, 16, 16, 16))});
		// the walnut door of the palaces of the old town, two leaves three blocks tall that open into the entrance
		// hall: parts 0, 2, 4 are the left leaf from the bottom, 1, 3, 5 the right one
		VoxelShape door = Block.box(0, 0, 12.3, 16, 16, 15);
		VoxelShape leftHinge = Block.box(0, 0, 15, 2.7, 16, 16), rightHinge = Block.box(13.3, 0, 15, 16, 16, 16);
		PORTONE_PALAZZO = openable("portone_palazzo", new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {0, 2}, {1, 2}}, BlockSoundSets.WOOD, 4.0f,
				SoundEvents.WOODEN_DOOR_OPEN, SoundEvents.WOODEN_DOOR_CLOSE,
				new VoxelShape[] {door, door, door, door, door, door},
				new VoxelShape[] {leftHinge, rightHinge, leftHinge, rightHinge, leftHinge, rightHinge});
		fronts();
		terraces();
		ArrediInterni.register();
		STATUA = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrapaniIds.id("statua"), new BlockEntityType<>(StatuaEntity::new,
				ALL.stream().filter(b -> b instanceof StatuaBlock || b instanceof FontanaBlock || b instanceof PortaleBlock).collect(java.util.stream.Collectors.toUnmodifiableSet())));
		SCRITTA = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrapaniIds.id("scritta"), new BlockEntityType<>(ScrittaEntity::new, java.util.Set.copyOf(ArrediInterni.WRITTEN)));
		VETRINA = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, TrapaniIds.id("vetrina"), new BlockEntityType<>(VetrinaEntity::new, java.util.Set.copyOf(ArrediInterni.SHOPS)));
		// the chairs that are older than the list
		ArrediInterni.seat(SEDIA_IMPAGLIATA, 7.5);
		ArrediInterni.seat(PANCHINA_VILLA, 8);
	}

	/**
	 * What the fronts of the generated houses are made of (Facades in the world feature names these pieces). Windows fill the
	 * hole of a wall, half a block thick; a right click opens and closes their shutters, and one walks out of an open French
	 * window. Balconies and mouldings stand in the cell before the wall.
	 */
	private static void fronts() {
		VoxelShape pane = Block.box(0, 0, 0, 16, 16, 8), slide = Block.box(0, 0, 2.4, 16, 16, 9);
		VoxelShape jambs = Shapes.or(Block.box(0, 0, 0, 0.8, 16, 8), Block.box(15.2, 0, 0, 16, 16, 8));
		for (String paint : List.of("verde", "marrone", "grigia")) {
			FINESTRE.add(window("finestra_" + paint, new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.WOOD, 1.0f, SoundEvents.WOODEN_TRAPDOOR_OPEN,
					SoundEvents.WOODEN_TRAPDOOR_CLOSE, new VoxelShape[] {pane, pane}, new VoxelShape[] {pane, pane}));
		}
		for (String paint : List.of("verde", "marrone", "grigia")) {
			PORTEFINESTRE.add(window("portafinestra_" + paint, new int[][] {{0, 0}, {0, 1}, {0, 2}}, BlockSoundSets.WOOD, 1.0f, SoundEvents.WOODEN_DOOR_OPEN,
					SoundEvents.WOODEN_DOOR_CLOSE, new VoxelShape[] {pane, pane, pane}, new VoxelShape[] {jambs, jambs, jambs}));
		}
		FINESTRA_INFERRIATA = window("finestra_inferriata", new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.METAL, 3.0f, null, null, new VoxelShape[] {pane, pane}, null);
		for (String frame : List.of("bianca", "marrone", "grigia")) {
			FINESTRE.add(window("finestra_moderna_" + frame, new int[][] {{0, 0}, {1, 0}}, BlockSoundSets.METAL, 1.0f, SoundEvents.IRON_TRAPDOOR_OPEN,
					SoundEvents.IRON_TRAPDOOR_CLOSE, new VoxelShape[] {slide, slide}, new VoxelShape[] {slide, slide}));
			FINESTRE.add(register("finestra_stretta_" + frame, BlockSoundSets.METAL, 1.0f, p -> new FinestraBlock.Stretta(p, slide, SoundEvents.IRON_TRAPDOOR_OPEN,
					SoundEvents.IRON_TRAPDOOR_CLOSE)));
		}
		// the left pane of a sliding door slides behind the right one; the narrow ones turn into the room on their hinges
		VoxelShape way = Block.box(0, 0, 2.4, 1.6, 16, 9), turned = Block.box(14.6, 0, 6, 16, 16, 16);
		for (String frame : List.of("bianca", "marrone", "grigia")) {
			PORTEFINESTRE.add(window("portafinestra_moderna_" + frame, new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, BlockSoundSets.METAL, 1.0f,
					SoundEvents.IRON_TRAPDOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE, new VoxelShape[] {slide, slide, slide, slide},
					new VoxelShape[] {way, slide, way, slide}));
			PORTEFINESTRE.add(window("portafinestra_stretta_" + frame, new int[][] {{0, 0}, {0, 1}}, BlockSoundSets.METAL, 1.0f, SoundEvents.IRON_TRAPDOOR_OPEN,
					SoundEvents.IRON_TRAPDOOR_CLOSE, new VoxelShape[] {slide, slide}, new VoxelShape[] {turned, turned}));
		}
		FINESTRA_SCALA = register("finestra_scala", BlockSoundSets.GLASS, 1.0f, p -> new FinestraBlock.Fissa(p, Block.box(0, 0, 1.6, 16, 16, 11.4)));
		SOLETTA_BALCONE = arredo("soletta_balcone", Block.box(0, 9.6, 0, 16, 16, 16), BlockSoundSets.STONE, 2.5f);
		VoxelShape line = Block.box(0, 0, 5.9, 16, 16, 7.3), end = Block.box(0, 0, 7.3, 1.2, 16, 16);
		railing("ringhiera_dritta", BlockSoundSets.METAL, line, end);
		railing("ringhiera_moderna", BlockSoundSets.METAL, Block.box(0, 0, 0.4, 16, 16, 2), Block.box(0, 0, 2, 1.2, 16, 16));
		railing("ringhiera_panciuta", BlockSoundSets.METAL, Block.box(0, 0, 3, 16, 16, 7.3), end);
		railing("parapetto_muratura", BlockSoundSets.STONE, Block.box(0, 0, 0.2, 16, 15.2, 3.2), Block.box(0, 0, 3.2, 2.6, 15.2, 16));
		railing("parapetto_vetro", BlockSoundSets.GLASS, Block.box(0, 0, 1, 16, 15.6, 2.6), Block.box(0, 0, 2.6, 1, 15.6, 16));
		LESENA = register("lesena", BlockSoundSets.STONE, 2.0f, p -> new LesenaBlock(p, Block.box(2, 0, 13, 14, 16, 16)));
		// the quarters (phase 19 [UL-37]): the verandas of Fontanelle Sud along the balconies, the pillars of the porticoes of Cappuccinelli
		railing("veranda_bassa", BlockSoundSets.GLASS, Block.box(0, 0, 0.6, 16, 16, 1.8), Block.box(0, 0, 1.6, 0.8, 16, 16));
		railing("veranda_alta", BlockSoundSets.GLASS, Block.box(0, 0, 0.6, 16, 16, 1.8), Block.box(0, 0, 1.6, 0.8, 16, 16));
		PILASTRO_PORTICO = register("pilastro_portico", BlockSoundSets.STONE, 2.5f, p -> new LesenaBlock(p, Block.box(4, 0, 1, 12, 16, 9)));
		// the building sites of the fronts (phase 19 [UL-38]): the scaffold, only its posts in the way of who walks under it; the hoist, its rope, the mixer
		VoxelShape posts = net.minecraft.world.phys.shapes.Shapes.or(Block.box(0, 0, 1, 1.2, 16, 2.2), Block.box(0, 0, 13.8, 1.2, 16, 15));
		PONTEGGIO = register("ponteggio", BlockSoundSets.METAL, 2.0f, p -> new LesenaBlock(p, posts));
		PONTEGGIO_TELO = register("ponteggio_telo", BlockSoundSets.METAL, 2.0f, p -> new LesenaBlock(p, posts));
		ARGANO_PONTEGGIO = arredo("argano_ponteggio", Block.box(4.4, 0, 6.8, 11.6, 16, 15.6), BlockSoundSets.METAL, 1.5f);
		FUNE_ARGANO = register("fune_argano", BlockSoundSets.WOOL, 0.3f, p -> new LesenaBlock(p, Block.box(7.4, 0, 5.4, 8.6, 16, 6.6)));
		BETONIERA = arredo("betoniera", Block.box(1, 0, 2, 15, 15, 15), BlockSoundSets.METAL, 2.0f);
		MARCAPIANO = arredo("marcapiano", Block.box(0, 9.4, 13.6, 16, 14.8, 16), BlockSoundSets.STONE, 1.5f);
		TIMPANO = arredo("timpano", Block.box(0, 4.4, 11.4, 16, 12, 16), BlockSoundSets.STONE, 1.5f);
		TIMPANO_CURVO = arredo("timpano_curvo", Block.box(0, 4.4, 11.4, 16, 12, 16), BlockSoundSets.STONE, 1.5f);
		PLUVIALE = arredo("pluviale", Block.box(6, 0, 12, 10, 16, 16), BlockSoundSets.METAL, 1.0f);
		CONDIZIONATORE = arredo("condizionatore", Block.box(1, 0.6, 6.7, 15, 14, 16), BlockSoundSets.METAL, 1.0f);
		for (String cloth : List.of("verde", "arancio", "azzurra", "rossa")) {
			// two blocks wide, over the heads of those on the balcony; on the terraces, the washing and the bars of a storey to come
			TENDE_SOLE.add(arredo("tenda_sole_" + cloth, Block.box(0, 10.6, 13.6, 16, 12.8, 16), BlockSoundSets.WOOL, 0.5f));
		}
	}

	/** What stands on the terraces, besides the tanks and the aerials. */
	private static void terraces() {
		FERRI_ATTESA = arredo("ferri_attesa", Block.box(4.5, 0, 4.5, 11.5, 14, 11.5), BlockSoundSets.STONE, 1.5f);
		VoxelShape left = Block.box(0.8, 0, 7.4, 1.8, 16, 8.4), right = Block.box(14.2, 0, 7.4, 15.2, 16, 8.4);
		STENDITOIO_TERRAZZA = openable("stenditoio_terrazza", new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}}, BlockSoundSets.WOOL, 0.6f, SoundEvents.BUNDLE_REMOVE_ONE, SoundEvents.BUNDLE_INSERT,
				new VoxelShape[] {left, right, left, right}, new VoxelShape[] {left, right, left, right});
	}

	private static void railing(String name, ResourceKey<BlockSoundSet> sound, VoxelShape front, VoxelShape west) {
		RINGHIERE.add(register(name, sound, 2.0f, p -> new RinghieraBlock(p, front, west)));
	}

	/** A fountain of {@code height} blocks, one part over the other, whose water runs along {@code jets} (FontanaBlock). */
	private static Block fountain(String name, int height, ResourceKey<BlockSoundSet> sound, float strength, double[][] jets, VoxelShape... north) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(strength).sound(sound).noOcclusion()
				.pushReaction(PushReaction.IMMOVEABLE).setId(key);
		int[][] parts = new int[height][];
		for (int k = 0; k < height; k++) {
			parts[k] = new int[] {0, k};
		}
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, FontanaBlock.fountain(jets, properties, parts, north));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** A dial of nine parts that stands out of the wall from {@code front} on, its middle lit when {@code light} is more than 0. */
	private static Block dial(String name, QuadranteTime kind, double front, int light) {
		return dial(name, kind, QuadranteBlock.PARTS, front, light);
	}

	private static Block dial(String name, QuadranteTime kind, int[][] parts, double front, int light) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(2.5f).sound(BlockSoundSets.STONE).noOcclusion()
				.pushReaction(PushReaction.IMMOVEABLE).setId(key);
		if (light > 0) {
			properties = properties.lightLevel(partsLight(light, parts.length == 4 ? 0 : QuadranteBlock.MIDDLE));
		}
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, QuadranteBlock.dial(kind, properties, parts, Block.box(0, 0, front, 16, 16, 16)));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** A window of several blocks, which lights up when somebody is at home (FinestraBlock). */
	private static Block window(String name, int[][] parts, ResourceKey<BlockSoundSet> sound, float strength, SoundEvent openSound, SoundEvent closeSound, VoxelShape[] closed,
			VoxelShape[] open) {
		return register(name, sound, strength, p -> FinestraBlock.window(p.pushReaction(PushReaction.IMMOVEABLE), parts, openSound, closeSound, closed, open));
	}

	/** A multi-block piece that opens and closes with a right click (MultiArredoBlock#openable). */
	private static Block openable(String name, int[][] parts, ResourceKey<BlockSoundSet> sound, float strength, SoundEvent openSound,
			SoundEvent closeSound, VoxelShape[] closed, VoxelShape[] open) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = Appesi.segna(name, BlockBehaviour.Properties.of().strength(strength).sound(sound).noOcclusion()
				.pushReaction(PushReaction.IMMOVEABLE).setId(key));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key,
				MultiArredoBlock.openable(properties, parts, openSound, closeSound, closed, open));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** A piece made of several blocks; {@code light} comes from its last part only (the lantern on top of the post). */
	private static Block multi(String name, int[][] parts, ResourceKey<BlockSoundSet> sound, float strength, int light, VoxelShape... north) {
		return multiLit(name, parts, sound, strength, light > 0 ? lastPartLight(light) : null, north);
	}

	/** A piece bigger than a block whose light (null for none) is given part by part. */
	private static Block multiLit(String name, int[][] parts, ResourceKey<BlockSoundSet> sound, float strength, ToIntFunction<BlockState> light,
								  VoxelShape... north) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(strength).sound(sound).noOcclusion()
				.pushReaction(PushReaction.IMMOVEABLE).setId(key);
		// the street lamp posts can go out (phase 19 [UL-33]): no light while they are
		boolean lamp = name.startsWith("lampione_");
		if (light != null) {
			ToIntFunction<BlockState> base = light;
			properties = properties.lightLevel(lamp ? state -> state.hasProperty(MultiArredoBlock.LIT) && !state.getValue(MultiArredoBlock.LIT) ? 0 : base.applyAsInt(state) : light);
		}
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, lamp ? MultiArredoBlock.lamp(properties, parts, north) : name.startsWith("statua_") || name.startsWith("busto_") ? StatuaBlock.statua(properties, parts, north) : MultiArredoBlock.create(properties, parts, north));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** The light of the given parts of a multi-block piece (the lanterns of the great harbour lamp standard). */
	static ToIntFunction<BlockState> partsLight(int light, int... lit) {
		return state -> {
			for (Property<?> property : state.getProperties()) {
				if (property instanceof IntegerProperty part && property.getName().equals("part")) {
					int p = state.getValue(part);
					for (int l : lit) {
						if (l == p) {
							return light;
						}
					}
					return 0;
				}
			}
			return light;
		};
	}

	/** A tall lamp lights the street, not only the air about it: in the game light fades by one at every block, so part of it comes from lower down, where the cone of the lamp has opened. */
	private static ToIntFunction<BlockState> aTerra(ToIntFunction<BlockState> lamp, int part) {
		ToIntFunction<BlockState> below = partsLight(13, part);
		return state -> Math.max(lamp.applyAsInt(state), below.applyAsInt(state));
	}

	/**
	 * The light of the last part of a multi-block piece. It reads the "part" property from the state itself: the
	 * game asks for the light while the block's states are being built, before the block's own fields are set.
	 */
	static ToIntFunction<BlockState> lastPartLight(int light) {
		return state -> {
			for (Property<?> property : state.getProperties()) {
				if (property instanceof IntegerProperty part && property.getName().equals("part")) {
					int last = part.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
					return state.getValue(part) == last ? light : 0;
				}
			}
			return light;
		};
	}

	private static Block arredo(String name, VoxelShape north, ResourceKey<BlockSoundSet> sound, float strength) {
		return arredo(name, north, sound, strength, 0);
	}

	/** @param light the block light the piece gives (lamps: 15) */
	private static Block arredo(String name, VoxelShape north, ResourceKey<BlockSoundSet> sound, float strength, int light) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = Appesi.segna(name, BlockBehaviour.Properties.of().strength(strength).sound(sound).noOcclusion().setId(key));
		if (light > 0) {
			properties = properties.lightLevel(state -> light);
		}
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new ArredoBlock(properties, north));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** A gozzo of one colour: its kind of entity and the item that puts it on the water, like the boats of the game. */
	private static void gozzo(String name) {
		ResourceKey<net.minecraft.world.entity.EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, TrapaniIds.id(name));
		net.minecraft.world.entity.EntityType<GozzoEntity> type = net.minecraft.world.entity.EntityType.Builder
				.<GozzoEntity>of((t, level) -> new GozzoEntity(t, level, () -> BuiltInRegistries.ITEM.getValue(TrapaniIds.id(name))), net.minecraft.world.entity.MobCategory.MISC)
				.noLootTable().sized(1.8f, 0.8f).eyeHeight(0.8f).clientTrackingRange(10).build(key);
		Registry.register(BuiltInRegistries.ENTITY_TYPE, key, type);
		GOZZI.add(type);
		TrapaniItems.register(name, net.minecraft.world.item.BoatItem::new, new Item.Properties().stacksTo(1)
				.component(net.minecraft.core.component.DataComponents.ENTITY_DATA, net.minecraft.world.item.component.TypedEntityData.of(type, new net.minecraft.nbt.CompoundTag())));
	}

	/** A piece of one block with a class of its own. */
	static Block register(String name, ResourceKey<BlockSoundSet> sound, float strength, java.util.function.Function<BlockBehaviour.Properties, Block> made) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, made.apply(Appesi.segna(name, BlockBehaviour.Properties.of().strength(strength).sound(sound).noOcclusion().setId(key))));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		ALL.add(block);
		return block;
	}

	/** Every piece of furniture, in the order of the catalogue. */
	public static List<Block> all() {
		return Collections.unmodifiableList(ALL);
	}
}
