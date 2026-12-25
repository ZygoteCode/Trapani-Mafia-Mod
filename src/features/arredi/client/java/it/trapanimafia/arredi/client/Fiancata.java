package it.trapanimafia.arredi.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The side of the gozzo, as tools/mezzi_acqua.py draws it (gozzo_): where a letter of its name lies on the planks and which way it looks. In the bone of the hull, in pixels: the bow towards -z, y down. Pure.
 */
final class Fiancata {
	/** Half its length, half its breadth, the height of its side, how much the bow and the stern rise over it, the height of the keel in the drawing; and where the bone is. */
	private static final double LUNGA = 41, LARGA = 14, ALTA = 14.4, PRUA = 19.4, POPPA = 16.6, CHIGLIA = 20, OSSO = 19;
	/** How far from the planks the paint is. */
	private static final double FUORI = 0.35;
	/** How high up the side the name is, from the keel to the rail; from where to where along the boat it may go. */
	static final double RIGA = 0.7, DA = -25.5, A = 6;

	private Fiancata() {
	}

	private static double e(double z) {
		return Math.min(1, Math.abs(z) / LUNGA);
	}

	private static double keel(double z) {
		return CHIGLIA + ALTA * 0.24 * Math.pow(e(z), 5);
	}

	private static double rail(double z) {
		return CHIGLIA + ALTA + ((z < 0 ? PRUA : POPPA) - ALTA) * 0.72 * Math.pow(e(z), 3);
	}

	/** A point of the planks: along the boat, up the side (0 the keel, 1 the rail), on the side of +x or of -x. */
	static Vector3f punto(double z, double up, int hand) {
		double y = keel(z) + (rail(z) - keel(z)) * up;
		double x = LARGA * (1 - Math.pow(e(z), 3.4)) * Math.pow(Math.max(0, up), 0.42);
		return new Vector3f((float) (hand * x), (float) (OSSO - y), (float) z);
	}

	/**
	 * Where the letters stand at a place of the side: x runs as one reads from outside, y down the planks, z out of them towards who reads.
	 *
	 * @param size how many pixels of the boat a pixel of the letter is
	 */
	static Matrix4f lettera(double z, int hand, float size) {
		Vector3f here = punto(z, RIGA, hand);
		// seen from outside, on the side of +x the bow is on the left, on the other on the right
		Vector3f right = punto(z + hand * 0.5, RIGA, hand).sub(punto(z - hand * 0.5, RIGA, hand)).normalize();
		Vector3f down = punto(z, RIGA - 0.05, hand).sub(punto(z, RIGA + 0.05, hand));
		down.sub(new Vector3f(right).mul(down.dot(right))).normalize();
		Vector3f out = new Vector3f(down).cross(right); // right x down looks into the hull
		here.add((float) (out.x * FUORI), (float) (out.y * FUORI), (float) (out.z * FUORI));
		return new Matrix4f(right.x * size, right.y * size, right.z * size, 0, down.x * size, down.y * size, down.z * size, 0, out.x * size, out.y * size, out.z * size, 0, here.x, here.y, here.z, 1);
	}
}
