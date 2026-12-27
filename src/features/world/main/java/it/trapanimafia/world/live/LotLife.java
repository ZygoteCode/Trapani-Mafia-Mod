package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Lot;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.Facades;
import it.trapanimafia.world.gen.Fronts;
import it.trapanimafia.world.gen.House;
import it.trapanimafia.world.gen.Houses;
import it.trapanimafia.world.gen.Insegne;
import it.trapanimafia.world.gen.OurPlaces;
import it.trapanimafia.world.gen.interior.Interior;
import it.trapanimafia.world.gen.interior.Space;
import it.trapanimafia.world.gen.interior.Trade;
import it.trapanimafia.world.gen.interior.Use;
import it.trapanimafia.world.guide.Bottega;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * What changes by itself in one house and where it is: the lamps of every room, the televisions, the shutters of the windows, the
 * rolling shutters of the shop, the washing (NC-15, NC-16). Made from the same plans the house is built from, so nothing has to be
 * looked for in the world; whoever applies it (TownLife) checks that the block is still the one of the plan. {@link #wanted} says
 * how each thing should be at a moment. Pure.
 */
public final class LotLife {
	public enum Thing {
		LAMP, SCREEN, BEDSIDE, MIRROR, SHUTTERS, ROLLER, WASHING,
		/** The panes of a window, lit when the lamp behind them is. */
		GLOW,
		/** The board of the shop, or the sign that stands out beside its door. */
		SIGN;

		/** Whether it is seen from afar: a window in the evening, a shop that opens. */
		public boolean far() {
			return this == LAMP || this == SCREEN || this == ROLLER || this == GLOW || this == SIGN;
		}

		/** Whether it goes out with the current. */
		public boolean elettrica() {
			return this != SHUTTERS && this != ROLLER && this != WASHING;
		}
	}

	/** The moment for which one asks: the day and the hour of the town, and whether it rains. */
	public record Moment(long day, double hour, boolean rain) {
	}

	/** Whether somebody of the census is at home and awake. */
	@FunctionalInterface
	public interface Tenants {
		/**
		 * @param doorX the door of the house
		 * @param nth   which of the dwellings of the storey, from 0
		 * @return null when nobody of the census lives there
		 */
		Boolean awake(int doorX, int doorZ, int storey, int nth);
	}

	/** Who says which homes and which shops of a place nobody opens on a day (phase 20 [PV-16]): the towns of the province say it; the city goes by its habits. */
	public interface Vuoti {
		/** The town a place is of, asked once for each house; null where the habits of the city hold. */
		String paese(int x, int z);

		/** Whether nobody opens a home of a town on a day, by its number. */
		boolean casa(String town, long seed, long day);

		/** Whether a shop of a town stays with its shutter down on a day. */
		boolean bottega(String town, long seed, long day);

		/** Whether a place of the map does not open at all on a day, by its kind and its number: the post office three days in six, the doctor who is not there, by the sea what waits for Easter. */
		boolean ufficio(String town, PoiKind kind, long ref, long day);
	}

	public static volatile Vuoti vuoti;

	/** Who says whether the shutter of a shop that has no name on the map is up at an hour (phase 22 [CO-49, CO-50]): shops open and shut for good over the years, some are rented by a player. */
	public interface Anonime {
		/** @param born whether the town was built with that shutter going up in the morning; {@code town} the town it is of, null for the city. Null where the habits of always hold. */
		Boolean su(long ref, int lot, long seed, boolean born, int x, int z, String town, long day, double hour);
	}

	public static volatile Anonime anonime;

	/** The number a house goes by for its habits. */
	public static long seme(Building b, int li) {
		return CityHash.mix(b.osmRef() * 131 + li);
	}

	/** Whether a house is small enough to be of one family: it is shut whole, or not at all. */
	public static boolean intera(Building b, int li) {
		int levels = Math.max(1, b.levels() + (b.lots().isEmpty() ? 0 : b.lots().get(li).levelsDelta()));
		return Math.round(b.shape().areaSquareMetres() / Math.max(1, b.lots().size()) * levels / 85.0) <= 3;
	}

	/** One thing of the house. */
	public static final class Piece {
		public final int x, y, z;
		public final Thing thing;
		/** The dwelling or the office it is part of, 0 for what belongs to the house. */
		public final int unit;
		final int storey, nth, room;
		final Use use;
		/** A room without windows; for a window, whether it is usually open by day. */
		final boolean flag;
		/** How it was last put: 1 or 0, -1 when not known, 2 when it is no longer there. */
		byte shown = -1;

		Piece(int x, int y, int z, Thing thing, int unit, int storey, int nth, int room, Use use, boolean flag) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.thing = thing;
			this.unit = unit;
			this.storey = storey;
			this.nth = nth;
			this.room = room;
			this.use = use;
			this.flag = flag;
		}
	}

	/** Round the church of San Pietro live the fishermen. */
	private static final int FISHERS_X = 64, FISHERS_Z = 325, FISHERS = 260;

	public final int building, lot;
	/** Its key among the houses of every dataset. */
	public final long key;
	/** The reference of the building in OpenStreetMap: what a property is registered with. */
	public final long ref;
	public final List<Piece> pieces = new ArrayList<>();
	/** About the middle of the house. */
	public final int x, z;
	private final long seed;
	private final boolean harbour;
	private final int doorX, doorZ;
	/** What opens and closes on the ground floor, or null; {@link #office} for what has no place in the data. */
	private final PoiKind kind;
	private final long poiRef;
	private final Trade trade;
	private final boolean whole;
	/** The town it is of, or null for the city; whoever knows of its shut houses. */
	private final String town;
	private final Vuoti empty;
	/** Who lives in each home on the day one last looked, and whether the shop is one of those that stay shut. */
	private final Map<Integer, Habits.Family> families = new HashMap<>();
	private long lookedDay = Long.MIN_VALUE;
	private boolean shut;

	private LotLife(CityData data, CityIndex index, int b, int li) {
		Building bd = data.buildings().get(b);
		building = b;
		lot = li;
		key = key(data, b, li);
		ref = bd.osmRef();
		Lot l = bd.lots().isEmpty() ? null : bd.lots().get(li);
		seed = seme(bd, li);
		whole = intera(bd, li);
		empty = vuoti;
		doorX = l == null ? Integer.MIN_VALUE : l.doorX();
		doorZ = l == null ? Integer.MIN_VALUE : l.doorZ();
		x = l == null ? (bd.shape().minX + bd.shape().maxX) / 20 : l.seedXDm() / 10;
		z = l == null ? (bd.shape().minZ + bd.shape().maxZ) / 20 : l.seedZDm() / 10;
		harbour = Math.hypot(x - FISHERS_X, z - FISHERS_Z) < FISHERS;
		town = empty == null ? null : empty.paese(x, z);
		Poi poi = Houses.business(data, index, b, li);
		OurPlaces.Place ours = OurPlaces.at(data, index, b, li);
		kind = ours == null && poi != null ? poi.kind() : null;
		poiRef = kind == null ? 0 : poi.osmRef();
		trade = Houses.trade(data, index, b, li);
		House house = Houses.of(data, index, b);
		if (house != null) {
			int level = CityTerrain.lotY(data, index, b, li);
			House.Part part = house.lot(li);
			for (Interior in : part.inside()) {
				inside(in, level);
			}
			for (Map.Entry<Fronts.Front, Facades.Sheet> e : part.sheets().entrySet()) {
				outside(part, e.getKey(), e.getValue(), level, bd.hasFlag(CityEnums.FLAG_HISTORIC_CENTRE));
			}
			for (Insegne.Hung h : house.hung(li)) {
				if (h.state().contains("lit=")) {
					pieces.add(new Piece(h.x(), level + h.y(), h.z(), Thing.SIGN, 0, 0, 0, 0, Use.SHOP, false));
				}
			}
		}
	}

	/** The things of a lot; empty for a church, a tower, a ruin. */
	/** The key of a lot among those of every dataset: the number of the dataset, the building, the lot. */
	static long key(CityData data, int b, int li) {
		return (long) data.kept().number << 40 | (long) b << 20 | li;
	}

	public static LotLife of(CityData data, CityIndex index, int b, int li) {
		return new LotLife(data, index, b, li);
	}

	/** Which of the dwellings of its storey each one is. */
	private static Map<Integer, Integer> order(Interior in) {
		Map<Integer, TreeSet<Integer>> units = new HashMap<>();
		for (Space s : in.spaces) {
			if (s.unit > 0 && s.use.home()) {
				units.computeIfAbsent(s.storey, k -> new TreeSet<>()).add(s.unit);
			}
		}
		Map<Integer, Integer> out = new HashMap<>();
		for (TreeSet<Integer> storey : units.values()) {
			int n = 0;
			for (int unit : storey) {
				out.putIfAbsent(unit, n++);
			}
		}
		return out;
	}

	private void inside(Interior in, int level) {
		Map<Integer, Integer> order = order(in);
		for (int[] l : in.lights) {
			Space s = l[3] == 0 ? null : in.spaces.get(l[3] - 1);
			Thing thing = Thing.values()[l[2] == 4 ? Thing.WASHING.ordinal() : l[2]];
			pieces.add(new Piece(in.plot.x(l[0]), level + l[1], in.plot.z(l[0]), thing, s == null ? 0 : s.unit, s == null ? 0 : s.storey, s == null ? 0 : order.getOrDefault(s.unit, 0),
					s == null ? 0 : s.id, s == null ? Use.HALL : s.use, s != null && s.blind()));
		}
	}

	private void outside(House.Part part, Fronts.Front front, Facades.Sheet sheet, int level, boolean oldTown) {
		for (int c = 0; c < front.length(); c++) {
			int wx = front.x(c), wz = front.z(c), ox = wx + front.side.dx, oz = wz + front.side.dz;
			for (int y = 1; y <= sheet.top; y++) {
				String wall = sheet.wall[c][y], out = y < sheet.out[c].length ? sheet.out[c][y] : null;
				if (wall != null && (wall.contains("finestra_") || wall.contains("vetrina_strada_")) && (!wall.contains("part=") || wall.contains("part=0"))) {
					Interior in = part.at(wx - front.side.dx, wz - front.side.dz);
					int storey = in == null ? -1 : in.storeyAt(y);
					Space s = storey < 0 ? null : in.at(wx - front.side.dx, wz - front.side.dz, storey);
					Use use = wall.contains("vetrina_strada_") ? Use.SHOP : wall.contains("finestra_scala") || s == null ? Use.HALL : s.use;
					if (use != Use.HALL || wall.contains("finestra_scala")) {
						pieces.add(new Piece(wx, level + y, wz, Thing.GLOW, s == null ? 0 : s.unit, Math.max(0, storey), s == null ? 0 : order(in).getOrDefault(s.unit, 0), s == null ? 0 : s.id, use, false));
					}
					if (s != null && s.use.home() && wall.contains("open=")) {
						pieces.add(new Piece(wx, level + y, wz, Thing.SHUTTERS, s.unit, storey, order(in).getOrDefault(s.unit, 0), s.id * 64 + c % 64, s.use, wall.contains("open=true")));
					}
					// the rack under one window in ten of the vicoli, where the generator has found room for it
					if (oldTown && !front.yard && y >= 5 && wall.startsWith("trapani_mafia:finestra_") && CityHash.at(ox, oz, 61 + y) % 10 == 0) {
						pieces.add(new Piece(ox, level + y - 1, oz, Thing.WASHING, s == null ? 0 : s.unit, Math.max(0, storey), 0, 0, Use.LIVING, false));
					}
				}
				if (out != null && out.contains("serranda[") && out.contains("part=0") && wall != null && wall.contains("vetrina_strada_")) {
					pieces.add(new Piece(ox, level + y, oz, Thing.ROLLER, 0, 0, 0, 0, Use.SHOP, out.contains("open=true")));
				}
			}
		}
	}

	// ------------------------------------------------------------------ how it should be

	/** Whether a thing is in a dwelling. */
	public boolean home(Piece p) {
		return p.unit > 0 && p.use.home();
	}

	private long family(int unit) {
		return CityHash.mix(seed + unit * 7919L);
	}

	public Habits.Family familyOf(int unit) {
		return Habits.family(family(unit), harbour);
	}

	/** Who lives in a home on a day: in a town that empties many are shut, and by the sea many open only in summer (phase 20 [PV-16, PV-35]). */
	public Habits.Family familyOf(int unit, long day) {
		if (day != lookedDay) {
			families.clear();
			lookedDay = day;
			shut = town != null && kind == null && empty.bottega(town, seed, day);
		}
		return families.computeIfAbsent(unit, u -> {
			Habits.Family f = familyOf(u);
			return town == null ? f : empty.casa(town, whole ? seed : family(u), day) ? Habits.Family.EMPTY : f == Habits.Family.EMPTY ? Habits.Family.ELDERLY : f;
		});
	}

	/** Whether the shop on the ground floor stays with its shutter down all day. */
	public boolean shut(long day) {
		familyOf(0, day);
		return shut;
	}

	/** The hours of a gunsmith's (phase 29 [AR-12]). */
	public static final double[] ORE_ARMERIA = {9, 13, 16, 19.5};
	/** The hours of a party shop (phase 31 [CB-6]): on the last day of the year, Sunday or not, until seven. */
	public static double[] oreFesta(long day) {
		return switch (SanSilvestro.di(day)) {
			case SILVESTRO -> new double[] {8.5, 13.5, 15, 19};
			case STAGIONE -> new double[] {9, 13, 16, 20.5};
			default -> CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) ? new double[] {} : new double[] {9, 13, 16, 20};
		};
	}

	/** The hours of the offices with windows (phase 32 [AD-13, AD-61]): the mornings of the working days, and two afternoons as the other public offices. */
	public static double[] oreSportelli(long day) {
		int wd = CityCalendar.weekday(day);
		return wd >= 5 || CityCalendar.holiday(day) ? new double[] {} : wd == 1 || wd == 3 ? new double[] {8.5, 13, 15, 17.5} : new double[] {8.5, 13};
	}

	/** Whether a gunsmith's is shut all day: on Sundays, and when somebody has come to count; the module of weapons says so, and until it does they are always shut. */
	public static volatile java.util.function.BiPredicate<Integer, Long> armeriaChiusa = (where, day) -> true;

	/** Whether somebody has pulled down the shutter of a shop in a hurry, by its door (phase 29 [AR-33]): they put it up again when they feel like it. */
	public interface Impaurita {
		boolean di(int doorX, int doorZ);
	}

	public static volatile Impaurita impaurita = (doorX, doorZ) -> false;

	/** Whether the business on the ground floor is open, {@code late} hours after it closes still counting as open. */
	private boolean open(Moment m, double late) {
		double own = Math.floorMod(seed, 100L) / 100.0 * 0.2 - 0.1; // nobody looks at the clock to the minute
		double h = m.hour + own;
		double[] hours = trade == null ? null : switch (trade) {
			case CLUB -> new double[] {9, 12.6, 15.5, 20.6};
			case NEWSROOM -> new double[] {9, 21};
			case ANTIRACKET -> CityCalendar.weekday(m.day) >= 5 ? new double[] {} : new double[] {9, 13, 16, 19};
			case ARMERIA -> armeriaChiusa.test(doorX * 31 + doorZ, m.day) ? new double[] {} : ORE_ARMERIA;
			case FESTA -> oreFesta(m.day);
			case SPORTELLI -> oreSportelli(m.day);
			default -> null;
		};
		if (hours != null) {
			for (int k = 0; k + 1 < hours.length; k += 2) {
				if (h >= hours[k] && h < hours[k + 1] + late) {
					return true;
				}
			}
			return false;
		}
		if (town != null && kind != null && empty.ufficio(town, kind, poiRef, m.day)) {
			return false;
		}
		PoiKind k = kind != null ? kind : trade != null ? PoiKind.SHOP_OTHER : PoiKind.OFFICE;
		long ref = kind != null ? poiRef : 0;
		return Bottega.aperta(k, ref, m.day, (h + 24) % 24) || late > 0 && Bottega.aperta(k, ref, m.day, (h - late + 24) % 24);
	}

	/**
	 * How a thing should be at a moment: a light on, shutters open, the washing out.
	 *
	 * @param present whether a player is in that dwelling, or on those stairs: they find the light on where it is needed
	 */
	public boolean wanted(Piece p, Moment m, Tenants tenants, boolean present) {
		long own = family(p.unit);
		if ((p.thing == Thing.GLOW || p.thing == Thing.SIGN) && !Habits.dark(m.hour)) {
			return false;
		}
		if (p.thing.elettrica() && it.trapanimafia.core.Corrente.manca(p.x, p.z, m.day, m.hour)) {
			return false; // the whole quarter is without light
		}
		switch (p.thing) {
			case ROLLER -> {
				if (impaurita.di(doorX, doorZ)) {
					return false;
				}
				Anonime who = kind == null && trade == null ? anonime : null;
				Boolean told = who == null ? null : who.su(ref, lot, seed, p.flag, x, z, town, m.day, m.hour);
				if (told != null) {
					return told;
				}
				// the ones that are always down hide a shop that has closed for good, unless the map has one there
				return (p.flag || kind != null) && !shut(m.day) && open(m, 0.1);
			}
			case SIGN -> {
				// until a little after the shutter has come down; that of a hotel all night
				return kind == PoiKind.HOTEL || kind == PoiKind.GUEST_HOUSE || !shut(m.day) && open(m, 0.4);
			}
			case WASHING -> {
				return familyOf(p.unit, m.day) != Habits.Family.EMPTY && Habits.washing(own ^ p.x * 31L + p.z, m.day, m.hour, m.rain);
			}
			default -> {
			}
		}
		if (!p.use.home()) {
			return switch (p.use) {
				case HALL -> true;
				case CELLAR, GARAGE -> present;
				case WORKS -> present || CityCalendar.weekday(m.day) < 5 && m.hour >= 7 && m.hour < 17.5;
				case GUEST -> present || Habits.dark(m.hour) && Habits.lamp(Habits.Family.YOUNG, own + p.room, Use.LIVING, p.flag, p.room, m.day, m.hour, null);
				case CLASSROOM -> present || CityCalendar.weekday(m.day) < 5 && m.hour >= 7.8 && m.hour < 14;
				default -> present || !shut(m.day) && open(m, 0.35);
			};
		}
		Boolean home = tenants == null || p.unit == 0 ? null : tenants.awake(doorX, doorZ, p.storey, p.nth);
		Habits.Family family = familyOf(p.unit, m.day);
		if (home != null && family == Habits.Family.EMPTY) {
			family = Habits.Family.FAMILY; // somebody of the census lives there
		}
		return switch (p.thing) {
			case LAMP, GLOW -> present && (p.flag || Habits.dark(m.hour)) || Habits.lamp(family, own, p.use, p.flag, p.room, m.day, m.hour, home);
			case MIRROR -> Habits.lamp(family, own, Use.BATH, p.flag, p.room, m.day, m.hour, home);
			case SCREEN -> Habits.television(family, own, m.day, m.hour, home);
			case BEDSIDE -> Habits.bedside(family, own, p.room, m.day, m.hour, home);
			default -> Habits.shutters(family, own, p.use, p.room, p.flag, m.day, m.hour);
		};
	}
}
