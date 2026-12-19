package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

/**
 * The gates in the ancient walls of Erice (TF-23): Porta Trapani, a pointed arch at the end of a street between two high
 * walls, as whoever comes up from the city still goes in; Porta Carmine, a round one, with the headless figure of a saint
 * in the niche the wall rises to hold; Porta Spada, to the north, its crest broken; what is left of the eastern gate over
 * the path to Castellammare. The street goes on under them: a gate has no ground of its own, only walls.
 */
final class PortaErice extends Monument {
	private static final long TRAPANI = 3158464000L, CARMINE = 1661217378L, CASTELLAMMARE = 10184421508L;
	/** Porta Spada has no point in OSM: it stands where this street goes out of the walls. */
	private static final long SPADA_STREET = 721674600L;
	private static final int THICK = 3;

	private enum Kind {
		TRAPANI(2, 6, 4, 8, true), CARMINE(2, 7, 3, 6, false), SPADA(2, 6, 3, 7, true), CASTELLAMMARE(1, 4, 3, 5, true);

		/** Half the arch and half the wall, in blocks; where the arch starts to close; how high the wall is. */
		final int half, wide, spring, high;
		final boolean pointed;

		Kind(int half, int wide, int spring, int high, boolean pointed) {
			this.half = half;
			this.wide = wide;
			this.spring = spring;
			this.high = high;
			this.pointed = pointed;
		}
	}

	private final Kind kind;
	private final int x0, z0;
	/** Whether the street goes north and south under it instead of east and west. */
	private final boolean turned;

	private PortaErice(Kind kind, int x, int z) {
		super(square(x, z, 9));
		this.kind = kind;
		this.x0 = x;
		this.z0 = z;
		this.turned = kind == Kind.CASTELLAMMARE;
	}

	static PortaErice of(Poi p) {
		long ref = p.osmRef();
		Kind kind = ref == TRAPANI ? Kind.TRAPANI : ref == CARMINE ? Kind.CARMINE : ref == CASTELLAMMARE ? Kind.CASTELLAMMARE : null;
		return kind == null ? null : new PortaErice(kind, p.blockX(), p.blockZ());
	}

	static PortaErice of(Road r) {
		return r.osmRef() == SPADA_STREET ? new PortaErice(Kind.SPADA, Math.floorDiv(r.line().x(0), 10), Math.floorDiv(r.line().z(0), 10)) : null;
	}

	@Override
	public String name() {
		return "porta" + kind.name().toLowerCase(java.util.Locale.ROOT);
	}

	@Override
	public String title() {
		return kind == Kind.SPADA ? "Porta Spada" : null;
	}

	@Override
	public int[] entrance() {
		return new int[] {x0, z0};
	}

	@Override
	public int margin() {
		return 1;
	}

	@Override
	public boolean covers(int x, int z) {
		return false;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = turned ? z - z0 : x - x0, s = turned ? x - x0 : z - z0, a = Math.abs(s);
		if (kind == Kind.TRAPANI && a >= kind.wide - 1 && a <= kind.wide && t >= -9 && t < -1) {
			// the two walls the street comes up between
			c.own();
			stones(x, z, kind.high - (t < -6 ? 1 : 0) + (a == kind.wide ? 0 : hash(x, z, 3) % 2 - 1), c);
			return;
		}
		if (Math.abs(t) > THICK / 2 || a > kind.wide) {
			return;
		}
		int high = kind.high;
		if (kind == Kind.CARMINE) {
			high += a <= 2 ? 4 - (a == 2 ? 1 : 0) : a <= 4 ? 1 : 0; // the wall goes up in steps to hold the niche
		} else if (kind != Kind.TRAPANI) {
			high -= a > kind.half ? crest(s) : 0;
		}
		c.own();
		stones(x, z, high, c);
		if (a <= kind.half) {
			c.set(0, RIQUADRI);
			for (int y = 1; y <= kind.spring + 3; y++) {
				int over = y - kind.spring; // rows over the spring of the arch
				boolean open = over <= 0 || (kind.pointed ? a <= kind.half - over + (kind.half > 1 && over == 1 ? 1 : 0) : over == 1 || over == 2 && a < kind.half);
				if (open) {
					c.set(y, AIR);
				} else {
					c.set(y, CONCI);
					break;
				}
			}
		} else if (a == kind.half + 1) {
			c.fill(1, kind.spring, CONCI); // the jambs
		}
		if (kind == Kind.CARMINE && t == -1 && a <= 1) {
			int niche = kind.spring + 4;
			if (a == 0) {
				statue(c, niche, "west");
				c.set(niche + 2, stairs(CONCI, "east", true));
			} else {
				c.fill(niche, niche + 2, CONCI);
			}
		}
	}

	private int crest(int s) {
		return hash(x0 + s / 2, z0, 11) % 3;
	}

	/** The stones of the gate: great blocks at the foot, squared ones, rubble with grass in its joints on top. */
	private void stones(int x, int z, int high, Column c) {
		for (int y = -3; y <= high; y++) {
			int h = hash(x, z, y) % 5;
			c.set(y, y <= 2 ? h == 0 ? CONCI : MASSI : y <= 5 ? h <= 2 ? CONCI : ERICE : h == 0 ? CONCI : ERICE);
		}
	}
}
