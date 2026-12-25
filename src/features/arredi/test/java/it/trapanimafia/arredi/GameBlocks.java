package it.trapanimafia.arredi;

import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainerFactory;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The blocks of the game and of the mod without the game: the registries opened again, what Fabric registers at the start of the
 * mod, the registries closed. Once for all the tests that build real chunks or ask a block for its shape.
 */
public final class GameBlocks {
	private static PalettedContainerFactory containers;
	/** Whether the whole mod has started in this process ({@link Avvio}): its blocks are there already. */
	static boolean avviata;

	private GameBlocks() {
	}

	public static synchronized PalettedContainerFactory containers() throws Exception {
		if (containers != null) {
			return containers;
		}
		net.minecraft.SharedConstants.tryDetectVersion();
		net.minecraft.server.Bootstrap.bootStrap();
		List<Registry<?>> registries = List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK_ENTITY_TYPE, BuiltInRegistries.ENTITY_TYPE,
				BuiltInRegistries.SOUND_EVENT);
		int vanilla = avviata ? (int) BuiltInRegistries.BLOCK.keySet().stream().filter(k -> !k.getNamespace().equals("trapani_mafia")).count() : BuiltInRegistries.BLOCK.size();
		for (Registry<?> r : avviata ? List.<Registry<?>>of() : registries) {
			frozen(r, false);
		}
		for (String materials : avviata ? new String[0] : new String[] {"it.trapanimafia.world.Materiali", "it.trapanimafia.world.Verde", "it.trapanimafia.world.Colture"}) {
			Method register = Class.forName(materials).getDeclaredMethod("register");
			register.setAccessible(true);
			register.invoke(null);
		}
		if (!avviata) {
			new ArrediFeature().onInitialize();
		}
		for (Registry<?> r : avviata ? List.<Registry<?>>of() : registries) {
			frozen(r, true);
		}
		tags();
		int added = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			if (BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals("trapani_mafia")) {
				added++;
				for (BlockState state : block.getStateDefinition().getPossibleStates()) {
					if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) {
						Block.BLOCK_STATE_REGISTRY.add(state);
					}
					state.initCache();
				}
			}
		}
		if (added <= 100 || vanilla + added != BuiltInRegistries.BLOCK.size()) {
			throw new IllegalStateException("blocks of the mod: " + added);
		}
		MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
		Registry.register(biomes, Biomes.PLAINS, new Biome.BiomeBuilder().hasPrecipitation(true).temperature(0.8f).downfall(0.4f)
				.specialEffects(new net.minecraft.world.level.biome.BiomeSpecialEffects.Builder().waterColor(0x3F76E4).build())
				.mobSpawnSettings(net.minecraft.world.level.biome.MobSpawnSettings.EMPTY)
				.generationSettings(net.minecraft.world.level.biome.BiomeGenerationSettings.EMPTY).build());
		biomes.freeze();
		containers = PalettedContainerFactory.create(biomes);
		return containers;
	}

	/** No tags here: the heightmaps only ask whether a block is of leaves. */
	@SuppressWarnings("unchecked")
	private static void tags() {
		((MappedRegistry<Block>) (Registry<?>) BuiltInRegistries.BLOCK).prepareTagReload(new net.minecraft.tags.TagLoader.LoadResult<>(Registries.BLOCK, Map.of())).apply();
	}

	private static void frozen(Registry<?> registry, boolean frozen) throws Exception {
		Field flag = MappedRegistry.class.getDeclaredField("frozen"), waiting = MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");
		flag.setAccessible(true);
		waiting.setAccessible(true);
		flag.setBoolean(registry, frozen);
		if (!frozen) {
			waiting.set(registry, new IdentityHashMap<>());
		}
	}
}
