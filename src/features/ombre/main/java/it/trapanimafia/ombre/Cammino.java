package it.trapanimafia.ombre;

import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.gen.CityHash;

/**
 * Those of the town who have been through it (phase 30 [DD-34]): eighteen in a thousand of the grown-ups, a figure of the game and not of any survey. Some are being helped, some have fallen again, most are out of it and some of these help the
 * others. It depends on nothing but who they are: not on where they live, on what they do, on what they earn. Once a month of the town things may change, more often for the better. Nobody else in the game is told. Pure.
 */
final class Cammino {
	enum Punto {
		IN_CURA, RICADUTA, GUARITO
	}

	/** How many in a thousand; from what age. */
	static final int QUOTA = 18, DA = 20;
	private static final long SALE = 0x5AFE57E9L, MESE = 28;

	private Cammino() {
	}

	/** Where somebody is on a day; null for whoever has nothing to do with it. */
	static Punto di(Resident r, long day) {
		return !r.faction.isEmpty() || r.identity().age() < DA ? null : di(r.id().getLeastSignificantBits() ^ r.id().getMostSignificantBits(), day);
	}

	static Punto di(long who, long day) {
		long h = CityHash.mix(who ^ SALE);
		if (Math.floorMod(h, 1_000L) >= QUOTA) {
			return null;
		}
		int start = (int) Math.floorMod(h >>> 12, 100L);
		Punto p = start < 50 ? Punto.GUARITO : start < 82 ? Punto.IN_CURA : Punto.RICADUTA;
		long months = Math.clamp(Math.floorDiv(day + Math.floorMod(h >>> 24, MESE), MESE), 0L, 600L);
		for (long m = 1; m <= months; m++) {
			int k = (int) Math.floorMod(CityHash.mix(who * 31 + m * 0x9E3779B97F4A7C15L), 100L);
			p = switch (p) {
				case IN_CURA -> k < 24 ? Punto.GUARITO : k < 36 ? Punto.RICADUTA : p;
				case RICADUTA -> k < 58 ? Punto.IN_CURA : p;
				case GUARITO -> k < 6 ? Punto.RICADUTA : p;
			};
		}
		return p;
	}
}
