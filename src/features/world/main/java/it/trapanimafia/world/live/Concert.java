package it.trapanimafia.world.live;

import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;

import java.util.ArrayList;
import java.util.List;

/**
 * The concert in Piazza Vittorio Emanuele (NC-19): a stage put up in the afternoon before the gardens, its trusses with the lights, the
 * loudspeakers, the microphones, a line of barriers; from nine in the evening four musicians play and the town listens, standing.
 * Music of our own, in the way of a tarantella: no songs of anybody.
 */
public final class Concert {
	/** The middle of the front of the stage. */
	public static final int X = 342, Z = -103;
	public static final double FROM = 16, STARTS = 21, ENDS = 23.5;
	/** Half the width of the stage and how deep it is. */
	private static final int HALF = 5, DEEP = 4, HIGH = 6;
	/** The middle of those who listen. */
	public static final int CROWD_X = X, CROWD_Z = Z + 12;

	private Concert() {
	}

	public static void register() {
		SetUps.register(Concert::setUps);
		Premises.open(Concert::at);
	}

	/** Whether they are playing. */
	public static boolean playing(long day, double hour) {
		return DailyEvents.of(day) == DailyEvents.Event.CONCERTO && hour >= STARTS && hour < ENDS;
	}

	private static int floor() {
		return CityTerrain.streetY(X, Z);
	}

	private static List<SetUps.SetUp> setUps(long day) {
		if (DailyEvents.of(day) != DailyEvents.Event.CONCERTO) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		out.add(new SetUps.SetUp("concerto/palco", X, Z, FROM, 24, () -> stage(floor() + 1).blocks()));
		for (int side : new int[] {-1, 1}) {
			int x = X + side * (HALF + 3);
			out.add(new SetUps.SetUp("concerto/casse" + side, x, Z, FROM + 0.6, 24, () -> {
				int y = CityTerrain.streetY(x, Z) + 1;
				return new Pieces().add("cassa_palco", x, y, Z, 2).add("cassa_palco", x, y + 2, Z, 2).blocks();
			}));
		}
		for (int k = -4; k < 4; k++) {
			int x = X + k * 2 + 1, z = Z + 4; // the barrier runs to the right of who stands behind it: to the west
			out.add(new SetUps.SetUp("concerto/transenna" + k, x, z, FROM + 1, 24, () -> new Pieces().add("transenna", x, CityTerrain.streetY(x, z) + 1, z, 2).blocks()));
		}
		return out;
	}

	/** The stage, its floor a block over the paving, between two gates of trusses with the lights between them. */
	private static Pieces stage(int y) {
		Pieces p = new Pieces();
		for (int z = Z - DEEP; z <= Z; z++) {
			for (int x = X - HALF; x <= X + HALF; x++) {
				p.add("palco_pedana", x, y, z, 2);
			}
		}
		for (int z : new int[] {Z - DEEP, Z}) {
			for (int h = 0; h < HIGH; h++) {
				p.add("palco_traliccio", X - HALF - 1, y + h, z, 2).add("palco_traliccio", X + HALF + 1, y + h, z, 2);
			}
			for (int x = X - HALF - 1; x <= X + HALF + 1; x++) {
				p.add("palco_trave", x, y + HIGH, z, 2);
			}
			for (int x = X - HALF + 1; x < X + HALF; x += 2) {
				p.add("faro_palco", x, y + HIGH - 1, z, z == Z ? 0 : 2); // those in front look at the stage, those behind at the square
			}
		}
		for (int x : new int[] {X - 3, X, X + 3}) {
			p.add("microfono_palco", x, y + 1, Z - 1, 0);
		}
		return p;
	}

	/** The places of who listens: the square does not change, they are looked for once. */
	private static volatile Premises.Place crowd;

	/** The musicians, known by the middle of the stage, and who listens, known by the middle of the square. */
	private static Premises.Place at(int x, int z) {
		if (x == X && z == Z) {
			if (!SetUps.up("concerto/palco")) {
				return Premises.NOWHERE;
			}
			int y = floor() + 2;
			return new Premises.Place(0, List.of(new Spot(X, y, Z - 2, 2, false), new Spot(X - 3, y, Z - 2, 2, false), new Spot(X + 3, y, Z - 2, 2, false), new Spot(X, y, Z - DEEP + 1, 2, false)), List.of());
		}
		if (x == CROWD_X && z == CROWD_Z) {
			Premises.Place known = crowd;
			if (known == null) {
				List<Spot> spots = new ArrayList<>();
				for (int row = 0; row < 7; row++) {
					for (int k = -9; k <= 9; k += 2) {
						int cx = X + k + row % 2, cz = Z + 6 + row * 2;
						spots.add(new Spot(cx, CityTerrain.streetY(cx, cz) + 1, cz, 0, false));
					}
				}
				crowd = known = new Premises.Place(0, List.of(), spots);
			}
			return known;
		}
		return null;
	}

	/** Where the sound comes from. */
	public static double[] source() {
		return new double[] {X + 0.5, floor() + 3.5, Z - 1.5};
	}
}
