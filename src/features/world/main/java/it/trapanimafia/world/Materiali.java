package it.trapanimafia.world;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * The building materials of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-7), drawn by
 * tools/gen_materiali_textures.py: the calcarenite (tufo) of the old town in courses of ashlar, the finely dressed
 * stone of portals and church fronts, and the light plasters of the facades. The generator's palette uses them in
 * place of the striped sandstone, the terracotta, the quartz and the creeper face of the chiseled sandstone. And the
 * pavings of the streets (TF-11): the grey slabs of the Corso, the setts of Via Garibaldi and the vicoli, straight and on
 * the diagonal, the cobbles of the stepped lanes, the squares of Erice, the grained asphalt and the light slabs of the
 * pavements of the new city, with the half slabs that the generator lays on the steps of the streets.
 */
public final class Materiali {
	public static Block TUFO, PIETRA_DA_TAGLIO, INTONACO_OCRA, INTONACO_CREMA, INTONACO_ROSA, INTONACO_BIANCO, INTONACO_GRIGIO;
	/** The rubble masonry of grey-beige limestone of the houses of Erice (TF-22). */
	public static Block PIETRA_ERICE;
	/** The rest of Erice (TF-23): the squared stones of its towers, the great blocks of its walls, steps, slabs and low walls. */
	public static Block CONCI_ERICE, CONCI_ERICE_LASTRA, CONCI_ERICE_SCALA, MEGALITI_ERICE, PIETRA_ERICE_LASTRA, PIETRA_ERICE_SCALA, PIETRA_ERICE_MURETTO;
	/** The parapet of the Mura di Tramontana with its coping (ST-11); the tufa in steps, half slabs and low walls. */
	public static Block PARAPETTO_MURA, TUFO_LASTRA, TUFO_SCALA, TUFO_MURETTO;
	/** The rocks (MA-01): the bedded limestone of the crags of Monte Erice, the honey-coloured calcarenite of the shore. */
	public static Block ROCCIA_ERICE, ROCCIA_ERICE_LASTRA, CALCARENITE, CALCARENITE_LASTRA;
	/** The round tiles of the roofs (AR-16), new on the churches of Trapani, weathered in Erice: whole, by halves, in steps. */
	public static Block COPPI, COPPI_LASTRA, COPPI_SCALA, COPPI_VECCHI, COPPI_VECCHI_LASTRA, COPPI_VECCHI_SCALA;
	/** The salt pans (TF-22): the silt of the bottom, grey in the cold basins and pink in the warm ones, the salt of the heaps, the red painted sheets of the caps of the mills. */
	public static Block FANGO_SALINA, FANGO_SALINA_LASTRA, FANGO_ROSA, FANGO_ROSA_LASTRA, SALE, SALE_LASTRA, SALE_SCALA, LAMIERA_ROSSA, LAMIERA_ROSSA_LASTRA, LAMIERA_ROSSA_SCALA;
	/** The sports hall: the green sheets of its roof, its bare concrete. */
	public static Block LAMIERA_VERDE, LAMIERA_VERDE_LASTRA, LAMIERA_VERDE_SCALA, CEMENTO_VISTA, CEMENTO_VISTA_LASTRA, CEMENTO_VISTA_SCALA;
	/** The boats and the ships of the port (TF-21): painted boards, hull plates; whole, by halves, in steps. */
	public static Block LEGNO_BIANCO, LEGNO_BIANCO_LASTRA, LEGNO_BIANCO_SCALA, LEGNO_AZZURRO, LEGNO_AZZURRO_LASTRA, LEGNO_AZZURRO_SCALA, LEGNO_ROSSO, LEGNO_ROSSO_LASTRA,
			LEGNO_ROSSO_SCALA, LEGNO_VERDE, LEGNO_VERDE_LASTRA, LEGNO_VERDE_SCALA, ACCIAIO_BIANCO, ACCIAIO_BIANCO_LASTRA, ACCIAIO_BIANCO_SCALA, ACCIAIO_BLU, ACCIAIO_BLU_LASTRA,
			ACCIAIO_BLU_SCALA;
	/** The other plasters of the fronts (TF-5, TF-7): straw and sienna, the scratched ones of the flats, the one that has let go. */
	public static Block INTONACO_PAGLIERINO, INTONACO_SIENA, INTONACO_SCROSTATO, GRAFFIATO_AVANA, GRAFFIATO_SABBIA, GRAFFIATO_SALVIA;
	/** What the houses wear at their foot: smooth ashlar, grey stone, the klinker and the tiles of the flats, painted concrete; the bricks of those never finished. */
	public static Block BUGNATO_LISCIO, PIETRA_GRIGIA, KLINKER, PIASTRELLE_FACCIATA, CEMENTO_FACCIATA, MATTONI_FORATI;
	/** What two public buildings wear: the bricks of the custom house, the travertine of the police headquarters. */
	public static Block MATTONI_ROSSI, TRAVERTINO, FASCE_OCRA;
	/** The terraces, the floors of the flats with half a block to spare under them and the lamp set into them. */
	public static Block TERRAZZA_COTTO, TERRAZZA_GUAINA, SOLAIO, SOLAIO_LAMPADA;
	/** The cornice of the palazzi (AR-04), the coping of the parapets (AR-17), the doors of the houses. */
	public static Block CORNICIONE, VOLTA, VOLTA_TUFO, VOLTA_ERICE, CUNEO, COPERTINA, PORTA_NOCE, PORTA_VERDE, PORTA_ALLUMINIO;
	/** The lining that closes the flank of an opening on the edge of a step (TF-6). */
	public static Block RIVESTIMENTO;
	/** The insides of the houses (TF-24): the wall between two rooms, the floors of each epoch whole and half as thick, the doors of the rooms and of the flats. */
	public static Block TRAMEZZO, PORTA_INTERNA_AVORIO, PORTA_INTERNA_NOCE, PORTA_CAPOSCALA;
	public static final List<Block> PAVIMENTI = new ArrayList<>(), PAVIMENTI_LASTRE = new ArrayList<>();
	/** The steps of the stairs: marble, terrazzo, terracotta with its risers of majolica. */
	public static Block MARMO, MARMO_LASTRA, MARMO_SCALA, GRANIGLIA, GRANIGLIA_LASTRA, GRANIGLIA_SCALA, COTTO, COTTO_LASTRA, COTTO_SCALA;
	/** The terraces over a low storey, half as thick. */
	public static Block TERRAZZA_COTTO_LASTRA, TERRAZZA_GUAINA_LASTRA;
	/** What the monuments wear (TF-19): the green majolica of the domes, the diamond-pointed ashlar of the Giudecca. */
	public static Block MAIOLICA_VERDE, BUGNATO_DIAMANTE, MAIOLICA_SCACCHI;
	/** The pavings of Trapani (TF-11, drawn by tools/gen_selciato_textures.py) and their half slabs for the steps. */
	public static Block LASTRE_GRIGIE, BASOLE, BASOLE_DIAGONALE, CIOTTOLI, RIQUADRI_ERICE, ASFALTO, MARCIAPIEDE, CORDOLO;
	public static Block LASTRE_GRIGIE_LASTRA, BASOLE_LASTRA, CIOTTOLI_LASTRA, ASFALTO_LASTRA, MARCIAPIEDE_LASTRA;
	/** The light bark of the ficus and of the coral trees of the avenues; what is set in the asphalt: manholes, gullies, patches. */
	public static Block PILONE_ZINCATO;
	public static Block TRONCO_GRIGIO, CORTECCIA_GRIGIA, TRONCO_SOTTILE, ASFALTO_TOMBINO, ASFALTO_CADITOIA, ASFALTO_RATTOPPO, ASFALTO_BUCA, PAVIMENTO_TATTILE;
	/** The ground of the road works that take half a street (phase 19 [UL-19]): the hole, the milled asphalt, the fresh one. */
	public static Block SCAVO, PIETRISCO, ASFALTO_FRESATO, ASFALTO_FRESCO;
	/** The paint of the streets (ST-06), a layer on the asphalt: lines white and blue, the stripes of the crossings. */
	public static RigaBlock RIGA_BIANCA, RIGA_BLU, RIGA_GIALLA, STRISCIA_BIANCA, STRISCIA_BIANCA_ROSSA;
	/** The cycle lane of the avenue, a metre and a half of red between two white lines, and the bicycle painted on it (phase 19 [UL-46]). */
	public static RigaBlock PISTA_CICLABILE, SIMBOLO_BICI;
	/** The dark red pavers of the Lungomare Dante Alighieri. */
	public static Block MARCIAPIEDE_ROSSO, MARCIAPIEDE_ROSSO_LASTRA;
	/** What the open ground of the town is made of (Piazzali): interlocking pavers, the slabs of the quays, the concrete of the yards. */
	public static Block FORMELLA_ALBERO, AUTOBLOCCANTI, AUTOBLOCCANTI_LASTRA, LASTRE_BANCHINA, LASTRE_BANCHINA_LASTRA, BATTUTO, BATTUTO_LASTRA;

