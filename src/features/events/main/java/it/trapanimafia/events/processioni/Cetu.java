package it.trapanimafia.events.processioni;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Which group are you with?": in the days of Holy Week one can ask whoever one meets. Who carries a vara tells which one, and since when; the others say whom they
 * go and see. Nobody is asked while they are under the poles. The answer is worth something the first time: it is their pride.
 */
public final class Cetu implements DialogueOptions.Provider {
	private static final String OPTION = "cetu";
	private static Census of;
	private static int size;
	private static final Map<UUID, Gruppo> WITH = new HashMap<>();

	/** The group somebody goes with on Good Friday, or null. */
	public static Gruppo with(UUID who) {
		Census census = ResidentsFeature.census();
		if (census != of || census != null && census.changes() != size) {
			of = census;
			size = census == null ? 0 : census.changes();
			WITH.clear();
			for (Squadre.Squadra s : Squadre.of(census, Rito.MISTERI)) {
				s.bearers().forEach(id -> WITH.put(id, s.gruppo()));
				s.before().forEach(id -> WITH.put(id, s.gruppo()));
				s.others().forEach(id -> WITH.put(id, s.gruppo()));
			}
		}
		return WITH.get(who);
	}

	/** From the Tuesday of the first procession to the Saturday when they go back. */
	private static boolean season(long day) {
		return Rito.MASSARI.on(day) || Rito.POPOLO.on(day) || Rito.MISTERI.on(day) || Rito.MISTERI.on(day - 1) || Rito.MISTERI.on(day + 1);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (season(CityCalendar.day(npc.level().getOverworldClockTime())) && r.identity().age() >= 10 && !npc.isPassenger()) {
			out.add(new DialogueOptions.Option(OPTION, Component.translatable("trapani_mafia.vara.option"), 4));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.equals(OPTION)) {
			return null;
		}
		Gruppo g = with(r.id());
		if (g == null) {
			return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, "cetu_nuddu", Map.of()).orElse(null));
		}
		Resident.Relation rel = r.relation(p.getUUID());
		if (!rel.memories.contains(OPTION)) {
			rel.remember(OPTION);
			rel.changeAffinity(4);
			ResidentsFeature.markDirty();
		}
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, r, p, g.ceto.contains(r.profession()) ? "cetu_miu" : "cetu_spadda", Map.of("gruppo", "«" + ModLang.raw("it_it", "trapani_mafia.vara." + g.key()) + "»")).orElse(null));
	}
}
