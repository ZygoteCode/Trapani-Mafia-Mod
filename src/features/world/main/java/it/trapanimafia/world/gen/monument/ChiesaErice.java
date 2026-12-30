package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.city.CityFeatures.Building;

import java.util.List;

/**
 * The smaller churches of Erice, each a plain hall of rubble under a roof of tiles behind a front with one thing to
 * remember: San Giuliano, pink between its corners of squared stone, with an arched window in a frame over the portal, the
 * bell tower under its pink onion and the dome behind; San Cataldo, a bare wall with a great round door and a small window
 * high up; San Martino, from its photograph (phase 33): a pink wall between corners of grey stone, under a great cornice a narrower
 * storey with three small grated windows, the clock on the top of it, and in the middle of the wall the baroque portal.
 */
final class ChiesaErice extends Church {
	static final long SAN_GIULIANO = 240297978L, SAN_CATALDO = 360695531L, SAN_MARTINO = 182261041L;

	/**
	 * What tells one from the other.
	 *
	 * @param plaster  the front over its foot of rubble
	 * @param foot     how high the rubble goes
	 * @param quoins   rows of squared stone at each end of the front
	 * @param shoulder the height of the front at its corners
	 * @param slope    of its gable, 0 for a flat top
	 * @param portal   half the width of the door
	 * @param high     the height of the door
	 * @param baroque  a portal with columns and a curved pediment, an arched window in its own frame over it
	 * @param tower    {x, z} of the middle of the bell tower, or null
	 * @param dome     {x, z} of the middle of the dome, or null
	 */
	private record Kind(String plaster, int foot, int quoins, int shoulder, double slope, int portal, int high, boolean baroque, int[] tower, int[] dome) {
	}

	/** San Martino: its cornice, the top of the storey over it, half the width of that. */
	private static final int CORNICE = 10, ATTICO = 14, STRETTO = 4;

	private final Kind kind;
	private final Hall hall;

	private ChiesaErice(List<Building> buildings, int index, Kind kind, double leftX, double leftZ, double rightX, double rightZ, double depth) {
		super(buildings, index);
		this.kind = kind;
		f = frame(leftX, leftZ, rightX, rightZ, depth);
		front = new Front(this, f);
		if (front.rows() % 2 == 0) {
			front = new Front(this, f, -1, 0);
		}
		front.flatten(0, 3);
		mid = f.width() / 2;
		hall = new Hall(0, mid, 8, kind.shoulder - 1, 5, depth - 8, 5, 0, depth - 7, ERICE, Math.max(0.4, kind.slope));
	}

	static ChiesaErice of(List<Building> buildings, int index) {
		long ref = buildings.get(index).osmRef();
		return ref == SAN_GIULIANO ? new ChiesaErice(buildings, index, new Kind(ROSA, 3, 2, 11, 0.5, 1, 5, true, new int[] {6722, -1940}, new int[] {6724, -1953}),
				6697.7, -1954, 6702.4, -1938.7, 34)
				: ref == SAN_CATALDO ? new ChiesaErice(buildings, index, new Kind(CREMA, 1, 1, 12, 0, 1, 5, false, null, null), 6730.2, -2078.4, 6726.7, -2091.7, 32)
				: ref == SAN_MARTINO ? new ChiesaErice(buildings, index, new Kind(ROSA, 1, 2, 11, 0.45, 1, 5, false, new int[] {6514, -1965}, null),
				6508.1, -1996.4, 6491.3, -1991.4, 36)
				: null;
	}

	@Override
	public String name() {
		long ref = building.osmRef();
		return ref == SAN_GIULIANO ? "sangiulianoerice" : ref == SAN_CATALDO ? "sancataldoerice" : "sanmartinoerice";
	}

	@Override
	protected String tiles() {
		return COPPI_VECCHI;
	}

	@Override
	public Plaque plaque() {
		return plaqueOn(front, 4, 2);
	}

	@Override
	public boolean covers(int x, int z) {
		return inside(x, z) || kind.tower != null && Math.max(Math.abs(x - kind.tower[0]), Math.abs(z - kind.tower[1])) <= 2;
	}

