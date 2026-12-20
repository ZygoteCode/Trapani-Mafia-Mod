package it.trapanimafia.investigation;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.core.TrapaniEvents;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.residents.sim.RoutinePlanner;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/**
 * Investigations for law enforcement and journalists: a new case every morning (or on request), witnesses and
 * clues in real places, an investigation board, an arrest or an article. See docs/JUSTICE.md.
 */
public final class InvestigationFeature implements ModInitializer {
	/** The camera and its photos (see {@link FotocameraItem}). */
	public static net.minecraft.world.item.Item FOTOCAMERA, FOTO;
	/** The imaginary fugitive and the bosses under the 41-bis (see {@link Latitanza}). */
	static final AttachmentType<Latitanza.Data> LATITANZA = AttachmentRegistry.create(TrapaniIds.id("latitanza"),
			b -> b.persistent(Latitanza.Data.CODEC));
	/** The cases that failed and may open again (see {@link Archivio}). */
	static final AttachmentType<java.util.List<Archivio.Entry>> ARCHIVIO = AttachmentRegistry.create(TrapaniIds.id("archivio"),
			b -> b.persistent(Archivio.CODEC).copyOnDeath());
	/** The journalist's inquiry in instalments (see {@link Inchiesta}). */
	static final AttachmentType<Inchiesta.Data> INCHIESTA = AttachmentRegistry.create(TrapaniIds.id("inchiesta"),
			b -> b.persistent(Inchiesta.Data.CODEC).copyOnDeath());
	public static final AttachmentType<InvestigationData> INVESTIGATION = AttachmentRegistry.create(TrapaniIds.id("investigation"),
			b -> b.persistent(InvestigationData.CODEC).copyOnDeath().syncWith(InvestigationData.STREAM_CODEC, AttachmentSyncPredicate.targetOnly()));

	/** Client -> server: the player accuses a suspect from the board. */
	public record Accuse(String caseId, String suspectId) implements CustomPacketPayload {
		public static final Type<Accuse> TYPE = new Type<>(TrapaniIds.id("case_accuse"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Accuse> CODEC = StreamCodec.of(
				(buf, a) -> {
					buf.writeUtf(a.caseId, 32);
					buf.writeUtf(a.suspectId, 64);
				},
				buf -> new Accuse(buf.readUtf(32), buf.readUtf(64)));

		@Override
		public Type<Accuse> type() {
			return TYPE;
		}
	}

	@Override
	public void onInitialize() {
		FOTOCAMERA = it.trapanimafia.core.TrapaniItems.register("fotocamera", FotocameraItem::new, new net.minecraft.world.item.Item.Properties().stacksTo(1));
		FOTO = it.trapanimafia.core.TrapaniItems.register("foto", net.minecraft.world.item.Item::new, new net.minecraft.world.item.Item.Properties().stacksTo(16));
		// who investigates starts with a camera in the bag
		it.trapanimafia.core.TrapaniEvents.ROLE_CHOSEN.register((player, role, faction) -> {
			if ("giornalista".equals(role) || "forze_ordine".equals(role)) {
				net.minecraft.world.item.ItemStack camera = new net.minecraft.world.item.ItemStack(FOTOCAMERA);
				if (!player.getInventory().add(camera)) {
					player.drop(camera, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
		});
		PayloadTypeRegistry.serverboundPlay().register(Accuse.TYPE, Accuse.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(Accuse.TYPE,
				(payload, context) -> InvestigationService.accuse(context.player(), payload.caseId(), payload.suspectId()));
		DialogueOptions.register(new InvestigationOptions());
		Inchiesta.register();
		Archivio.register();
		Latitanza.register();
		Decreto.register();
		MissionsFeature.registerTicker(InvestigationService.MISSION, InvestigationService::tick);
		Revisione.register();
		Squadre.register();

		// journalists get their first story soon after choosing the role; officers after their first shift
		TrapaniEvents.ROLE_CHOSEN.register((player, role, faction) -> {
			long day = RoutinePlanner.day(player.level().getOverworldClockTime());
			InvestigationService.save(player, InvestigationService.data(player).offeredOn(day));
			if ("giornalista".equals(role)) {
				offerLater(player, 400);
			}
		});
		TrapaniEvents.MISSION_COMPLETED.register((player, id, template, success) -> {
			if ("primo_turno".equals(template) && success) {
				offerLater(player, 200);
			}
		});
		// a new case every morning for whoever has none
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 != 37) {
				return;
			}
			ServerLevel city = TrapaniWorld.level(server);
			if (city == null) {
				return;
			}
			long clock = city.getOverworldClockTime();
			long day = RoutinePlanner.day(clock);
			double hour = RoutinePlanner.hour(clock);
			if (hour < 7.5 || hour > 20) {
				return;
			}
			for (ServerPlayer p : city.players()) {
				InvestigationData d = InvestigationService.data(p);
				if (InvestigationService.investigator(p) && d.active().isEmpty() && d.lastOfferDay() < day) {
					InvestigationService.save(p, d.offeredOn(day));
					InvestigationService.offer(p, day);
				}
			}
		});

		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("indagine").then(Commands.literal("rete")
				.requires(TrapaniCommands.ADMIN).executes(c -> {
					ServerPlayer p = c.getSource().getPlayerOrException();
					if (InvestigationService.openNetwork(p) == null) {
						p.sendSystemMessage(Component.translatable("trapani_mafia.case.network.none").withStyle(ChatFormatting.GRAY));
						return 0;
					}
					return 1;
				})).executes(c -> {
			ServerPlayer p = c.getSource().getPlayerOrException();
			if (!InvestigationService.investigator(p)) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.not_investigator").withStyle(ChatFormatting.GRAY));
				return 0;
			}
			InvestigationData d = InvestigationService.data(p);
			if (d.active().isPresent()) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.current", InvestigationService.title(d.active().get()),
						d.active().get().found(), d.active().get().leads().size()).withStyle(ChatFormatting.AQUA));
				return 1;
			}
			if (InvestigationService.open(p) == null) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.case.none_available").withStyle(ChatFormatting.GRAY));
				return 0;
			}
			return 1;
		})));
	}

	private static void offerLater(ServerPlayer player, int ticks) {
		UUID id = player.getUUID();
		TrapaniScheduler.later(ticks, server -> {
			ServerPlayer p = server.getPlayerList().getPlayer(id);
			if (p != null) {
				InvestigationService.open(p);
			}
		});
	}
}
