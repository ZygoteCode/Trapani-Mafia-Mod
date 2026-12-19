package it.trapanimafia.justice;

import it.trapanimafia.core.Ruolo;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Programme;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The roles of justice and of the police (phase 13 [11]): among the magistrates of the courthouse the president of the Tribunale, the president of the panel,
 * the GIP, the GUP and the prosecutors of the Procura; among the police the catturandi section of the Squadra Mobile and the SCO, the penitentiary officers who
 * work at the Casa circondariale; among the carabinieri the investigative unit, the ROS and the Cacciatori «Sicilia»; among the Guardia di Finanza the
 * GICO; among the clerks of the offices the court clerks and the officials of the Prefecture. Always the same people, from their hash.
 */
final class Ruoli {
	// in order of need: a town with few magistrates has the GIP first, then a prosecutor, the GUP and the presidents
	static final List<String> MAGISTRATI = List.of("gip", "pm", "gup", "presidente_collegio", "presidente_tribunale", "pm");
	static final List<String> POLIZIA = List.of("catturandi", "catturandi", "sco", "penitenziaria", "penitenziaria", "penitenziaria");
	static final List<String> CARABINIERI = List.of("nucleo_investigativo", "nucleo_investigativo", "ros", "cacciatori", "cacciatori");
	static final List<String> FINANZA = List.of("gico");
	static final double SHIFT_FROM = 7, SHIFT_TO = 19;

	private static Map<UUID, String> roles = Map.of();
	private static Object rolesOf;

	private Ruoli() {
	}

	static void register() {
		Ruolo.of = id -> {
			String r = roles().get(id);
			return r == null ? null : "trapani_mafia.ruolo." + r;
		};
		Programme.register(Ruoli::duty);
	}

	/** Assigns roles in order to the people of a job, sorted by their hash. */
	static void assign(List<Resident> people, List<String> list, Map<UUID, String> out) {
		List<Resident> sorted = new ArrayList<>(people);
		sorted.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ 0x2B0105L)));
		for (int i = 0; i < Math.min(list.size(), sorted.size()); i++) {
			out.put(sorted.get(i).id(), list.get(i));
		}
	}

	static Map<UUID, String> of(Census census) {
		Map<UUID, String> out = new HashMap<>();
		Map<Profession, List<Resident>> by = new HashMap<>();
		for (Resident r : census.residents()) {
			if (r.alive && r.faction.isEmpty()) {
				by.computeIfAbsent(r.profession(), k -> new ArrayList<>()).add(r);
			}
		}
		assign(by.getOrDefault(Profession.MAGISTRATO, List.of()), MAGISTRATI, out);
		assign(by.getOrDefault(Profession.POLIZIOTTO, List.of()), POLIZIA, out);
		assign(by.getOrDefault(Profession.CARABINIERE, List.of()), CARABINIERI, out);
		assign(by.getOrDefault(Profession.FINANZIERE, List.of()), FINANZA, out);
		// clerks: who works in the offices nearest to the courthouse is a court clerk, who works in the Prefecture an official of it
		CityRepository.Loaded city = CityRepository.get();
		if (city != null) {
			Poi court = null, prefecture = null;
			for (Poi p : city.data().pois()) {
				if (p.kind() == PoiKind.COURTHOUSE && court == null) {
					court = p;
				}
				String name = p.name() < 0 ? "" : city.data().string(p.name()).toLowerCase(java.util.Locale.ROOT);
				if (prefecture == null && name.contains("prefettura")) {
					prefecture = p;
				}
			}
			List<Resident> clerks = new ArrayList<>(), officials = new ArrayList<>();
			for (Resident r : by.getOrDefault(Profession.IMPIEGATO, List.of())) {
				Poi work = poi(city, r.work().poiRef());
				if (work == null) {
					continue;
				}
				if (prefecture != null && work.osmRef() == prefecture.osmRef()) {
					officials.add(r);
				} else if (court != null && Math.hypot(work.blockX() - court.blockX(), work.blockZ() - court.blockZ()) < 120) {
					clerks.add(r);
				}
			}
			assign(clerks, List.of("cancelliere", "cancelliere"), out);
			assign(officials, List.of("funzionario_prefettura", "funzionario_prefettura"), out);
		}
		return out;
	}

	private static Map<Long, Poi> pois;
	private static Object poisOf;

	private static synchronized Poi poi(CityRepository.Loaded city, long ref) {
		if (poisOf != city.data()) {
			poisOf = city.data();
			pois = new HashMap<>();
			for (Poi p : city.data().pois()) {
				pois.put(p.osmRef(), p);
			}
		}
		return pois.get(ref);
	}

	private static synchronized Map<UUID, String> roles() {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return Map.of();
		}
		if (rolesOf != census) {
			rolesOf = census;
			roles = of(census);
		}
		return roles;
	}

	/** The residents who hold a role (e.g. "cancelliere"), in a fixed order. */
	static java.util.List<UUID> with(String role) {
		return roles().entrySet().stream().filter(e -> role.equals(e.getValue())).map(Map.Entry::getKey).sorted().toList();
	}

	private static Poi prison;
	private static Object prisonOf;

	/** The Casa circondariale on the map. */
	static synchronized Poi prison() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return null;
		}
		if (prisonOf != city.data()) {
			prisonOf = city.data();
			prison = city.data().pois().stream().filter(p -> p.kind() == PoiKind.PRISON).findFirst().orElse(null);
		}
		return prison;
	}

	/** The penitentiary officers work their shift at the Casa circondariale, not at the police station. */
	private static Programme.Duty duty(Resident r, long day, double hour) {
		if (hour < SHIFT_FROM || hour >= SHIFT_TO || r.profession() != Profession.POLIZIOTTO || !"penitenziaria".equals(roles().get(r.id()))) {
			return null;
		}
		Poi p = prison();
		return p == null ? null : new Programme.Duty(Activity.WORK, p.blockX() + (int) Math.floorMod(r.id().getLeastSignificantBits(), 5L) - 2, p.blockZ() + 2);
	}
}