	@Override
	protected void column(int x, int z, Column c) {
		int t = front.t(x, z);
		double s = front.s(x, z), a = Math.abs(s);
		if (t == 0 || t == 1) {
			c.own().set(0, CONCI);
			if (martino()) {
				martino(t, s, a, c);
			} else {
				front(x, z, t, s, a, c);
			}
		} else if (t == -1) {
			if (inside(x, z)) {
				c.own().set(0, RIQUADRI);
			}
			if (kind.baroque) {
				relief(s, a, c);
			} else if (martino()) {
				martinoRelief(s, a, c);
			}
		} else if (t != FAR && t < 0 && inside(x, z)) {
			c.own().set(0, RIQUADRI);
		} else if (inside(x, z)) {
			double u = Math.abs(f.u(x, z) - mid), v = f.v(x, z);
			if (u > hall.half() + 0.5 || v > f.depth() + 0.5) {
				annex(x, z, 6, u < hall.half() + 1.6 || v < f.depth() + 1.6 && u <= hall.half() + 0.5, ERICE, c);
				c.set(6, c.get(6) == null || edge(x, z) ? CONCI : COPPI_VECCHI + "[axis=" + (front.alongZ() ? "x" : "z") + "]");
			} else {
				hall(x, z, hall, c);
				if (t == 2) {
					c.fill(8, kind.shoulder - 1, ERICE);
				} else if (u > hall.half() - 0.8 && distance(x, z) >= 1.3) {
					c.fill(1, kind.shoulder - 1, ERICE); // the wall of the hall goes on over the rooms beside it
					if (Math.floorMod((int) Math.floor(v), 10) == 4) {
						c.clear(1, 2);
					}
				}
			}
		}
		if (kind.dome != null) {
			dome(x, z, c);
		}
		if (martino()) {
			round(front, x, z, 0, ATTICO + 2, 1, "trapani_mafia:quadrante_ore", CONCI, c);
		}
		if (kind.tower != null) {
			bells(x - kind.tower[0], z - kind.tower[1], c);
		}
	}

	private void front(int x, int z, int t, double s, double a, Column c) {
		double half = (front.rows() - 1) / 2.0;
		int top = kind.shoulder + (int) Math.round((half - a) * kind.slope);
		for (int y = 1; y <= top; y++) {
			c.set(y, a > half - kind.quoins ? CONCI : y <= kind.foot ? ERICE : kind.plaster);
		}
		c.set(top + 1, slab(CONCI, false));
		portal(s, t, kind.portal, kind.high, PIETRA, c);
		if (kind.baroque) {
			// the arched window in its frame, a ledge across the front, two small square ones beside it
			if (a <= 1) {
				c.fill(kind.high + 4, kind.high + 6, a == 0 ? t == 0 ? VETRO : AIR : PIETRA).set(kind.high + 7, PIETRA);
			} else if (a == 4) {
				c.set(kind.high + 4, t == 0 ? "minecraft:iron_bars" : AIR);
			} else if (a == 2) {
				c.set(kind.high + 7, kind.plaster);
			}
		} else if (a == 0) {
			c.fill(9, 10, t == 0 ? VETRO : AIR).set(11, PIETRA);
		}
	}

	private boolean martino() {
		return building.osmRef() == SAN_MARTINO;
	}

	/** The front of San Martino, in its thickness. */
	private void martino(int t, double s, double a, Column c) {
		double half = (front.rows() - 1) / 2.0;
		for (int y = 1; y < CORNICE; y++) {
			c.set(y, a > half - 2 ? CONCI : ROSA);
		}
		c.set(CORNICE, CONCI);
		if (a <= STRETTO) {
			for (int y = CORNICE + 1; y < ATTICO; y++) {
				c.set(y, a > STRETTO - 1 ? CONCI : ROSA);
			}
			c.set(ATTICO, CONCI);
			if (a == 0) {
				c.fill(CORNICE + 2, CORNICE + 3, t == 0 ? SBARRE : AIR); // the grate in the middle, and a small one on each side
			} else if (a == 2) {
				c.set(CORNICE + 2, t == 0 ? SBARRE : AIR);
			} else if (a == 1) {
				c.fill(CORNICE + 2, CORNICE + 3, CONCI);
			}
			if (a <= 1) { // the block of the clock, with the little bell over it
				c.fill(ATTICO + 1, ATTICO + 3, CONCI).set(ATTICO + 4, a == 0 ? CONCI : slab(CONCI, false));
				if (a == 0 && t == 0) {
					c.set(ATTICO + 5, "minecraft:bell[attachment=floor,facing=" + front.out + "]");
				}
			}
		} else { // the shoulders come down to the corners
			int high = (int) Math.max(0, 3 - (a - STRETTO - 1));
			if (high > 0) {
				c.fill(CORNICE + 1, CORNICE + high, ROSA).set(CORNICE + high + 1, stairs(CONCI, s > 0 ? front.left : front.right, false));
			} else {
				c.set(CORNICE + 1, a > half - 1 ? "trapani_mafia:pietra_erice_muretto" : slab(CONCI, false));
			}
		}
		portal(s, t, kind.portal, kind.high, CONCI, c);
	}

