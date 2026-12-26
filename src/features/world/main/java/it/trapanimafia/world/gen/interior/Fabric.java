package it.trapanimafia.world.gen.interior;

import it.trapanimafia.world.city.CityEnums.Epoch;
import it.trapanimafia.world.gen.CityHash;

import java.util.Arrays;

/**
 * What the insides are made of (IN-01, IN-05, IN-06): the floors of each epoch, cement tiles with their patterns in the old
 * houses, terrazzo in the flats of the fifties and sixties, ceramic after them, terracotta in the country; plaster or wooden
 * beams overhead; the inner walls, their tiles, the doors, a lamp in every room.
 */
final class Fabric {
	private static final String MOD = "trapani_mafia:";

	private Fabric() {
	}

	static void write(Interior in) {
		Plot p = in.plot;
		Voxels out = in.blocks;
		for (int k = 0; k < p.levels; k++) {
			storey(in, out, k);
		}
		for (int[] d : in.doors) {
			door(in, out, d);
		}
		if (Furnisher.ready()) {
			Furnisher furnisher = new Furnisher(in);
			Homes homes = new Homes(furnisher);
			Shops shops = new Shops(furnisher);
			Caserma station = new Caserma(furnisher);
			Ospedale hospital = new Ospedale(furnisher);
			for (Space s : in.spaces) {
				if (!station.furnish(s) && !hospital.furnish(s) && !shops.furnish(s)) {
					homes.furnish(s);
				}
			}
			hospital.targhe();
		}
		lift(in, out);
		lamps(in, out);
		boolean loft = Soppalco.write(in, out);
		Volte.write(in, out, ceiling(p), loft);
		in.stairs.build(out, steps(p), Finish.partition(Finish.CALCE, Finish.CALCE, Finish.CALCE, Finish.CALCE));
		String way = in.stairs.roof ? Plot.WAY[in.stairs.cabinWay] : "north";
		in.stairs.cabin(out, "@wall", "@roof", "@trim", new String[] {doorText("porta_alluminio", way, true, false, false), doorText("porta_alluminio", way, false, false, false)});
		int[] tower = tower(p);
		if (in.flat && in.homely()) {
			terrace(p, in.stairs, out, tower);
		}
		if (tower != null) {
			tower(p, out, tower);
		}
	}

	/** The room on the roof that a photograph shows over some house, {its lot, first and last column, first and last row}; null where there is none. */
	private static int[] tower(Plot p) {
		it.trapanimafia.world.city.CaseViste.Casa seen = it.trapanimafia.world.city.CaseViste.of(p.building.osmRef());
		return seen == null || seen.tower() == null || seen.tower()[0] != p.lot ? null : seen.tower();
	}

	/** Its walls, a window over the street, a flat roof with its edge of stone. */
	private static void tower(Plot p, Voxels out, int[] t) {
		int y = p.height;
		for (int z = t[3]; z <= t[4]; z++) {
			for (int x = t[1]; x <= t[2]; x++) {
				int i = p.inside(x, z) ? p.index(x, z) : -1;
				if (i < 0 || p.kind[i] == Plot.OUT) {
					continue;
				}
				boolean wall = x == t[1] || x == t[2] || z == t[3] || z == t[4];
				for (int k = 1; k <= 3; k++) {
					out.set(i, y + k, wall ? "@wall" : "minecraft:air");
				}
				out.set(i, y + 4, wall ? "@trim" : "@roof");
				if (z == t[4] && x == (t[1] + t[2]) / 2) {
					for (int part = 0; part < 2; part++) {
						out.set(i, y + 2 + part, MOD + "finestra_verde[facing=south,open=false,part=" + part + "]");
					}
				}
				if (z == t[3] && x == (t[1] + t[2]) / 2) { // the way out to the terrace
					out.set(i, y + 1, doorText("porta_alluminio", "north", true, false, false));
					out.set(i, y + 2, doorText("porta_alluminio", "north", false, false, false));
				}
			}
		}
	}

