package it.trapanimafia.vehicles;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.mare.Navigazione;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Vehicles that stand somewhere for some hours: on the days of the cruise ship the coaches of the trips to Segesta and to Erice and a rank of taxis on the quay. They
 * come into being and go while nobody is near enough to see it, and are never saved.
 */
public final class Soste {
	/** One of them: what it is, where, what is written on it, from when to when; how high the ground is where it is not that of the street, or not a number. */
	public record Sosta(VehicleType kind, int colour, double x, double z, float yaw, boolean taxi, String sign, double from, double to, double y) {
		public Sosta(VehicleType kind, int colour, double x, double z, float yaw, boolean taxi, String sign, double from, double to) {
			this(kind, colour, x, z, yaw, taxi, sign, from, to, Double.NaN);
		}
	}

	private static final double SEEN = 150, GONE = 190, NEAR = 34;
	private static final Map<Sosta, VehicleEntity> STANDING = new HashMap<>();
	private static Object of;
	private static List<Sosta> quay = List.of();

	private static final List<java.util.function.LongFunction<List<Sosta>>> OTHERS = new java.util.concurrent.CopyOnWriteArrayList<>();

	private Soste() {
	}

	/** Who else has vehicles that stand somewhere on a day: the tankers of the towns (phase 20 [PV-14]). The same things for the same day. */
	public static void register(java.util.function.LongFunction<List<Sosta>> others) {
		OTHERS.add(others);
	}

	static void clear() {
		STANDING.values().forEach(VehicleEntity::discard);
		STANDING.clear();
	}

	static int count() {
		return STANDING.size();
	}

	/** Those of the quay, where there is level ground for each. */
	static synchronized List<Sosta> quay() {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null || of == city.data()) {
			return quay;
		}
		of = city.data();
		double[] foot = Navigazione.gangway();
		List<Sosta> out = new ArrayList<>();
		double from = Navigazione.CRUISE_IN - 0.6, to = Navigazione.CRUISE_OUT;
		String[] signs = {"GT Segesta", "GT Erice"};
		for (int k = 0; k < signs.length; k++) {
			int[] at = room(city, out, (int) foot[0] - 16 - 7 * k, (int) foot[1] - 14, 2, 6);
			if (at != null) {
				out.add(new Sosta(VehicleType.CORRIERA, 2, at[0] + 0.5, at[1] + 0.5, 0f, false, signs[k], from, to));
			}
		}
		for (int k = 0; k < 4; k++) {
			int[] at = room(city, out, (int) foot[0] + 14 + 4 * k, (int) foot[1] - 14, 1, 3);
			if (at != null) {
				out.add(new Sosta(VehicleType.UTILITARIA, 1, at[0] + 0.5, at[1] + 0.5, 0f, true, "", from, to));
			}
		}
		return quay = List.copyOf(out);
	}

	/** The middle of a level free piece of ground near a point, so many blocks to each side, or null. */
	private static int[] room(CityRepository.Loaded city, List<Sosta> taken, int x, int z, int wide, int long_) {
		for (int r = 0; r < 14; r++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					int px = x + dx, pz = z + dz;
					if (Math.max(Math.abs(dx), Math.abs(dz)) == r && taken.stream().noneMatch(s -> Math.abs(s.x - px) < 2.5 + wide && Math.abs(s.z - pz) < 2 + 2 * long_)
							&& OpenGround.level(city.data(), city.index(), px - wide, pz - long_, px + wide, pz + long_, OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE) {
						return new int[] {px, pz};
					}
				}
			}
		}
		return null;
	}

	/** The rank of the bus terminal (phase 19 [UL-31]): three white taxis when the shuttle of the airport comes in after a landing, one all day. */
	static final double[][] TERMINAL_RANK = {{1215.5, 446.5}, {1219.5, 446.5}, {1223.5, 446.5}};

	static List<Sosta> terminal(long day) {
		List<Sosta> out = new ArrayList<>();
		out.add(new Sosta(VehicleType.UTILITARIA, 1, TERMINAL_RANK[2][0], TERMINAL_RANK[2][1], 90f, true, "", 7, 23));
		for (double landing : it.trapanimafia.world.live.cielo.Voli.arrivals(day)) {
			for (int k = 0; k < 2; k++) {
				out.add(new Sosta(VehicleType.UTILITARIA, 1, TERMINAL_RANK[k][0], TERMINAL_RANK[k][1], 90f, true, "", landing + 0.9, Math.min(23.9, landing + 2.2)));
			}
		}
		return out;
	}

	/** Takes one that stands at a place, to drive it away: whoever takes it looks after it from now on. Null when it is not about. */
	public static VehicleEntity prendi(VehicleType kind, double x, double z) {
		for (Iterator<Map.Entry<Sosta, VehicleEntity>> it = STANDING.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Sosta, VehicleEntity> e = it.next();
			if (e.getKey().kind == kind && Math.hypot(e.getKey().x - x, e.getKey().z - z) < 0.6 && !e.getValue().isRemoved()) {
				it.remove();
				return e.getValue();
			}
		}
		return null;
	}

	/** Every two seconds. */
	static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		boolean cruise = DailyEvents.of(day) == DailyEvents.Event.CROCIERA;
		List<Sosta> today = new ArrayList<>(cruise ? quay() : List.of());
		today.addAll(terminal(day));
		OTHERS.forEach(o -> today.addAll(o.apply(day)));
		for (Iterator<Map.Entry<Sosta, VehicleEntity>> it = STANDING.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<Sosta, VehicleEntity> e = it.next();
			Sosta s = e.getKey();
			double near = nearest(city, s);
			if (e.getValue().isRemoved() || near > GONE || (!today.contains(s) || hour < s.from || hour >= s.to) && near > NEAR) {
				e.getValue().discard();
				it.remove();
			}
		}
		for (Sosta s : today) {
			double near = nearest(city, s);
			if (STANDING.containsKey(s) || hour < s.from || hour >= s.to || near > SEEN || near < NEAR || city.getChunkSource().getChunkNow((int) Math.floor(s.x) >> 4, (int) Math.floor(s.z) >> 4) == null) {
				continue;
			}
			VehicleEntity v = VehiclesFeature.type(s.kind).create(city, EntitySpawnReason.EVENT);
			if (v == null) {
				return;
			}
			v.setParked(true);
			v.setColor(s.colour);
			v.setRank(s.taxi);
			v.setSign(s.sign);
			v.snapTo(s.x, Double.isNaN(s.y) ? CityTerrain.surfaceY(city, s.x, s.z) : s.y, s.z, s.yaw, 0f);
			v.setYBodyRot(s.yaw);
			v.setYHeadRot(s.yaw);
			if (city.addFreshEntity(v)) {
				STANDING.put(s, v);
			}
		}
	}

	private static double nearest(ServerLevel city, Sosta s) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer p : city.players()) {
			best = Math.min(best, Math.hypot(p.getX() - s.x, p.getZ() - s.z));
		}
		return best;
	}
}
