package it.trapanimafia.silvestro.client;

import it.trapanimafia.silvestro.Forma;
import it.trapanimafia.silvestro.client.Volanti.Scintilla;

import java.util.SplittableRandom;

/** The flowers that open in the sky (phase 31 [CB-41]): eight shapes, of whatever colour and width; {@code small} draws them as something further away looks. */
final class Fiori {
	private Fiori() {
	}

	/** One of its sparks: which way, how fast. */
	private static Scintilla parte(double x, double y, double z, double dx, double dy, double dz, int rgb, double small) {
		return Volanti.scintilla(x, y, z, dx * small, dy * small, dz * small, rgb);
	}

	static void apre(Forma shape, double x, double y, double z, double wide, int first, int second, long seed, double small) {
		SplittableRandom r = new SplittableRandom(seed);
		double share = Volanti.parte() * (Fuochi.poche() ? 0.35 : 1), v = wide / 10, fitto = Math.min(15, wide); // a large one has as many sparks as a middling one, wider apart
		float size = (float) ((0.9 + wide * 0.09) * small);
		if (Fuochi.lampo()) {
			Volanti.bagliore(x, y, z, first, (float) (wide * 1.5 * small), 5, 0.4f);
		}
		Volanti.bagliore(x, y, z, 0xFFFFFF, (float) (wide * 0.35 * small), 4, 0.6f);
		switch (shape) {
			case SFERA -> sfera(r, (int) ((14 + fitto * 14) * share), x, y, z, v, first, second, size, small, 34, false);
			case DOPPIA -> {
				sfera(r, (int) ((12 + fitto * 12) * share), x, y, z, v, first, first, size, small, 36, false);
				sfera(r, (int) ((8 + fitto * 6) * share), x, y, z, v * 0.5, second, second, size, small, 40, true);
			}
			case CRISANTEMO -> {
				int many = (int) ((8 + fitto * 7) * share);
				for (int k = 0; k < many; k++) {
					double[] d = verso(r, k, many);
					Scintilla s = parte(x, y, z, d[0] * v, d[1] * v, d[2] * v, first, small);
					if (s != null) {
						s.vita(38 + r.nextInt(10), (float) (0.12 * small), 0.915f).sfuma(second).grande(size).scia();
					}
				}
			}
			case CREPITA -> {
				int many = (int) ((14 + fitto * 11) * share);
				for (int k = 0; k < many; k++) {
					double[] d = verso(r, k, many);
					double u = v * (0.8 + r.nextDouble() * 0.25);
					Scintilla s = parte(x, y, z, d[0] * u, d[1] * u, d[2] * u, first, small);
					if (s != null) {
						s.vita(30 + r.nextInt(16), (float) (0.14 * small), 0.91f).sfuma(0xFFFFFF).grande(size).occhio();
					}
				}
			}
			case ANELLO -> {
				double a = r.nextDouble() * Math.PI, b = (r.nextDouble() - 0.5) * 1.4;
				int many = (int) ((14 + fitto * 6) * share);
				for (int k = 0; k < many; k++) {
					double t = k * Math.PI * 2 / Math.max(1, many), px = Math.cos(t), py = Math.sin(t) * Math.sin(b), pz = Math.sin(t) * Math.cos(b);
					Scintilla s = parte(x, y, z, (px * Math.cos(a) - pz * Math.sin(a)) * v, py * v, (px * Math.sin(a) + pz * Math.cos(a)) * v, first, small);
					if (s != null) {
						s.vita(34 + r.nextInt(6), (float) (0.1 * small), 0.91f).grande(size * 1.1f);
					}
				}
				sfera(r, (int) (many * 0.6), x, y, z, v * 0.35, second, second, size, small, 28, false);
			}
			case SALICE -> { // long gold threads that come down slowly
				int many = (int) ((10 + fitto * 7) * share);
				for (int k = 0; k < many; k++) {
					double[] d = verso(r, k, many);
					Scintilla s = parte(x, y, z, d[0] * v * 0.95, d[1] * v * 0.8 + 0.05, d[2] * v * 0.95, 0xFFD98A, small);
					if (s != null) {
						s.vita(62 + r.nextInt(22), (float) (0.34 * small), 0.94f).sfuma(0xB5702A).grande(size * 0.9f).scia();
					}
				}
			}
			case PALMA -> {
				int arms = 9 + r.nextInt(4);
				for (int k = 0; k < arms; k++) {
					double t = (k + r.nextDouble() * 0.4) * Math.PI * 2 / arms, lift = 0.35 + r.nextDouble() * 0.5;
					for (int n = 0; n < Math.max(1, (int) (5 * share)); n++) {
						double u = v * (1.15 - 0.1 * n);
						Scintilla s = parte(x, y, z, Math.cos(t) * u, lift * u, Math.sin(t) * u, n == 0 ? 0xFFFFFF : first, small);
						if (s != null) {
							s.vita(46 + r.nextInt(10), (float) (0.3 * small), 0.93f).sfuma(second).grande(size * (n == 0 ? 1.3f : 0.9f)).scia();
						}
					}
				}
			}
			case PIOGGIA -> {
				int many = (int) ((16 + fitto * 12) * share);
				for (int k = 0; k < many; k++) {
					double a = r.nextDouble() * Math.PI * 2, u = v * Math.sqrt(r.nextDouble());
					Scintilla s = parte(x, y, z, Math.cos(a) * u, (r.nextDouble() - 0.2) * v * 0.6, Math.sin(a) * u, r.nextInt(3) == 0 ? second : first, small);
					if (s != null) {
						s.vita(50 + r.nextInt(30), (float) (0.28 * small), 0.95f).grande(size * 0.8f).occhio();
					}
				}
			}
		}
	}

	/** One of many ways spread evenly over a ball. */
	private static double[] verso(SplittableRandom r, int k, int many) {
		double h = 1 - 2 * (k + 0.5) / Math.max(1, many), a = k * 2.399963 + r.nextDouble() * 0.2, w = Math.sqrt(Math.max(0, 1 - h * h));
		return new double[] {Math.cos(a) * w, h, Math.sin(a) * w};
	}

	private static void sfera(SplittableRandom r, int many, double x, double y, double z, double v, int first, int second, float size, double small, int life, boolean wink) {
		for (int k = 0; k < many; k++) {
			double[] d = verso(r, k, many);
			double u = v * (0.9 + r.nextDouble() * 0.14);
			Scintilla s = parte(x, y, z, d[0] * u, d[1] * u, d[2] * u, first, small);
			if (s != null) {
				s.vita(life + r.nextInt(12), (float) (0.13 * small), 0.91f).sfuma(second).grande(size);
				if (wink) {
					s.occhio();
				}
			}
		}
	}
}
