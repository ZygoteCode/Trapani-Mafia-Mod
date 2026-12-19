package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The witness of justice who stays (phase 13 [24, 26]): the shopkeepers whose report was confirmed and who did not have to leave keep their shop open, with an
 * escort: two officers before the door in the shop hours, for a cycle after the hearing. A life under escort, without attacks: the cost is the watched door.
 */
final class Scorta {
	static final double FROM = 8, TO = 20;

	private Scorta() {
	}

	static void register() {
		Programme.register(Scorta::duty);
	}

	/** Whether a confirmed report keeps its shopkeeper under escort on a day: those who stayed, for a cycle after the hearing. */
	static boolean escorted(Antiracket.Case c, long day) {
		return "confermata".equals(c.outcome()) && c.protectedUntil() == Long.MIN_VALUE && day >= c.hearing() && day < c.hearing() + CityCalendar.CYCLE;
	}

	private static Map<Long, Poi> shops;
	private static Object shopsOf;

	private static synchronized Poi shop(long ref) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (shopsOf != city.data()) {
			shopsOf = city.data();
			shops = new HashMap<>();
			for (Poi p : city.data().pois()) {
				shops.put(p.osmRef(), p);
			}
		}
		return shops.get(ref);
	}

	private static List<UUID> officers = List.of();
	private static Object officersOf;

	/** The officers who escort: policemen and carabinieri of the town, the same every time, two for each escorted shop. */
	private static synchronized List<UUID> officers() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return List.of();
		}
		if (officersOf != census) {
			officersOf = census;
			officers = census.residents().stream().filter(r -> r.alive && (r.profession() == Profession.POLIZIOTTO || r.profession() == Profession.CARABINIERE))
					.sorted(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x5C0A7AL))).limit(12).map(Resident::id).toList();
		}
		return officers;
	}

	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < FROM || hour >= TO) {
			return null;
		}
		int at = officers().indexOf(r.id());
		MinecraftServer server = CivicFeature.server();
		if (at < 0 || server == null) {
			return null;
		}
		List<Antiracket.Case> escorted = new ArrayList<>();
		for (Antiracket.Case c : Antiracket.data(server).cases()) {
			if (escorted(c, day)) {
				escorted.add(c);
			}
		}
		int which = at / 2;
		if (which >= escorted.size()) {
			return null;
		}
		Poi shop = shop(escorted.get(which).shop());
		return shop == null ? null : new Programme.Duty(Activity.WORK, shop.blockX() + (at % 2 == 0 ? -2 : 2), shop.blockZ() + 1);
	}
}
