package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.quotidiano.QuotidianoFeature;
import it.trapanimafia.quotidiano.Vita;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The card one has lost (phase 32 [AD-9]): one tells it to a police officer, who writes it down; with that the registry makes another. Whoever finds the old one finds a piece of plastic. Server thread. */
final class Smarrita implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.smarrita.";

	private Smarrita() {
	}

	static void register() {
		DialogueOptions.register(new Smarrita());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (npc.isOfficer() && MieCarte.di(p).emessa() >= 0 && !p.getInventory().contains(s -> s.is(QuotidianoFeature.CARTA))) {
			out.add(new DialogueOptions.Option("smarrita/carta", Component.translatable(T + "opzione"), 58));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("smarrita/carta") || MieCarte.di(p).emessa() < 0) {
			return null;
		}
		MieCarte.metti(p, MieCarte.di(p).persa(Vita.giorno(p)));
		npc.gesture(Gesto.SCRIVE);
		Vita.scrive(p, ChatFormatting.GREEN, "smarrita.fatto");
		return DialogueOptions.Reply.of(Spoken.key(T + "dice"));
	}
}
