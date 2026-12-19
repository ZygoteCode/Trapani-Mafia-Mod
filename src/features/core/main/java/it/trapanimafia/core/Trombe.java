package it.trapanimafia.core;

/**
 * The waterspouts of the sea of Trapani (phase 11 [27]; docs/studi/CULTURA_SICILIANA.md, 7.27): on one windy day in four, in the afternoon, a waterspout forms at sea
 * north of the walls, drifts with the wind for an hour and a little more, then thins and breaks. Worked out from the day alone, the same for the server (the old
 * fisherman who «cuts» it from the walls) and for the clients (who see it). Pure.
 */
public final class Trombe {
	/** A waterspout: where it forms, how it drifts (blocks an hour), when it forms and when it breaks. */
	public record Tromba(double x0, double z0, double vx, double vz, double from, double to) {
		public boolean on(double hour) {
			return hour >= from && hour < to;
		}

		/** Where its foot is on the sea. */
		public double[] at(double hour) {
			double t = Math.max(0, hour - from);
			return new double[] {x0 + vx * t, z0 + vz * t};
		}

		/** How much of it there is: it forms, stands, and in the last part thins and breaks, from 0 to 1. */
		public double grown(double hour) {
			double t = (hour - from) / (to - from);
			return t < 0 || t > 1 ? 0 : t < 0.15 ? t / 0.15 : t > 0.82 ? (1 - t) / 0.18 : 1;
		}

		/** When the old fisherman begins to cut it: a little before it breaks. */
		public double cut() {
			return to - 0.3;
		}
	}

	private Trombe() {
	}

	/** The waterspout of a day, or null: only with wind, one day in four of them. */
	public static Tromba of(long day) {
		CityWeather.Wind wind = CityWeather.of(day);
		if (wind == CityWeather.Wind.CALMO) {
			return null;
		}
		long h = (day + 0x7B0BAL) * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 31) * 0xBF58476D1CE4E5B9L;
		h ^= h >>> 29;
		if (Math.floorMod(h, 4L) != 0) {
			return null;
		}
		double from = 14.5 + Math.floorMod(h >>> 8, 12L) * 0.1;
		double x0 = -600 + Math.floorMod(h >>> 16, 700L);
		double z0 = -480 - 0.45 * (x0 + 600) - Math.floorMod(h >>> 32, 100L);
		// the maestrale pushes it towards the south-east, the scirocco out to the north-west
		double sign = wind == CityWeather.Wind.MAESTRALE ? 1 : -1;
		return new Tromba(x0, z0, 110 * sign, 50 * sign, from, from + 1.25);
	}
}
