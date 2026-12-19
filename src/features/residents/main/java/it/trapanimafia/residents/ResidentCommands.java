package it.trapanimafia.residents;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.gen.GenerationStats;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

/** {@code /trapani npc}, {@code /trapani npc inspect}, {@code /trapani performance}. */
final class ResidentCommands {
	private ResidentCommands() {
	}

	static void register(LiteralArgumentBuilder<CommandSourceStack> root, CommandBuildContext context) {
		root.then(Commands.literal("npc")
				.executes(ResidentCommands::summary)
				.then(Commands.literal("inspect").executes(ResidentCommands::inspect))
				.then(Commands.literal("dove").requires(TrapaniCommands.ADMIN).then(Commands.argument("nome", StringArgument.greedyString()).executes(ResidentCommands::where))));
		root.then(Commands.literal("performance").requires(TrapaniCommands.ADMIN).executes(ResidentCommands::performance));
	}

	private static int summary(CommandContext<CommandSourceStack> c) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.residents.no_census"));
			return 0;
		}
		long outdoors = census.residents().stream().filter(r -> r.alive && r.activity.outdoors()).count();
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.residents.summary", census.size(), outdoors,
				ResidentsFeature.director().activeCount()), false);
		return 1;
	}

	private static int inspect(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer player = c.getSource().getPlayerOrException();
		CittadinoEntity npc = player.level().getEntitiesOfClass(CittadinoEntity.class, player.getBoundingBox().inflate(8),
						e -> e.resident() != null)
				.stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
		if (npc == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.residents.nobody_near"));
			return 0;
		}
		Resident r = npc.resident();
		Census census = ResidentsFeature.census();
		player.sendSystemMessage(Component.literal(r.displayName()).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
				.append(Component.literal(" (" + r.fullName() + ")").withStyle(ChatFormatting.GRAY)));
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.identity", r.identity().age(),
				Component.translatable(r.profession().key()),
				r.work().placeName().isEmpty() ? Component.literal("-") : Component.literal(r.work().placeName())));
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.home",
				r.home().street().isEmpty() ? "?" : r.home().street(), r.home().number().isEmpty() ? "?" : r.home().number(),
				r.home().floor()));
		MutableComponent traits = Component.empty();
		boolean first = true;
		for (Trait t : r.traits()) {
			if (!first) {
				traits.append(", ");
			}
			traits.append(Component.translatable(t.key()));
			first = false;
		}
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.traits", traits));
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.activity", Component.translatable(r.activity.key())));
		String family = r.family().spouse() == null ? "" : name(census, r.family().spouse());
		String kids = r.family().children().stream().map(id -> name(census, id)).collect(Collectors.joining(", "));
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.family",
				family.isEmpty() ? "-" : family, kids.isEmpty() ? "-" : kids));
		Resident.Relation rel = r.relationOrNull(player.getUUID());
		player.sendSystemMessage(Component.translatable("trapani_mafia.residents.inspect.relation",
				rel == null ? 0 : rel.affinity, rel == null ? 0 : rel.trust, rel == null ? 0 : rel.timesMet));
		return 1;
	}

	/** Where somebody is now, seen or not (NC-22): by a part of the name, the surname or the nickname. */
	private static int where(CommandContext<CommandSourceStack> c) {
		Census census = ResidentsFeature.census();
		CityRepository.Loaded city = CityRepository.get();
		String asked = StringArgument.getString(c, "nome").toLowerCase(Locale.ROOT);
		if (census == null || city == null) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.residents.no_census"));
			return 0;
		}
		long clock = c.getSource().getServer().overworld().getOverworldClockTime();
		int found = 0;
		for (Resident r : census.residents()) {
			if (!r.alive || !(r.fullName() + " " + r.displayName()).toLowerCase(Locale.ROOT).contains(asked)) {
				continue;
			}
			if (++found > 8) {
				break;
			}
			PopulationDirector director = ResidentsFeature.director();
			double[] at = director.position(r, clock);
			CityPlaces.Here here = CityPlaces.describe(city, at[0], at[1]);
			String street = here.street() != null ? here.street() : here.place() != null ? here.place() : here.quarter() == null ? "?" : here.quarter();
			c.getSource().sendSuccess(() -> Component.translatable(director.entityOf(r.id()) != null ? "trapani_mafia.residents.where.seen" : director.walking(r, clock) ? "trapani_mafia.residents.where.walking"
					: "trapani_mafia.residents.where.there", r.displayName(), Component.translatable(r.activity.key()), street, (int) at[0], (int) at[1]), false);
		}
		if (found == 0) {
			c.getSource().sendFailure(Component.translatable("trapani_mafia.residents.where.nobody", asked));
		}
		return found;
	}

	private static String name(Census census, UUID id) {
		Resident o = census.get(id);
		return o == null ? "?" : o.fullName();
	}

	private static int performance(CommandContext<CommandSourceStack> c) {
		PopulationDirector d = ResidentsFeature.director();
		double avg = d.runs == 0 ? 0 : d.totalRunNanos / 1e6 / d.runs;
		CommandSourceStack s = c.getSource();
		s.sendSuccess(() -> Component.translatable("trapani_mafia.performance.header").withStyle(ChatFormatting.GOLD), false);
		s.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
				"Popolazione: %d NPC attivi · spawn %d · rimossi %d · direttore media %.2f ms, max %.2f ms (1 esecuzione/s)",
				d.activeCount(), d.spawned, d.despawned, avg, d.maxRunNanos / 1e6)), false);
		s.sendSuccess(() -> Component.literal(String.format(Locale.ROOT,
				"Generazione città: %d chunk · media %.2f ms · max %.2f ms",
				GenerationStats.chunks(), GenerationStats.averageMillis(), GenerationStats.maxMillis())), false);
		Runtime rt = Runtime.getRuntime();
		s.sendSuccess(() -> Component.literal(String.format(Locale.ROOT, "Memoria JVM: %d / %d MB",
				(rt.totalMemory() - rt.freeMemory()) / (1024 * 1024), rt.maxMemory() / (1024 * 1024))), false);
		return 1;
	}
}
