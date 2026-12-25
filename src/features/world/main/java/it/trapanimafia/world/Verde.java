package it.trapanimafia.world;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniItems;
import it.trapanimafia.world.gen.Chiome;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Optional;

/**
 * The leaves of the trees of Trapani (docs/studi/TRAPANI_FEDELTA_VISIVA.md, TF-13), drawn by tools/gen_verde_textures.py
 * with their own colours, not the tint of a biome: the red-flowered coral trees of the avenues, the great ficus of the
 * Villa Margherita, olives, palms with their dry fronds, oleanders, pines and the citrus of the gardens. The generator
 * builds each species with its own shape ({@code world.gen.Trees}); the leaves it lays never decay.
 */
public final class Verde {
	public static Block FOGLIE_ERITRINA, FOGLIE_FICUS, FOGLIE_OLIVO, FOGLIE_PALMA, FOGLIE_PALMA_SECCA, FOGLIE_OLEANDRO,
			FOGLIE_PINO, FOGLIE_AGRUMI;
	/** What some of them look like in other months ({@link Stagioni}): the generator never lays these. */
	public static Block FOGLIE_ERITRINA_VERDE, FOGLIE_ERITRINA_POTATA, FOGLIE_OLEANDRO_VERDE, FOGLIE_AGRUMI_VERDI, FOGLIE_AGRUMI_ZAGARA;
	/** The palms (VE-04 to VE-06), from tools/gen_palme.py: their crowns of fronds in many blocks, their trunks, the dwarf palm of the beds. */
	public static ChiomaBlock CHIOMA_DATTERO, CHIOMA_CANARIE, CHIOMA_WASHINGTONIA, PALMA_NANA;
	public static Block TRONCO_DATTERO, TRONCO_CANARIE, TRONCO_WASHINGTONIA;
	/** The crowns of the fruit trees one plants (phase 25), by name: the tree, or the tree and "_fiore", "_frutto"; "rami" for those that are bare. The generator never lays these. */
	public static final java.util.Map<String, Block> FRUTTETO = new java.util.LinkedHashMap<>();
	/** The hedges of pittosporum: as high as a man, in blocks of leaves, and clipped at the knee round the beds. */
	public static Block FOGLIE_SIEPE, SIEPE;

	private Verde() {
	}

	static void register() {
		FOGLIE_ERITRINA = leaves("foglie_eritrina", MapColor.PLANT);
		FOGLIE_FICUS = leaves("foglie_ficus", MapColor.PLANT);
		FOGLIE_OLIVO = leaves("foglie_olivo", MapColor.GRASS);
		FOGLIE_PALMA = leaves("foglie_palma", MapColor.PLANT);
		FOGLIE_PALMA_SECCA = leaves("foglie_palma_secca", MapColor.DIRT);
		FOGLIE_OLEANDRO = leaves("foglie_oleandro", MapColor.PLANT);
		FOGLIE_PINO = leaves("foglie_pino", MapColor.PLANT);
		FOGLIE_AGRUMI = leaves("foglie_agrumi", MapColor.PLANT);
		FOGLIE_ERITRINA_VERDE = leaves("foglie_eritrina_verde", MapColor.PLANT);
		FOGLIE_ERITRINA_POTATA = leaves("foglie_eritrina_potata", MapColor.WOOD);
		FOGLIE_OLEANDRO_VERDE = leaves("foglie_oleandro_verde", MapColor.PLANT);
		FOGLIE_AGRUMI_VERDI = leaves("foglie_agrumi_verdi", MapColor.PLANT);
		FOGLIE_AGRUMI_ZAGARA = leaves("foglie_agrumi_zagara", MapColor.PLANT);
		for (String name : java.util.List.of("limone", "mandorlo", "mandorlo_fiore", "mandorlo_frutto", "fico", "fico_frutto", "melograno", "melograno_fiore", "melograno_frutto", "nespolo", "nespolo_frutto", "gelso",
				"gelso_frutto", "rami")) {
			FRUTTETO.put(name, leaves("foglie_" + name, name.equals("rami") ? MapColor.WOOD : MapColor.PLANT));
		}
		CHIOMA_DATTERO = crown("chioma_dattero", Chiome.DATTERO.length);
		CHIOMA_CANARIE = crown("chioma_canarie", Chiome.CANARIE.length);
		CHIOMA_WASHINGTONIA = crown("chioma_washingtonia", Chiome.WASHINGTONIA.length);
		PALMA_NANA = crown("palma_nana", 1);
		TrapaniItems.register("palma_nana", p -> new BlockItem(PALMA_NANA, p), new Item.Properties().useBlockDescriptionPrefix());
		TRONCO_DATTERO = trunk("tronco_dattero", 8);
		TRONCO_CANARIE = trunk("tronco_canarie", 14);
		TRONCO_WASHINGTONIA = trunk("tronco_washingtonia", 7);
		FOGLIE_SIEPE = leaves("foglie_siepe", MapColor.PLANT);
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id("siepe"));
		SIEPE = Registry.register(BuiltInRegistries.BLOCK, key, new Hedge(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.3f).sound(BlockSoundSets.GRASS)
				.noOcclusion().noLootTable().ignitedByLava().pushReaction(PushReaction.POPPED).setId(key)));
		TrapaniItems.register("siepe", p -> new BlockItem(SIEPE, p), new Item.Properties().useBlockDescriptionPrefix());
	}

	/** A hedge clipped at the knee: one goes round it, or jumps. */
	private static final class Hedge extends Block {
		private static final VoxelShape CLIPPED = Block.box(0, 0, 0, 16, 11, 16);

		private Hedge(Properties properties) {
			super(properties);
		}

		@Override
		protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
			return CLIPPED;
		}
	}

	private static ChiomaBlock crown(String name, int parts) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		return Registry.register(BuiltInRegistries.BLOCK, key, ChiomaBlock.of(parts, BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2f).sound(BlockSoundSets.GRASS)
				.noOcclusion().noCollision().replaceable().noLootTable().ignitedByLava().pushReaction(PushReaction.POPPED).setId(key)));
	}

	private static Block trunk(String name, int thick) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new FustoBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2).sound(BlockSoundSets.WOOD)
				.noOcclusion().ignitedByLava().noLootTable().setId(key), thick));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}

	private static Block leaves(String name, MapColor colour) {
		ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, TrapaniIds.id(name));
		Block block = Registry.register(BuiltInRegistries.BLOCK, key, new LeavesBlock(Optional.empty(), BlockBehaviour.Properties.of()
				.mapColor(colour).strength(0.2f).randomTicks().sound(BlockSoundSets.GRASS).noOcclusion().noLootTable()
				.isSuffocating((state, level, pos) -> false).isRedstoneConductor((state, level, pos) -> false)
				.ignitedByLava().pushReaction(PushReaction.POPPED).setId(key)));
		TrapaniItems.register(name, p -> new BlockItem(block, p), new Item.Properties().useBlockDescriptionPrefix());
		return block;
	}
}
