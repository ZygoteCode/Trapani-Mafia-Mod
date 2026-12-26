package it.trapanimafia.forze;

import it.trapanimafia.core.CityWeather.Wind;
import it.trapanimafia.world.city.Polygon2;

import java.util.Locale;

/**
 * What one hears of a barracks from the street (phase 28 [FA-3, FA-4]): the calls of the bugle, and now and then steps, an engine, a whistle, something of iron, the band that practises. Much in the morning, next to nothing on a Sunday; less
 * the farther one is from the fence, and with the maestrale against. Pure.
 */
public final class Rumori {
	public enum Rumore {
		PASSO, MOTORE, FISCHIO, FERRO, FANFARA;

		public String id() {
			return "caserma_" + name().toLowerCase(Locale.ROOT);
		}
	}

	/** From how many blocks off the fence it is heard; at most one noise every so many ticks. */
	public static final double LONTANO = 120;
	public static final int OGNI = 120;

	private Rumori() {
	}

	/** How likely a noise is in the six seconds of a turn. */
	static double probabilita(long day, double hour) {
		if (!Orario.feriale(day)) {
			return hour >= 9 && hour < 12 ? 0.05 : 0;
		}
		return hour >= 6.6 && hour < 8 ? 0.16 : hour >= 8 && hour < 12.5 ? 0.42 : hour >= 12.5 && hour < 14 ? 0.12 : hour >= 14 && hour < 16.5 ? 0.34 : hour >= 16.5 && hour < 19 ? 0.07 : 0;
	}

	/** The noise of a turn, or null: the same for everybody who is near the same zone. */
	public static Rumore di(String zone, long day, double hour, long turn) {
		long h = zone.hashCode() * 31L + turn * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 30) * 0xBF58476D1CE4E5B9L;
		h = (h ^ h >>> 27) * 0x94D049BB133111EBL;
		h ^= h >>> 31;
		if (Math.floorMod(h, 1000L) >= probabilita(day, hour) * 1000) {
			return null;
		}
		int which = (int) Math.floorMod(h >>> 20, 100L);
		boolean drill = hour >= 8.5 && hour < 12.5 || hour >= 14.3 && hour < 16.3;
		// the band practises in the late morning, two days a week
		if (which < 14) {
			return hour >= 10.5 && hour < 12.5 && Math.floorMod(day, 7L) % 3 == 1 ? Rumore.FANFARA : Rumore.FERRO;
		}
		return which < 44 ? drill ? Rumore.PASSO : Rumore.FERRO : which < 72 ? Rumore.MOTORE : which < 88 ? Rumore.FISCHIO : Rumore.FERRO;
	}

	/**
	 * How loud something of the yard is for somebody, from 0 to 1.
	 *
	 * @param far from the fence, in blocks; less than nothing inside
	 * @param dx  from the yard to who listens
	 */
	public static double forza(double far, double dx, double dz, Wind wind) {
		if (far >= LONTANO) {
			return 0;
		}
		double near = far <= 0 ? 1 : Math.pow(1 - far / LONTANO, 1.3), len = Math.max(1, Math.hypot(dx, dz));
		double[] to = Drappo.verso(wind);
		double along = (dx * to[0] + dz * to[1]) / len; // 1 downwind, -1 against
		double blow = wind == Wind.CALMO ? 0 : wind == Wind.MAESTRALE ? 0.45 : 0.25;
		return Math.clamp(near * (1 + along * blow), 0, 1);
	}

	/** How far a point is from an outline, in blocks: less than nothing inside. */
	static double distanza(Polygon2 shape, double x, double z) {
		double d = shape.distanceToEdge(x * 10, z * 10) / 10;
		return shape.contains(x * 10, z * 10) ? -d : d;
	}
}