	/** The blocks of flats and the offices of the last century have a lift from the fourth storey: a door on every landing, one over the other. */
	private static void lift(Interior in, Voxels out) {
		Plot p = in.plot;
		if (in.stairs.kind != Stairs.Kind.DOGLEG || !in.ospedale() && (p.levels < 4 || p.epoch != Epoch.POSTWAR && p.epoch != Epoch.COUNCIL && p.epoch != Epoch.VILLAGE)) {
			return;
		}
		for (int i = 0; i < p.kind.length; i++) {
			for (int d = 0; d < 4 && in.stairs.role[i] == Stairs.LANDING; d++) {
				int n = i + p.step[d];
				boolean blind = true;
				for (int k = 0; k < p.levels && blind; k++) {
					int y = p.floors[k] + 1;
					blind = out.empty(i, y) && out.empty(i, y + 1) && (p.kind[n] == Plot.WALL ? in.openings[k][n] == Layout.NOTHING : p.kind[n] == Plot.ROOM && in.rooms[k][n] == -1);
				}
				if (!blind) {
					continue;
				}
				String facing = "[facing=" + Plot.WAY[d + 2 & 3] + ",part=";
				for (int k = 0; k < p.levels; k++) {
					out.set(i, p.floors[k] + 1, "trapani_mafia:ascensore" + facing + "0]");
					out.set(i, p.floors[k] + 2, "trapani_mafia:ascensore" + facing + "1]");
				}
				return;
			}
		}
	}

	/**
	 * What stands on the terraces: one to four water tanks on two in three (E-32), the aerial beside them (E-33), the washing in
	 * the sun on one in three (E-34); never before the door of the cabin.
	 */
	private static void terrace(Plot p, Stairs stairs, Voxels out, int[] tower) {
		boolean[] open = new boolean[p.kind.length];
		int y = p.height + 1;
		long sx = 0, sz = 0;
		int n = 0;
		for (int i = 0; i < open.length; i++) {
			if (p.kind[i] == Plot.ROOM) {
				int x = p.x0 + i % p.w, z = p.z0 + i / p.w;
				open[i] = !stairs.cabinNear(i) && (tower == null || x < tower[1] - 1 || x > tower[2] + 1 || z < tower[3] - 1 || z > tower[4] + 1);
				sx += i % p.w;
				sz += i / p.w;
				n++;
			}
		}
		if (n < 9 || p.pick(301, 3) == 2) {
			return;
		}
		double cx = sx / (double) n, cz = sz / (double) n;
		int tanks = 1 + p.pick(303, 4), at = spot(p, open, tanks == 1 ? 1 : 3, tanks < 3 ? 1 : 3, cx, cz);
		if (at >= 0) {
			for (int k = 0; k < tanks; k++) {
				out.set(at + k % 2 * 2 + k / 2 * 2 * p.w, y, MOD + "serbatoio_tetto[facing=" + Plot.WAY[p.pick(305 + k, 4)] + "]");
			}
			for (int z = -1; z <= 3; z++) {
				for (int x = -1; x <= 3; x++) {
					int i = at + z * p.w + x;
					if (i >= 0 && i < open.length) {
						open[i] = false;
					}
				}
			}
		}
		if (p.pick(307, 4) != 0) {
			int mast = spot(p, open, 1, 1, cx, cz);
			if (mast >= 0) {
				for (int part = 0; part < 2; part++) {
					out.set(mast, y + part, MOD + "antenna_tetto[facing=" + Plot.WAY[p.pick(309, 4)] + ",part=" + part + "]");
				}
				open[mast] = false;
			}
		}
		if (p.pick(311, 3) == 0) {
			int line = spot(p, open, 2, 1, cx, cz);
			if (line >= 0) {
				for (int part = 0; part < 4; part++) {
					out.set(line + part % 2, y + part / 2, MOD + "stenditoio_terrazza[facing=north,part=" + part + "]");
				}
			}
		}
	}

	/** The place nearest the middle of a terrace where so many columns by so many are free, the parapet not beside them; -1 for none. */
	private static int spot(Plot p, boolean[] open, int wide, int deep, double cx, double cz) {
		int best = -1;
		double least = Double.MAX_VALUE;
		next:
		for (int i = 0; i < open.length; i++) {
			if (!open[i] || i % p.w + wide >= p.w || i / p.w + deep >= p.h) {
				continue;
			}
			for (int z = 0; z < deep; z++) {
				for (int x = 0; x < wide; x++) {
					int c = i + z * p.w + x;
					if (!open[c] || p.kind[c - 1] != Plot.ROOM || p.kind[c + 1] != Plot.ROOM || p.kind[c - p.w] != Plot.ROOM || p.kind[c + p.w] != Plot.ROOM) {
						continue next;
					}
				}
			}
			double d = Math.hypot(i % p.w + wide / 2.0 - cx, i / p.w + deep / 2.0 - cz);
			if (d < least) {
				least = d;
				best = i;
			}
		}
		return best;
	}

