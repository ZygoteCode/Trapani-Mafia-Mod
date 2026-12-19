package it.trapanimafia.dialogue;

import it.trapanimafia.core.TrapaniCommands;
import it.trapanimafia.dialogue.net.DialoguePayloads;
import it.trapanimafia.residents.ResidentHooks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;

/**
 * Dialogue feature: Sicilian/Italian/English lines from data packs, the conversation screen and the
 * spontaneous chats between citizens.
 */
public final class DialogueFeature implements ModInitializer {
	@Override
	public void onInitialize() {
		ResourceLoader.get(PackType.SERVER_DATA).registerReloadListener(DialogueLibrary.ID, new DialogueLibrary());
		PhoneCalls.register();
		NameDayWishes.register();
		Detti.register();
		Voci.register();
		Sogni.register();
		it.trapanimafia.arredi.CitofonoBlock.ANSWER = Intercom::answer;
		PayloadTypeRegistry.clientboundPlay().register(DialoguePayloads.View.TYPE, DialoguePayloads.View.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DialoguePayloads.Close.TYPE, DialoguePayloads.Close.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DialoguePayloads.Choice.TYPE, DialoguePayloads.Choice.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DialoguePayloads.Choice.TYPE,
				(payload, context) -> Conversation.choose(context.player(), payload.entityId(), payload.option()));
		PayloadTypeRegistry.serverboundPlay().register(DialoguePayloads.Ask.TYPE, DialoguePayloads.Ask.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DialoguePayloads.Ask.TYPE, (payload, context) -> Chiedi.ask(context.player(), payload.entityId(), payload.text()));

		DialogueOptions.register(new CoreOptions());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL) {
				MarketCries.tick(level);
			}
		});
		ResidentHooks.onInteract(Conversation::open);
		ResidentHooks.onAggression(Conversation::aggression);
		ResidentHooks.setAmbientChat(Conversation::ambient);

		TrapaniCommands.contribute((root, context) -> root.then(Commands.literal("dialoghi").requires(TrapaniCommands.ADMIN)
				.executes(c -> {
					DialogueLibrary lib = DialogueLibrary.get();
					c.getSource().sendSuccess(() -> Component.translatable("trapani_mafia.dialogue.stats", lib.lineCount(),
							lib.topics().size(), lib.exchangeCount(), lib.uncertainCount()), false);
					return 1;
				})));
	}
}
