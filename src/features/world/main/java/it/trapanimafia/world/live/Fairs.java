package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.live.Fair.Stall;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The fairs of Trapani (docs/studi/CULTURA_SICILIANA.md, section 6). The weekly market is on Thursday morning in Piazzale Ilio, as it
 * has been since 1993 (resolution 172 of the town council), and from the second year of the world at Fontanelle Sud, for the car park is
 * wanted by the buses: on the big car park beside the sports hall, two lanes with a row of stalls on each side. On the feast of the patron,
 * Sant'Alberto, and on that of the Madonna di Trapani the stands of calia e simenza are out until late: along the Corso near the
 * cathedral, and before the sanctuary of the Annunziata. From the last days of the cycle to the Epiphany the huts of the Christmas
 * market are in Piazza Vittorio Emanuele. No real business is named on any of them.
 */
public final class Fairs {
	/** About the middle of the market, on the car park. */
	public static final int MARKET_X = 936, MARKET_Z = 446;
	/** The lanes, how far from the middle of a lane its rows are, how long they are, and how many stalls there can be at most. */
	private static final int[] LANES = {929, 942};
	private static final int ROW = 3, HALF = 34, MOST = 64;
	private static final String[] FOOD = {"frutta", "verdura", "formaggi", "olive", "dolciumi", "pesce", "frutta", "verdura"};
	private static final String[] REST = {"abiti", "scarpe", "casalinghi", "stoffe", "abiti", "giocattoli", "borse", "abiti", "stoffe", "casalinghi"};
	private static final String[] CLOTH = {"bianco", "verde", "rosso", "azzurro", "bianco"};
	private static final String[] GIFTS = {"dolciumi", "giocattoli", "formaggi", "borse", "dolciumi", "olive", "stoffe", "giocattoli"};

	/** Where the huts of Christmas are: two rows across the square, the tree between them. */
	private static final int SQUARE_X = 341, SQUARE_Z = -95;

	/**
	 * The day the market leaves Piazzale Ilio for Fontanelle Sud, where the bus rapid transit wants its car park: the notice of the Comune (June 2026) leaves the date to a decree of the mayor, so
	 * here it is in the second year of the world, and from then on the stalls are there.
	 */
	public static final long MOVED = CityCalendar.CYCLE + 10;
	/** The middle of the market at Fontanelle Sud: the open ground with the most room for it in the quarter, for the notice names no street. */
	public static final int SOUTH_X = 2926, SOUTH_Z = 822;

	public static final Fair MARKET = new Fair("mercato", day -> DailyEvents.market(day) && day < MOVED, 6.4, 13.4, (fair, data, index) -> market(fair, data, index, MARKET_X, MARKET_Z, LANES), Fairs::stall);
	public static final Fair SANT_ALBERTO = new Fair("calia_corso", day -> CityCalendar.cycleDay(day) == CityCalendar.SANT_ALBERTO_DAY, 17, 23.8,
			(fair, data, index) -> stands(fair, data, index, along(data, "Corso Vittorio Emanuele", 38, -640, -200), 10), s -> new Pieces().add("banchetto_calia", s.x(), s.y() + 1, s.z(), s.way()));
	public static final Fair FESTA = new Fair("calia_annunziata", day -> CityCalendar.cycleDay(day) == CityCalendar.FESTA_DAY, 17, 23.8,
			(fair, data, index) -> stands(fair, data, index, new int[][] {{2480, -105}, {2465, -92}, {2450, -110}, {2500, -135}, {2440, -80}, {2520, -100}, {2470, -130}, {2430, -120}}, 8),
			s -> new Pieces().add("banchetto_calia", s.x(), s.y() + 1, s.z(), s.way()));
	public static final Fair CHRISTMAS = new Fair("natale", DailyEvents::christmas, 10, 21.5, Fairs::huts, s -> new Pieces().add("casetta_natale", s.x(), s.y() + 1, s.z(), s.way()));

