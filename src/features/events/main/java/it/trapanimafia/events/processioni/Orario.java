package it.trapanimafia.events.processioni;

/**
 * The hours of a procession, from the midnight of the day on which it leaves (25 is one in the morning): when the first vara comes out of
 * the church, from when to when all rest, when the first one is back, and how long after one the next one is.
 */
public record Orario(double leaves, double restsFrom, double restsTo, double back, double apart) {
	/** A procession that never stops for long. */
	public static Orario straight(double leaves, double back) {
		return new Orario(leaves, leaves, leaves, back, 0);
	}

	private boolean rests() {
		return restsTo > restsFrom;
	}

	/**
	 * How far the vara number k should be at an hour, in blocks; less than nothing when it is still in church.
	 *
	 * @param rest where they rest along the way, or less than nothing
	 * @param close how near one another they rest
	 */
	public double due(int k, double hour, double length, double rest, double close) {
		double h = hour - k * apart;
		if (h < leaves) {
			return -1;
		}
		if (!rests() || rest < 0) {
			return Math.min(1, (h - leaves) / (back - leaves)) * length;
		}
		double stop = Math.max(0, rest - k * close);
		if (h < restsFrom) {
			return (h - leaves) / (restsFrom - leaves) * stop;
		}
		if (h < restsTo) {
			return stop;
		}
		return stop + Math.min(1, (h - restsTo) / (back - restsTo)) * (length - stop);
	}

	/** Whether the vara number k rests for the night, or for the prayer, at an hour. */
	public boolean resting(int k, double hour) {
		double h = hour - k * apart;
		return rests() && h >= restsFrom && h < restsTo;
	}

	/** When the last of so many vare is back, if nobody holds them up. */
	public double over(int vare) {
		return back + (vare - 1) * apart;
	}
}
