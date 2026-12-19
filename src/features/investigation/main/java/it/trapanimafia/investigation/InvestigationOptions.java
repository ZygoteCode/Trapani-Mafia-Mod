package it.trapanimafia.investigation;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;

/** Questions to the witnesses of the current case, the arrest of the culprit named in the warrant, and the maresciallo in his office: news, reports, no statements to the press. */
final class InvestigationOptions implements DialogueOptions.Provider {
	@Override
	public void collect(ServerPlayer player, CittadinoEntity npc, Resident resident, List<DialogueOptions.Option> out) {
		if (InvestigationService.witnessLead(player, resident) != null) {
			out.add(new DialogueOptions.Option("caso_testimone", Component.translatable(InvestigationService.journalist(player)
					? "trapani_mafia.case.option.interview" : "trapani_mafia.case.option.question"), 2));
		}
		if (InvestigationService.isCulpritToArrest(player, resident)) {
			out.add(new DialogueOptions.Option("caso_arresto", Component.translatable("trapani_mafia.case.option.arrest"), 1));
		}
		if (InvestigationService.investigator(player) && resident.activity == Activity.WORK && ResidentsFeature.maresciallo(resident)) {
			boolean press = InvestigationService.journalist(player), done = !press && reported(player, resident) != null;
			out.add(new DialogueOptions.Option(press ? "maresciallo_stampa" : done ? "maresciallo_bravo" : "maresciallo_novita",
					Component.translatable(press ? "trapani_mafia.case.option.statement" : done ? "trapani_mafia.case.option.report" : "trapani_mafia.case.option.news"), 3));
		}
	}

	/** What marks in the memory of the maresciallo the last case solved, when one has not told him about it yet; null else. */
	private static String reported(ServerPlayer player, Resident chief) {
		int solved = InvestigationService.data(player).solved();
		String mark = "caso_chiuso:" + solved;
		return solved == 0 || chief.relation(player.getUUID()).memories.contains(mark) ? null : mark;
	}

	private static DialogueOptions.Reply line(ServerPlayer player, CittadinoEntity npc, Resident resident, String topic) {
		return DialogueOptions.Reply.of(Dialogue.sayWith(npc, resident, player, topic, Map.of()).orElse(null));
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer player, CittadinoEntity npc, Resident resident, String optionId) {
		switch (optionId) {
			case "caso_testimone" -> {
				if (InvestigationService.witnessLead(player, resident) == null) {
					return null;
				}
				InvestigationService.hearWitness(player, resident);
				return DialogueOptions.Reply.of(Dialogue.sayWith(npc, resident, player, "case_witness", Map.of()).orElse(null));
			}
			case "caso_arresto" -> {
				if (!InvestigationService.isCulpritToArrest(player, resident)) {
					return null;
				}
				var line = Dialogue.sayWith(npc, resident, player, "case_arrested", Map.of()).orElse(null);
				InvestigationService.arrestCulprit(player, npc, resident);
				return new DialogueOptions.Reply(line, true);
			}
			case "maresciallo_stampa" -> {
				return line(player, npc, resident, "maresciallo_stampa");
			}
			case "maresciallo_bravo" -> {
				String mark = reported(player, resident);
				if (mark == null) {
					return null;
				}
				// the report, and the coffee of the office
				Resident.Relation rel = resident.relation(player.getUUID());
				rel.remember(mark);
				rel.changeTrust(8);
				rel.changeAffinity(5);
				ResidentsFeature.markDirty();
				player.getInventory().add(new ItemStack(FoodFeature.CAFFE));
				return line(player, npc, resident, "maresciallo_bravo");
			}
			case "maresciallo_novita" -> {
				if (InvestigationService.data(player).active().isPresent()) {
					return line(player, npc, resident, "maresciallo_aperto");
				}
				// one more case a day for who asks him for it, besides the one of the morning
				long day = RoutinePlanner.day(player.level().getOverworldClockTime());
				Resident.Relation rel = resident.relation(player.getUUID());
				boolean asked = rel.memories.contains("novita:" + day);
				rel.remember("novita:" + day);
				return line(player, npc, resident, !asked && InvestigationService.offer(player, day) != null ? "maresciallo_caso" : "maresciallo_niente");
			}
			default -> {
				return null;
			}
		}
	}
}
