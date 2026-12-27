package it.trapanimafia.ombre;

import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.ombre.Procedimento.Fase;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** The way out of it, for who plays (phase 30 [DD-18]): whoever listens at the service, and what one says to them. Server thread. */
final class Percorsi implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.ombre.serd.";

	static void register() {
		DialogueOptions.register(new Percorsi());
	}

	/** One has said yes to a first appointment. */
	static void chiede(ServerPlayer p) {
		Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
	}

	private static boolean ascolta(Resident r) {
		return "serd/ascolto".equals(Custodi.chiave(r.id()));
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (ascolta(r) && Taccuino.procedimento(p).fase() == Fase.PROGRAMMA) {
			out.add(new DialogueOptions.Option("ombre_presenza", Component.translatable(T + "opzione.presenza"), 0));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals("ombre_presenza") || !ascolta(r)) {
			return null;
		}
		Procedimento q = Taccuino.procedimento(p), next = q.presente(Ombre.giorno(p));
		if (next.equals(q)) {
			return DialogueOptions.Reply.of(Spoken.key(T + "presenza.fatta"));
		}
		Taccuino.salva(p, next);
		Taccuino.salva(p, Taccuino.pensieri(p).dettaLaVerita());
		if (next.fase() == Fase.NIENTE) {
			PhoneService.notify(p, Component.translatable(Prefettura.T + "mittente"), "prefettura", Component.translatable(Prefettura.T + "sms.programma"));
			return DialogueOptions.Reply.of(Spoken.key(T + "presenza.ultima"));
		}
		return DialogueOptions.Reply.of(Spoken.key(T + "presenza." + Math.floorMod(next.presenze() - 1, 3)));
	}
}
