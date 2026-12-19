package it.trapanimafia.residents.model;

/**
 * The dyeing of the layers of a citizen (tools/sarto.py, dye): a pixel with full alpha keeps its own colour; the others take the colour of a
 * material, and the alpha says which one, while the grey says how light it is.
 */
public final class Tinta {
	/** The size of a layer, and of the picture of a whole citizen. */
	public static final int WIDTH = 128, HEIGHT = 64;
	private static final int SKIN = 254, HAIR = 253, A = 252, B = 251, EYES = 250, LIPS = 249, SHOE = 248, JACKET = 247;
	/** Something done to what is underneath: made lighter or darker, or mixed with the colour of the hair. */
	private static final int SHADE = 246, STUBBLE = 245;

	private Tinta() {
	}

	/** Puts a layer over what there is, both ARGB and row by row, dyed for who wears it. */
	public static void over(int[] canvas, int[] layer, Aspetto who, Aspetto.Strato dyes) {
		for (int k = 0; k < canvas.length; k++) {
			int p = layer[k], alpha = p >>> 24, light = p >> 16 & 0xFF;
			if (alpha == 0) {
				continue;
			}
			switch (alpha) {
				case 255 -> canvas[k] = p;
				case SHADE -> {
					if (canvas[k] >>> 24 != 0) {
						canvas[k] = times(canvas[k], light);
					}
				}
				case STUBBLE -> {
					if (canvas[k] >>> 24 != 0) {
						canvas[k] = mix(canvas[k], who.hair(), light);
					}
				}
				case SKIN -> canvas[k] = times(who.skin(), light);
				case HAIR -> canvas[k] = times(who.hair(), light);
				case EYES -> canvas[k] = times(who.eyes(), light);
				case LIPS -> canvas[k] = times(who.lips(), light);
				case A, SHOE, JACKET -> canvas[k] = times(dyes.a(), light);
				case B -> canvas[k] = times(dyes.b(), light);
				default -> {
				}
			}
		}
	}

	/** A colour made lighter or darker: 128 is as it is. */
	private static int times(int colour, int light) {
		return 0xFF000000 | Math.min(255, (colour >> 16 & 0xFF) * light / 128) << 16 | Math.min(255, (colour >> 8 & 0xFF) * light / 128) << 8 | Math.min(255, (colour & 0xFF) * light / 128);
	}

	private static int mix(int below, int above, int much) {
		int out = 0xFF;
		for (int shift = 16; shift >= 0; shift -= 8) {
			out = out << 8 | ((below >> shift & 0xFF) * (255 - much) + (above >> shift & 0xFF) * much) / 255;
		}
		return out;
	}
}
