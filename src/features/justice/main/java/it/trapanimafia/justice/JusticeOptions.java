package it.trapanimafia.justice;

import it.trapanimafia.core.TrapaniScheduler;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A wanted player can walk up to any officer and surrender: the charges weigh one point less. */
final class JusticeOptions implements DialogueOptions.Provider {
	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident resident, List<DialogueOptions.Option> out) {
		if (resident.profession().lawEnforcement() && JusticeService.heat(player) > 0 && !JusticeService.inProcedure(player)) {
			out.add(new DialogueOptions.Option("arrenditi", Component.translatable("trapani_mafia.justice.option.surrender"), 1));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer player, CittadinoEntity npc, Resident resident, String optionId) {
		if (!"arrenditi".equals(optionId) || !resident.profession().lawEnforcement() || JusticeService.heat(player) <= 0) {
			return null;
		}
		UUID id = player.getUUID();
		Component officer = JusticeService.title(resident);
		// after the conversation screen has closed
		TrapaniScheduler.later(10, server -> {
			ServerPlayer p = server.getPlayerList().getPlayer(id);
			if (p != null) {
				JusticeService.arrest(p, officer, true, resident.profession());
			}
		});
		Spoken line = Dialogue.sayWith(npc, resident, player, "police_surrender", Map.of()).orElse(null);
		return new DialogueOptions.Reply(line, true);
	}
}