	private static boolean old(Plot p) {
		return switch (p.epoch) {
			case MEDIEVAL, BAROQUE, NINETEENTH, TWENTIETH, ERICE, COUNTRY -> true;
			default -> false;
		};
	}

	// ------------------------------------------------------------------ floors and walls

	private static final String[] TILES = {"cementine_stella", "cementine_fiore", "cementine_scacchi", "cementine_esagoni"};

	/** The floor of a room. */
	private static String floor(Interior in, Space s) {
		Plot p = in.plot;
		int lot = p.pick(201, 100), unit = (int) Math.floorMod(CityHash.mix(p.seed * 31 + (s == null ? 0 : s.unit)), 100);
		Use use = s == null ? Use.HALL : s.use;
		boolean wet = use == Use.BATH || use == Use.KITCHEN;
		if (in.trade == Trade.CASERMA && !wet && use != Use.SEALED) {
			return use == Use.BACKROOM || use == Use.CELLAR || use == Use.GARAGE ? "pavimento_cemento" : "pavimento_gres";
		}
		if (in.ospedale() && use != Use.SEALED) {
			return wet ? "pavimento_ceramica" : use == Use.CORRIDOR || use == Use.HALL || use == Use.SHOP || use == Use.WAITING ? "pavimento_graniglia" : "pavimento_gres";
		}
		switch (use) {
			case WORKS, GARAGE, CELLAR, SEALED -> {
				return "pavimento_cemento";
			}
			case SHOP, BACKROOM -> {
				return lot < 35 ? "pavimento_marmo" : lot < 65 ? "pavimento_graniglia" : old(p) && lot < 85 ? "pavimento_" + TILES[lot % 4] : "pavimento_ceramica";
			}
			case HALL -> {
				return switch (p.epoch) {
					case BAROQUE, NINETEENTH, TWENTIETH -> "pavimento_marmo";
					case MEDIEVAL, ERICE, COUNTRY -> "pavimento_cotto";
					default -> lot < 60 ? "pavimento_marmo" : "pavimento_graniglia";
				};
			}
			case COUNCIL -> {
				return "pavimento_marmo";
			}
			case OFFICE, WAITING, MEETING, ARCHIVE, CLASSROOM -> {
				return lot < 40 ? "pavimento_graniglia" : lot < 70 ? "pavimento_gres" : "pavimento_marmo";
			}
			default -> {
			}
		}
		return switch (p.epoch) {
			case BAROQUE, NINETEENTH, TWENTIETH -> wet && unit < 40 ? "pavimento_ceramica" : "pavimento_" + TILES[(unit + (use == Use.CORRIDOR ? 0 : s.id)) % 4];
			case MEDIEVAL -> unit < 35 ? "pavimento_cotto" : "pavimento_" + TILES[(unit + s.id) % 4];
			case ERICE, COUNTRY -> wet ? "pavimento_ceramica" : unit < 70 ? "pavimento_cotto" : "pavimento_" + TILES[(unit + s.id) % 4];
			case POSTWAR -> wet ? "pavimento_ceramica" : unit < 55 ? "pavimento_graniglia" : unit < 70 ? "pavimento_graniglia_rossa" : unit < 85 ? "pavimento_marmo" : "pavimento_ceramica";
			case COUNCIL -> wet ? "pavimento_ceramica" : "pavimento_graniglia_rossa";
			case VILLAGE -> unit < 45 || wet ? "pavimento_ceramica" : unit < 70 ? "pavimento_graniglia" : unit < 85 ? "pavimento_gres" : "pavimento_" + TILES[(unit + s.id) % 4];
			case WORKS -> "pavimento_cemento";
		};
	}

	/** What one sees overhead: beams in the poor old houses and in the country, bare concrete in the sheds, plaster elsewhere. */
	private static String ceiling(Plot p) {
		return switch (p.epoch) {
			case ERICE, COUNTRY -> "travi";
			case MEDIEVAL -> p.pick(203, 2) == 0 ? "travi" : "intonaco";
			case WORKS -> "cemento";
			default -> "intonaco";
		};
	}

