package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.ModLang;
import it.trapanimafia.dialogue.DialogueOptions;
import it.trapanimafia.dialogue.Spoken;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.Flotta;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The trawlers that come home to Mazara del Vallo (phase 20 [PV-22]): the fishermen of the deep sea are away for days and are not to be met; on the afternoon of the return their families wait
 * on the quay of the harbour canal, the crews come ashore with the bag on their shoulder, and they all go home together.
 */
public final class RitornoInPorto implements DialogueOptions.Provider {
	private static final String KEY = "trapani_mafia.flotta.", MAZARA = "mazara_del_vallo";
	/** Where one waits and where one comes ashore, on the quay beside the boats. */
	public static final int ATTESA_X = 5137, ATTESA_Z = 40846, SBARCO_X = Flotta.SBARCO_X, SBARCO_Z = Flotta.SBARCO_Z;
	private static final double ARRIVANO = 15.3, A_CASA = 17.1;

	/** The houses of the crews, by the people they are of. */
	private static final Map<Object, List<Set<Integer>>> CASE = new HashMap<>();

	private RitornoInPorto() {
	}

	static void register() {
		Paesani.register(RitornoInPorto::duty);
		DialogueOptions.register(new RitornoInPorto());
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> CASE.clear());
	}

	/** The group of a fisherman of Mazara, or -1 for everybody else. */
	private static int gruppo(Resident r, String town) {
		return r.profession() == Profession.PESCATORE && MAZARA.equals(town) ? Flotta.gruppo(r.id()) : -1;
	}

	/** Whether somebody is at sea with the trawlers: they are not in town. */
	static boolean fuori(Resident r, String town, long day) {
		int g = gruppo(r, town);
		return g >= 0 && Flotta.inMare(g, day);
	}

	/** Whether somebody comes ashore now, the bag in the hand. */
	static boolean sacca(UUID id, long clock) {
		Resident r = Paesani.get(id);
		double hour = CityCalendar.hour(clock);
		return r != null && r.profession() == Profession.PESCATORE && hour >= Flotta.ATTRACCO && hour < A_CASA + 0.6 && gruppo(r, Paesani.town(id)) >= 0 && gruppo(r, MAZARA) == Flotta.rientro(CityCalendar.day(clock));
	}

	private static Set<Integer> case_(Paesani.Gente of, int group) {
		return CASE.computeIfAbsent(of, k -> {
			List<Set<Integer>> out = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
			for (Resident r : of.census().residents()) {
				int g = gruppo(r, Paesani.town(r.id()));
				if (g >= 0) {
					out.get(g).add(r.home().household());
				}
			}
			return out;
		}).get(group);
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		int back = hour >= A_CASA ? -1 : Flotta.rientro(day);
		if (back < 0 || !MAZARA.equals(Paesani.town(r.id()))) {
			return null;
		}
		if (gruppo(r, MAZARA) == back) { // until the ropes are fast they are still out there
			return new Programme.Duty(hour < Flotta.ATTRACCO ? Activity.SLEEP : Activity.PASSEGGIATA, SBARCO_X, SBARCO_Z);
		}
		Paesani.Gente of = Paesani.of(r.id());
		return hour < ARRIVANO + Math.floorMod(CityHash.mix(r.home().household()), 40L) / 100.0 || of == null || !case_(of, back).contains(r.home().household()) || r.identity().age() < 3 ? null
				: new Programme.Duty(Activity.PASSEGGIATA, ATTESA_X, ATTESA_Z);
	}

	// ------------------------------------------------------------------ what they say

	/** Whether somebody waits now, has just come back, or is getting ready to leave again. */
	private static String che(Resident r, long clock) {
		String town = Paesani.town(r.id());
		long day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		int g = gruppo(r, town);
		if (g >= 0) {
			return Flotta.fermo(day) ? "fermo" : Flotta.inMare(g, day + 1) ? "riparte" : "tornato";
		}
		return MAZARA.equals(town) && hour >= ARRIVANO && hour < Flotta.ATTRACCO && Flotta.rientro(day) >= 0 && r.targetX == ATTESA_X && r.targetZ == ATTESA_Z ? "aspetta" : null;
	}

	@Override
	public void collect(ServerPlayer p, CittadinoEntity npc, Resident r, List<DialogueOptions.Option> out) {
		String what = npc.distanceTo(p) <= 8 ? che(r, npc.level().getOverworldClockTime()) : null;
		if (what != null) {
			out.add(new DialogueOptions.Option("flotta", Component.translatable(KEY + "opzione." + (what.equals("aspetta") ? "aspetta" : "mare")), 26));
		}
	}

	@Override
	public DialogueOptions.Reply handle(ServerPlayer p, CittadinoEntity npc, Resident r, String id) {
		String what = id.equals("flotta") ? che(r, npc.level().getOverworldClockTime()) : null;
		if (what == null) {
			return null;
		}
		if (what.equals("aspetta") && r.identity().age() < 13) {
			what = "aspetta_bimbo";
		}
		String key = KEY + what + "." + r.identity().index() % 3;
		return DialogueOptions.Reply.of(Spoken.of(ModLang.text(ModLang.SICILIAN, key), ModLang.text(ModLang.ITALIAN, key), ModLang.text(ModLang.ENGLISH, key), "comune"));
	}
}
