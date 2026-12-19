package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.util.Map;

/**
 * The small memorials and fountains OSM has a point for and that have no plan of their own: the busts among the trees of
 * the Giardino del Balio, the figures on a pedestal of the squares (the Madonna degli Abissi on the
 * walls over the sea, the saints of their piazzette: the same plain draped figure for all, never a portrait), the monuments
 * to the fallen, a bare stone where nobody says what it remembers, round basins with their jets.
 */
final class Memoria extends Monument {
	private enum Kind {
		BUST(1), FIGURE(2), STONE(1), FALLEN(3), GREAT_FALLEN(4), BASIN(4), VENUS(4);

		/** How far from its middle it reaches, in blocks. */
		final int half;

		Kind(int half) {
			this.half = half;
		}
	}

	private static final long SANT_ALBERTO = 1424157288L, PADRE_PIO = 11637824235L, ABISSI = 7884137485L;
	private static final Map<Long, Kind> KNOWN = Map.ofEntries(Map.entry(SANT_ALBERTO, Kind.FIGURE), Map.entry(PADRE_PIO, Kind.FIGURE),
			Map.entry(ABISSI, Kind.FIGURE), Map.entry(5409516225L, Kind.GREAT_FALLEN), Map.entry(10951506293L, Kind.FALLEN), Map.entry(10944433753L, Kind.VENUS));
	/** Pieces of contemporary art of a summer: they were never there to stay. */
	private static final java.util.Set<Long> PASSING = java.util.Set.of(10951502035L, 13716174259L);
	/** The garden of the Balio, where every memorial is a bust. */
	private static final int GARDEN_X0 = 6680, GARDEN_X1 = 6872, GARDEN_Z0 = -1965, GARDEN_Z1 = -1770;

	private final Kind kind;
	private final int cx, cz;
	private final long ref;
	private final String facing;

	private Memoria(Kind kind, Poi p, String facing) {
		super(square(p.blockX(), p.blockZ(), kind.half));
		this.kind = kind;
		this.cx = p.blockX();
		this.cz = p.blockZ();
		this.ref = p.osmRef();
		this.facing = facing;
	}

	/** The plan of a memorial or of a fountain, or null when the point is neither or has one of its own already. */
	static Memoria of(CityData data, Poi p) {
		if (p.kind() != PoiKind.MEMORIAL && p.kind() != PoiKind.MONUMENT && p.kind() != PoiKind.FOUNTAIN || PASSING.contains(p.osmRef())) {
			return null;
		}
		boolean garden = p.blockX() > GARDEN_X0 && p.blockX() < GARDEN_X1 && p.blockZ() > GARDEN_Z0 && p.blockZ() < GARDEN_Z1;
		Kind kind = KNOWN.getOrDefault(p.osmRef(), p.kind() == PoiKind.FOUNTAIN ? Kind.BASIN : garden ? Kind.BUST : Kind.STONE);
		double px = p.blockX() + 0.5, pz = p.blockZ() + 0.5, best = Double.MAX_VALUE, dx = 0, dz = 1;
		for (Road r : data.roads()) {
			if (r.line().minX / 10.0 - 40 > px || r.line().maxX / 10.0 + 40 < px || r.line().minZ / 10.0 - 40 > pz || r.line().maxZ / 10.0 + 40 < pz) {
				continue;
			}
			for (int s = 1; s < r.line().size(); s++) {
				double ax = r.line().x(s - 1) / 10.0, az = r.line().z(s - 1) / 10.0, ex = r.line().x(s) / 10.0 - ax, ez = r.line().z(s) / 10.0 - az, len2 = ex * ex + ez * ez;
				double t = len2 < 1e-9 ? 0 : Math.clamp(((px - ax) * ex + (pz - az) * ez) / len2, 0.0, 1.0), qx = ax + t * ex - px, qz = az + t * ez - pz, d = Math.hypot(qx, qz);
				if (d < best) {
					best = d;
					dx = qx;
					dz = qz;
				}
			}
			if (r.kind().carriesCars() && r.line().distance(px * 10, pz * 10) / 10 < r.widthDm() / 20.0 + kind.half) {
				return null; // it would stand in the way of the cars
			}
		}
		return new Memoria(kind, p, Frame.facing(dx, dz)); // turned to whoever comes by
	}

	@Override
	public String name() {
		return "memoria" + ref % 100000;
	}

	@Override
	public boolean minor() {
		return true;
	}

	@Override
	public int[] entrance() {
		int[] d = Frame.step(facing);
		return new int[] {cx + d[0] * (kind.half + 1), cz + d[1] * (kind.half + 1)};
	}

	@Override
	public int margin() {
		return 0;
	}

	@Override
	public boolean covers(int x, int z) {
		return switch (kind) {
			case BUST, STONE -> x == cx && z == cz;
			case BASIN, VENUS -> Math.hypot(x - cx, z - cz) <= kind.half - 0.6;
			default -> inside(x, z);
		};
	}

	@Override
	protected void column(int x, int z, Column c) {
		if (!covers(x, z)) {
			return;
		}
		int dx = x - cx, dz = z - cz, a = Math.max(Math.abs(dx), Math.abs(dz));
		boolean middle = a == 0;
		c.own().set(0, LISCIA);
		switch (kind) {
			case BUST -> c.set(0, CONCI).set(1, "trapani_mafia:busto_pietra[facing=" + facing + ",part=0]").set(2, "trapani_mafia:busto_pietra[facing=" + facing + ",part=1]");
			case STONE -> c.set(1, PIETRA).set(2, PIETRA).set(3, cap());
			case FIGURE -> {
				if (a == 2) {
					c.set(0, LASTRE);
				} else if (a == 1) {
					c.set(1, cap());
				} else {
					c.set(1, LISCIA).fill(2, 3, PIETRA).set(4, LISCIA);
					statue(c, 5, facing);
				}
			}
			case FALLEN -> {
				if (a == 3) {
					c.set(0, RIQUADRI);
				} else if (a == 2) {
					c.set(1, slab(CONCI, false));
				} else if (a == 1) {
					c.set(1, CONCI);
				} else {
					c.set(1, CONCI).fill(2, 6, PIETRA).set(7, cap());
				}
			}
			case GREAT_FALLEN -> {
				if (a == 4) {
					c.set(0, LASTRE);
				} else if (a >= 2) {
					c.set(1, a == 3 ? cap() : LISCIA);
					if (a == 3 && Math.abs(dx) == 3 && Math.abs(dz) == 3) {
						c.set(1, LISCIA).set(2, urn(facing));
					}
				} else {
					c.fill(1, 6, PIETRA).set(2, LISCIA).set(6, LISCIA);
					if (middle) {
						statue(c, 7, facing);
					}
				}
			}
			case BASIN, VENUS -> {
				double r = Math.hypot(dx, dz);
				String stone = kind == Kind.VENUS ? CONCI : LISCIA;
				c.set(-2, stone).set(-1, stone);
				if (r > kind.half - 1.7) {
					c.set(0, stone).set(1, slab(stone, false)); // the rim, where people sit
				} else if (!middle) {
					c.set(0, "minecraft:water");
				} else if (kind == Kind.VENUS) {
					c.fill(0, 1, stone);
					statue(c, 2, facing); // Venus with her bee
				} else {
					c.fill(0, 1, stone).set(2, "minecraft:water"); // the jet that falls back into the basin
				}
			}
		}
	}
}