	/** The weekly market after it has moved. */
	public static final Fair MARKET_SOUTH = new Fair("mercato_sud", day -> DailyEvents.market(day) && day >= MOVED, 6.4, 13.4,
			(fair, data, index) -> market(fair, data, index, SOUTH_X, SOUTH_Z, new int[] {SOUTH_X - 7, SOUTH_X + 6}), Fairs::stall);
	/** What the boats bring back, sold on the quay of the trawlers before it gets to the shops: every morning on which they have been out. */
	public static final Fair LANDING = new Fair("sbarco", Marineria::landing, 8.2, 11.4, Fairs::landing, s -> new Pieces().add("bancarella_pesce", s.x(), s.y() + 1, s.z(), s.way()));
	/** On the days of the cruise ship, before the gangway: what one takes home from Trapani. */
	/** Trapani Comix & Games in the Villa, a day of May (docs/studi/TRAPANI.md, the year): games, comics, sweets, along the avenue of the palms. */
	public static final int COMIX_DAY = 10;
	public static final Fair COMIX = new Fair("comix", day -> CityCalendar.cycleDay(day) == COMIX_DAY, 10, 20.5, Fairs::comix, Fairs::stall);
	public static final Fair ASHORE = new Fair("crocieristi", day -> DailyEvents.of(day) == DailyEvents.Event.CROCIERA, 8.3, 17.3, Fairs::ashore, Fairs::stall);
	private static final String[] SOUVENIRS = {"souvenir", "dolciumi", "souvenir", "borse", "olive", "stoffe"};
	/** The quay: along Via dei Gladioli, the water to the west of it. */
	public static final int QUAY_X = -1230, QUAY_Z = 236;

	private Fairs() {
	}

	/** Five stands on the quay of the trawlers, the water behind who sells. */
	private static List<Stall> landing(Fair fair, CityData data, CityIndex index) {
		List<Stall> out = new ArrayList<>();
		for (int along = 0; along <= 80 && out.size() < 5; along += 2) {
			for (int side : new int[] {1, -1}) {
				int z = QUAY_Z + side * along;
				if (along == 0 && side < 0 || out.size() >= 5 || out.stream().anyMatch(s -> Math.abs(s.z() - z) < 7)) {
					continue;
				}
				for (int x = QUAY_X - 14; x <= QUAY_X + 8; x++) {
					int y = ground(data, index, x, z, 1, 1, 2, OpenGround.Where.ANYWHERE);
					if (y != Integer.MIN_VALUE) {
						out.add(new Stall(fair, out.size(), "pescato", x, y, z, 1, 0, false));
						break;
					}
				}
			}
		}
		return out;
	}

	private static final String[] COMIX_GOODS = {"giocattoli", "giocattoli", "dolciumi", "giocattoli", "souvenir", "giocattoli", "dolciumi", "giocattoli"};

	/** Eight stands along the avenue of the Villa, on free ground round its middle. */
	private static List<Stall> comix(Fair fair, CityData data, CityIndex index) {
		List<Stall> out = new ArrayList<>();
		it.trapanimafia.world.guide.Atlante.Meta villa = it.trapanimafia.world.guide.Atlante.get("villa_margherita");
		if (villa == null) {
			return out;
		}
		for (int r = 6; r < 60 && out.size() < COMIX_GOODS.length; r += 3) {
			for (int k = 0; k < 16 && out.size() < COMIX_GOODS.length; k++) {
				double a = Math.PI * 2 * k / 16;
				int x = villa.x() + (int) Math.round(Math.cos(a) * r), z = villa.z() + (int) Math.round(Math.sin(a) * r);
				int y = ground(data, index, x, z, 2, 1, 2, OpenGround.Where.ANYWHERE);
				if (y != Integer.MIN_VALUE && out.stream().noneMatch(s -> Math.hypot(s.x() - x, s.z() - z) < 6)) {
					int way = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? (Math.cos(a) > 0 ? 3 : 1) : (Math.sin(a) > 0 ? 0 : 2); // facing the middle
					out.add(new Stall(fair, out.size(), COMIX_GOODS[out.size()], x, y, z, way, 0, false));
				}
			}
		}
		return out;
	}

	/** Six stands in a row along the quay, on the way from the gangway to the town. */
	private static List<Stall> ashore(Fair fair, CityData data, CityIndex index) {
		double[] foot = it.trapanimafia.world.live.mare.Navigazione.gangway();
		List<Stall> out = new ArrayList<>();
		for (int along = 0; along < 60 && out.size() < SOUVENIRS.length; along++) {
			for (int side : new int[] {1, -1}) {
				int x = (int) foot[0] + side * (8 + along);
				for (int z = (int) foot[1] - 24; z > (int) foot[1] - 34 && out.size() < SOUVENIRS.length; z--) {
					int y = ground(data, index, x, z, 2, 1, 2, OpenGround.Where.ANYWHERE);
					int px = x;
					if (y != Integer.MIN_VALUE && out.stream().noneMatch(s -> Math.abs(s.x() - px) < 5)) {
						out.add(new Stall(fair, out.size(), SOUVENIRS[out.size()], x, y, z, 2, 0, false));
						break;
					}
				}
			}
		}
		return out;
	}

