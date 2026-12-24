package it.trapanimafia.provincia.pompieri;

/**
 * A drill at the airport of Birgi (phase 26 [VF-30]): three fires on a mock plane, a truck with a monitor on its roof that reaches far, and as much water as there is. Who aims looks at a fire until it is out; one that is left alone comes
 * up again, slowly. The time runs from the gong. Pure.
 */
public final class ProvaPista {
	/** Where the fires are, in pixels of the mock-up: along it, up, and out of it towards who looks. */
	public enum Focolaio {
		MOTORE(34, 9, 4), FUSOLIERA(22, 27, 13), CODA(70, 38, 24);

		final double lungo, alto, fuori;

		Focolaio(double lungo, double alto, double fuori) {
			this.lungo = lungo;
			this.alto = alto;
			this.fuori = fuori;
		}
	}

	/** The seconds of water in the tank; how far it reaches; how near to a fire one must aim; how long it takes to put one out, and to let it come up again. */
	static final double ACQUA = 45, GITTATA = 30, MIRA = 1.6, SPEGNE = 4.5, RIPRENDE = 34;
	/** After how many seconds it is over in any case. */
	static final int TROPPO = 240;
	/** Where the mock-up stands: its first cell, and the way it looks: to the west, towards the station. */
	static final int X = -1967, Z = 12636, VERSO = 3;
	/** The way from the station to where the truck stops for it: over the grass, then round the little loop of the road, where no tree stands. */
	static final double[][] GIRO = {{-2035.5, 12662.5}, {-2031, 12661.5}, {-2027, 12656}, {-2016, 12652.5}, {-2005.5, 12650}, {-2002.6, 12645}, {-2002.4, 12639.5}, {-1999.4, 12636}, {-1993.5, 12635}};

	private final double[] forza = {1, 1, 1};
	private double acqua = ACQUA;
	private int tick;

	/** Where a point of the mock-up is in the world: {x, up from its ground, z}. It looks to the west, so that its length goes to the north. */
	public static double[] punto(Focolaio f) {
		double along = f.lungo / 16 - 0.5, out = (f.fuori - 32) / 16 - 0.5;
		return new double[] {X + 0.5 + out, f.alto / 16, Z + 0.5 - along};
	}

	/** One tick; with the water on it goes where who aims looks. @return which fire it is on, or -1 */
	int passa(boolean on, double[] from, double[] dir, double ground) {
		tick++;
		int hit = -1;
		if (on && acqua > 0) {
			acqua = Math.max(0, acqua - 0.05);
			double best = MIRA;
			for (Focolaio f : Focolaio.values()) {
				double[] p = punto(f);
				double dx = p[0] - from[0], dy = ground + p[1] - from[1], dz = p[2] - from[2], along = dx * dir[0] + dy * dir[1] + dz * dir[2];
				double off = Math.sqrt(Math.max(0, dx * dx + dy * dy + dz * dz - along * along));
				if (along > 0 && along <= GITTATA && off < best) {
					best = off;
					hit = f.ordinal();
				}
			}
		}
		for (int k = 0; k < forza.length; k++) {
			if (k == hit) {
				forza[k] = Math.max(0, forza[k] - 0.05 / SPEGNE);
			} else if (forza[k] > 0) {
				forza[k] = Math.min(1, forza[k] + 0.05 / RIPRENDE);
			}
		}
		return hit;
	}

	public double forza(Focolaio f) {
		return forza[f.ordinal()];
	}

	/** The first that still burns, or null. */
	Focolaio prossimo() {
		for (Focolaio f : Focolaio.values()) {
			if (forza[f.ordinal()] > 0) {
				return f;
			}
		}
		return null;
	}

	public boolean spento() {
		return prossimo() == null;
	}

	public boolean asciutto() {
		return acqua <= 0 && !spento();
	}

	public boolean tardi() {
		return tick > TROPPO * 20;
	}

	public double acqua() {
		return acqua;
	}

	/** The seconds since the gong, to the tenth. */
	public double secondi() {
		return tick / 20.0;
	}

	/** Whether the drill of the airport is held on a day, with everybody looking on: every other week, never with the maestrale. */
	public static boolean giorno(long day) {
		return Math.floorMod(day, 14L) == 4 && it.trapanimafia.core.CityWeather.of(day) != it.trapanimafia.core.CityWeather.Wind.MAESTRALE;
	}

	/** At what hour. */
	static final double ORA = 10.5;
}
