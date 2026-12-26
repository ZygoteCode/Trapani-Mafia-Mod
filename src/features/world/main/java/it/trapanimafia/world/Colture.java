package it.trapanimafia.world;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.core.provincia.Tempo;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Function;

/**
 * The country of the province (phase 20 [PV-2]), from tools/gen_colture.py: what is grown in its fields, the earth red and brown, ploughed and not, the dry-stone walls,
 * the sheets of the greenhouses, the panels of the solar fields, the marble of its quarries. The generator lays them (gen/Campagna); the plants follow the months.
 */
public final class Colture {
	public static ColturaBlock.Vite VITE;
	public static ColturaBlock ALBERELLO, GRANO, SULLA, MELONE, POMODORO, FICODINDIA, TIMO, EUFORBIA;
	public static Block AGAVE, CANNA, LENTISCO, PANNELLO_SOLARE, TELO_SERRA, MOSAICO_PISCINA, PERLATO;
	/** The deck of a trawler, to walk on: nobody sees it, and it has no item. */
	public static Block PONTE_NAVE;
	public static Block TERRA_ROSSA, TERRA_ROSSA_ARATA, TERRA_BRUNA, TERRA_BRUNA_ARATA;
	/** The dry stones of the walls: the pale ones of the plain, the lava of Pantelleria. */
	public static Block MURO_SECCO, MURETTO_SECCO, MURO_SECCO_LAVICO, MURETTO_SECCO_LAVICO;

	/** The month the world is in, with its part of the month after the point: May until somebody says otherwise (the tests, the previews). */
	private static volatile double month = 5.3;

	private Colture() {
	}

	public static double month() {
		return month;
	}

	/** Sets the month by the day of the world: for the previews, and once a second for the game. */
	public static void day(long day) {
		month = Tempo.mese(day) + 0.45;
	}

