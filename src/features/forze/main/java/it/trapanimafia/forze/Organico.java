package it.trapanimafia.forze;

import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Vestire;
import it.trapanimafia.world.city.ZoneMilitari;
import it.trapanimafia.world.city.ZoneMilitari.Zona;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Who serves where (phase 28 [FA-6]): the people of the census who have that trade, the oldest first, for the first of them commands. The barracks lends some of its people to the store on the ring road; on the height beyond Marsala, where
 * nobody of the census serves, neighbours of the place are asked. All of them are invented, like everybody. Server thread.
 */
public final class Organico {
	/** How many of the barracks are at the store. */
	private static final int PRESTATI = 5;
	private static final Map<String, List<Resident>> CHI = new HashMap<>();
	private static final Map<UUID, Dove> DOVE = new HashMap<>();
	/** Where somebody serves, and the number they have there: 0 commands. */
	public record Dove(Zona zona, int numero, int quanti) {
	}

	private static Census di;
	private static int cambi = -1;

	private Organico() {
	}

	static void clear() {
		CHI.clear();
		DOVE.clear();
		di = null;
		cambi = -1;
	}

	/** Who serves in a zone, who commands first; empty where nobody of the census does. */
	public static List<Resident> di(Zona zona) {
		return zona == null ? List.of() : di(ResidentsFeature.census(), zona.id());
	}

	static List<Resident> di(Census census, String zona) {
		if (census == null) {
			return List.of();
		}
		if (census != di || census.changes() != cambi) {
			di = census;
			cambi = census.changes();
			CHI.clear();
			DOVE.clear();
			List<Resident> all = census.residents().stream().filter(r -> r.alive && r.profession() == Profession.MILITARE).sorted(Comparator.comparingInt((Resident r) -> -r.identity().age()).thenComparing(Resident::id)).toList();
			List<Resident> airmen = all.stream().filter(Vestire::aviere).toList();
			List<Resident> barracks = new ArrayList<>(all.stream().filter(r -> !Vestire.aviere(r)).toList()), lent = new ArrayList<>();
			for (int k = 0; k < PRESTATI && barracks.size() > 12; k++) {
				lent.add(barracks.remove(barracks.size() - 1 - k * 3 % Math.max(1, barracks.size() - 8)));
			}
			CHI.put("giannettino", List.copyOf(barracks));
			CHI.put("deposito", List.copyOf(lent));
			CHI.put("birgi", airmen);
			CHI.forEach((id, who) -> {
				for (int k = 0; k < who.size(); k++) {
					DOVE.put(who.get(k).id(), new Dove(ZoneMilitari.di(id), k, who.size()));
				}
			});
		}
		return CHI.getOrDefault(zona, List.of());
	}

	/** Where somebody serves, or null. */
	public static Dove dove(UUID who) {
		Census census = ResidentsFeature.census();
		if (census == null) {
			return null;
		}
		di(census, "");
		return DOVE.get(who);
	}

	/** Who stands at the gate in these hours of guard: never who commands, everybody in turn; null where nobody of the census serves. */
	public static Resident guardia(Zona zona, long watch) {
		return turno(di(zona), watch);
	}

	static Resident turno(List<Resident> all, long watch) {
		int first = Math.min(all.size() - 1, all.size() > 12 ? 9 : 1);
		return all.isEmpty() ? null : all.get(first + (int) Math.floorMod(watch * 7, (long) (all.size() - first)));
	}
}
