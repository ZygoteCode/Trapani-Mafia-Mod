package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.signals.StreetThings;

/** The red hydrants along the streets, for who needs water (phase 26 [VF-8]): where {@link StreetThings} has put them. Pure. */
public final class Idranti {
	/** How far a crew lays its hoses, in blocks; what a pumper and a tanker carry and what a jet takes in a second, in litres: numbers of the game. */
	public static final int LONTANO = 110, AUTOPOMPA = 2_400, AUTOBOTTE = 8_000, GETTO = 60;

	private Idranti() {
	}

	/** The nearest one to a point, {x, z}; null where there is none within reach. */
	public static int[] vicino(CityRepository.Loaded data, double x, double z) {
		int[] best = null;
		double least = LONTANO;
		int r = LONTANO / 16 + 1, cx = (int) Math.floor(x / 16), cz = (int) Math.floor(z / 16);
		for (int i = cx - r; i <= cx + r; i++) {
			for (int j = cz - r; j <= cz + r; j++) {
				for (StreetThings.Thing t : StreetThings.in(data.data(), data.index(), i, j)) {
					double d = Math.hypot(t.x() + 0.5 - x, t.z() + 0.5 - z);
					if (t.piece().equals("idrante_colonna") && d < least) {
						least = d;
						best = new int[] {t.x(), t.z()};
					}
				}
			}
		}
		return best;
	}

	/** Which of the eight winds a point is towards: 0 north, then with the sun. */
	public static int verso(double dx, double dz) {
		return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8);
	}
}
