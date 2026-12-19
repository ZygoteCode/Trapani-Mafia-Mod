package it.trapanimafia.justice;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.net.JusticePayloads;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.residents.ResidentHooks;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import java.util.List;

/**
 * Public order and justice: crimes reported by witnesses, wanted level and chase, arrest, police station,
 * trial for direct proceedings ("direttissima"), fines, community service, suspended sentences, detention and
 * bail with a duty to report. See docs/JUSTICE.md.
 */
public final class JusticeFeature implements ModInitializer {
	/** The long trial of the crimes of the organisations (see {@link Processo}). */
	static final net.fabricmc.fabric.api.attachment.v1.AttachmentType<Processo.Data> PROCESSO = net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry.create(
			it.trapanimafia.core.TrapaniIds.id("processo"), b -> b.persistent(Processo.Data.CODEC).copyOnDeath());
	public static final AttachmentType<JusticeData> JUSTICE = AttachmentRegistry.create(TrapaniIds.id("justice"),
			b -> b.persistent(JusticeData.CODEC).copyOnDeath().syncWith(JusticeData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	public static JusticeData data(ServerPlayer p) {
		JusticeData d = p.getAttached(JUSTICE);
		return d == null ? JusticeData.EMPTY : d;
	}

	static void save(ServerPlayer p, JusticeData d) {
		p.setAttached(JUSTICE, d);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.clientboundPlay().register(JusticePayloads.View.TYPE, JusticePayloads.View.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(JusticePayloads.Choice.TYPE, JusticePayloads.Choice.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(JusticePayloads.Choice.TYPE,
				(payload, context) -> JusticeService.choose(context.player(), payload.stage(), payload.option()));
		DialogueOptions.register(new JusticeOptions());
		Programma.register();
		Processo.register();
		Ruoli.register();
		Rieducazione.register();
		Sorveglianza.register();
		Borseggi.register();
		PostoDiBlocco.register();
		Notifica.register();
		Centrale.register();
		Casco.register();
		// the 112: a patrol comes to who called, as fast as the streets allow
		it.trapanimafia.core.Numeri.CALLS.put(it.trapanimafia.core.Numeri.EMERGENZA, p -> {
			PatrolDirector.request(p);
			return "trapani_mafia.numeri.112.risposta";
		});

		// hitting a citizen (or an officer) is a crime
		ResidentHooks.onAggression((player, npc, r) -> {
			CrimeKind kind = r.profession().lawEnforcement() ? CrimeKind.RESISTENZA : CrimeKind.AGGRESSIONE;
			TrapaniEvents.CRIME_COMMITTED.invoker().onCrime(player, kind.id(), kind.severity(), npc.blockPosition(), r.id());
		});
		TrapaniEvents.CRIME_COMMITTED.register(JusticeService::onCrime);
		// court obligations not met become a new offence
		TrapaniEvents.MISSION_COMPLETED.register((player, id, template, success) -> {
			if (!success && ("lavori_utilita".equals(template) || "obbligo_firma".equals(template))) {
				JusticeService.report(player, CrimeKind.INOTTEMPERANZA.id(), CrimeKind.INOTTEMPERANZA.severity(), 1, false);
			}
		});
		MissionsFeature.registerTicker("lavori_utilita", JusticeFeature::serviceTick);
		MissionsFeature.registerTicker("obbligo_firma", JusticeFeature::signatureTick);

		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 11) {
				JusticeService.tick(server);
			}
			if (server.getTickCount() % 40 == 23 && it.trapanimafia.core.TrapaniConfig.get().justice.patrols) {
				net.minecraft.server.level.ServerLevel city = it.trapanimafia.world.TrapaniWorld.level(server);
				if (city != null) {
					PatrolDirector.tick(city);
				}
			}
		});
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			var id = handler.player.getUUID();
			TrapaniScheduler.later(40, s -> {
				ServerPlayer p = s.getPlayerList().getPlayer(id);
				if (p != null) {
					JusticeService.resume(p);
				}
			});
		});
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			JusticeService.forget(handler.player);
			PatrolDirector.forget(handler.player.getUUID());
		});

		// players with the law-enforcement role can arrest wanted players (multiplayer)
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer officer) || !(entity instanceof ServerPlayer target)) {
				return InteractionResult.PASS;
			}
			if (!"forze_ordine".equals(FactionsFeature.profile(officer).role()) || JusticeService.heat(target) <= 0
					|| JusticeService.inProcedure(target)) {
				return InteractionResult.PASS;
			}
			JusticeService.arrest(target, officer.getName(), false);
			FactionsFeature.setProfile(officer, FactionsFeature.profile(officer).withReputation(Profile.JUSTICE, 5));
			officer.sendSystemMessage(Component.translatable("trapani_mafia.justice.you_arrested", target.getName()).withStyle(ChatFormatting.AQUA));
			return InteractionResult.SUCCESS;
		});

		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("giustizia")
				.executes(JusticeFeature::status)
				.then(Commands.literal("ricercato").requires(TrapaniCommands.ADMIN)
						.then(Commands.argument("livello", IntegerArgument.integer(0, 5)).executes(JusticeFeature::setWanted)))
				.then(Commands.literal("libera").requires(TrapaniCommands.ADMIN).executes(JusticeFeature::free))));
	}

	// ------------------------------------------------------------------ court obligations as missions

	private static void serviceTick(ServerLevel city, ServerPlayer p, Mission m, double distanceSq) {
		if (distanceSq > 14 * 14) {
			return;
		}
		int required;
		try {
			required = Integer.parseInt(m.args().get(1));
		} catch (RuntimeException e) {
			required = 60;
		}
		int done;
		try {
			done = Integer.parseInt(m.args().get(2)) + 1;
		} catch (RuntimeException e) {
			done = 1;
		}
		if (done >= required) {
			MissionsFeature.finish(p, m, "ok", false);
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.JUSTICE, 2));
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.service_done").withStyle(ChatFormatting.GREEN));
		} else {
			// progress lives in the arguments, so that the phone and the HUD show it
			MissionsFeature.update(p, new Mission(m.id(), m.template(), List.of(m.args().get(0), m.args().get(1), Integer.toString(done)),
					m.stage(), m.targetX(), m.targetZ(), m.targetResident(), m.giverResident(), m.reward(), m.deadlineDay(), m.faction()));
			p.sendOverlayMessage(Component.translatable("trapani_mafia.justice.service_progress", done, required).withStyle(ChatFormatting.AQUA));
		}
	}

	private static void signatureTick(ServerLevel city, ServerPlayer p, Mission m, double distanceSq) {
		if (distanceSq < 7 * 7) {
			MissionsFeature.finish(p, m, "ok", false);
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.signed").withStyle(ChatFormatting.GREEN));
		}
	}

	// ------------------------------------------------------------------ commands

	private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		JusticeData d = data(p);
		int heat = JusticeService.heat(p);
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.status.header").withStyle(ChatFormatting.GOLD));
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.status.wanted", JusticeService.stars(heat)));
		p.sendSystemMessage(Component.translatable("trapani_mafia.justice.status.record", d.pending().size(), d.convictions()));
		if (d.detained()) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.status.detained", d.detentionLeft() / 60, d.detentionLeft() % 60));
		}
		for (Offence o : d.record().subList(Math.max(0, d.record().size() - 5), d.record().size())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.justice.status.entry", o.day() + 1,
					Component.translatable(CrimeKind.keyOf(o.kind())), o.status(), o.outcome()).withStyle(ChatFormatting.GRAY));
		}
		return 1;
	}

	private static int setWanted(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		int level = IntegerArgument.getInteger(c, "livello");
		if (level > 0 && data(p).pending().isEmpty()) {
			long day = RoutinePlanner.day(p.level().getOverworldClockTime());
			save(p, data(p).add(CrimeKind.AGGRESSIONE.id(), CrimeKind.AGGRESSIONE.severity(), 1, day));
		}
		JusticeService.setHeat(p, level);
		Pursuit.markSeen(p);
		if (level == 0) {
			Pursuit.release(p);
		}
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.justice.wanted", JusticeService.stars(level)), true);
		return 1;
	}

	private static int free(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
		ServerPlayer p = c.getSource().getPlayerOrException();
		if (data(p).detained()) {
			Custody.release(p);
		}
		JusticeService.setHeat(p, 0);
		Pursuit.release(p);
		JusticeService.forget(p);
		ServerPlayNetworking.send(p, JusticePayloads.View.closing());
		c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.justice.freed"), true);
		return 1;
	}

	/** Number of routine patrols walking near players (for the autotest and the debug overlay). */
	public static int patrolCount() {
		return PatrolDirector.count();
	}

	/** Starts a new patrol around a player at the next pass (autotest, admin). */
	public static void requestPatrol(net.minecraft.server.level.ServerPlayer p) {
		PatrolDirector.request(p);
	}

	/** Why the last patrol around a player could not start, or null. */
	public static String patrolFailure(java.util.UUID player) {
		return PatrolDirector.lastFailure(player);
	}

	/** The two officers patrolling near a player, leader first, or an empty list. */
	public static java.util.List<java.util.UUID> patrolOfficers(java.util.UUID player) {
		return PatrolDirector.officers(player);
	}
}
