package it.trapanimafia.racket;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.StringArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The "Sistema della Busta" and the organisation's career for players who joined one: a job a day from the
 * organisation, promotions, and the endings. Satire, abstract and non-operational. See docs/FACTIONS.md.
 */
public final class RacketFeature implements ModInitializer {
	public static final AttachmentType<RacketData> RACKET = AttachmentRegistry.create(TrapaniIds.id("racket"),
			b -> b.persistent(RacketData.CODEC).copyOnDeath());

	@Override
	public void onInitialize() {
		DialogueOptions.register(new RacketOptions());
		for (String template : RacketService.TEMPLATES) {
			MissionsFeature.registerTicker(template, RacketService::tick);
		}
		// the letter for the province (ProvinceMessage)
		MissionsFeature.registerTicker(ProvinceMessage.TEMPLATE, ProvinceMessage::tick);
		it.trapanimafia.missions.PizzinoItem.onOpened(ProvinceMessage::opened);
		TrapaniEvents.PLAYER_ARRESTED.register(ProvinceMessage::seized);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> ProvinceMessage.clear());
		// the first envelope comes the day after the first note
		TrapaniEvents.MISSION_COMPLETED.register((player, id, template, success) -> {
			if ("primo_pizzino".equals(template) && success) {
				RacketService.save(player, RacketService.data(player).offeredOn(RoutinePlanner.day(player.level().getOverworldClockTime())));
			}
			if (ProvinceMessage.TEMPLATE.equals(template)) {
				if (success) {
					ProvinceMessage.closed(id);
				} else {
					ProvinceMessage.failed(player, id);
				}
			}
		});
		// a job a day, in daylight, for members of an organisation
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 != 61) {
				return;
			}
			ServerLevel city = TrapaniWorld.level(server);
			if (city == null) {
				return;
			}
			long clock = city.getOverworldClockTime();
			double hour = RoutinePlanner.hour(clock);
			if (hour < 9 || hour > 20) {
				return;
			}
			long day = RoutinePlanner.day(clock);
			if (it.trapanimafia.core.CityCalendar.quiet(day) || it.trapanimafia.core.TrapaniConfig.get().gameplay.schoolMode) {
				return; // 21 March, or school mode: no jobs from the organisations
			}
			for (ServerPlayer p : city.players()) {
				if (RacketService.data(p).lastOfferDay() < day && RacketService.active(p) == null) {
					String next = RacketService.next(p);
					if (next != null) {
						RacketService.save(p, RacketService.data(p).offeredOn(day));
						RacketService.start(p, next);
					}
				}
				ProvinceMessage.maybeOffer(p, day, hour);
			}
		});
		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("famiglia")
				.executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					RacketData d = RacketService.data(p);
					p.sendSystemMessage(Component.translatable("trapani_mafia.racket.status", d.envelopes(), d.refused(),
							d.ending().isEmpty() ? Component.translatable("trapani_mafia.racket.status.ongoing")
									: Component.translatable("trapani_mafia.racket.ending." + d.ending() + ".short")).withStyle(ChatFormatting.GOLD));
					return 1;
				})
				.then(Commands.literal("incarico").requires(TrapaniCommands.ADMIN)
						.then(Commands.argument("tipo", StringArgument.word()).executes(c -> {
							ServerPlayer p = c.getSource().getPlayerOrException();
							String tipo = StringArgument.getString(c, "tipo");
							if ((ProvinceMessage.TEMPLATE.equals(tipo) ? ProvinceMessage.start(p) : RacketService.start(p, tipo)) == null) {
								c.getSource().sendFailure(Component.translatable("trapani_mafia.racket.cannot_start"));
								return 0;
							}
							return 1;
						})))));
	}
}
