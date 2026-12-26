package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** What one asks of the sentry at a gate (phase 28 [FA-5]). */
final class OpzioniCaserma implements DialogueOptions.Provider {
	private static final String K = "trapani_mafia.forze.caserma.";
	private static final List<String> SENTINELLA = List.of("che_posto", "quando_apre", "bandiera", "stanco");

	static void register() {
		DialogueOptions.register(new OpzioniCaserma());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Custodi.ruolo(r.id()).equals("sentinella")) {
			for (int k = 0; k < SENTINELLA.size(); k++) {
				out.add(new DialogueOptions.Option("forze_" + SENTINELLA.get(k), Component.translatable(K + "chiedi." + SENTINELLA.get(k)), k));
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String what = id.startsWith("forze_") ? id.substring(6) : "";
		if (!SENTINELLA.contains(what)) {
			return null;
		}
		long clock = p.level().getServer().overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
		Object[] words = what.equals("bandiera") ? new Object[] {CityCalendar.clock(Orario.feriale(day) ? 8 : 9), CityCalendar.clock(Orario.tramonto(day))} : new Object[0];
		return DialogueOptions.Reply.of(Spoken.key(K + "dice." + what, words));
	}
}
