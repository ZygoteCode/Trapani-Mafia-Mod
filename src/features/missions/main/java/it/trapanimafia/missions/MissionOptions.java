package it.trapanimafia.missions;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.DialogueOptions.Option;
import it.trapanimafia.dialogue.DialogueOptions.Reply;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.factions.FactionWorld;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Mission-related conversation options. */
final class MissionOptions implements DialogueOptions.Provider {
	private static final Set<Profession> EMPLOYERS = Set.of(Profession.PANETTIERE, Profession.BARISTA, Profession.PASTICCERE,
			Profession.RISTORATORE, Profession.PESCIVENDOLO, Profession.FRUTTIVENDOLO, Profession.COMMERCIANTE, Profession.MACELLAIO);

	private static boolean isTarget(Mission m, Resident r) {
		return m.targetResident().equals(r.id().toString());
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<Option> out) {
		Mission.Log log = MissionsFeature.log(p);
		for (Mission m : log.active()) {
			switch (m.template()) {
				case "consegna" -> {
					if (isTarget(m, r) && MissionsFeature.hasItem(p, MissionsFeature.PACCO, m.id())) {
						out.add(new Option("consegna:" + m.id(), Component.translatable("trapani_mafia.mission.option.deliver"), 2));
					}
				}
				case "primo_pizzino" -> {
					if (m.stage() == 0 && isTarget(m, r)) {
						out.add(new Option("manda:" + m.id(), Component.translatable("trapani_mafia.mission.option.sent_by", m.args().get(1)), 2));
					} else if (m.stage() == 1 && isTarget(m, r) && MissionsFeature.hasItem(p, MissionsFeature.PIZZINO, m.id())) {
						out.add(new Option("pizzino:" + m.id(), Component.translatable("trapani_mafia.mission.option.give_note"), 2));
					} else if (m.stage() == 1 && r.activity == Activity.WORK
							&& (r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.CARABINIERE)
							&& MissionsFeature.hasItem(p, MissionsFeature.PIZZINO, m.id())) {
						out.add(new Option("denuncia:" + m.id(), Component.translatable("trapani_mafia.mission.option.report_note"), 3));
					}
				}
				case "primo_turno" -> {
					if (m.stage() == MissionsFeature.PATROL.length && isTarget(m, r) && r.activity == Activity.WORK) {
						out.add(new Option("rapporto:" + m.id(), Component.translatable("trapani_mafia.mission.option.report"), 2));
					}
				}
				case "pranzo_mamma" -> {
					if (isTarget(m, r)) {
						out.add(new Option("pranzo:" + m.id(), Component.translatable("trapani_mafia.mission.option.lunch"), 2));
					}
				}
				default -> {
				}
			}
		}
		long day = MissionsFeature.day(p);
		if (r.activity == Activity.WORK && EMPLOYERS.contains(r.profession()) && log.active().size() < MissionsFeature.MAX_ACTIVE
				&& !r.relation(p.getUUID()).memories.contains("lavoro:" + day)
				&& log.active().stream().noneMatch(m -> m.giverResident().equals(r.id().toString()))) {
			out.add(new Option("aiuto", Component.translatable("trapani_mafia.mission.option.help"), 25));
		}
	}

