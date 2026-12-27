package it.trapanimafia.sanita;

import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.personaggi.CitizenAccessories;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.entity.CittadinoEntity;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.residents.model.Profession;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.sim.Paesani;
import it.trapanimafia.residents.sim.Seating;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.signals.Premises;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Whoever is at a place of the care near home (phase 27 [OS-34…OS-38]): the out-of-hours doctor in the cabin, who answers at the service for the addictions, the volunteers at their desk, the nurse of the mobile unit, who sits in the
 * armchair of the dialysis and who has come along; and whoever the later features keep somewhere (phase 28: the sentry, who serves in the barracks). The same person for the same place; there while a player is near. Server thread.
 */
public final class Custodi {
	private static final class Uno {
		UUID chi;
		long visto, cercato = Long.MIN_VALUE;
	}

	/** By key: what they do, a slash, where. */
	private static final Map<String, Uno> TUTTI = new HashMap<>();
	private static final double VICINO = 46, ALTO = 7;
	/** From how far, and from how high above or below, one sees who is there: only for what is out in the open. */
	private static final Map<String, double[]> VEDUTE = new HashMap<>();
	private static final int LASCIA = 110;

	/** Who may be asked: a grown-up of the place, free, of no family and no force. */
	public static final Predicate<Resident> ADULTI = r -> r.faction.isEmpty() && !r.profession().lawEnforcement() && r.profession() != Profession.PRETE && r.identity().age() >= 24 && r.identity().age() <= 68;

	private Custodi() {
	}

	static void clear() {
		TUTTI.clear();
	}

	/** Whether a player would see who stands at a place. */
	public static boolean vicino(ServerLevel city, double x, double y, double z) {
		return vicino(city, x, y, z, VICINO, ALTO);
	}

