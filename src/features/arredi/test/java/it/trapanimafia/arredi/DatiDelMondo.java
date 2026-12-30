package it.trapanimafia.arredi;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.commands.suggestions.CustomSuggestion;
import net.minecraft.server.permissions.PermissionProviderCheck;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.ArgumentCommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.LayeredRegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.RegistryLayer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.WorldLoader;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.validation.DirectoryValidator;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Optional;

/** Loads the data of a world as the game does when one is opened: the pack of the game and that of the mod, the dimension, the biomes, the tags, what falls when a block breaks; and the commands. In the process of {@link Avvio}. */
final class DatiDelMondo {
	private DatiDelMondo() {
	}

	/** Where the files of the mod are. */
	private static Path nostri() throws Exception {
		for (URL u : Collections.list(DatiDelMondo.class.getClassLoader().getResources("fabric.mod.json"))) {
			if (u.getProtocol().equals("file") && Files.readString(Path.of(u.toURI())).contains("\"trapani_mafia\"")) {
				return Path.of(u.toURI()).getParent();
			}
		}
		throw new IllegalStateException("the files of the mod are not in a folder");
	}

	/** @return what is wrong */
	static List<String> prova() throws Exception {
		List<String> wrong = new ArrayList<>();
		Path ours = nostri();
		PackRepository packs = new PackRepository(new ServerPacksSource(new DirectoryValidator(p -> true)), add -> {
			Pack p = Pack.readMetaAndCreate(new PackLocationInfo("trapani_mafia", Component.literal("Trapani Mafia"), PackSource.BUILT_IN, Optional.empty()), new PathPackResources.PathResourcesSupplier(ours), PackType.SERVER_DATA,
					new PackSelectionConfig(true, Pack.Position.TOP, false));
			if (p == null) {
				wrong.add("pack.mcmeta");
			} else {
				add.accept(p);
			}
		});
		WorldLoader.InitConfig config = new WorldLoader.InitConfig(new WorldLoader.PackConfig(packs, WorldDataConfiguration.DEFAULT, false, true), Commands.CommandSelection.INTEGRATED, PermissionSet.ALL_PERMISSIONS);
		WorldLoader.<Object, Object>load(config, there -> new WorldLoader.DataLoadOutput<>("", there.datapackDimensions()), (resources, managers, registries, cookie) -> {
			guarda(managers, registries, wrong);
			return "";
		}, Runnable::run, Runnable::run).get();
		CommandDispatcher<CommandSourceStack> tree = new CommandDispatcher<>();
		CommandRegistrationCallback.EVENT.invoker().register(tree, Commands.createValidationContext(), Commands.CommandSelection.INTEGRATED);
		System.out.println("AVVIO comandi: " + tree.getRoot().getChildren().stream().map(n -> n.getName() + " (" + n.getChildren().size() + ")").toList());
		if (tree.getRoot().getChildren().isEmpty()) {
			wrong.add("no command");
		}
		tree.getRoot().getChildren().forEach(n -> argomenti(n, "/" + n.getName(), new HashSet<>(), wrong));
		return wrong;
	}

	/** The game takes only its own kinds of argument: with one of the library no world opens (30 December 2026: twenty of them, and the mod started all the same). */
	private static void argomenti(CommandNode<CommandSourceStack> n, String way, Set<CommandNode<?>> seen, List<String> wrong) {
		if (!seen.add(n)) {
			return;
		}
		if (n instanceof ArgumentCommandNode<?, ?> a) {
			try {
				SerializableArgument.castOrThrow(a.getType());
				if (a.getCustomSuggestions() != null) {
					CustomSuggestion.castOrThrow(a.getCustomSuggestions());
				}
			} catch (RuntimeException e) {
				wrong.add(way + ": " + e.getMessage());
			}
		}
		if (n.getRequirement() != null && !(n.getRequirement() instanceof PermissionProviderCheck<?>) && n.getCommand() != null && !libero(n)) {
			wrong.add(way + ": who may use it is not said as the game wants");
		}
		n.getChildren().forEach(c -> argomenti(c, way + " " + c.getName(), seen, wrong));
	}

	/** Whether anybody may use it: what a builder is born with. */
	private static boolean libero(CommandNode<CommandSourceStack> n) {
		return n.getRequirement().getClass() == Commands.literal("x").build().getRequirement().getClass() || n.getRequirement().getClass() == Commands.argument("x", StringArgument.word()).build().getRequirement().getClass();
	}

	private static void guarda(ReloadableServerResources managers, LayeredRegistryAccess<RegistryLayer> registries, List<String> wrong) {
		var all = registries.compositeAccess();
		long biomes = all.lookupOrThrow(Registries.BIOME).keySet().stream().filter(k -> k.getNamespace().equals("trapani_mafia")).count();
		boolean type = all.lookupOrThrow(Registries.DIMENSION_TYPE).keySet().stream().anyMatch(k -> k.toString().equals("trapani_mafia:trapani")), stem = all.lookupOrThrow(Registries.LEVEL_STEM).keySet().stream().anyMatch(k -> k.toString().equals("trapani_mafia:trapani"));
		System.out.println("AVVIO mondo: dimensione " + stem + ", tipo " + type + ", biomi " + biomes);
		if (!stem || !type || biomes < 5) {
			wrong.add("dimension " + stem + " type " + type + " biomes " + biomes);
		}
		long tagged = BuiltInRegistries.BLOCK.stream().filter(b -> BuiltInRegistries.BLOCK.getKey(b).getNamespace().equals("trapani_mafia")).count();
		System.out.println("AVVIO blocchi della mod: " + tagged);
	}
}
