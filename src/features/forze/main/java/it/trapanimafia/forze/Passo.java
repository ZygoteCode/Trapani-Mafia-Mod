package it.trapanimafia.forze;

import it.trapanimafia.world.city.ZoneMilitari.Zona;

/** How near somebody is to going in where one does not go in (phase 28 [FA-5]): the sentry says it, says it again, and then somebody walks them out. Nobody is ever touched. Pure. */
public enum Passo {
	LONTANO, AVVISO, RICHIAMO, DENTRO;

	/** From how many blocks before the gate it is said, and said again; how wide the way is. */
	public static final double DA = 6, POI = 3, LARGO = 8;
	/** How long one is let be inside before being walked out, in ticks; how many times in a day before the Carabinieri know. */
	public static final int PAZIENZA = 100, VOLTE = 3;

	/** Where a point is in front of a gate: {@code dentro} says whether it is inside the fence. */
	public static Passo di(Zona zona, double x, double z, boolean dentro) {
		if (dentro) {
			return DENTRO;
		}
		if (zona == null || !zona.aperta()) {
			return LONTANO;
		}
		double ox = x - zona.varco()[0] - 0.5, oz = z - zona.varco()[1] - 0.5;
		int[] in = verso(zona.way(0)), right = verso(zona.way(1));
		double v = ox * in[0] + oz * in[1], u = ox * right[0] + oz * right[1];
		return Math.abs(u) > LARGO || v < -DA || v > 8 ? LONTANO : v >= -POI ? RICHIAMO : AVVISO;
	}

	static int[] verso(int way) {
		return switch (way) {
			case 0 -> new int[] {0, -1};
			case 1 -> new int[] {1, 0};
			case 2 -> new int[] {0, 1};
			default -> new int[] {-1, 0};
		};
	}
}