	static void register() {
		VITE = plant("vite", ColturaBlock.Vite::new, MapColor.PLANT);
		ALBERELLO = plant("alberello", p -> new ColturaBlock(p, ColturaBlock.Pianta.ALBERELLO, 12, 12), MapColor.PLANT);
		GRANO = plant("grano", p -> new ColturaBlock(p, ColturaBlock.Pianta.GRANO, 16, 13), MapColor.COLOR_YELLOW);
		SULLA = plant("sulla", p -> new ColturaBlock(p, ColturaBlock.Pianta.SULLA, 16, 12), MapColor.CRIMSON_NYLIUM);
		MELONE = plant("melone", p -> new ColturaBlock(p, ColturaBlock.Pianta.MELONE, 14, 4), MapColor.PLANT);
		POMODORO = plant("pomodoro", p -> new ColturaBlock(p, ColturaBlock.Pianta.POMODORO, 10, 16), MapColor.PLANT);
		FICODINDIA = plant("pianta_ficodindia", p -> new ColturaBlock(p, ColturaBlock.Pianta.FICODINDIA, 12, 16), MapColor.PLANT);
		AGAVE = plant("agave", p -> new Pianta(p, 14, 13), MapColor.PLANT);
		TIMO = plant("timo", p -> new ColturaBlock(p, ColturaBlock.Pianta.TIMO, 12, 6), MapColor.PLANT);
		EUFORBIA = plant("euforbia", p -> new ColturaBlock(p, ColturaBlock.Pianta.EUFORBIA, 13, 10), MapColor.PLANT);
		LENTISCO = plant("lentisco", p -> new Pianta(p, 15, 14), MapColor.PLANT);
		CANNA = plant("canna", p -> new Pianta(p, 12, 16), MapColor.GRASS);
		PANNELLO_SOLARE = block("pannello_solare", Block::new, BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE).strength(2).sound(BlockSoundSets.METAL).noOcclusion());
		// what one walks on aboard a trawler of the small ports: the boat itself is drawn by the screen (PescherecciRenderer)
		ResourceKey<Block> deck = ResourceKey.create(Registries.BLOCK, TrapaniIds.id("ponte_nave"));
		PONTE_NAVE = Registry.register(BuiltInRegistries.BLOCK, deck, new Ponte(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(-1, 3_600_000).sound(BlockSoundSets.WOOD).noOcclusion().dynamicShape().noLootTable()
				.isSuffocating((s, l, p) -> false).isValidSpawn((s, l, p, t) -> false).setId(deck)));
		TELO_SERRA = block("telo_serra", Telo::new, BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(0.4f).sound(BlockSoundSets.WOOL).noOcclusion().isSuffocating((s, l, p) -> false)
				.isRedstoneConductor((s, l, p) -> false));
		MOSAICO_PISCINA = block("mosaico_piscina", Block::new, stone(MapColor.COLOR_LIGHT_BLUE));
		PERLATO = block("perlato", Block::new, stone(MapColor.SAND));
		TERRA_ROSSA = block("terra_rossa", Block::new, earth(MapColor.TERRACOTTA_ORANGE));
		TERRA_ROSSA_ARATA = block("terra_rossa_arata", Arata::new, earth(MapColor.TERRACOTTA_ORANGE));
		TERRA_BRUNA = block("terra_bruna", Block::new, earth(MapColor.DIRT));
		TERRA_BRUNA_ARATA = block("terra_bruna_arata", Arata::new, earth(MapColor.DIRT));
		MURO_SECCO = block("muro_secco", Block::new, stone(MapColor.SAND));
		MURETTO_SECCO = block("muretto_secco", Muretto::new, stone(MapColor.SAND).forceSolidOn());
		MURO_SECCO_LAVICO = block("muro_secco_lavico", Block::new, stone(MapColor.COLOR_BLACK));
		MURETTO_SECCO_LAVICO = block("muretto_secco_lavico", Muretto::new, stone(MapColor.COLOR_BLACK).forceSolidOn());
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == TrapaniWorld.LEVEL && level.getGameTime() % 20 == 0) {
				day(it.trapanimafia.core.CityCalendar.day(level.getOverworldClockTime()));
			}
		});
	}

	private static BlockBehaviour.Properties stone(MapColor colour) {
		return BlockBehaviour.Properties.of().mapColor(colour).strength(1.6f).requiresCorrectToolForDrops().sound(BlockSoundSets.STONE);
	}

	private static BlockBehaviour.Properties earth(MapColor colour) {
		return BlockBehaviour.Properties.of().mapColor(colour).strength(0.6f).sound(BlockSoundSets.GRAVEL);
	}

	private static <B extends Block> B plant(String name, Function<BlockBehaviour.Properties, B> make, MapColor colour) {
		return block(name, make, BlockBehaviour.Properties.of().mapColor(colour).strength(0.1f).randomTicks().sound(BlockSoundSets.GRASS).noOcclusion().noCollision().noLootTable().ignitedByLava()
				.pushReaction(PushReaction.POPPED));
	}

	private static <B extends Block> B block(String name, Function<BlockBehaviour.Properties, B> make, BlockBehaviour.Properties properties) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		B block = Registry.register(BuiltInRegistries.BLOCK, key, make.apply(properties.setId(key)));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}

	/** A plant that is the same all the year. */
	private static final class Pianta extends Block {
		private final VoxelShape shape;

		private Pianta(Properties properties, double wide, double high) {
			super(properties);
			shape = Block.box(8 - wide / 2, 0, 8 - wide / 2, 8 + wide / 2, high, 8 + wide / 2);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return shape;
		}
	}

	/** What a piece of deck is like: 0 all of the block; 1 to 7 as many eighths of it from below, a step; 8 a ceiling, with somebody's floor on it; 9 a rail, too high to be jumped over. */
	public static final net.minecraft.world.level.block.state.properties.IntegerProperty FORMA = net.minecraft.world.level.block.state.properties.IntegerProperty.create("forma", 0, 9);

	/** The deck of a boat that is drawn by the screen: hard while the boat is there, and not to be seen; when it has gone out to sea ({@link it.trapanimafia.world.live.mare.Uscite}) it is air. */
	private static final class Ponte extends Block {
		private static final VoxelShape[] FORME = new VoxelShape[10];

		static {
			FORME[0] = net.minecraft.world.phys.shapes.Shapes.block();
			for (int n = 1; n < 8; n++) {
				FORME[n] = Block.box(0, 0, 0, 16, n * 2, 16);
			}
			FORME[8] = Block.box(0, 14, 0, 16, 16, 16);
			FORME[9] = Block.box(0, 0, 0, 16, 24, 16);
		}

		private Ponte(Properties properties) {
			super(properties);
			registerDefaultState(stateDefinition.any().setValue(FORMA, 0));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(FORMA);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			if (level instanceof net.minecraft.world.level.Level world && world.dimension() == TrapaniWorld.LEVEL) {
				it.trapanimafia.world.live.mare.Uscite.Barca boat = it.trapanimafia.world.live.mare.Uscite.sopra(pos.getX(), pos.getZ());
				if (boat != null && !it.trapanimafia.world.live.mare.Uscite.ferma(boat, world.getOverworldClockTime())) {
					return net.minecraft.world.phys.shapes.Shapes.empty();
				}
			}
			return FORME[state.getValue(FORMA)];
		}

		@Override
		protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState state) {
			return net.minecraft.world.level.block.RenderShape.INVISIBLE;
		}

		@Override
		protected boolean propagatesSkylightDown(BlockState state) {
			return true;
		}
	}

	/** The sheet of a greenhouse: two together show no face between them. */
	private static final class Telo extends Block {
		private Telo(Properties properties) {
			super(properties);
		}

		@Override
		protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
			return neighbour.is(this) || super.skipRendering(state, neighbour, side);
		}
	}

	/** Ploughed earth: the furrows go one way or the other. */
	private static final class Arata extends Block {
		private Arata(Properties properties) {
			super(properties);
			registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_AXIS, Direction.Axis.X));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			builder.add(BlockStateProperties.HORIZONTAL_AXIS);
		}

		@Override
		public BlockState getStateForPlacement(BlockPlaceContext context) {
			return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_AXIS, context.getHorizontalDirection().getAxis());
		}
	}

	/** A dry-stone wall between two fields: as low as it looks, one climbs over it. */
	private static final class Muretto extends WallBlock {
		private Muretto(Properties properties) {
			super(properties);
		}

		@Override
		protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return getShape(state, level, pos, context);
		}
	}
}
