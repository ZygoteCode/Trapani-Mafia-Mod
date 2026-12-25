package it.trapanimafia.phone.client;

import it.trapanimafia.phone.Schermo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.Random;

/** The cracks on the glass of the telephone (phase 22 [CO-36]): they start from where it hit the ground, always the same for the same fall. Drawn over everything, and they stop no click. */
final class Crepe {
	private Crepe() {
	}

	static void disegna(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1) {
		var me = Minecraft.getInstance().player;
		int seed = me == null ? 0 : me.getAttachedOrElse(Schermo.CREPE, 0);
		if (seed <= 0) {
			return;
		}
		Random rng = new Random(seed * 7_919L);
		boolean right = rng.nextBoolean(), low = rng.nextInt(3) != 0;
		double cx = right ? x1 - 6 : x0 + 6, cy = low ? y1 - 14 : y0 + 10;
		g.enableScissor(x0, y0, x1, y1);
		int rays = 6 + rng.nextInt(3);
		for (int k = 0; k < rays; k++) {
			double a = Math.toRadians((right ? 180 : 0) + (low ? -1 : 1) * (right ? -1 : 1) * (6 + 80.0 * k / (rays - 1)));
			raggio(g, rng, cx, cy, a, 40 + rng.nextInt(90), 2);
		}
		g.disableScissor();
	}

	/** One crack that bends now and then, and at every bend may split. */
	private static void raggio(GuiGraphicsExtractor g, Random rng, double x, double y, double angle, int left, int splits) {
		while (left > 0) {
			int step = 6 + rng.nextInt(12);
			for (int k = 0; k < step && left > 0; k++, left--) {
				x += Math.cos(angle);
				y += Math.sin(angle);
				g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, 0xD8F4F8FA);
				g.fill((int) x + 1, (int) y + 1, (int) x + 2, (int) y + 2, 0x60101418);
			}
			angle += (rng.nextDouble() - 0.5) * 0.7;
			if (splits > 0 && rng.nextInt(3) == 0) {
				raggio(g, rng, x, y, angle + (rng.nextBoolean() ? 0.7 : -0.7), left / 2, splits - 1);
			}
		}
	}
}
