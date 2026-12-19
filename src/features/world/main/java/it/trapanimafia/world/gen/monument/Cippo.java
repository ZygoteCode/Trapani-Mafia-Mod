package it.trapanimafia.world.gen.monument;

/** A pillar of dressed stone on a quay with the name of the quay (TF-21). */
final class Cippo extends Monument {
	private final int cx, cz;
	private final String facing, title;

	Cippo(int x, int z, String facing, String title) {
		super(square(x, z, 0));
		this.cx = x;
		this.cz = z;
		this.facing = facing;
		this.title = title;
	}

	@Override
	public String name() {
		return "cippo" + title.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z]", "");
	}

	@Override
	public String title() {
		return title;
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public int[] entrance() {
		int[] d = Frame.step(facing);
		return new int[] {cx + d[0], cz + d[1]};
	}

	@Override
	public Plaque plaque() {
		int[] e = entrance();
		return new Plaque(e[0], 2, e[1], facing);
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (x == cx && z == cz) {
			c.own().set(0, LASTRE).fill(1, 2, PIETRA).set(3, cap());
		}
	}
}
