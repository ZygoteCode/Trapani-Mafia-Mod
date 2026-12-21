package it.trapanimafia.dialogue;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;
import it.trapanimafia.residents.sim.PopulationDirector;
import it.trapanimafia.world.CityPlaces;
import it.trapanimafia.world.CityRepository;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * "Unni è Vita?" (NC-22): a citizen knows where their family and their friends are now, because everybody is always somewhere, seen or
 * not ({@link PopulationDirector#position}): at home, at work, or along a street. Who does not trust the player says nothing.
 */
final class WhereIs {
	private WhereIs() {
	}

	/** Of whom one can ask this citizen: at most two, first those the player knows by name. */
	static List<Resident> askable(ServerPlayer player, Resident r) {
		Set<UUID> near = new LinkedHashSet<>();
		if (r.family().spouse() != null) {
			near.add(r.family().spouse());
		}
		near.addAll(r.family().children());
		near.addAll(r.family().parents());
		near.addAll(r.family().friends());
		List<Resident> known = new ArrayList<>(), others = new ArrayList<>();
		for (UUID id : near) {
			Resident o = ResidentsFeature.resident(id);
			if (o != null && o.alive) {
				Resident.Relation rel = o.relationOrNull(player.getUUID());
				(rel != null && rel.knowsName ? known : others).add(o);
			}
		}
		List<Resident> out = new ArrayList<>(known.subList(0, Math.min(2, known.size())));
		if (out.isEmpty() && !others.isEmpty()) {
			out.add(others.getFirst());
		}
		return out;
	}

	/** What the citizen answers, in a bubble over the head too. */
	static Spoken answer(CittadinoEntity npc, Resident r, ServerPlayer player, Resident other) {
		Resident.Relation rel = r.relation(player.getUUID());
		CityRepository.Loaded city = CityRepository.get();
		if (other == null || city == null || rel.affinity < (r.has(Trait.DIFFIDENTE) ? 10 : -10)) {
			return Conversation.say(npc, r, player, "unni_un_sacciu", other).orElse(null);
		}
		PopulationDirector director = ResidentsFeature.director();
		long clock = npc.level().getOverworldClockTime();
		double[] at = director.position(other, clock);
		CityRepository.Loaded there = CityRepository.at((int) Math.floor(at[0]), (int) Math.floor(at[1]));
		CityPlaces.Here here = CityPlaces.describe(there == null ? city : there, at[0], at[1]);
		String place = here.street() != null ? here.street() : here.place() != null ? here.place() : here.quarter() == null ? "Trapani" : here.quarter();
		if (other.activity == Activity.WORK && !other.onDuty && !other.work().placeName().isEmpty()) {
			place = other.work().placeName();
		}
		return Conversation.say(npc, r, player, director.walking(other, clock) ? "unni_strata" : topic(other.activity), other, Map.of("place", place)).orElse(null);
	}

	private static String topic(Activity a) {
		return switch (a) {
			case SLEEP -> "unni_dormi";
			case HOME, LUNCH -> "unni_casa";
			case WORK -> "unni_travagghiu";
			case SCHOOL -> "unni_scola";
			case BAR -> "unni_bar";
			case PASSEGGIATA, VISIT -> "unni_passiata";
			case CHURCH -> "unni_chiesa";
			case MARKET -> "unni_mircatu";
			case FISHING -> "unni_mari";
			case CAMPI -> "unni_campi";
			case RESTAURANT -> "unni_tavula";
			case FRESCO -> "unni_friscu";
			case MARE -> "unni_spiaggia";
			case TRASLOCO -> "unni_trasloco";
			case ACQUA -> "unni_acqua";
			case POSTA -> "unni_travagghiu";
		};
	}
}
