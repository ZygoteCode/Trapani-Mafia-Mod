package it.trapanimafia.civic;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.RoutinePlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The volunteers of a confiscated building: the player can lend a hand once a day (civic reputation, no money). */
final class VolunteerOptions implements DialogueOptions.Provider {
	/** Last game day each player helped, by "player:confiscation". */
	private static final Map<String, Long> HELPED = new HashMap<>();

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		CivicData.Confiscation c = CivicFeature.dutyOf(p.level().getServer(), r.id());
		if (c != null && npc.distanceTo(p) < 8) {
			out.add(new DialogueOptions.Option("volontariato", Component.translatable("trapani_mafia.civic.option.help",
					Component.translatable("trapani_mafia.civic.use." + c.use())), 35));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"volontariato".equals(id)) {
			return null;
		}
		CivicData.Confiscation c = CivicFeature.dutyOf(p.level().getServer(), r.id());
		if (c == null) {
			return null;
		}
		long day = RoutinePlanner.day(p.level().getOverworldClockTime());
		String key = p.getUUID() + ":" + c.id();
		if (HELPED.getOrDefault(key, Long.MIN_VALUE) == day) {
			p.sendOverlayMessage(Component.translatable("trapani_mafia.civic.already_helped"));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "bene_confiscato", null).orElse(null));
		}
		HELPED.put(key, day);
		FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 3));
		r.relation(p.getUUID()).changeAffinity(5);
		r.relation(p.getUUID()).remember("volontariato");
		p.sendSystemMessage(Component.translatable("trapani_mafia.civic.helped", c.label()).withStyle(ChatFormatting.GREEN));
		PhoneService.notify(p, Component.literal(c.association()), "assoc-" + c.id(),
				Component.translatable("trapani_mafia.civic.thanks_message", c.label()));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "bene_confiscato_grazie", null).orElse(null));
	}

	static boolean helped(UUID player, int confiscation, long day) {
		return HELPED.getOrDefault(player + ":" + confiscation, Long.MIN_VALUE) == day;
	}
}