	private static boolean vicino(ServerLevel city, double x, double y, double z, double far, double high) {
		return city.players().stream().anyMatch(p -> Math.hypot(p.getX() - x, p.getZ() - z) < far && Math.abs(p.getY() - y) < high) && city.getChunkSource().getChunkNow((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4) != null;
	}

	private static boolean vicino(ServerLevel city, String key, double x, double y, double z) {
		double[] v = VEDUTE.get(key.substring(0, Math.max(0, key.indexOf('/'))));
		return v == null ? vicino(city, x, y, z) : vicino(city, x, y, z, v[0], v[1]);
	}

	/** Whoever has this part is out in the country: one sees them from farther off (phase 29 [AR-25]). */
	public static void veduta(String role, double far, double high) {
		VEDUTE.put(role, new double[] {far, high});
	}

	/** Somebody for a place, always the same as far as they are free; null when nobody is. */
	public static Resident scegli(String key, double x, double z, double reach, Predicate<Resident> fit) {
		return Paesani.neighbours(x, z, reach, r -> r.alive && fit.test(r) && ResidentsFeature.director().entityOf(r.id()) == null && chiave(r.id()) == null && Turni.presidio(r.id()) == null, 80).stream()
				.min(Comparator.comparingLong(r -> CityHash.mix(r.id().getLeastSignificantBits() ^ key.hashCode() * 0x9E3779B97F4A7C15L))).orElse(null);
	}

	/** Keeps somebody at a place, while a player is near. @return their entity, or null */
	public static CittadinoEntity tiene(ServerLevel city, String key, double reach, Predicate<Resident> fit, int x, double y, int z, int way, Abito dress, Accessorio head, Accessorio hand, Gesto habit) {
		if (!vicino(city, key, x, y, z)) {
			return null;
		}
		long now = city.getGameTime();
		Uno u = TUTTI.computeIfAbsent(key, k -> new Uno());
		CittadinoEntity e = u.chi == null ? null : ResidentsFeature.director().entityOf(u.chi);
		if (e == null) {
			if (u.cercato != Long.MIN_VALUE && now - u.cercato < 160) {
				return null;
			}
			u.cercato = now;
			Resident r = scegli(key, x, z, reach, fit);
			return r == null ? null : tieni(city, key, r, x, y, z, way, dress, head, hand, habit);
		}
		return tieni(city, key, e.resident(), x, y, z, way, dress, head, hand, habit);
	}

	/** The same with somebody in particular. */
	public static CittadinoEntity tieni(ServerLevel city, String key, Resident r, int x, double y, int z, int way, Abito dress, Accessorio head, Accessorio hand, Gesto habit) {
		if (!vicino(city, key, x, y, z)) {
			return null;
		}
		int floor = (int) Math.round(y);
		Premises.Spot spot = new Premises.Spot(x, floor, z, way, Seating.height(city.getBlockState(new BlockPos(x, floor, z))) > 0);
		CittadinoEntity e = ResidentsFeature.director().entityOf(r.id());
		Uno u = TUTTI.computeIfAbsent(key, k -> new Uno());
		if (e == null) {
			e = ResidentsFeature.director().placeAt(city, r, spot, 400);
		} else if (!r.id().equals(u.chi) && e.distanceToSqr(x + 0.5, y, z + 0.5) > 100) {
			return null; // they are about their own business
		}
		if (e == null) {
			return null;
		}
		u.chi = r.id();
		u.visto = city.getGameTime();
		e.pinnedUntil = Math.max(e.pinnedUntil, city.getGameTime() + 200);
		if (!spot.equals(e.place())) {
			e.settle(spot);
		}
		CitizenAccessories.part(e, dress, head, hand, null, habit);
		return e;
	}

	/** Whoever is at a place walks along with a player for a while: they stay who they are, dressed as they were (phase 30 [DD-31]). To be asked for again every second. @return their entity, or null when they are not about */
	public static CittadinoEntity accompagna(ServerLevel city, String key, net.minecraft.server.level.ServerPlayer p, Abito dress, Accessorio head, Accessorio hand) {
		Uno u = TUTTI.get(key);
		CittadinoEntity e = u == null || u.chi == null ? null : ResidentsFeature.director().entityOf(u.chi);
		if (e == null || e.distanceTo(p) > 70) {
			return null;
		}
		u.visto = city.getGameTime();
		if (e.place() != null) {
			e.setTarget(e.getBlockX(), e.getBlockZ(), e.activity(), 0);
		}
		e.follow(p, 1.0, 60);
		CitizenAccessories.part(e, dress, head, hand, null, null);
		return e;
	}

	/** What somebody is doing now: the key of their place, or null. */
	public static String chiave(UUID who) {
		for (Map.Entry<String, Uno> e : TUTTI.entrySet()) {
			if (who.equals(e.getValue().chi)) {
				return e.getKey();
			}
		}
		return null;
	}

	/** What they do: the first part of it, or nothing. */
	public static String ruolo(UUID who) {
		String key = chiave(who);
		return key == null ? "" : key.substring(0, key.indexOf('/'));
	}

	public static UUID chi(String key) {
		Uno u = TUTTI.get(key);
		return u == null ? null : u.chi;
	}

	/** They go back to their own day. */
	public static void lascia(String key) {
		Uno u = TUTTI.remove(key);
		CittadinoEntity e = u == null || u.chi == null ? null : ResidentsFeature.director().entityOf(u.chi);
		if (e != null) {
			e.pinnedUntil = Long.MIN_VALUE;
			CitizenAccessories.release(e);
		}
	}

	/** Every two seconds: whoever nobody has asked for any more goes. */
	static void tick(ServerLevel city) {
		for (Iterator<Map.Entry<String, Uno>> i = Map.copyOf(TUTTI).entrySet().iterator(); i.hasNext(); ) {
			Map.Entry<String, Uno> e = i.next();
			if (e.getValue().chi != null && city.getGameTime() - e.getValue().visto > LASCIA) {
				lascia(e.getKey());
			}
		}
	}
}
