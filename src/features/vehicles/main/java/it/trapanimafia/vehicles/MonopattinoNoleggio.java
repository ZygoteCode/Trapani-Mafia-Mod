package it.trapanimafia.vehicles;

import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;

import java.util.ArrayList;
import java.util.List;

/**
 * The electric scooters for hire (phase 19 [UL-25, AD-19]): «Monopattini Zefiro», an invented firm. A dozen stalls on the pavements of real streets, where one
 * takes them and leaves them; so much to unlock and so much a minute of the game, never more than a ceiling in a day, more when left anywhere else. How fast
 * one goes and how safely, by what is under the wheels: twenty an hour on the asphalt, at a walk where one goes on foot, a fall on the old paving for who
 * does not slow down. Figures of the game. Pure.
 */
public final class MonopattinoNoleggio {
	public static final String NAME = "Monopattini Zefiro";
	/** The unlock, each minute of the game, the most in a day, one left away from the stalls (cents). */
	public static final long UNLOCK = 100, PER_MINUTE = 10, DAY_CAP = 1_000, OUTSIDE = 500;
	/** How near a stall one leaves it (blocks); how many there are at a stall. */
	public static final double RETURN = 4;
	public static final int EACH = 3;
	/** The part of its pace a scooter keeps by itself where one goes on foot: six an hour out of twenty. */
	public static final float SLOW = 0.3f;

	/** What is under the wheels. */
	public enum Suolo {
		/** Asphalt, the paint on it, the cycle lane. */
		LISCIO,
		/** The setts and the pebbles of the old town. */
		ACCIOTTOLATO,
		/** Everything else: slabs, pavers, tiles. */
		LASTRICATO
	}

	/** A stall: the street, the point on the pavement, the way the street goes there, the way from it to the carriageway. */
	public record Stallo(String street, double x, double z, double dx, double dz, double sx, double sz) {
	}

	/** A street with a stall, and about where along it. */
	private record Dove(String street, int x, int z) {
	}

	private static final List<Dove> WHERE = List.of(new Dove("Via Ammiraglio Staiti", -200, 430), new Dove("Viale Regina Margherita", 235, -86), new Dove("Via Giovanbattista Fardella", 560, -117),
			new Dove("Via Giovanbattista Fardella", 980, -164), new Dove("Via Giovanbattista Fardella", 1420, -216), new Dove("Via Conte Agostino Sieri Pepoli", 2130, -190), new Dove("Via Palermo", 2780, -35),
			new Dove("Via Osorio", 300, 155), new Dove("Via Virgilio", 1350, 130), new Dove("Via Giuseppe Mazzini", 435, 270), new Dove("Via Marsala", 1700, 10), new Dove("Lungomare Dante Alighieri", 40, -140));

	private MonopattinoNoleggio() {
	}

	/** What a ride costs, as with the bikes: the unlock and the minutes, no more than what is left of the ceiling, and more when left away from a stall. */
	public static long cost(long minutes, boolean outside, long spentToday) {
		return Math.min(UNLOCK + minutes * PER_MINUTE, Math.max(0, DAY_CAP - spentToday)) + (outside ? OUTSIDE : 0);
	}

	// ------------------------------------------------------------------ the ground

	/** What a block of the ground is for a small wheel, by its name. */
	public static Suolo ground(String block) {
		if (block.contains("basole") || block.contains("ciottoli") || block.contains("riquadri_erice") || block.contains("cobble") || block.contains("gravel")) {
			return Suolo.ACCIOTTOLATO;
		}
		boolean smooth = block.contains("asfalto") || block.startsWith("riga_") || block.startsWith("striscia_") || block.contains("pista_ciclabile") || block.contains("simbolo_bici");
		return smooth ? Suolo.LISCIO : Suolo.LASTRICATO;
	}

	/** How likely one falls in a second at a part of the full pace: never on the smooth, on the setts from half of it on, more in the wet. */
	public static double fall(Suolo ground, double pace, boolean wet) {
		if (ground == Suolo.LISCIO || pace < 0.5) {
			return 0;
		}
		double most = ground == Suolo.ACCIOTTOLATO ? wet ? 0.5 : 0.22 : wet ? 0.08 : 0;
		return most * Math.min(1, (pace - 0.5) / 0.5);
	}

