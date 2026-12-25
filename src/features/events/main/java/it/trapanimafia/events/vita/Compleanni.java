package it.trapanimafia.events.vita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Eta;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Birthdays (leftover of the second phase [NC-28]): in the morning the telephone says whose it is among the contacts, and whose it is tomorrow; whoever is wished a happy birthday, face to face,
 * is pleased, once on the day. What one says depends on the age: at eight one wants to say how many, at fifty one does not.
 */
public final class Compleanni implements DialogueOptions.Provider {
	/** Memory of the wishes, on the relationship, and what they are worth. */
	private static final String MEMORIA = "compleanno:";
	static final int AUGURI = 4;
	private static final Map<UUID, Long> RICORDATO = new HashMap<>();

	private Compleanni() {
	}

	static void register() {
		DialogueOptions.register(new Compleanni());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> RICORDATO.clear());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 43) {
				server.getPlayerList().getPlayers().forEach(Compleanni::ricorda);
			}
		});
	}

	/** Whether one can wish somebody a happy birthday now. */
	static boolean puo(Resident r, Resident.Relation rel, long day, boolean festa) {
		return Eta.compie(r.id(), day) && r.identity().age() > 0 && r.profession() != Profession.TURISTA && (festa || rel.knowsName) && !rel.memories.contains(MEMORIA + day);
	}

	/** The words of who is wished well: the children, the young, who does not like the number, the old. */
	static String parole(int age) {
		return age < 12 ? "bimbo" : age < 30 ? "giovane" : age < 65 ? "adulto" : "anziano";
	}

	/** At half past seven the telephone reminds one of the birthdays of today and of tomorrow. */
	private static void ricorda(ServerPlayer p) {
		long clock = p.level().getOverworldClockTime(), day = CityCalendar.day(clock);
		if (CityCalendar.hour(clock) < 7.5 || RICORDATO.getOrDefault(p.getUUID(), Long.MIN_VALUE) == day || ResidentsFeature.census() == null) {
			return;
		}
		RICORDATO.put(p.getUUID(), day);
		List<String> oggi = new ArrayList<>(), domani = new ArrayList<>();
		for (PhoneData.Contact c : PhoneService.data(p).contacts()) {
			Resident r = di(c.residentId());
			if (r != null && r.alive) {
				if (Eta.compie(r.id(), day)) {
					oggi.add(c.name() + " (" + r.identity().age() + ")");
				} else if (Eta.compie(r.id(), day + 1)) {
					domani.add(c.name());
				}
			}
		}
		if (!oggi.isEmpty()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.phone.calendar"), "calendario", Component.translatable("trapani_mafia.compleanno.oggi", String.join(", ", oggi)));
		}
		if (!domani.isEmpty()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.phone.calendar"), "calendario", Component.translatable("trapani_mafia.compleanno.domani", String.join(", ", domani)));
		}
	}

	private static Resident di(String id) {
		try {
			return ResidentsFeature.resident(UUID.fromString(id));
		} catch (IllegalArgumentException e) {
			return null; // one of the useful numbers
		}
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		if (puo(r, r.relation(p.getUUID()), day, Festicciola.festeggiato(r.id(), day))) {
			out.add(new DialogueOptions.Option("compleanno", Component.translatable("trapani_mafia.compleanno.opzione"), 3));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		if (!"compleanno".equals(id)) {
			return null;
		}
		long day = CityCalendar.day(p.level().getOverworldClockTime());
		Resident.Relation rel = r.relation(p.getUUID());
		int age = r.identity().age();
		if (puo(r, rel, day, Festicciola.festeggiato(r.id(), day))) {
			rel.remember(MEMORIA + day);
			rel.changeAffinity(AUGURI);
			ResidentsFeature.markDirty();
			npc.gesture(age < 12 ? Gesto.SALUTA : Gesto.STRETTA_DI_MANO);
		}
		return DialogueOptions.Reply.of(Spoken.key("trapani_mafia.compleanno." + parole(age) + "." + Math.floorMod(r.id().getLeastSignificantBits() >>> 5, 2L), age));
	}
}
