package it.trapanimafia.ombre;

import it.trapanimafia.core.Oggi;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.dialogue.Dialogue;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.ombre.Cammino.Punto;
import it.trapanimafia.ombre.Regole.Cosa;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.sanita.Custodi;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Those of the town who have been through it (phase 30 [DD-34]) say so themselves, to whoever they trust, and to nobody else: nothing marks them, nobody says it in their place. To one who has fallen again one may offer to go along; the
 * morning after there is a message. Server thread.
 */
final class Confidenze implements DialogueOptions.Provider {
	private static final String T = "trapani_mafia.ombre.confidenze.";
	/** How much they must trust one; after how many days one may ask again; for how long a hand is of use. */
	static final int FIDUCIA = 30, OGNI = 3, DURA = 28;
	private static final Oggi CHIESTO = new Oggi("ombre_confidenza"), AIUTATO = new Oggi("ombre_accompagnato"), SCRITTO = new Oggi("ombre_accompagnato_sms");
	private static final Map<UUID, UUID> PARLA = new HashMap<>();

	static void clear() {
		PARLA.clear();
	}

	static void register() {
		DialogueOptions.register(new Confidenze());
	}

	/** Where somebody is, with the help they have had. */
	private static Punto punto(Resident r, long day) {
		Punto at = Cammino.di(r, day);
		return at == Punto.RICADUTA && day - AIUTATO.getOrDefault(r.id(), Long.MIN_VALUE / 2) < DURA ? Punto.IN_CURA : at;
	}

	private static String chiave(ServerPlayer p, Resident r) {
		return p.getUUID() + "/" + r.id();
	}

	/** Whether they would tell. */
	private static boolean direbbe(ServerPlayer p, Resident r, long day) {
		Resident.Relation rel = r.relationOrNull(p.getUUID());
		return Regole.permesso(Cosa.STORIE) && !TrapaniConfig.get().gameplay.schoolMode && rel != null && rel.trust >= FIDUCIA && Custodi.chiave(r.id()) == null && punto(r, day) != null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = Ombre.giorno(p);
		if (r.id().equals(PARLA.get(p.getUUID()))) {
			for (int k = 0; k < 3; k++) {
				out.add(new DialogueOptions.Option("confida/" + k, Component.translatable(T + "dico." + k), k));
			}
			return;
		}
		if (direbbe(p, r, day) && day - CHIESTO.getOrDefault(chiave(p, r), Long.MIN_VALUE / 2) >= OGNI) {
			out.add(new DialogueOptions.Option("confida", Component.translatable(T + "chiede"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!id.startsWith("confida")) {
			return null;
		}
		long day = Ombre.giorno(p);
		Resident.Relation rel = r.relation(p.getUUID());
		if (id.equals("confida")) {
			if (!direbbe(p, r, day)) {
				return null;
			}
			Punto at = punto(r, day);
			CHIESTO.put(chiave(p, r), day);
			rel.changeAffinity(2);
			ResidentsFeature.markDirty();
			if (at == Punto.RICADUTA) {
				PARLA.put(p.getUUID(), r.id());
			}
			return DialogueOptions.Reply.of(Dialogue.say(npc, r, p, at == Punto.RICADUTA ? "ombre_ricaduta" : at == Punto.IN_CURA ? "ombre_cura" : "ombre_guarito", null).orElse(null));
		}
		if (!r.id().equals(PARLA.remove(p.getUUID()))) {
			return null;
		}
		boolean hand = !id.endsWith("/2");
		rel.changeTrust(hand ? 8 : -8);
		rel.changeAffinity(hand ? 5 : -4);
		if (hand) {
			AIUTATO.put(r.id(), day);
			SCRITTO.put(chiave(p, r), day + 1);
			rel.remember("ombre_accompagnato");
		}
		ResidentsFeature.markDirty();
		return new DialogueOptions.Reply(Dialogue.say(npc, r, p, hand ? "ombre_insieme" : "ombre_chiuso", null).orElse(null), true);
	}

	/** Every five seconds: the morning after, whoever one has gone along with writes. */
	static void tick(ServerPlayer p, long day, double hour) {
		if (hour < 10.5 || hour >= 20) {
			return;
		}
		String mine = p.getUUID() + "/";
		for (Map.Entry<String, Long> e : SCRITTO.tutti().entrySet()) {
			if (e.getValue() != day || !e.getKey().startsWith(mine)) {
				continue;
			}
			SCRITTO.put(e.getKey(), Long.MIN_VALUE / 2);
			Resident r = ResidentsFeature.resident(UUID.fromString(e.getKey().substring(mine.length())));
			if (r != null) {
				PhoneService.notify(p, Component.literal(r.identity().firstName()), "amico", Component.translatable(T + "sms." + Math.floorMod(r.id().hashCode(), 3)));
			}
			return;
		}
	}
}
