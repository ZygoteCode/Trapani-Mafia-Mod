package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.live.funivia.Linea;

/**
 * A pylon of the cableway of Erice (Linea), where OpenStreetMap has it: a tube of galvanised steel on a plinth of concrete sunk in the slope, as high as the rope
 * wants it. The arm with the rollers on top is drawn by the clients with the rope (FuniviaRenderer): it moves nothing, but it is not made of blocks.
 */
final class Pilone extends Monument {
	private static final String PLINTH = "trapani_mafia:cemento_vista", SHAFT = "trapani_mafia:pilone_zincato[axis=y]";
	/** From the rope down to the top of the shaft: the head of the pylon is there. */
	private static final double HEAD = 2.9;

	private final Linea.Pilone pylon;
	private final int x, z, low, high;

	Pilone(Linea.Pilone pylon) {
		super(square((int) Math.floor(pylon.x()), (int) Math.floor(pylon.z()), 1));
		this.pylon = pylon;
		x = (int) Math.floor(pylon.x());
		z = (int) Math.floor(pylon.z());
		int least = Integer.MAX_VALUE, most = Integer.MIN_VALUE;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				least = Math.min(least, terrain(x + dx, z + dz));
				most = Math.max(most, terrain(x + dx, z + dz));
			}
		}
		low = least;
		high = most;
	}

	@Override
	public String name() {
		return "pilone_" + pylon.number();
	}

	@Override
	public String title() {
		return "Pilone " + pylon.number() + " della funivia";
	}

	@Override
	public boolean minor() {
		return pylon.number() != 7;
	}

	@Override
	public boolean onCrag() {
		return true;
	}

	/** The lowest ground under the plinth: the shaft is measured from there. */
	@Override
	protected int base() {
		return low;
	}

	@Override
	public int[] entrance() {
		return new int[] {x + 3, z};
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	public boolean covers(int cx, int cz) {
		return Math.max(Math.abs(cx - x), Math.abs(cz - z)) <= 1;
	}

	/** How high the top of the shaft is over the ground block the plan is measured from. */
	int top() {
		return (int) Math.floor(pylon.rope() - HEAD) - low;
	}

	@Override
	protected void column(int cx, int cz, Column c) {
		if (!covers(cx, cz)) {
			return;
		}
		// the plinth, a block over the highest ground round it, down into the rock
		c.fill(-3, high - low + 1, PLINTH);
		if (cx == x && cz == z) {
			c.fill(high - low + 2, top(), SHAFT);
		}
	}
}