	public static void register() {
		Fair.register();
		SetUps.register(Fairs::tree);
		Mercati.register();
	}

	// ------------------------------------------------------------------ the weekly market

	private static List<Stall> market(Fair fair, CityData data, CityIndex index, int cx, int cz, int[] lanes) {
		List<Stall> out = new ArrayList<>();
		// from the side of the street: the food first, then the rest; the western row of a lane looks east and the eastern one west
		for (int along = -HALF; along <= HALF; along += 4) {
			for (int lane = 0; lane < lanes.length; lane++) {
				for (int row = 0; row < 2 && out.size() < MOST; row++) {
					int way = row == 0 ? 1 : 3, x = lanes[lane] + (row == 0 ? -ROW : ROW), z = cz + along + (row == 0 ? 0 : 1);
					int y = ground(data, index, x, z, way, 1, 2, OpenGround.Where.PEOPLE);
					if (y != Integer.MIN_VALUE) {
						int n = out.size(), pick = new Stall(fair, n, "", 0, 0, 0, 0, 0, false).own(5);
						out.add(new Stall(fair, n, n < 20 ? FOOD[pick % FOOD.length] : REST[pick % REST.length], x, y, z, way, lane * 2 + (along < 0 ? 0 : 1), false));
					}
				}
			}
		}
		return out;
	}

	/** The fair the weekly market is on a day: the old place or the new one. */
	public static Fair market(long day) {
		return day < MOVED ? MARKET : MARKET_SOUTH;
	}

	/** Whether the weekly market of a day stands on a piece of the map: a car park, a street. */
	public static boolean marketOn(it.trapanimafia.world.city.Polygon2 shape, long day) {
		int[] at = marketPlace(day);
		for (int dz = -HALF; dz <= HALF; dz += 4) {
			for (int dx = -9; dx <= 9; dx += 6) {
				if (shape.containsBlock(at[0] + dx, at[1] + dz)) {
					return true;
				}
			}
		}
		return false;
	}

	/** The middle of the weekly market on a day. */
	public static int[] marketPlace(long day) {
		return day < MOVED ? new int[] {MARKET_X, MARKET_Z} : new int[] {SOUTH_X, SOUTH_Z};
	}

	/** How many stalls would find room round a point, with two lanes going north and south: to choose the place (the tests). */
	static int room(CityData data, CityIndex index, int cx, int cz) {
		return market(MARKET, data, index, cx, cz, new int[] {cx - 7, cx + 6}).size();
	}

	/** The level of the ground of a stall two cells wide with some cells behind it and before it, or MIN_VALUE when it is not free. */
	private static int ground(CityData data, CityIndex index, int x, int z, int way, int behind, int before, OpenGround.Where where) {
		int r = Fair.right(way), x1 = x + Fair.dx(r), z1 = z + Fair.dz(r);
		return OpenGround.level(data, index, Math.min(Math.min(x, x1) - Fair.dx(way) * behind, Math.min(x, x1) + Fair.dx(way) * before),
				Math.min(Math.min(z, z1) - Fair.dz(way) * behind, Math.min(z, z1) + Fair.dz(way) * before),
				Math.max(Math.max(x, x1) - Fair.dx(way) * behind, Math.max(x, x1) + Fair.dx(way) * before),
				Math.max(Math.max(z, z1) - Fair.dz(way) * behind, Math.max(z, z1) + Fair.dz(way) * before), where);
	}

	static Pieces stall(Stall s) {
		String goods = s.goods().startsWith("tipico") ? "olive" : s.goods();
		boolean hung = goods.equals("abiti") || goods.equals("borse") || goods.equals("stoffe");
		return new Pieces().add(goods.equals("pesce") ? "bancarella_pesce" : (hung ? "bancarella_appesa_" : "bancarella_") + goods, s.x(), s.y() + 1, s.z(), s.way())
				.add("ombrellone_mercato_" + CLOTH[s.own(13) % CLOTH.length], s.x() - Fair.dx(s.way()), s.y() + 1, s.z() - Fair.dz(s.way()), s.way());
	}

	// ------------------------------------------------------------------ the stands of the feasts