	private Materiali() {
	}

	static void register() {
		TUFO = block("tufo", 1.5f, MuroBlock::new);
		PIETRA_DA_TAGLIO = block("pietra_da_taglio", 2.0f, MuroBlock::new);
		INTONACO_OCRA = block("intonaco_ocra", 1.2f, MuroBlock::new);
		INTONACO_CREMA = block("intonaco_crema", 1.2f, MuroBlock::new);
		INTONACO_ROSA = block("intonaco_rosa", 1.2f, MuroBlock::new);
		INTONACO_BIANCO = block("intonaco_bianco", 1.2f, MuroBlock::new);
		INTONACO_GRIGIO = block("intonaco_grigio", 1.2f, MuroBlock::new);
		PIETRA_ERICE = block("pietra_erice", 2.0f, MuroBlock::new);
		MAIOLICA_VERDE = block("maiolica_verde", 1.6f);
		BUGNATO_DIAMANTE = block("bugnato_diamante", 2.0f);
		LASTRE_GRIGIE = block("lastre_grigie", 1.8f, StradaBlock::new);
		BASOLE = block("basole", 1.8f, StradaBlock::new);
		BASOLE_DIAGONALE = block("basole_diagonale", 1.8f, StradaBlock::new);
		CIOTTOLI = block("ciottoli", 1.6f, StradaBlock::new);
		RIQUADRI_ERICE = block("riquadri_erice", 1.8f, StradaBlock::new);
		ASFALTO = block("asfalto", 1.4f, StradaBlock::new);
		MARCIAPIEDE = block("marciapiede", 1.6f, StradaBlock::new);
		CORDOLO = block("cordolo", 2.0f, StradaBlock::new);
		LASTRE_GRIGIE_LASTRA = slab("lastre_grigie_lastra", 1.8f);
		BASOLE_LASTRA = slab("basole_lastra", 1.8f);
		CIOTTOLI_LASTRA = slab("ciottoli_lastra", 1.6f);
		ASFALTO_LASTRA = slab("asfalto_lastra", 1.4f);
		MARCIAPIEDE_LASTRA = slab("marciapiede_lastra", 1.6f);
		// the files of these come from tools/gen_materiali_files.py
		RIGA_BIANCA = paint("riga_bianca");
		RIGA_BLU = paint("riga_blu");
		RIGA_GIALLA = paint("riga_gialla");
		STRISCIA_BIANCA = paint("striscia_bianca");
		STRISCIA_BIANCA_ROSSA = paint("striscia_bianca_rossa");
		PISTA_CICLABILE = paint("pista_ciclabile");
		SIMBOLO_BICI = paint("simbolo_bici", SimboloBiciBlock::new);
		TRONCO_GRIGIO = block("tronco_grigio", 2.0f, BlockSoundSets.WOOD, net.minecraft.world.level.block.RotatedPillarBlock::new);
		CORTECCIA_GRIGIA = block("corteccia_grigia", 2.0f, BlockSoundSets.WOOD, Block::new);
		TRONCO_SOTTILE = block("tronco_sottile", 2.0f, BlockSoundSets.WOOD, p -> new FustoBlock(p.noOcclusion(), 10));
		PILONE_ZINCATO = block("pilone_zincato", 4.0f, BlockSoundSets.METAL, p -> new FustoBlock(p.noOcclusion(), 14)); // the pylons of the cableway
		ASFALTO_TOMBINO = block("asfalto_tombino", 1.4f, StradaBlock::new);
		ASFALTO_CADITOIA = block("asfalto_caditoia", 1.4f, StradaBlock::new);
		ASFALTO_RATTOPPO = block("asfalto_rattoppo", 1.4f, StradaBlock::new);
		ASFALTO_BUCA = block("asfalto_buca", 1.4f, StradaBlock::new);
		// the road works that take half a street (phase 19 [UL-19])
		SCAVO = block("scavo", 0.8f, BlockSoundSets.GRAVEL, StradaBlock::new);
		// the ballast of a railway, that goes up a quarter of a block at a time
		PIETRISCO = block("pietrisco", 0.9f, BlockSoundSets.GRAVEL, StradaBlock::new);
		ASFALTO_FRESATO = block("asfalto_fresato", 1.2f, StradaBlock::new);
		ASFALTO_FRESCO = block("asfalto_fresco", 1.4f, StradaBlock::new);
		// the kerb ramps of the crossings (phase 19 [UL-39]): low on the kerb, as the carriageway; whole on the pavement behind
		PAVIMENTO_TATTILE = block("pavimento_tattile", 1.6f, StradaBlock::new);
		MARCIAPIEDE_ROSSO = block("marciapiede_rosso", 1.6f, StradaBlock::new);
		MARCIAPIEDE_ROSSO_LASTRA = slab("marciapiede_rosso_lastra", 1.6f);
		FORMELLA_ALBERO = block("formella_albero", 1.2f);
		AUTOBLOCCANTI = block("autobloccanti", 1.6f, StradaBlock::new);
		AUTOBLOCCANTI_LASTRA = slab("autobloccanti_lastra", 1.6f);
		LASTRE_BANCHINA = block("lastre_banchina", 2.0f, StradaBlock::new);
		LASTRE_BANCHINA_LASTRA = slab("lastre_banchina_lastra", 2.0f);
		BATTUTO = block("battuto", 1.8f);
		BATTUTO_LASTRA = slab("battuto_lastra", 1.8f);
		CONCI_ERICE = block("conci_erice", 2.0f, MuroBlock::new);
		CONCI_ERICE_LASTRA = slab("conci_erice_lastra", 2.0f);
		CONCI_ERICE_SCALA = stairs("conci_erice_scala", 2.0f, CONCI_ERICE);
		MEGALITI_ERICE = block("megaliti_erice", 3.0f);
		PIETRA_ERICE_LASTRA = slab("pietra_erice_lastra", 2.0f);
		PIETRA_ERICE_SCALA = stairs("pietra_erice_scala", 2.0f, PIETRA_ERICE);
		PIETRA_ERICE_MURETTO = block("pietra_erice_muretto", 2.0f, WallBlock::new);
		MAIOLICA_SCACCHI = block("maiolica_scacchi", 1.6f);
		PARAPETTO_MURA = block("parapetto_mura", 2.0f);
		TUFO_LASTRA = slab("tufo_lastra", 1.5f);
		TUFO_SCALA = stairs("tufo_scala", 1.5f, TUFO);
		TUFO_MURETTO = block("tufo_muretto", 1.5f, WallBlock::new);
		ROCCIA_ERICE = block("roccia_erice", 2.0f);
		ROCCIA_ERICE_LASTRA = slab("roccia_erice_lastra", 2.0f);
		CALCARENITE = block("calcarenite", 1.5f);
		CALCARENITE_LASTRA = slab("calcarenite_lastra", 1.5f);
		FANGO_SALINA = block("fango_salina", 0.6f);
		FANGO_SALINA_LASTRA = slab("fango_salina_lastra", 0.6f);
		FANGO_ROSA = block("fango_rosa", 0.6f);
		FANGO_ROSA_LASTRA = slab("fango_rosa_lastra", 0.6f);
		SALE = block("sale", 0.6f);
		SALE_LASTRA = slab("sale_lastra", 0.6f);
		SALE_SCALA = stairs("sale_scala", 0.6f, SALE);
		LAMIERA_ROSSA = block("lamiera_rossa", 1.5f);
		LAMIERA_ROSSA_LASTRA = slab("lamiera_rossa_lastra", 1.5f);
		LAMIERA_ROSSA_SCALA = stairs("lamiera_rossa_scala", 1.5f, LAMIERA_ROSSA);
		LAMIERA_VERDE = block("lamiera_verde", 1.5f);
		LAMIERA_VERDE_LASTRA = slab("lamiera_verde_lastra", 1.5f);
		LAMIERA_VERDE_SCALA = stairs("lamiera_verde_scala", 1.5f, LAMIERA_VERDE);
		CEMENTO_VISTA = block("cemento_vista", 2.2f);
		CEMENTO_VISTA_LASTRA = slab("cemento_vista_lastra", 2.2f);
		CEMENTO_VISTA_SCALA = stairs("cemento_vista_scala", 2.2f, CEMENTO_VISTA);
		LEGNO_BIANCO = block("legno_bianco", 1.2f, BlockSoundSets.WOOD, Block::new);
		LEGNO_BIANCO_LASTRA = block("legno_bianco_lastra", 1.2f, BlockSoundSets.WOOD, SlabBlock::new);
		LEGNO_BIANCO_SCALA = block("legno_bianco_scala", 1.2f, BlockSoundSets.WOOD, p -> new StairBlock(LEGNO_BIANCO.defaultBlockState(), p));
		LEGNO_AZZURRO = block("legno_azzurro", 1.2f, BlockSoundSets.WOOD, Block::new);
		LEGNO_AZZURRO_LASTRA = block("legno_azzurro_lastra", 1.2f, BlockSoundSets.WOOD, SlabBlock::new);
		LEGNO_AZZURRO_SCALA = block("legno_azzurro_scala", 1.2f, BlockSoundSets.WOOD, p -> new StairBlock(LEGNO_AZZURRO.defaultBlockState(), p));
		LEGNO_ROSSO = block("legno_rosso", 1.2f, BlockSoundSets.WOOD, Block::new);
		LEGNO_ROSSO_LASTRA = block("legno_rosso_lastra", 1.2f, BlockSoundSets.WOOD, SlabBlock::new);
		LEGNO_ROSSO_SCALA = block("legno_rosso_scala", 1.2f, BlockSoundSets.WOOD, p -> new StairBlock(LEGNO_ROSSO.defaultBlockState(), p));
		LEGNO_VERDE = block("legno_verde", 1.2f, BlockSoundSets.WOOD, Block::new);
		LEGNO_VERDE_LASTRA = block("legno_verde_lastra", 1.2f, BlockSoundSets.WOOD, SlabBlock::new);
		LEGNO_VERDE_SCALA = block("legno_verde_scala", 1.2f, BlockSoundSets.WOOD, p -> new StairBlock(LEGNO_VERDE.defaultBlockState(), p));
		ACCIAIO_BIANCO = block("acciaio_bianco", 2.5f, BlockSoundSets.METAL, Block::new);
		ACCIAIO_BIANCO_LASTRA = block("acciaio_bianco_lastra", 2.5f, BlockSoundSets.METAL, SlabBlock::new);
		ACCIAIO_BIANCO_SCALA = block("acciaio_bianco_scala", 2.5f, BlockSoundSets.METAL, p -> new StairBlock(ACCIAIO_BIANCO.defaultBlockState(), p));
		ACCIAIO_BLU = block("acciaio_blu", 2.5f, BlockSoundSets.METAL, Block::new);
		ACCIAIO_BLU_LASTRA = block("acciaio_blu_lastra", 2.5f, BlockSoundSets.METAL, SlabBlock::new);
		ACCIAIO_BLU_SCALA = block("acciaio_blu_scala", 2.5f, BlockSoundSets.METAL, p -> new StairBlock(ACCIAIO_BLU.defaultBlockState(), p));
		INTONACO_PAGLIERINO = block("intonaco_paglierino", 1.2f, MuroBlock::new);
		INTONACO_SIENA = block("intonaco_siena", 1.2f, MuroBlock::new);
		INTONACO_SCROSTATO = block("intonaco_scrostato", 1.2f, MuroBlock::new);
		GRAFFIATO_AVANA = block("graffiato_avana", 1.2f, MuroBlock::new);
		GRAFFIATO_SABBIA = block("graffiato_sabbia", 1.2f, MuroBlock::new);
		GRAFFIATO_SALVIA = block("graffiato_salvia", 1.2f, MuroBlock::new);
		BUGNATO_LISCIO = block("bugnato_liscio", 2.0f, MuroBlock::new);
		PIETRA_GRIGIA = block("pietra_grigia", 2.0f, MuroBlock::new);
		KLINKER = block("klinker", 1.8f, MuroBlock::new);
		PIASTRELLE_FACCIATA = block("piastrelle_facciata", 1.6f, MuroBlock::new);
		CEMENTO_FACCIATA = block("cemento_facciata", 1.8f, MuroBlock::new);
		MATTONI_ROSSI = block("mattoni_rossi", 2.0f, Block::new);
		TRAVERTINO = block("travertino", 2.0f, Block::new);
		FASCE_OCRA = block("fasce_ocra", 1.4f, Block::new);
		MATTONI_FORATI = block("mattoni_forati", 1.5f, MuroBlock::new);
		TERRAZZA_COTTO = block("terrazza_cotto", 1.5f);
		TERRAZZA_GUAINA = block("terrazza_guaina", 1.5f);
		SOLAIO = slab("solaio", 1.5f);
		SOLAIO_LAMPADA = block("solaio_lampada", 1.5f, p -> new FlatBlock(p.noOcclusion().lightLevel(state -> 14), Shapes.or(Block.box(0, 8, 0, 16, 16, 16), Block.box(3, 6, 3, 13, 8, 13))));
		CORNICIONE = block("cornicione", 1.8f, p -> new StairBlock(PIETRA_DA_TAGLIO.defaultBlockState(), p));
		VOLTA = block("volta", 1.2f, p -> new StairBlock(INTONACO_BIANCO.defaultBlockState(), p));
		COPERTINA = block("copertina", 1.5f, p -> new FlatBlock(p.noOcclusion(), Block.box(0, 0, 0, 16, 2, 16)));
		PORTA_NOCE = block("porta_noce", 2.0f, BlockSoundSets.WOOD, p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p.noOcclusion()));
		PORTA_VERDE = block("porta_verde", 2.0f, BlockSoundSets.WOOD, p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p.noOcclusion()));
		PORTA_ALLUMINIO = block("porta_alluminio", 2.5f, BlockSoundSets.METAL, p -> new DoorBlock(BlockSetType.COPPER, p.noOcclusion()));
		VOLTA_TUFO = block("volta_tufo", 1.8f, p -> new StairBlock(TUFO.defaultBlockState(), p));
		VOLTA_ERICE = block("volta_erice", 1.8f, p -> new StairBlock(PIETRA_ERICE.defaultBlockState(), p));
		CUNEO = block("cuneo", 1.4f, p -> new CuneoBlock(p.noOcclusion().dynamicShape().forceSolidOn()));
		RIVESTIMENTO = block("rivestimento", 1.0f, p -> new RivestimentoBlock(p.noOcclusion().dynamicShape().forceSolidOn()));
		TRAMEZZO = block("tramezzo", 1.0f, TramezzoBlock::new);
		for (String floor : List.of("cementine_stella", "cementine_fiore", "cementine_scacchi", "cementine_esagoni", "graniglia", "graniglia_rossa", "ceramica", "gres", "cotto", "marmo",
				"cemento")) {
			PAVIMENTI.add(block("pavimento_" + floor, 1.5f, PavimentoBlock::new));
			PAVIMENTI_LASTRE.add(block("pavimento_" + floor + "_lastra", 1.5f, PavimentoBlock.Lastra::new));
		}
		TERRAZZA_COTTO_LASTRA = block("terrazza_cotto_lastra", 1.5f, PavimentoBlock.Lastra::new);
		TERRAZZA_GUAINA_LASTRA = block("terrazza_guaina_lastra", 1.5f, PavimentoBlock.Lastra::new);
		MARMO = block("marmo", 1.8f);
		MARMO_LASTRA = slab("marmo_lastra", 1.8f);
		MARMO_SCALA = stairs("marmo_scala", 1.8f, MARMO);
		GRANIGLIA = block("graniglia", 1.6f);
		GRANIGLIA_LASTRA = slab("graniglia_lastra", 1.6f);
		GRANIGLIA_SCALA = stairs("graniglia_scala", 1.6f, GRANIGLIA);
		COTTO = block("cotto", 1.5f);
		COTTO_LASTRA = slab("cotto_lastra", 1.5f);
		COTTO_SCALA = stairs("cotto_scala", 1.5f, COTTO);
		PORTA_INTERNA_AVORIO = block("porta_interna_avorio", 1.5f, BlockSoundSets.WOOD, p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p.noOcclusion()));
		PORTA_INTERNA_NOCE = block("porta_interna_noce", 1.5f, BlockSoundSets.WOOD, p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p.noOcclusion()));
		PORTA_CAPOSCALA = block("porta_caposcala", 3.0f, BlockSoundSets.WOOD, p -> new DoorBlock(BlockSetType.DEFAULT_WOOD, p.noOcclusion()));
		COPPI = block("coppi", 1.2f, CoppiBlock::new);
		COPPI_LASTRA = block("coppi_lastra", 1.2f, CoppiBlock.Lastra::new);
		COPPI_SCALA = stairs("coppi_scala", 1.2f, COPPI);
		COPPI_VECCHI = block("coppi_vecchi", 1.2f, CoppiBlock::new);
		COPPI_VECCHI_LASTRA = block("coppi_vecchi_lastra", 1.2f, CoppiBlock.Lastra::new);
		COPPI_VECCHI_SCALA = stairs("coppi_vecchi_scala", 1.2f, COPPI_VECCHI);
	}

	/** A block of a shape of its own that never turns: a coping, a floor with its lamp. */
	private static final class FlatBlock extends Block {
		private final VoxelShape shape;

		FlatBlock(BlockBehaviour.Properties properties, VoxelShape shape) {
			super(properties);
			this.shape = shape;
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return shape;
		}
	}

	private static Block slab(String name, float strength) {
		return block(name, strength, LastraBlock::new);
	}

	private static Block stairs(String name, float strength, Block of) {
		return block(name, strength, p -> new StairBlock(of.defaultBlockState(), p));
	}

	private static Block block(String name, float strength) {
		return block(name, strength, Block::new);
	}

	private static Block block(String name, float strength, Function<BlockBehaviour.Properties, Block> maker) {
		return block(name, strength, BlockSoundSets.STONE, maker);
	}

	private static Block block(String name, float strength, ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound, Function<BlockBehaviour.Properties, Block> maker) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		BlockBehaviour.Properties properties = BlockBehaviour.Properties.of().strength(strength, 6.0f).sound(sound).setId(key);
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, maker.apply(sound == BlockSoundSets.WOOD ? properties : properties.requiresCorrectToolForDrops()));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}

	/** Paint has no item: it is the city that lays it. */
	private static RigaBlock paint(String name) {
		return paint(name, RigaBlock::new);
	}

	/** The block of a piece of paint of the streets, turned as the line it belongs to. */
	public static net.minecraft.world.level.block.state.BlockState painted(it.trapanimafia.world.signals.Righe.Piece p) {
		RigaBlock block = switch (p.paint()) {
			case WHITE -> RIGA_BIANCA;
			case BLUE -> RIGA_BLU;
			case YELLOW -> RIGA_GIALLA;
			case STRIPE -> STRISCIA_BIANCA;
			case RED_STRIPE -> STRISCIA_BIANCA_ROSSA;
			case CYCLE -> PISTA_CICLABILE;
			case BIKE, BIKE_BACK -> SIMBOLO_BICI;
		};
		net.minecraft.world.level.block.state.BlockState state = block.line(p.alongX(), p.angle(), p.place());
		return block == SIMBOLO_BICI ? state.setValue(SimboloBiciBlock.VERSO, p.paint() == it.trapanimafia.world.signals.Righe.Paint.BIKE) : state;
	}

	/** Whether the ground of a street takes the paint: asphalt, at the height of the carriageway. */
	public static boolean asphalted(net.minecraft.world.level.block.state.BlockState ground) {
		return StradaBlock.low(ground) && (ground.is(ASFALTO) || ground.is(ASFALTO_TOMBINO) || ground.is(ASFALTO_CADITOIA) || ground.is(ASFALTO_RATTOPPO));
	}

	private static RigaBlock paint(String name, java.util.function.Function<BlockBehaviour.Properties, RigaBlock> maker) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, maker.apply(BlockBehaviour.Properties.of().strength(0).sound(BlockSoundSets.STONE).noOcclusion().noCollision().replaceable().noLootTable()
				.pushReaction(net.minecraft.world.level.material.PushReaction.POPPED).setId(key)));
	}
}
