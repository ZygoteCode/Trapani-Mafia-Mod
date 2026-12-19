package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The ferry terminal on the quay of Via Ammiraglio Staiti, from its photograph: one long low room all glass between thin dark posts,
 * under a flat white roof that stands out over whoever waits; inside the counters, the benches, the light from the ceiling.
 */
final class Terminal extends Monument {
	static final long OSM = 1521338696L;
	private static final int ROOF = 4;
	private static final String POST = "minecraft:polished_blackstone", WHITE = "trapani_mafia:intonaco_bianco", OVER = "minecraft:smooth_quartz_slab[type=top]";
	/** One bay of glass every so many blocks, and the way in of every third bay. */
	private static final int BAY = 5;

	Terminal(List<Building> buildings, int index) {
		super(buildings, index);
	}

	@Override
	public int[] entrance() {
		return new int[] {-168, 453};
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!inside(x, z)) {
			if (distance(x, z) <= 2.6) {
				c.set(ROOF, OVER);
			}
			return;
		}
		c.own().set(0, "trapani_mafia:lastre_grigie").set(ROOF, WHITE).set(ROOF + 1, "minecraft:smooth_quartz_slab[type=bottom]");
		if (edge(x, z)) {
			boolean along = inside(x - 1, z) && inside(x + 1, z), across = inside(x, z - 1) && inside(x, z + 1);
			int bay = Math.floorMod(along ? x + 210 : z, along ? BAY : 4);
			if (!along && !across || bay == 0) {
				c.fill(1, ROOF - 1, POST);
			} else if (along && Math.floorMod(Math.floorDiv(x + 210, BAY), 3) == 2 && (bay == 2 || bay == 3)) {
				c.clear(1, 2).set(3, VETRO); // the way in, open all day
			} else {
				c.set(1, "minecraft:smooth_quartz").fill(2, ROOF - 1, VETRO);
			}
			return;
		}
		if (x == -173 && z == 453) {
			// the ticket machine of the hydrofoils, against the wall by the door
			c.set(1, "trapani_mafia:biglietteria_automatica[facing=south,part=0]").set(2, "trapani_mafia:biglietteria_automatica[facing=south,part=1]");
			return;
		}
		int mid = (int) Math.round(453.2 + (x + 210) * 0.1);
		if (z == mid) {
			int k = Math.floorMod(x + 210, 8);
			if (k >= 1 && k <= 5) {
				c.set(1, stairs("minecraft:spruce", "north", false)); // the benches, towards the ships
			}
			if (k == 7) {
				c.set(ROOF, "minecraft:sea_lantern");
			}
		} else if (z == mid - 3 && Math.floorMod(x + 210, 20) < 5) {
			c.set(1, "minecraft:quartz_pillar[axis=y]").set(2, "minecraft:glass_pane[east=true,west=true]"); // the counters of the ferries
		}
	}
}
