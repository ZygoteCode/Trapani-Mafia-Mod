package it.trapanimafia.racket;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.economy.Money;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;

/** Dialogue choices of the organisation's career, offered to the people the current mission is about. */
final class RacketOptions implements DialogueOptions.Provider {
	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		Mission letter = ProvinceMessage.active(p);
		if (letter != null && RacketService.isOfficerOnDuty(r) && ProvinceMessage.hasLetter(p, letter)) {
			out.add(new DialogueOptions.Option("lettera_denuncia", Component.translatable("trapani_mafia.racket.option.report_letter"), 3));
		}
		Mission m = RacketService.active(p);
		if (m == null) {
			return;
		}
		boolean target = r.id().toString().equals(m.targetResident());
		switch (m.template()) {
			case RacketService.BUSTA -> {
				if (m.stage() == 0 && target) {
					out.add(new DialogueOptions.Option("busta_chiedi", Component.translatable("trapani_mafia.racket.option.ask", m.args().get(2)), 1));
					out.add(new DialogueOptions.Option("busta_paga_tu", Component.translatable("trapani_mafia.racket.option.pay_instead",
							Money.format(RacketService.ENVELOPE_CENTS)), 2));
				} else if (m.stage() == 1 && target) {
					out.add(new DialogueOptions.Option("busta_consegna", Component.translatable("trapani_mafia.racket.option.deliver"), 1));
				}
				if (RacketService.isOfficerOnDuty(r)) {
					out.add(new DialogueOptions.Option("busta_denuncia", Component.translatable("trapani_mafia.racket.option.report"), 3));
				}
			}
			case RacketService.APPALTO -> {
				if (target) {
					out.add(new DialogueOptions.Option("appalto_consegna", Component.translatable("trapani_mafia.racket.option.tender"), 1));
					out.add(new DialogueOptions.Option("appalto_rinuncia", Component.translatable("trapani_mafia.racket.option.tender_no"), 2));
				}
			}
			case RacketService.RIUNIONE -> {
				if (r.faction != null && !r.faction.isEmpty() && !r.faction.equals(m.faction()) && r.factionRank >= 2) {
					out.add(new DialogueOptions.Option("riunione_tregua", Component.translatable("trapani_mafia.racket.option.truce"), 1));
					out.add(new DialogueOptions.Option("riunione_rispetto", Component.translatable("trapani_mafia.racket.option.respect"), 2));
					out.add(new DialogueOptions.Option("riunione_cedi", Component.translatable("trapani_mafia.racket.option.yield"), 3));
				}
			}
			case RacketService.VOCI -> {
				if (target) {
					out.add(new DialogueOptions.Option("voci_proteggi", Component.translatable("trapani_mafia.racket.option.cover"), 1));
					out.add(new DialogueOptions.Option("voci_riferisci", Component.translatable("trapani_mafia.racket.option.tell_bosses"), 2));
					out.add(new DialogueOptions.Option("voci_aiuta", Component.translatable("trapani_mafia.racket.option.take_to_police"), 3));
				}
			}
			case RacketService.BIVIO -> {
				if (target) {
					out.add(new DialogueOptions.Option("bivio_comando", Component.translatable("trapani_mafia.racket.option.command"), 1));
					out.add(new DialogueOptions.Option("bivio_collabora", Component.translatable("trapani_mafia.racket.option.collaborate"), 2));
					out.add(new DialogueOptions.Option("bivio_lascia", Component.translatable("trapani_mafia.racket.option.leave"), 3));
				}
			}
			default -> {
			}
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("lettera_denuncia")) {
			Mission letter = ProvinceMessage.active(p);
			if (letter == null || !RacketService.isOfficerOnDuty(r) || !ProvinceMessage.hasLetter(p, letter)) {
				return null;
			}
			ProvinceMessage.report(p, letter);
			return reply(npc, r, p, "police_report", true);
		}
		Mission m = RacketService.active(p);
		if (m == null || !id.contains("_")) {
			return null;
		}
		List<DialogueOptions.Option> offered = new java.util.ArrayList<>();
		collect(p, npc, r, offered);
		if (offered.stream().noneMatch(o -> o.id().equals(id))) {
			return null;
		}
		return switch (id) {
			case "busta_chiedi" -> RacketService.ask(p, m, r) ? reply(npc, r, p, "racket_pays", false) : reply(npc, r, p, "racket_refuses", true);
			case "busta_paga_tu" -> RacketService.payInstead(p, m, r) ? reply(npc, r, p, "racket_thanks", false) : reply(npc, r, p, "shop_no_money", false);
			case "busta_consegna" -> {
				RacketService.deliver(p, m);
				yield reply(npc, r, p, "racket_delivered", true);
			}
			case "busta_denuncia" -> {
				RacketService.report(p, m);
				yield reply(npc, r, p, "police_report", true);
			}
			case "appalto_consegna" -> {
				RacketService.tender(p, m, r, true);
				boolean done = RacketService.active(p) == null && it.trapanimafia.factions.FactionsFeature.profile(p).rank() >= 2;
				yield reply(npc, r, p, done ? "appalto_accepts" : "appalto_refuses", true);
			}
			case "appalto_rinuncia" -> {
				RacketService.tender(p, m, r, false);
				yield reply(npc, r, p, "appalto_relief", true);
			}
			case "riunione_tregua", "riunione_rispetto", "riunione_cedi" -> {
				String choice = id.substring("riunione_".length());
				RacketService.meeting(p, m, choice);
				yield reply(npc, r, p, "riunione_" + choice, true);
			}
			case "voci_proteggi", "voci_riferisci", "voci_aiuta" -> {
				String choice = id.substring("voci_".length());
				RacketService.rumours(p, m, r, choice);
				yield reply(npc, r, p, "voci_" + choice, true);
			}
			case "bivio_comando", "bivio_collabora", "bivio_lascia" -> {
				String choice = id.substring("bivio_".length());
				RacketService.crossroads(p, m, choice);
				yield reply(npc, r, p, "bivio_" + choice, true);
			}
			default -> null;
		};
	}

	private static DialogueOptions.Reply reply(CittadinoEntity npc, Resident r, ServerPlayer p, String topic, boolean close) {
		Spoken line = Dialogue.sayWith(npc, r, p, topic, Map.of()).orElse(null);
		return new DialogueOptions.Reply(line, close);
	}
}
