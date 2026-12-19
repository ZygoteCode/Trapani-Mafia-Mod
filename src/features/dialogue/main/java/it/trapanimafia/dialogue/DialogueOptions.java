package it.trapanimafia.dialogue;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Player choices in a conversation. Other features (economy, missions, factions, justice) add their own
 * options through {@link #register(Provider)} without the dialogue module depending on them.
 */
public final class DialogueOptions {
	/** @param order lower first in the list */
	public record Option(String id, Component label, int order) {
	}

	/** Result of handling an option: the NPC's reply and whether the conversation continues. */
	public record Reply(Spoken line, boolean close) {
		public static Reply of(Spoken line) {
			return new Reply(line, false);
		}
	}

	public interface Provider {
		void collect(ServerPlayer player, CittadinoEntity npc, Resident resident, List<Option> out);

		/** Whether only this provider has something to say now: a question that waits for its answer. */
		default boolean alone(ServerPlayer player, CittadinoEntity npc, Resident resident) {
			return false;
		}

		/** @return the reply, or null when this provider does not own the option id */
		Reply handle(ServerPlayer player, CittadinoEntity npc, Resident resident, String optionId);
	}

	private static final List<Provider> PROVIDERS = new CopyOnWriteArrayList<>();

	private DialogueOptions() {
	}

	public static void register(Provider provider) {
		PROVIDERS.add(provider);
	}

	static List<Provider> providers() {
		return PROVIDERS;
	}
}
