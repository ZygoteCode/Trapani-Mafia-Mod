package it.trapanimafia.residents;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Extension points used by other features (dialogue, economy, public order) without the residents
 * module depending on them. Listeners run on the server thread.
 */
public final class ResidentHooks {
	@FunctionalInterface
	public interface Interaction {
		/** @return true when the interaction was handled (stops further listeners) */
		boolean onInteract(ServerPlayer player, CittadinoEntity npc, Resident resident);
	}

	@FunctionalInterface
	public interface Aggression {
		void onAggression(ServerPlayer player, CittadinoEntity npc, Resident resident);
	}

	@FunctionalInterface
	public interface AmbientChat {
		/** Called when two idle NPCs are close: may make them talk (speech bubbles). */
		void converse(CittadinoEntity a, Resident ra, CittadinoEntity b, Resident rb);
	}

	private static final List<Interaction> INTERACTIONS = new CopyOnWriteArrayList<>();
	private static final List<Aggression> AGGRESSIONS = new CopyOnWriteArrayList<>();
	private static volatile AmbientChat ambientChat;

	private ResidentHooks() {
	}

	public static void onInteract(Interaction listener) {
		INTERACTIONS.add(listener);
	}

	public static void onAggression(Aggression listener) {
		AGGRESSIONS.add(listener);
	}

	public static void setAmbientChat(AmbientChat chat) {
		ambientChat = chat;
	}

	public static boolean fireInteract(ServerPlayer player, CittadinoEntity npc, Resident resident) {
		for (Interaction i : INTERACTIONS) {
			if (i.onInteract(player, npc, resident)) {
				return true;
			}
		}
		return false;
	}

	public static void fireAggression(ServerPlayer player, CittadinoEntity npc, Resident resident) {
		for (Aggression a : AGGRESSIONS) {
			a.onAggression(player, npc, resident);
		}
	}

	public static AmbientChat ambientChat() {
		return ambientChat;
	}
}
