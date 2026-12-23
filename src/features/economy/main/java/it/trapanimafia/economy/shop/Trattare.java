package it.trapanimafia.economy.shop;

import it.trapanimafia.world.gen.CityHash;

/**
 * Haggling at the stalls (phase 22 [CO-45]): every trader has so much they can come down, more for whom they like, less early in the morning; who asks too much hears a no, who goes on asking after a no
 * pays for it. Never under what the goods cost them. Pure.
 */
public final class Trattare {
	/** How a bargaining stands: the discount in hundredths, less than nothing when the trader has taken offence; how many times one has asked. */
	public record Stato(int sconto, int volte, boolean chiuso) {
		public static final Stato NUOVO = new Stato(0, 0, false);
	}

	/** The ways of asking: politely, with a figure, walking away. */
	public enum Modo {
		GENTILE(7, 82), DECISO(13, 58), VADO_VIA(19, 36);

		public final int chiede;
		final int riesce;

		Modo(int asks, int works) {
			chiede = asks;
			riesce = works;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	public static final int OFFESA = -5;

	private Trattare() {
	}

	/** How much a trader can come down on a day at the most, in hundredths. */
	public static int margine(long stall, long day, int affinity) {
		return 15 + (int) Math.floorMod(CityHash.mix(stall * 31 ^ day * 7_919L), 11L) + Math.clamp(affinity / 10, 0, 8) - 4;
	}

	/** One asks. Late in the morning, when the trader wants to go home, it is easier. */
	public static Stato chiede(Stato now, Modo how, long stall, long day, double hour, int affinity) {
		if (now.chiuso) {
			return now;
		}
		int margin = margine(stall, day, affinity), chance = how.riesce + Math.clamp(affinity / 3, -15, 20) + (hour >= 12 ? 14 : hour < 8.5 ? -10 : 0) - now.volte * 16;
		boolean yes = Math.floorMod(CityHash.mix(stall * 7 ^ day * 6_151L ^ (now.volte + 1) * 104_729L ^ how.ordinal() * 31L), 100L) < chance;
		if (yes && now.sconto < margin) {
			int off = Math.min(margin, now.sconto + how.chiede);
			return new Stato(off, now.volte + 1, off >= margin);
		}
		// a no: what one has got already stays, unless one had been asking for the third time
		return now.volte >= 2 ? new Stato(Math.min(now.sconto, OFFESA), now.volte + 1, true) : new Stato(now.sconto, now.volte + 1, false);
	}
}
