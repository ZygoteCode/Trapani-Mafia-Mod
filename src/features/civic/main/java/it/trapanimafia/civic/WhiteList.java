package it.trapanimafia.civic;

import it.trapanimafia.core.Ruolo;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.justice.JusticeFeature;
import it.trapanimafia.realestate.RealEstateService;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The white list of the Prefecture (phase 13 [17]): a player who runs a business can ask an official of the Prefecture to enter it in the list of firms
 * not exposed to mafia infiltration. Who is in an organisation, or has convictions, is refused; who is entered earns a tenth more from the business
 * (public works too), as long as they stay out of the organisations.
 */
final class WhiteList implements DialogueOptions.Provider {
	static final String FLAG = "white_list", ROLE = "trapani_mafia.ruolo.funzionario_prefettura";

	static void register() {
		DialogueOptions.register(new WhiteList());
	}

	/** Whether the Prefecture enters a firm: its owner out of the organisations and without convictions. */
	static boolean admitted(String faction, int convictions) {
		return faction.isEmpty() && convictions == 0;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!ROLE.equals(Ruolo.of.apply(r.id())) || FactionsFeature.profile(p).flags().contains(FLAG)) {
			return;
		}
		boolean business = RealEstateService.holdings(p.level().getServer(), p.getUUID()).stream()
				.anyMatch(e -> RealEstateService.BUSINESS.equals(e.getValue().kind()));
		if (business || FactionsFeature.profile(p).flags().contains("impresa")) { // one opened by oneself (provincia/impresa), too
			out.add(new DialogueOptions.Option("white_list", Component.translatable("trapani_mafia.white_list.chiedi"), 40));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"white_list".equals(id)) {
			return null;
		}
		Profile profile = FactionsFeature.profile(p);
		if (!admitted(profile.faction(), JusticeFeature.data(p).convictions())) {
			p.sendSystemMessage(Component.translatable("trapani_mafia.white_list.no").withStyle(ChatFormatting.RED));
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "white_list_no", null).orElse(null));
		}
		FactionsFeature.setProfile(p, profile.withFlag(FLAG));
		p.sendSystemMessage(Component.translatable("trapani_mafia.white_list.si").withStyle(ChatFormatting.GREEN));
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "white_list_si", null).orElse(null));
	}
}
