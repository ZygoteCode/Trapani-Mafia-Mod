package it.trapanimafia.events;

import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.gen.Quartiere;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * The riddle of the cùscusu (phase 16 [NC-54]): a grandmother of San Pietro will not say the secret of her cùscusu, but «three people know a piece of it»:
 * the neighbour who has smelled it for forty years, a fishmonger, and the priest who eats it at Easter. Who gathers the three pieces and tells them back
 * gets a pot of it, and her blessing. Written in the profile as {@code enigma:<pieces>} (1 neighbour, 2 fishmonger, 4 priest), then {@code enigma:fatto}.
 */
final class Enigma implements DialogueOptions.Provider {
	static final int NEIGHBOUR = 1, FISHMONGER = 2, PRIEST = 4, ALL = 7;

	private static UUID nonna, neighbour;
	private static Object of;

	static void register() {
		DialogueOptions.register(new Enigma());
	}

	private static synchronized void choose() {
		Census census = ResidentsFeature.census();
		if (census == null || of == census) {
			return;
		}
		of = census;
		Resident n = census.residents().stream().filter(r -> r.alive && r.identity().female() && r.identity().age() >= 75 && r.home() != null
						&& (r.profession() == Profession.CASALINGO || r.profession() == Profession.PENSIONATO)
						&& Quartiere.at(r.home().doorX(), r.home().doorZ()) == Quartiere.SAN_PIETRO)
				.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0xC05C05L))).orElse(null);
		nonna = n == null ? null : n.id();
		neighbour = n == null ? null : census.residents().stream().filter(r -> r.alive && r != n && r.home() != null && r.identity().age() >= 40)
				.min(Comparator.comparingDouble(r -> Math.hypot(r.home().doorX() - n.home().doorX(), r.home().doorZ() - n.home().doorZ()))).map(Resident::id).orElse(null);
	}

	/** The pieces gathered, from the profile: -1 not started, 8 done. */
	static int pieces(Profile p) {
		for (String f : p.flags()) {
			if (f.equals("enigma:fatto")) {
				return 8;
			}
			if (f.startsWith("enigma:")) {
				try {
					return Integer.parseInt(f.substring("enigma:".length()));
				} catch (NumberFormatException e) {
					return -1;
				}
			}
		}
		return -1;
	}

	static Profile withPieces(Profile p, int pieces) {
		int old = pieces(p);
		Profile out = old < 0 ? p : p.withoutFlag(old == 8 ? "enigma:fatto" : "enigma:" + old);
		return out.withFlag(pieces == 8 ? "enigma:fatto" : "enigma:" + pieces);
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		choose();
		int have = pieces(FactionsFeature.profile(p));
		if (have == 8) {
			return;
		}
		if (r.id().equals(nonna)) {
			out.add(new DialogueOptions.Option(have == ALL ? "enigma_risolvi" : "enigma_chiedi",
					Component.translatable(have == ALL ? "trapani_mafia.enigma.risolvi" : "trapani_mafia.enigma.chiedi"), 25));
			return;
		}
		if (have < 0) {
			return;
		}
		int piece = r.id().equals(neighbour) ? NEIGHBOUR : r.profession() == Profession.PESCIVENDOLO ? FISHMONGER : r.profession() == Profession.PRETE ? PRIEST : 0;
		if (piece != 0 && (have & piece) == 0) {
			out.add(new DialogueOptions.Option("enigma_pezzo", Component.translatable("trapani_mafia.enigma.pezzo"), 25));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		Profile profile = FactionsFeature.profile(p);
		int have = pieces(profile);
		switch (id) {
			case "enigma_chiedi" -> {
				if (have < 0) {
					FactionsFeature.setProfile(p, withPieces(profile, 0));
				}
				p.sendSystemMessage(Component.translatable("trapani_mafia.enigma.inizio").withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "enigma_nonna", null).orElse(null));
			}
			case "enigma_pezzo" -> {
				int piece = r.id().equals(neighbour) ? NEIGHBOUR : r.profession() == Profession.PESCIVENDOLO ? FISHMONGER : PRIEST;
				FactionsFeature.setProfile(p, withPieces(profile, Math.max(0, have) | piece));
				p.sendSystemMessage(Component.translatable("trapani_mafia.enigma.trovato", Integer.bitCount(Math.max(0, have) | piece)).withStyle(ChatFormatting.AQUA));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, piece == NEIGHBOUR ? "enigma_vicina" : piece == FISHMONGER ? "enigma_pisciaru" : "enigma_parrinu", null).orElse(null));
			}
			case "enigma_risolvi" -> {
				FactionsFeature.setProfile(p, withPieces(profile, 8));
				ItemStack pot = new ItemStack(FoodFeature.CUSCUS_PESCE, 3);
				if (!p.getInventory().add(pot)) {
					p.drop(pot, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
				r.relation(p.getUUID()).changeAffinity(15);
				r.relation(p.getUUID()).remember("segreto_cuscusu");
				ResidentsFeature.markDirty();
				p.sendSystemMessage(Component.translatable("trapani_mafia.enigma.fatto").withStyle(ChatFormatting.GOLD));
				return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, "enigma_fine", null).orElse(null));
			}
			default -> {
				return null;
			}
		}
	}
}
