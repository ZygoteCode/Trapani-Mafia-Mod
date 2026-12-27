package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.dialogue.Conversation;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.ombre.Parola.Modo;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What is said of whoever goes in there (phase 30 [DD-35]). One asks, or it comes up by itself; one may answer. Whoever has something against it may think again; agreeing with them is worth nothing, and somebody has heard. Server thread.
 */
final class Dicerie implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.ombre.dicerie.";
	/** What stays with who has thought again. */
	private static final String RIPENSATO = "ombre_ripensato";
	/** One in so many brings it up on a day. */
	private static final int OGNI = 4;
	private static final Oggi CHIESTO = new Oggi("ombre_dicerie"), BUONO = new Oggi("ombre_parola");
	/** With whom one is talking of it now, until one has answered. */
	private static final Map<UUID, UUID> PARLA = new HashMap<>();

	static void clear() {
		PARLA.clear();
	}

	static void register() {
		DialogueOptions.register(new Dicerie());
		Conversation.talking((r, w) -> {
			Modo m = Regole.permesso(Cosa.STORIE) ? Parola.di(r, 0) : null;
			if (m != null && Math.floorMod(r.id().hashCode(), 5) == 0) { // now and then, by itself
				w.put(m.topic(), 1);
			}
		});
	}

	private static Modo come(ServerPlayer p, Resident r, long day) {
		Modo m = Parola.di(r, day);
		return m == null ? null : r.relation(p.getUUID()).memories.contains(RIPENSATO) ? m.meglio() : m;
	}

	private static String chiave(ServerPlayer p, Resident r) {
		return p.getUUID() + "/" + r.id();
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		if (!Regole.permesso(Cosa.STORIE) || Custodi.chiave(r.id()) != null) {
			return;
		}
		long day = Ombre.giorno(p);
		if (r.id().equals(PARLA.get(p.getUUID()))) {
			for (int k = 0; k < 3; k++) {
				out.add(new DialogueOptions.Option("viale_dico/" + k, Component.translatable(T + "dico." + k), k));
			}
			return;
		}
		if (Parola.di(r, day) != null && CHIESTO.getOrDefault(chiave(p, r), -1L) != day && r.relation(p.getUUID()).timesMet >= 1 && Math.floorMod(CityHash.mix(r.id().getLeastSignificantBits() ^ day * 0x51ED27L), (long) OGNI) == 0) {
			out.add(new DialogueOptions.Option("viale_chiede", Component.translatable(T + "chiede"), 40));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("viale_")) {
			return null;
		}
		long day = Ombre.giorno(p);
		Modo m = come(p, r, day);
		if (m == null) {
			return null;
		}
		if (id.equals("viale_chiede")) {
			CHIESTO.put(chiave(p, r), day);
			PARLA.put(p.getUUID(), r.id());
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, m.topic(), null).orElse(null));
		}
		if (!r.id().equals(PARLA.remove(p.getUUID()))) {
			return null;
		}
		Resident.Relation rel = r.relation(p.getUUID());
		String said;
		if (id.endsWith("/2")) { // one agrees with whoever keeps away: it is worth nothing
			said = m == Modo.AIUTA ? "ombre_delusa" : "ombre_testardo";
			rel.changeAffinity(m == Modo.AIUTA ? -4 : 0);
			p.sendSystemMessage(Component.translatable(T + "sentito").withStyle(ChatFormatting.GRAY));
			FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, -1));
		} else if (m == Modo.AIUTA) {
			said = "ombre_grazie";
			rel.changeAffinity(2);
			rel.changeTrust(2);
		} else if (Parola.ripensa(r, rel.trust)) {
			said = "ombre_ripensa";
			rel.remember(RIPENSATO);
			rel.changeTrust(2);
			if (BUONO.getOrDefault(p.getUUID(), -1L) != day) {
				BUONO.put(p.getUUID(), day);
				FactionsFeature.setProfile(p, FactionsFeature.profile(p).withReputation(Profile.CITY, 1));
			}
		} else {
			said = "ombre_testardo";
		}
		ResidentsFeature.markDirty();
		return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, said, null).orElse(null));
	}
}