	/** A point of a street every so many metres, between two meridians. */
	private static int[][] along(CityData data, String street, double every, int west, int east) {
		List<int[]> out = new ArrayList<>();
		for (Road r : data.roads()) {
			if (!street.equals(data.string(r.name()))) {
				continue;
			}
			double carry = every / 2;
			for (int s = 1; s < r.line().size(); s++) {
				double ax = r.line().x(s - 1) / 10.0, az = r.line().z(s - 1) / 10.0, bx = r.line().x(s) / 10.0, bz = r.line().z(s) / 10.0, l = Math.hypot(bx - ax, bz - az);
				double t = carry;
				for (; t <= l; t += every) {
					int x = (int) Math.floor(ax + (bx - ax) * t / l), z = (int) Math.floor(az + (bz - az) * t / l);
					if (x >= west && x <= east) {
						out.add(new int[] {x, z});
					}
				}
				carry = t - l;
			}
		}
		out.sort(java.util.Comparator.comparingInt(p -> p[0]));
		return out.toArray(new int[0][]);
	}

	/** A stand of calia near each point that has room for one: the nearest place, looking where there is the most room before it. */
	private static List<Stall> stands(Fair fair, CityData data, CityIndex index, int[][] points, int most) {
		List<Stall> out = new ArrayList<>();
		for (int[] p : points) {
			Stall best = null;
			if (out.size() >= most) {
				break;
			}
			for (int r = 0; r <= 12 && best == null; r++) {
				for (int dz = -r; dz <= r && best == null; dz++) {
					for (int dx = -r; dx <= r && best == null; dx++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
							continue;
						}
						for (int way = 0; way < 4 && best == null; way++) {
							int x = p[0] + dx, z = p[1] + dz, y = ground(data, index, x, z, way, 1, 3, OpenGround.Where.PEOPLE);
							if (y != Integer.MIN_VALUE && out.stream().noneMatch(s -> Math.hypot(s.x() - x, s.z() - z) < 9)) {
								best = new Stall(fair, out.size(), "calia", x, y, z, way, out.size(), false);
							}
						}
					}
				}
			}
			if (best != null) {
				out.add(best);
			}
		}
		return out;
	}

	// ------------------------------------------------------------------ Christmas

	/** Two rows of huts that look at each other, with room to walk between them and round the tree. */
	private static List<Stall> huts(Fair fair, CityData data, CityIndex index) {
		List<Stall> out = new ArrayList<>();
		for (int along = -27; along <= 27; along += 6) {
			for (int row = 0; row < 2; row++) {
				int way = row == 0 ? 2 : 0, x = SQUARE_X + along + (row == 0 ? 1 : 0), z = SQUARE_Z + (row == 0 ? -7 : 7);
				int y = ground(data, index, x, z, way, 0, 3, OpenGround.Where.PEOPLE);
				if (y != Integer.MIN_VALUE) {
					out.add(new Stall(fair, out.size(), GIFTS[out.size() % GIFTS.length], x, y, z, way, along < 0 ? 0 : 1, true));
				}
			}
		}
		return out;
	}

	/** The tree of the square: a fir nine blocks high with its lights, as long as the huts are there. */
	private static List<SetUps.SetUp> tree(long day) {
		if (!CHRISTMAS.on(day) || CHRISTMAS.stalls().isEmpty()) {
			return List.of();
		}
		int y = it.trapanimafia.world.CityTerrain.streetY(SQUARE_X, SQUARE_Z);
		return List.of(new SetUps.SetUp("natale/albero", SQUARE_X, SQUARE_Z, 6, 24, () -> fir(SQUARE_X, y + 1, SQUARE_Z)));
	}

	private static Map<net.minecraft.core.BlockPos, BlockState> fir(int x, int y, int z) {
		Pieces p = new Pieces();
		BlockState leaves = Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
		int[] reach = {0, 3, 3, 2, 2, 2, 1, 1, 1};
		for (int h = 0; h < reach.length; h++) {
			int r = reach[h];
			for (int dz = -r; dz <= r; dz++) {
				for (int dx = -r; dx <= r; dx++) {
					int d = Math.abs(dx) + Math.abs(dz);
					if (h == 0 ? d > 0 : d > r + (h % 2 == 0 ? 0 : 1) || d == 0 && h < reach.length - 1) {
						continue;
					}
					// one light every few branches, on the outside
					boolean light = d == r + (h % 2 == 0 ? 0 : 1) && Math.floorMod(dx * 3 + dz * 5 + h * 2, 7) == 0;
					p.add(h == 0 ? Blocks.SPRUCE_LOG.defaultBlockState() : light ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : leaves, x + dx, y + h, z + dz);
				}
			}
			if (h > 0 && h < reach.length - 1) {
				p.add(Blocks.SPRUCE_LOG.defaultBlockState(), x, y + h, z);
			}
		}
		p.add(Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState(), x, y + reach.length, z);
		return p.blocks();
	}
}