	/** What stands out of it: the two cornices, the columns of the portal under their broken pediment, the pots of green beside the door. */
	private void martinoRelief(double s, double a, Column c) {
		String in = s > 0 ? front.left : front.right;
		c.set(CORNICE, stairs(CONCI, front.in, true));
		if (a <= STRETTO) {
			c.set(ATTICO, stairs(CONCI, front.in, true));
		}
		int h = kind.high;
		if (a == 2) {
			c.set(1, CONCI).fill(2, h - 1, "trapani_mafia:pietra_erice_muretto").set(h, CONCI).set(h + 1, stairs(CONCI, in, false));
		} else if (a == 1) {
			c.set(h + 1, CONCI).set(h + 2, stairs(CONCI, in, false));
		} else if (a == 0) {
			c.set(h + 1, CONCI).set(h + 2, CONCI).set(h + 3, slab(CONCI, false));
		} else if (a == 4 || a == 7) {
			c.set(1, "trapani_mafia:vaso_gerani[facing=" + front.out + "]");
		}
	}

	/** What stands out of the front: the columns of the portal and its pediment, the ledge, the little gable of the window. */
	private void relief(double s, double a, Column c) {
		int h = kind.high;
		if (a == 2) {
			c.set(1, LISCIA).fill(2, h - 1, COLONNA).set(h, LISCIA).set(h + 1, stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		} else if (a <= 1) {
			c.set(h + 1, LISCIA).set(h + 2, a == 0 ? LISCIA : stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false))
					.set(h + 3, a == 0 ? cap() : c.get(h + 3)).set(h + 8, a == 0 ? cap() : c.get(h + 8)).set(h + 7, a == 0 ? mould(front.in) : stairs("minecraft:smooth_sandstone", s > 0 ? front.left : front.right, false));
		}
	}

	/** The dome of San Giuliano, pink on its low drum. */
	private void dome(int x, int z, Column c) {
		int dx = x - kind.dome[0], dz = z - kind.dome[1], base = kind.shoulder + 3;
		double r = Math.hypot(dx, dz);
		if (r > 5.3) {
			return;
		}
		if (r > 4.2) {
			c.fill(kind.shoulder - 1, base, ROSA).set(base + 1, slab(CONCI, false));
			if ((dx == 0 || dz == 0)) {
				c.set(base - 1, VETRO).set(base, VETRO);
			}
			return;
		}
		c.clear(kind.shoulder - 4, base);
		dome(dx, dz, new Dome(3.7, base + 1, 4.4, ROSA, false, 0), c);
		if (dx == 0 && dz == 0) {
			c.set(base + 6, ROSA).set(base + 7, "minecraft:sandstone_wall");
		}
	}

	/** The bell tower: rubble and plaster up to the bells, the arches, the round cap. */
	private void bells(int dx, int dz, Column c) {
		int a = Math.max(Math.abs(dx), Math.abs(dz)), b = Math.min(Math.abs(dx), Math.abs(dz)), foot = kind.shoulder;
		if (a > 3) {
			return;
		}
		if (a <= 2) {
			c.own().set(0, CONCI).fill(1, foot - 1, a < 2 ? AIR : b == 2 ? CONCI : kind.plaster).set(foot - 5, a == 2 ? LISCIA : SOLAIO);
			if (a == 2 && b == 0) {
				c.set(foot - 3, VETRO);
			}
		}
		if (belfry(dx, dz, 2, foot, foot + 6, CONCI, front.out, c) && a <= 2) {
			onion(dx, dz, foot + 7, new double[] {2.3, 2.6, 2.3, 1.5, 1}, kind.plaster, false, c);
		}
	}
}
