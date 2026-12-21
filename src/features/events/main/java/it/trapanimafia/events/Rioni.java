package it.trapanimafia.events;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Visitors;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/** What people say of the quarter they live in (phase 9 [7]), when one asks them there. */
final class Rioni implements DialogueOptions.Provider {
	private static final String OPTION = "rione";

	/** The quarter somebody can tell about where they are: their own. */
	private static Quartiere own(CittadinoEntity npc, Resident r) {
		if (r.identity().age() < 12 || r.profession() == Profession.TURISTA || Visitors.kind(r.id()) != null || it.trapanimafia.residents.sim.Paesani.of(r.id()) != null) {
			return null;
		}
		Quartiere home = Quartiere.at(r.home().doorX(), r.home().doorZ());
		return home == Quartiere.at(npc.getX(), npc.getZ()) ? home : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Quartiere q = own(npc, r);
		if (q != null) {
			out.add(new DialogueOptions.Option(OPTION, Component.translatable("trapani_mafia.rione.option", Component.translatable(q.key())), 60));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Quartiere q = id.equals(OPTION) ? own(npc, r) : null;
		return q == null ? null : DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, q.topic(), Map.of()).orElse(null));
	}
}