	/** The stone of the steps. */
	private static String steps(Plot p) {
		return MOD + switch (p.epoch) {
			case BAROQUE, NINETEENTH, TWENTIETH -> "marmo";
			case MEDIEVAL, VILLAGE -> p.pick(205, 3) == 0 ? "cotto" : "marmo";
			case COUNTRY -> "cotto";
			case ERICE -> p.pick(205, 2) == 0 ? "conci_erice" : "cotto";
			case POSTWAR -> p.pick(205, 2) == 0 ? "marmo" : "graniglia";
			case COUNCIL, WORKS -> "graniglia";
		};
	}

	static String whole(String floor, String ceiling) {
		return MOD + floor + "[soffitto=" + ceiling + "]";
	}

	static String thin(String floor, boolean lamp) {
		return MOD + floor + "_lastra[luce=" + lamp + ",type=top]";
	}

	/** The finish of the walls of a room at a row over its floor. */
	static Finish finish(Interior in, int k, int i, int row) {
		int id = in.rooms[k][i];
		if (id <= 0) {
			return Finish.CALCE;
		}
		boolean old = old(in.plot);
		if (in.ospedale()) {
			Use use = in.spaces.get(id - 1).use;
			return use == Use.SEALED || use == Use.CLOSET ? Finish.CALCE : use == Use.BATH || use == Use.OFFICE && row == 1 ? row <= 2 ? Finish.PIASTRELLE : Finish.CALCE : row == 1 ? Finish.BANDA : Finish.CALCE;
		}
		return switch (in.spaces.get(id - 1).use) {
			case BATH -> row <= 2 ? Finish.PIASTRELLE : Finish.CALCE;
			case KITCHEN -> row <= 2 ? old ? Finish.MAIOLICA : Finish.PIASTRELLE : Finish.CALCE;
			case HALL, CLASSROOM, WAITING, ARCHIVE -> row == 1 ? old ? Finish.ZOCCOLO : Finish.BANDA : Finish.CALCE;
			case CELLAR, GARAGE, WORKS, SEALED, CLOSET -> Finish.CALCE;
			default -> row == 1 ? Finish.ZOCCOLO : Finish.CALCE;
		};
	}

	private static void storey(Interior in, Voxels out, int k) {
		Plot p = in.plot;
		int base = p.floors[k], next = p.floors[k + 1];
		boolean under = k > 0 && base - p.floors[k - 1] == 3;
		String ceiling = ceiling(p);
		String[] floors = new String[in.spaces.size() + 1];
		floors[0] = floor(in, null);
		for (Space s : in.spaces) {
			if (s.storey == k) {
				floors[s.id] = floor(in, s);
			}
		}
		for (int i = 0; i < p.kind.length; i++) {
			if (p.kind[i] != Plot.ROOM) {
				continue;
			}
			int id = in.rooms[k][i];
			String floor = floors[Math.max(0, id)];
			if (id == -2) {
				// the threshold is of the room one comes from
				for (int d = 0; d < 4 && floor.equals(floors[0]); d++) {
					int n = in.rooms[k][i + p.step[d]];
					floor = n > 0 ? floors[n] : floor;
				}
			}
			out.set(i, base, under && id != -1 ? thin(floor, false) : whole(floor, ceiling));
			if (id == -1) {
				for (int y = base + 1; y < next; y++) {
					int row = y - base;
					out.set(i, y, Finish.partition(finish(in, k, i - p.w, row), finish(in, k, i + 1, row), finish(in, k, i + p.w, row), finish(in, k, i - 1, row)));
				}
			}
		}
		if (k + 1 == p.levels && in.flat && next - base == 3) {
			for (int i = 0; i < p.kind.length; i++) {
				if (p.kind[i] == Plot.ROOM) {
					out.set(i, next, "@roof_thin");
				}
			}
		}
		if (k + 1 == p.levels && !in.flat) {
			for (int i = 0; i < p.kind.length; i++) {
				if (p.kind[i] == Plot.ROOM) {
					out.set(i, next, whole("pavimento_cotto", old(p) ? "travi" : ceiling));
				}
			}
		}
	}

	private static String doorText(String id, String facing, boolean lower, boolean right, boolean open) {
		return MOD + id + "[facing=" + facing + ",half=" + (lower ? "lower" : "upper") + ",hinge=" + (right ? "right" : "left") + ",open=" + open + "]";
	}

