package it.trapanimafia.sanita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.vehicles.Soste.Sosta;
import it.trapanimafia.vehicles.VehicleType;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * The car park before the Sant'Antonio Abate (phase 27 [OS-13]): full in the mornings of the clinics, fuller at the hours of the visits, almost empty at night but for who works there. Pure.
 */
public final class Parcheggio {
	/** Where the lines on the ground are: a car stands after each. */
	static final int[] RIGHE = {-1077, -1074, -1071, -1068, -1065, -1062, -1059, -1037, -1034, -1031, -1028, -1025, -1022};
	private static final double X = 3213.9;
	/** When the places are taken, and how many in a hundred: {from, to, how many}; Sundays have no clinics. */
	private static final double[][] ORE = {{0, 6.6, 28}, {6.8, 13.2, 92}, {13.3, 17.4, 62}, {17.5, 20.2, 97}, {20.4, 24, 34}};
	private static final int COLORI = 8;

	private Parcheggio() {
	}

	/** Who is parked there on a day. */
	public static List<Sosta> oggi(long day) {
		List<Sosta> out = new ArrayList<>();
		boolean feast = CityCalendar.weekday(day) == 6;
		for (int k = 0; k < RIGHE.length; k++) {
			for (double[] o : ORE) {
				long roll = CityHash.mix(day * 7_919L + k * 131L + (long) (o[0] * 10));
				if (Math.floorMod(roll, 100L) < (feast && o[0] > 6 && o[0] < 7 ? 40 : o[2])) {
					double late = Math.floorMod(roll >>> 8, 20L) / 40.0; // nobody comes on the stroke of the hour
					out.add(new Sosta(VehicleType.UTILITARIA, (int) Math.floorMod(roll >>> 16, (long) COLORI), X, RIGHE[k] + 2, Math.floorMod(roll >>> 24, 5L) == 0 ? 90f : 270f, false, "", o[0] == 0 ? 0 : o[0] + late, o[1] - late / 3));
				}
			}
		}
		return out;
	}
}