	@Override
	public Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (id.equals("aiuto")) {
			r.relation(p.getUUID()).remember("lavoro:" + MissionsFeature.day(p));
			ResidentsFeature.markDirty();
			Mission m = MissionsFeature.startDelivery(p, r);
			if (m == null) {
				return Reply.of(say(npc, r, p, "job_none", Map.of()));
			}
			return Reply.of(say(npc, r, p, "job_offer", Map.of("target", m.args().get(0), "address", m.args().get(1))));
		}
		int colon = id.indexOf(':');
		if (colon < 0) {
			return null;
		}
		String action = id.substring(0, colon);
		String missionId = id.substring(colon + 1);
		Mission m = MissionsFeature.log(p).active().stream().filter(x -> x.id().equals(missionId)).findFirst().orElse(null);
		if (m == null) {
			return null;
		}
		switch (action) {
			case "consegna" -> {
				MissionsFeature.takeItem(p, MissionsFeature.PACCO, m.id());
				r.relation(p.getUUID()).changeAffinity(3);
				Resident giver = ResidentsFeature.resident(java.util.UUID.fromString(m.giverResident()));
				if (giver != null) {
					giver.relation(p.getUUID()).changeAffinity(3);
					giver.relation(p.getUUID()).changeTrust(5);
					PhoneService.message(p, giver.displayName(), giver.id().toString(), "Grazzi assai, picciottu! Si n'avissi bisognu, ti chiamu.",
							"Grazie mille, ragazzo! Se avrò bisogno, ti chiamo.");
				}
				ResidentsFeature.markDirty();
				MissionsFeature.finish(p, m, "ok", true);
				return Reply.of(say(npc, r, p, "delivery_received", Map.of()));
			}
			case "manda" -> {
				Faction f = Faction.byId(m.faction());
				Resident referente = f == null ? null : FactionWorld.referente(f);
				if (referente == null) {
					return null;
				}
				int[] pos = MissionsFeature.street(m.args().get(2));
				if (pos == null) {
					// street missing from the data: the referente waits in front of their home
					pos = new int[]{referente.home().doorX(), referente.home().doorZ()};
				}
				p.getInventory().add(PizzinoItem.create(MissionsFeature.PIZZINO,
						"Porta chistu ô referenti nna " + m.args().get(2) + ". Un parrari cu nuddu.",
						"Porta questo al referente in " + m.args().get(2) + ". Non parlare con nessuno.", m.id()));
				MissionsFeature.update(p, m.at(1, pos[0], pos[1], referente.id().toString()));
				return Reply.of(say(npc, r, p, "faction_contact", Map.of("street", m.args().get(2))));
			}
			case "pizzino" -> {
				MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, m.id());
				Profile profile = FactionsFeature.profile(p);
				FactionsFeature.setProfile(p, profile.withRank(Math.max(profile.rank(), 1)).withReputation(m.faction(), 15));
				MissionsFeature.finish(p, m, "ok", true);
				return Reply.of(say(npc, r, p, "faction_referente", Map.of()));
			}
			case "denuncia" -> {
				MissionsFeature.takeItem(p, MissionsFeature.PIZZINO, m.id());
				Profile profile = FactionsFeature.profile(p);
				FactionsFeature.setProfile(p, profile.withFaction("", 0).withReputation(m.faction(), -60)
						.withReputation(Profile.JUSTICE, 35).withFlag("collaboratore_giustizia"));
				MissionsFeature.finish(p, m, "denounced", false);
				Faction f = Faction.byId(m.faction());
				PhoneService.notify(p, Component.literal("Maresciallo Lo Cascio"), "caserma",
						Component.translatable("trapani_mafia.sms.pizzino.reported"));
				if (f != null) {
					PhoneService.message(p, PhoneService.inLanguageOf(p, Component.translatable("trapani_mafia.justice.unknown_number")), "anonimo",
							"Hai fattu na scelta. Ora a cità ti talìa.", "Hai fatto una scelta. Ora la città ti guarda.");
				}
				return Reply.of(say(npc, r, p, "police_report", Map.of()));
			}
			case "rapporto" -> {
				r.relation(p.getUUID()).changeTrust(6);
				ResidentsFeature.markDirty();
				MissionsFeature.completePatrol(p, m);
				return Reply.of(say(npc, r, p, "maresciallo_rapporto", Map.of()));
			}
			case "pranzo" -> {
				// whoever is invited "knocks with the feet", hands busy with a tray of pastries (CULTURA_SICILIANA.md, 5)
				boolean tray = takePastry(p);
				r.relation(p.getUUID()).changeAffinity(tray ? 16 : 8);
				r.relation(p.getUUID()).remember("pranzo:" + MissionsFeature.day(p));
				if (tray) {
					r.relation(p.getUUID()).remember("guantiera:" + MissionsFeature.day(p));
				}
				ResidentsFeature.markDirty();
				p.getInventory().add(new ItemStack(FoodFeature.BUSIATE_PESTO));
				MissionsFeature.finish(p, m, "ok", false);
				return Reply.of(say(npc, r, p, tray ? "mother_lunch_pastries" : "mother_lunch", Map.of()));
			}
			default -> {
				return null;
			}
		}
	}

	private static Spoken say(CittadinoEntity npc, Resident r, ServerPlayer p, String topic, Map<String, String> extra) {
		return Dialogue.sayWith(npc, r, p, topic, extra).orElse(new Spoken("...", "...", "...", "comune"));
	}

	/** Takes a wrapped tray from the player's hands or bag, or else one pastry (a cannolo or a cassatella), if there is one. */
	static boolean takePastry(net.minecraft.server.level.ServerPlayer p) {
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).is(it.trapanimafia.arredi.ArrediInterni.all().get("guantiera").asItem())) {
				inv.getItem(i).shrink(1);
				return true;
			}
		}
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack s = inv.getItem(i);
			if (s.is(FoodFeature.CANNOLO) || s.is(FoodFeature.CASSATELLA)) {
				s.shrink(1);
				return true;
			}
		}
		return false;
	}
}
