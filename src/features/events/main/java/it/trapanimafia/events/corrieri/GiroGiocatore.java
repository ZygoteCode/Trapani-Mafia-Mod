package it.trapanimafia.events.corrieri;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The round of a player who works as a courier (phase 19 [UL-40]): ten parcels to doors of the town not too far from the depot, ordered by the nearest each
 * time as the couriers of the town do (GiroCorrieri), rung for at the intercom; what comes of each (by hand, a neighbour, the locker), what the firm pays for
 * it, up to a ceiling for the day, and what the people at the door say. Pure.
 */
public final class GiroGiocatore {
	public static final int STOPS = 10;
	/** How far from the depot the doors may be, how near the door one rings. */
	public static final double FAR = 700, RING = 3.5;
	/** Cents for a parcel by hand, left with a neighbour, taken back to the locker; the most in a day. */
	public static final long A_MANO = 250, AL_VICINO = 200, IN_GIACENZA = 120, TETTO = 3000;

	private GiroGiocatore() {
	}

	/** The doors of a round: {x, z} of the depot's region, chosen by the seed among those given, then in the order of the van. */
	public static List<int[]> round(List<int[]> doors, long seed, int fromX, int fromZ) {
		List<int[]> near = new ArrayList<>();
		for (int[] d : doors) {
			if (Math.hypot(d[0] - fromX, d[1] - fromZ) <= FAR && Math.hypot(d[0] - fromX, d[1] - fromZ) > 12) {
				near.add(d);
			}
		}
		near.sort(Comparator.comparingLong(d -> CityHash.mix(seed * 31 + d[0] * 73_856_093L ^ d[1] * 19_349_663L)));
		List<int[]> chosen = new ArrayList<>();
		for (int[] d : near) {
			boolean apart = true;
			for (int[] c : chosen) {
				apart &= Math.hypot(c[0] - d[0], c[1] - d[1]) > 8; // two parcels at the same door are one stop
			}
			if (apart) {
				chosen.add(d);
			}
			if (chosen.size() == STOPS) {
				break;
			}
		}
		return GiroCorrieri.order(chosen, fromX, fromZ);
	}

	public static long pay(GiroCorrieri.Esito e) {
		return switch (e) {
			case CONSEGNATO -> A_MANO;
			case VICINO -> AL_VICINO;
			case GIACENZA -> IN_GIACENZA;
		};
	}

	/** What a parcel earns, given what the day has earned already: never past the ceiling. */
	public static long earns(GiroCorrieri.Esito e, long already) {
		return Math.max(0, Math.min(pay(e), TETTO - already));
	}

	/** What the people at the door, or on the phone, say: a key of the lang files, three ways for each outcome. */
	public static String reaction(GiroCorrieri.Esito e, long seed) {
		return "trapani_mafia.giro.reazione." + e.name().toLowerCase(java.util.Locale.ROOT) + "." + Math.floorMod(seed, 3L);
	}
}
