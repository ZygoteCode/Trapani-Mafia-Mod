package it.trapanimafia.dialogue;

import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/** Public facade used by other features to make citizens speak and to refresh an open conversation. */
public final class Dialogue {
	private Dialogue() {
	}

	/** Picks a line of {@code topic} for the citizen, shows it as a speech bubble and returns it. */
	public static Optional<Spoken> say(CittadinoEntity npc, Resident resident, ServerPlayer player, String topic, Resident other) {
		return Conversation.say(npc, resident, player, topic, other);
	}

	/** Like {@link #say} with extra placeholders (e.g. {@code {target}}, {@code {address}}). */
	public static Optional<Spoken> sayWith(CittadinoEntity npc, Resident resident, ServerPlayer player, String topic,
										   java.util.Map<String, String> extra) {
		return Conversation.say(npc, resident, player, topic, null, extra);
	}

	/** Goes up to somebody and talks to them, as with a click on them. False when there is nobody to talk to. */
	public static boolean talk(ServerPlayer player, CittadinoEntity npc) {
		Resident r = npc.resident();
		return r != null && Conversation.open(player, npc, r);
	}

	/** What one can say to somebody now, by its names. */
	public static java.util.List<String> offers(ServerPlayer player, CittadinoEntity npc) {
		Resident r = npc.resident();
		return r == null ? java.util.List.of() : Conversation.options(player, npc, r).stream().map(DialogueOptions.Option::id).toList();
	}

	/** Goes up to somebody and asks at once for one of the things they offer: the conversation opens on the answer. False when they do not offer it now. */
	public static boolean ask(ServerPlayer player, CittadinoEntity npc, String optionId) {
		Resident r = npc.resident();
		if (r == null || Conversation.options(player, npc, r).stream().noneMatch(o -> o.id().equals(optionId))) {
			return false;
		}
		Conversation.choose(player, npc.getId(), optionId);
		return true;
	}

	/** Re-sends the conversation view (e.g. after options changed). */
	public static void refresh(ServerPlayer player, CittadinoEntity npc, Resident resident, Spoken line) {
		Conversation.send(player, npc, resident, line);
	}
}
