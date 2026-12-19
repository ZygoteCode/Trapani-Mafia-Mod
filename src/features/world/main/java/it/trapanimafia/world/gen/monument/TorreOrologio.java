package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The Torre dell'Orologio over the Porta Oscura, beside Palazzo Senatorio: a plain plastered tower, four and a half
 * metres wide on the Corso, with the open archway of Via Arco dell'Orologio under it. High on the front the two dials of
 * carved stone of 1596 (Giuseppe Mennella), the sun's hours above and the moon's age below; small windows up one side, an
 * inscription, and on the terrace the bell in its iron frame.
 */
final class TorreOrologio extends Monument {
	private static final int TOP = 21, SUN = 18, MOON = 14, ARCH = 4; // 22 metres to the terrace (laser)

	private final Frame f;
	private final Front front;
	private final double mid;
	private final int[] bell;

	TorreOrologio(List<Building> buildings, int index) {
		super(buildings, index);
		double x0 = shape.minX / 10.0, z0 = shape.minZ / 10.0, z1 = shape.maxZ / 10.0;
		f = frame(x0, z0, x0 - 1, z1 - 1.5, 7.7);
		mid = f.width() / 2;
		front = new Front(this, f, 1, 0).flatten(0, 9); // five rows, the archway in the middle
		bell = f.column(mid, f.depth() / 2);
	}

	@Override
	public int[] entrance() {
		return front.column(0, 0);
	}

	@Override
	public int margin() {
		return 2;
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 2, 3);
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (inside(x, z) || t == 0) {
			tower(x, z, t, s, a, c);
		}
		round(front, x, z, 0, SUN, 1, "trapani_mafia:quadrante_sole", CREMA, c);
		round(front, x, z, 0, MOON, 1, "trapani_mafia:quadrante_luna", CREMA, c);
	}

	private void tower(int x, int z, int t, double s, double a, Column c) {
		c.own();
		boolean wall = edge(x, z) || t == 0, passage = t == 0 ? a <= 1 : Math.abs(f.u(x, z) - mid) <= 1.6;
		c.set(0, LASTRE).clear(1, TOP + 1);
		if (wall) {
			c.fill(1, TOP - 1, CREMA).set(ARCH + 3, LISCIA).set(TOP, LISCIA).set(TOP + 1, CREMA);
		} else {
			c.set(ARCH + 2, SOLAIO).set(10, SOLAIO).set(14, SOLAIO).set(18, SOLAIO).set(TOP, "minecraft:smooth_stone");
			if (!passage) {
				c.fill(1, ARCH + 1, PIETRA); // the sides of the archway
			}
		}
		// the Porta Oscura: the way through, three blocks wide, its round vault lower at the sides
		if (passage) {
			c.clear(1, ARCH).set(ARCH + 1, PIETRA);
			double side = t == 0 ? s : f.u(x, z) - mid;
			if (Math.abs(side) > 0.8) {
				c.set(ARCH, stairs("minecraft:smooth_sandstone", side > 0 ? front.right : front.left, true));
			} else if (Math.floorMod(Math.round(f.v(x, z)), 3L) == 1) {
				c.set(ARCH, LANTERNA);
			}
		}
		if (t == 0 && s == -2) {
			c.set(8, VETRO).set(12, VETRO).set(16, VETRO).set(20, VETRO); // the little windows of the stair
		} else if (t == 0 && a == 0) {
			c.fill(8, 9, BIANCO).set(11, VETRO); // the inscription and the round eye over it
		}
		// the bell of the hours on the terrace, hung from its iron frame
		if (z == bell[1] && Math.abs(x - bell[0]) <= 1) {
			if (x == bell[0]) {
				c.set(TOP + 3, "minecraft:bell[attachment=ceiling,facing=" + front.out + "]");
			} else {
				c.fill(TOP + 1, TOP + 3, SBARRE);
			}
			c.set(TOP + 4, "minecraft:iron_block");
		}
	}
}