	/** The doors of the inside: two blocks high, the wall over them; those of the dwellings on the stairs are shut. */
	private static void door(Interior in, Voxels out, int[] d) {
		Plot p = in.plot;
		int k = d[0], i = d[1], base = p.floors[k], next = p.floors[k + 1];
		int roll = Math.floorMod(CityHash.mix(p.seed + i * 977L + k), 20);
		boolean front = d[3] == Interior.FRONT_DOOR, opening = d[3] == Interior.OPENING;
		Space to = in.rooms[k][i + p.step[d[2]]] > 0 ? in.spaces.get(in.rooms[k][i + p.step[d[2]]] - 1) : null;
		boolean wet = to != null && (to.use == Use.BATH || to.use == Use.CLOSET);
		String id = front ? "porta_caposcala" : old(p) ? p.pick(207, 3) == 0 ? "porta_interna_noce" : "porta_interna_avorio" : p.pick(207, 3) == 0 ? "porta_interna_avorio" : "porta_interna_noce";
		Ospedale.Camera ward = in.camere == null || to == null ? null : in.camere.get(to);
		if (in.camere != null) { // in a hospital what the public may enter stands open, the rest is shut
			roll = ward != null && ward.stanza().chiusa() || wet ? 19 : 0;
		}
		for (int y = base + 1; y < next; y++) {
			int row = y - base;
			if (row <= 2 || opening && row == 3 && next - base >= 5) {
				out.set(i, y, opening ? Stairs.AIR : doorText(id, Plot.WAY[d[2]], row == 1, roll % 2 == 0, !front && roll < (wet ? 11 : 17)));
			} else {
				out.set(i, y, Finish.partition(Finish.CALCE, Finish.CALCE, Finish.CALCE, Finish.CALCE));
			}
		}
	}

	// ------------------------------------------------------------------ light

	/** A lamp in the middle of each room, more in the large ones; over the landings of the stairs too. */
	private static void lamps(Interior in, Voxels out) {
		Plot p = in.plot;
		for (Space s : in.spaces) {
			if (s.use == Use.SEALED || s.cells.length == 0) {
				continue;
			}
			int many = Math.max(1, Math.min(12, (int) Math.round(s.size() / (s.use == Use.WORKS ? 48.0 : s.use == Use.CORRIDOR || s.use == Use.HALL ? 9.0 : 30.0))));
			int[] near = new int[p.kind.length];
			Arrays.fill(near, Integer.MAX_VALUE);
			long sx = 0, sz = 0;
			for (int i : s.cells) {
				sx += i % p.w;
				sz += i / p.w;
			}
			double cx = sx / (double) s.size(), cz = sz / (double) s.size();
			int at = s.cells[0];
			for (int i : s.cells) {
				at = Math.hypot(i % p.w - cx, i / p.w - cz) < Math.hypot(at % p.w - cx, at / p.w - cz) - 1e-6 ? i : at;
			}
			for (int n = 0; n < many; n++) {
				lamp(in, out, s, at);
				int far = -1;
				for (int i : s.cells) {
					near[i] = Math.min(near[i], Math.abs(i % p.w - at % p.w) + Math.abs(i / p.w - at / p.w));
					far = far < 0 || near[i] > near[far] ? i : far;
				}
				at = far;
			}
		}
	}

	private static void lamp(Interior in, Voxels out, Space s, int i) {
		Plot p = in.plot;
		int k = s.storey, base = p.floors[k], next = p.floors[k + 1];
		boolean last = k + 1 == p.levels;
		if (next - base == 3 && !(last && !in.flat)) {
			if (last) {
				out.set(i, next, "@roof_lamp");
			} else {
				String floor = out.get(i, next);
				if (floor != null && floor.contains("_lastra[")) {
					out.set(i, next, floor.replace("luce=false", "luce=true"));
				}
			}
			return;
		}
		String lamp = (in.trade == Trade.CASERMA || in.ospedale()) && !s.use.tiled() ? "plafoniera_neon" : switch (s.use) {
			case LIVING, DINING, LIVING_KITCHEN, STUDIO, BEDROOM, MEETING, COUNCIL -> next - base >= 4 ? "lampadario" : "plafoniera";
			case WORKS, GARAGE, OFFICE, WAITING, CLASSROOM, ARCHIVE, BACKROOM, SHOP -> "plafoniera_neon";
			default -> "plafoniera";
		};
		if (out.empty(i, next - 1)) {
			out.set(i, next - 1, MOD + lamp + "[facing=" + Plot.WAY[p.pick(209 + s.id, 2)] + "]");
		}
	}

}
