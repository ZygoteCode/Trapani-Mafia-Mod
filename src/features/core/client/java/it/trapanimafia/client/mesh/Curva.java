package it.trapanimafia.client.mesh;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.Keyframe;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The curve our clips go along from one key to the next (phase 15 [NC3-226]). The one of the game (Catmull-Rom) goes beyond a pose before it comes back to it: an elbow that has to stop at the table went into
 * it. This one is smooth too, but never goes past the two poses it is between, and is still where the movement turns back. A clip whose last pose is its first goes round without a jerk.
 */
public final class Curva {
	public static final AnimationChannel.Interpolation DOLCE = Curva::fra;

	private Curva() {
	}

	private static Vector3f fra(Vector3f out, float t, Keyframe[] keys, int from, int to, float scale) {
		if (from == to) {
			return keys[from].postTarget().mul(scale, out);
		}
		int last = keys.length - 1;
		boolean round = keys[0].postTarget().equals(keys[last].postTarget(), 1e-6f);
		float length = keys[last].timestamp() - keys[0].timestamp();
		int before = from > 0 ? from - 1 : round ? last - 1 : from, after = to < last ? to + 1 : round ? 1 : to;
		float t1 = keys[from].timestamp(), t2 = keys[to].timestamp();
		float h0 = t1 - keys[before].timestamp() + (from == 0 && round ? length : 0), h1 = Math.max(1e-6f, t2 - t1), h2 = keys[after].timestamp() - t2 + (to == last && round ? length : 0);
		Vector3fc p0 = keys[before].postTarget(), p1 = keys[from].postTarget(), p2 = keys[to].postTarget(), p3 = keys[after].postTarget();
		float[] v = new float[3];
		for (int k = 0; k < 3; k++) {
			float d0 = h0 > 1e-6f ? (p1.get(k) - p0.get(k)) / h0 : 0, d1 = (p2.get(k) - p1.get(k)) / h1, d2 = h2 > 1e-6f ? (p3.get(k) - p2.get(k)) / h2 : 0;
			float m1 = pendenza(d0, d1, h0, h1) * h1, m2 = pendenza(d1, d2, h1, h2) * h1, t2_ = t * t, t3 = t2_ * t;
			v[k] = (2 * t3 - 3 * t2_ + 1) * p1.get(k) + (t3 - 2 * t2_ + t) * m1 + (3 * t2_ - 2 * t3) * p2.get(k) + (t3 - t2_) * m2;
		}
		return out.set(v[0] * scale, v[1] * scale, v[2] * scale);
	}

	/** How fast it goes through a key: not at all where it turns back, and never so fast as to go past the next one (Fritsch and Butland). */
	private static float pendenza(float a, float b, float ha, float hb) {
		if (a * b <= 0) {
			return 0;
		}
		float u = 2 * hb + ha, w = hb + 2 * ha;
		return (u + w) / (u / a + w / b);
	}
}
