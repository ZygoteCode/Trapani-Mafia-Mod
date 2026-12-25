package it.trapanimafia.provincia;

import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The volunteers of the Protezione civile (phase 20 [PV-14, PV-15, PV-40]): neighbours of the place, two or three of them, who put on the yellow jacket when there is need and
 * go back to their day afterwards. They are there while a player is near; what each does with the hands is told by who calls them.
 */
public final class Volontari {
	/** What the k-th of a team does: with what in the hands, how. */
	@FunctionalInterface
	public interface Compito {
		void dai(CittadinoEntity e, int k);
	}

	private record Turno(int x, int z, List<UUID> chi) {
	}

	private static final Map<String, Turno> TURNI = new HashMap<>();
	/** How far they are kept from who looks. */
	static final double NEAR = 72;

	private Volontari() {
	}

	private static final java.util.function.Predicate<Resident> ADULTI = r -> r.identity().age() >= 19 && r.identity().age() <= 66;

	/** Keeps a team at a place, or sends it home. To be called every couple of seconds. */
	public static void tiene(ServerLevel city, String key, int x, int z, int many, boolean active, Compito job) {
		tiene(city, key, x, z, many, active, key.startsWith("fuoco/") ? 6_000 : 900, ADULTI, job);
	}

	/** The same with people of another kind, from as far as one says: the children of an open day, the old men of a ceremony. */
	public static void tiene(ServerLevel city, String key, int x, int z, int many, boolean active, int from, java.util.function.Predicate<Resident> fit, Compito job) {
		boolean near = active && city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < NEAR) && city.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
		if (!near) {
			congeda(key);
			return;
		}
		Turno t = TURNI.computeIfAbsent(key, k -> new Turno(x, z, new ArrayList<>()));
		if (t.x() != x || t.z() != z) { // the place moves: a team along the edge of a fire
			t = new Turno(x, z, t.chi());
			TURNI.put(key, t);
		}
		t.chi().removeIf(id -> ResidentsFeature.director().entityOf(id) == null);
		if (t.chi().size() < many) {
			List<Resident> near20 = Paesani.neighbours(x, z, from, r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && fit.test(r)
					&& ResidentsFeature.director().entityOf(r.id()) == null && !inTurno(r.id()), 24);
			near20.sort(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ key.hashCode())));
			for (Resident r : near20) {
				if (t.chi().size() >= many) {
					break;
				}
				CittadinoEntity e = ResidentsFeature.director().materializeAt(city, r, new BlockPos(x, CityTerrain.standY(x, z), z), 400);
				if (e != null) {
					e.setTarget(x, z, r.activity, 3);
					t.chi().add(r.id());
				}
			}
		}
		for (int k = 0; k < t.chi().size(); k++) {
			CittadinoEntity e = ResidentsFeature.director().entityOf(t.chi().get(k));
			if (e != null) {
				e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
				job.dai(e, k);
			}
		}
	}

	/** The team of a place goes home. */
	public static void congeda(String key) {
		Turno t = TURNI.remove(key);
		if (t != null) {
			for (UUID id : t.chi()) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e != null) {
					e.pinnedUntil = Long.MIN_VALUE;
					CitizenAccessories.release(e);
				}
			}
		}
	}

	/** The team of a place has got on its vehicle: nobody is left in the street. */
	public static void sparisce(String key) {
		Turno t = TURNI.remove(key);
		if (t != null) {
			for (UUID id : t.chi()) {
				CittadinoEntity e = ResidentsFeature.director().entityOf(id);
				if (e != null) {
					CitizenAccessories.release(e);
					e.discard();
				}
			}
		}
	}

	/** Sends home the teams of a kind that are not among those given. */
	public static void soltanto(String prefix, java.util.Set<String> keys) {
		for (Iterator<String> i = new ArrayList<>(TURNI.keySet()).iterator(); i.hasNext(); ) {
			String key = i.next();
			if (key.startsWith(prefix) && !keys.contains(key)) {
				congeda(key);
			}
		}
	}

	/** Who is at a place now. */
	public static List<UUID> chi(String key) {
		Turno t = TURNI.get(key);
		return t == null ? List.of() : List.copyOf(t.chi());
	}

	static boolean inTurno(UUID who) {
		return TURNI.values().stream().anyMatch(t -> t.chi().contains(who));
	}

	/** At which place of a kind somebody is a volunteer now, or null. */
	public static String posto(String prefix, UUID who) {
		for (Map.Entry<String, Turno> e : TURNI.entrySet()) {
			if (e.getKey().startsWith(prefix) && e.getValue().chi().contains(who)) {
				return e.getKey();
			}
		}
		return null;
	}

	/** Puts the yellow jacket on somebody. */
	public static void veste(CittadinoEntity e, it.trapanimafia.personaggi.Accessorio head, it.trapanimafia.personaggi.Accessorio hand, it.trapanimafia.residents.model.Gesto habit) {
		CitizenAccessories.part(e, Abito.PROTEZIONE_CIVILE, head, hand, null, habit);
	}

	static void clear() {
		TURNI.clear();
	}
}