	/** Whether a street is one where one goes on foot, and the scooter slows down by itself. */
	public static boolean onFoot(RoadKind kind) {
		return !kind.carriesCars() || kind == RoadKind.PEDESTRIAN || kind == RoadKind.LIVING_STREET;
	}

	// ------------------------------------------------------------------ the stalls

	/** The stalls on the real streets: on the pavement of each, on the first side and at the first place that is free. */
	public static List<Stallo> stalls(CityData data, CityIndex index) {
		List<Stallo> out = new ArrayList<>();
		for (Dove w : WHERE) {
			Stallo s = stall(data, index, w);
			if (s != null) {
				out.add(s);
			}
		}
		return List.copyOf(out);
	}

	private static Stallo stall(CityData data, CityIndex index, Dove w) {
		int best = -1, seg = 0;
		double least = Double.MAX_VALUE, along = 0;
		for (int r = 0; r < data.roads().size(); r++) {
			Road road = data.roads().get(r);
			if (road.name() < 0 || !w.street.equals(data.string(road.name())) || !road.kind().carriesCars()) {
				continue;
			}
			Polyline2 l = road.line();
			for (int s = 1; s < l.size(); s++) {
				double ax = l.x(s - 1) / 10.0, az = l.z(s - 1) / 10.0, ux = l.x(s) / 10.0 - ax, uz = l.z(s) / 10.0 - az, len = Math.hypot(ux, uz);
				if (len < 14) {
					continue;
				}
				double t = Math.clamp(((w.x - ax) * ux + (w.z - az) * uz) / (len * len), 0.0, 1.0), d = Math.hypot(ax + ux * t - w.x, az + uz * t - w.z);
				if (d < least) {
					least = d;
					best = r;
					seg = s;
					along = t * len;
				}
			}
		}
		if (best < 0) {
			return null;
		}
		Road road = data.roads().get(best);
		Polyline2 l = road.line();
		double ax = l.x(seg - 1) / 10.0, az = l.z(seg - 1) / 10.0, ux = l.x(seg) / 10.0 - ax, uz = l.z(seg) / 10.0 - az, len = Math.hypot(ux, uz), half = road.widthDm() / 20.0;
		ux /= len;
		uz /= len;
		for (int step = 0; step < 40; step++) {
			double a = along + (step % 2 == 0 ? 1 : -1) * ((step + 1) / 2) * 3.0;
			if (a < 4 || a > len - 6) {
				continue;
			}
			for (int side = 1; side >= -1; side -= 2) {
				double off = side * (half + 1.3), x = ax + ux * a - uz * off, z = az + uz * a + ux * off;
				if (free(data, index, best, x, z, ux, uz)) {
					return new Stallo(w.street, x, z, ux, uz, uz * side, -ux * side);
				}
			}
		}
		return null;
	}

	/** Whether there is pavement for four metres: no house, no other carriageway. */
	private static boolean free(CityData data, CityIndex index, int road, double x, double z, double ux, double uz) {
		for (double s = -1; s <= 4; s += 1) {
			double px = x + ux * s, pz = z + uz * s;
			int bx = (int) Math.floor(px), bz = (int) Math.floor(pz);
			for (int b : index.buildings(bx - 1, bz - 1, bx + 1, bz + 1)) {
				if (data.buildings().get(b).shape().containsBlock(bx, bz)) {
					return false;
				}
			}
			for (int o : index.roads(bx - 8, bz - 8, bx + 8, bz + 8)) {
				Road other = data.roads().get(o);
				if (o != road && other.kind().carriesCars() && other.line().distance(px * 10, pz * 10) < other.widthDm() / 2.0 + 8) {
					return false;
				}
			}
		}
		return true;
	}

	/** The stall a scooter left at a point is at, or -1. */
	public static int at(List<Stallo> stalls, double x, double z) {
		for (int k = 0; k < stalls.size(); k++) {
			Stallo s = stalls.get(k);
			// the row runs three metres along the pavement from the sign
			double along = Math.clamp((x - s.x()) * s.dx() + (z - s.z()) * s.dz(), 0.0, 3.0);
			if (Math.hypot(s.x() + s.dx() * along - x, s.z() + s.dz() * along - z) <= RETURN) {
				return k;
			}
		}
		return -1;
	}
}
