package it.trapanimafia.provincia.pompieri;

import java.util.Locale;
import java.util.SplittableRandom;

/**
 * Something somebody has lost in the water (phase 26 [VF-29]): in which piece of sea near the shore the divers look for it, neither too shallow nor too deep, where in it the thing lies, and what one sees and feels as one
 * comes nearer. Never anything old: what the sea has kept for centuries is for the archaeologists. Pure.
 */
public final class RicercaFondo {
	/** How deep the sea is at a column, in blocks; 0 on land. */
	@FunctionalInterface
	public interface Fondo {
		int quanto(int x, int z);
	}

	public enum Cosa {
		CASSETTA("cassa_fondale"), CAMPANA("campana_fondale"), MOTORINO("motorino_fondale");

		public final String pezzo;

		Cosa(String pezzo) {
			this.pezzo = pezzo;
		}

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** How far from the shore, how deep at the least and at the most; how wide the piece of sea is. */
	private static final double DA = 14, A = 78;
	static final int BASSO = 2, ALTO = 14;
	public static final int RAGGIO = 8;

	/** The float in the middle, the thing on the bed, how deep it is there. */
	public final int x, z, ox, oz, profondo;
	public final Cosa cosa;

	private RicercaFondo(int x, int z, int ox, int oz, int deep, Cosa what) {
		this.x = x;
		this.z = z;
		this.ox = ox;
		this.oz = oz;
		profondo = deep;
		cosa = what;
	}

	/** Looks for it off a point of the shore; null where there is not such a sea. */
	public static RicercaFondo di(Fondo sea, int x, int z, long seed) {
		SplittableRandom rng = new SplittableRandom(seed * 31 + 29);
		for (int tries = 0; tries < 160; tries++) {
			double a = rng.nextDouble() * Math.PI * 2, far = DA + rng.nextDouble() * (A - DA);
			int cx = (int) Math.round(x + Math.cos(a) * far), cz = (int) Math.round(z + Math.sin(a) * far);
			if (!buono(sea, cx, cz) || !libera(sea, x, z, cx, cz)) {
				continue;
			}
			double b = rng.nextDouble() * Math.PI * 2, out = 2.5 + rng.nextDouble() * (RAGGIO - 3.5);
			int ox = (int) Math.round(cx + Math.cos(b) * out), oz = (int) Math.round(cz + Math.sin(b) * out);
			return new RicercaFondo(cx, cz, ox, oz, sea.quanto(ox, oz), Cosa.values()[(int) Math.floorMod(it.trapanimafia.world.gen.CityHash.mix(seed + 5), (long) Cosa.values().length)]);
		}
		return null;
	}

	private static boolean buono(Fondo sea, int x, int z) {
		for (int k = 0; k < 17; k++) {
			double r = k == 0 ? 0 : k < 9 ? RAGGIO : RAGGIO / 2.0;
			int d = sea.quanto((int) Math.round(x + Math.cos(k * Math.PI / 4) * r), (int) Math.round(z + Math.sin(k * Math.PI / 4) * r));
			if (d < BASSO || d > ALTO) {
				return false;
			}
		}
		return true;
	}

	/** One swims there from the shore without climbing over a quay: once in the water, always in it. */
	private static boolean libera(Fondo sea, int x, int z, int cx, int cz) {
		boolean wet = false;
		for (int k = 0; k <= 60; k++) {
			boolean here = sea.quanto((int) Math.round(x + (cx - x) * k / 60.0), (int) Math.round(z + (cz - z) * k / 60.0)) > 0;
			if (wet && !here) {
				return false;
			}
			wet |= here;
		}
		return wet;
	}

	/** Whether somebody is over the piece of sea they look in. */
	public boolean dentro(double px, double pz) {
		return Math.hypot(px - x - 0.5, pz - z - 0.5) <= RAGGIO + 2;
	}

	/** What one makes out from so far: 0 sand and weeds, up to 4 there it is. {@code under} whether one is down there, and not on the surface. */
	public int indizio(double px, double pz, boolean under) {
		double d = Math.hypot(px - ox - 0.5, pz - oz - 0.5);
		int near = d > 8 ? 0 : d > 5.5 ? 1 : d > 3.2 ? 2 : 3;
		return under ? near == 3 && d < 2.4 ? 4 : near : Math.min(1, near); // from above one sees nothing but light
	}
}
