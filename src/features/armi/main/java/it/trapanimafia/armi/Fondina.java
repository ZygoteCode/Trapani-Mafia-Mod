package it.trapanimafia.armi;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * What hangs at the hip of who keeps order (phase 29 [AR-37]): a holster that is shut. It is a part of the clothes ({@link it.trapanimafia.residents.model.Parte#FONDINA}), not a thing: there is nothing in it, nobody ever opens it, and no resident
 * of the province ever aims at anybody. One may ask about it, and is told so. Server thread.
 */
final class Fondina implements DialogueOptions.Provider {
	static final String K = "trapani_mafia.armi.fondina.";
	static final int RISPOSTE = 5;

	/** Whether a dress has one. */
	static boolean ha(Abito dress) {
		return dress != null && dress.parts().contains(it.trapanimafia.residents.model.Parte.FONDINA);
	}

	static int risposta(Resident r) {
		return (int) Math.floorMod(r.id().getLeastSignificantBits() >> 7, (long) RISPOSTE);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (Parte.FODERI.acceso() && ha(npc.occasion())) {
			out.add(new DialogueOptions.Option("fondina", Component.translatable(K + "chiedi"), 6));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		return id.equals("fondina") ? DialogueOptions.Reply.of(Spoken.key(K + risposta(r))) : null;
	}
}
