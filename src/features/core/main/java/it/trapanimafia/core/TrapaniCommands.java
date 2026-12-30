package it.trapanimafia.core;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * The single {@code /trapani} command tree. Features contribute sub-commands here, so the core never
 * depends on feature modules. The players' sub-commands also answer to a Sicilian name (aliases).
 */
public final class TrapaniCommands {
	/** Operators only (permission level 2). */
	public static final Predicate<CommandSourceStack> ADMIN = Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS);

	@FunctionalInterface
	public interface Contribution {
		void contribute(LiteralArgumentBuilder<CommandSourceStack> root, CommandBuildContext context);
	}

	private static final List<Contribution> CONTRIBUTIONS = new CopyOnWriteArrayList<>();

	private TrapaniCommands() {
	}

	public static void contribute(Contribution contribution) {
		CONTRIBUTIONS.add(contribution);
	}

	/** What a command suggests while its words are being written. */
	@FunctionalInterface
	public interface Suggerimenti {
		CompletableFuture<Suggestions> per(CommandContext<? extends SuggestionContext> c, SuggestionsBuilder b) throws CommandSyntaxException;
	}

	/** Suggestions as the game wants them: 26.4 refuses any other kind, and with one of those no world opens. */
	public static SuggestionProvider<CommandSourceStack> suggerisce(Suggerimenti what) {
		return SuggestionProviders.serverOnly((server, c, b) -> what.per(c, b));
	}

	static void init() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> {
			LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("trapani");
			root.executes(c -> {
				c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.command.help"), false);
				return 1;
			});
			for (Contribution contribution : CONTRIBUTIONS) {
				contribution.contribute(root, context);
			}
			addAliases(root);
			dispatcher.register(root);
		});
	}

	/**
	 * Adds the Sicilian aliases ({@link CommandAliases}) after every feature has contributed. An alias is a new literal with the same
	 * requirement (the very predicate object of the Italian node: 26.4 refuses new lambdas there), the same command and
	 * the same children, which are shared, not copied.
	 */
	static void addAliases(LiteralArgumentBuilder<CommandSourceStack> root) {
		// second level first, so that the first-level aliases share children that already have their aliases
		for (CommandNode<CommandSourceStack> node : List.copyOf(root.getArguments())) {
			for (CommandNode<CommandSourceStack> child : List.copyOf(node.getChildren())) {
				String alias = CommandAliases.SECOND.get(node.getName() + "/" + child.getName());
				if (alias != null && node.getChild(alias) == null && child.getRedirect() == null) {
					node.addChild(alias(child, alias));
				}
			}
		}
		for (CommandNode<CommandSourceStack> node : List.copyOf(root.getArguments())) {
			String alias = CommandAliases.FIRST.get(node.getName());
			if (alias != null && node.getRedirect() == null && root.getArguments().stream().noneMatch(n -> n.getName().equals(alias))) {
				root.then(alias(node, alias));
			}
		}
	}

	private static CommandNode<CommandSourceStack> alias(CommandNode<CommandSourceStack> node, String name) {
		LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal(name).requires(node.getRequirement());
		if (node.getCommand() != null) {
			b.executes(node.getCommand());
		}
		for (CommandNode<CommandSourceStack> child : node.getChildren()) {
			b.then(child);
		}
		return b.build();
	}
}
