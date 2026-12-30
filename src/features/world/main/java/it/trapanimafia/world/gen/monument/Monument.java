package it.trapanimafia.world.gen.monument;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.Landmark;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A monument of Trapani built by hand on its outline in OSM (TF-19, docs/studi/TRAPANI_FEDELTA_VISIVA.md section 4): a
 * building, or an area (a fountain, the theatre of the Villa), or the place round a point (a statue). It is built
 * column by column, from the data alone: every chunk builds its part of the same monument whatever the order they are
 * generated in. The plan is pure (block states as text, {@link Column}): the tests draw it without the game, and the
 * importer asks it where the main door is.
 * <p>
 * The measures come from the outline of OSM and from photographs of Wikimedia Commons, looked at and never copied; the
 * heights, where nobody has published one, are read on the photographs against the width of the front.
 */
public abstract class Monument {
	// the stone of Trapani
	protected static final String TUFO = "trapani_mafia:tufo", PIETRA = "trapani_mafia:pietra_da_taglio", ROSA = "trapani_mafia:intonaco_rosa",
			CREMA = "trapani_mafia:intonaco_crema", OCRA = "trapani_mafia:intonaco_ocra", BIANCO = "trapani_mafia:intonaco_bianco",
			LASTRE = "trapani_mafia:lastre_grigie", BASOLE = "trapani_mafia:basole", CIOTTOLI = "trapani_mafia:ciottoli",
			MAIOLICA = "trapani_mafia:maiolica_verde";
	protected static final String LISCIA = "minecraft:smooth_sandstone", COLONNA = "minecraft:bone_block[axis=y]", VETRO = "minecraft:glass",
			SBARRE = "minecraft:iron_bars", LANTERNA = "minecraft:lantern[hanging=true]", LEGNO = "minecraft:dark_oak_planks",
			SOLAIO = "minecraft:spruce_planks", AIR = Column.AIR;
	// the stone of Erice (TF-23): rubble, squared stones, the great blocks of its walls, the rock under them, its paving; the tiles of the roofs (AR-16)
	protected static final String ERICE = "trapani_mafia:pietra_erice", CONCI = "trapani_mafia:conci_erice", MASSI = "trapani_mafia:megaliti_erice",
			ROCCIA = "trapani_mafia:roccia_erice", RIQUADRI = "trapani_mafia:riquadri_erice", COPPI = "trapani_mafia:coppi",
			COPPI_VECCHI = "trapani_mafia:coppi_vecchi";
	/** The steps of a front beside it ({@link Front#t}). */
	protected static final int FAR = Front.FAR;
	/** The lamp under a ceiling that is the floor of somebody else: one in the slab would show in it. */
	protected static final String NEON = "trapani_mafia:plafoniera_neon[facing=north,lit=true]";
	/** The faces of a wall, in the order of the ways of the grid. */
	private static final String[] FACCE = {"north", "east", "south", "west"};

	/** A wall with the face that looks into a room dressed as rooms are (IN-04): calce, zoccolo, banda, piastrelle. */
	protected static String vestito(String wall, String finish, int way) {
		return wall + "[interno=" + finish + "," + FACCE[way] + "=true]";
	}

	/** A wall between two rooms, by what its faces wear to the north, east, south and west. */
	protected static String tramezzo(String[] finish) {
		return "trapani_mafia:tramezzo[east=" + finish[1] + ",north=" + finish[0] + ",south=" + finish[2] + ",west=" + finish[3] + "]";
	}

	protected final int index;
	protected final Building building;
	protected final Polygon2 shape;

	protected Monument(List<Building> buildings, int index) {
		this.index = index;
		this.building = buildings.get(index);
		this.shape = building.shape();
	}

	/** A monument that is no building of OSM, on an outline of its own. */
	protected Monument(Polygon2 shape) {
		this.index = -1;
		this.building = null;
		this.shape = shape;
	}

	/** The square of {@code half} blocks each side of the column (x, z). */
	protected static Polygon2 square(int x, int z, int half) {
		int x0 = (x - half) * 10, x1 = (x + half + 1) * 10, z0 = (z - half) * 10, z1 = (z + half + 1) * 10;
		return new Polygon2(new int[][] {{x0, x1, x1, x0}}, new int[][] {{z0, z0, z1, z1}});
	}

	/** The ground block all of it stands on: the street in front of its main door, the paving round a fountain. */
	public final int level(CityData data, it.trapanimafia.world.CityIndex cityIndex) {
		if (onCrag() || afloat()) {
			return base();
		}
		int[] e = entrance();
		return index >= 0 ? it.trapanimafia.world.CityTerrain.lotY(data, cityIndex, index, 0) : it.trapanimafia.world.CityTerrain.streetY(e[0], e[1]);
	}

	/** Fills the column of the monument at (x, z); leaves it empty where the monument has nothing. */
	protected abstract void column(int x, int z, Column out);

	/**
	 * The column of the outline where the main door opens, {x, z}: the importer gives it to the lot of the building, and
	 * the ground of the whole monument is the ground in front of it ({@link #level}). For what is no building, a column
	 * beside it, at whose level it stands.
	 */
	public abstract int[] entrance();

	/** Whether somebody may have their home in it. */
	public boolean abitato() {
		return true;
	}

	/** Whether the door that OSM has at (x, z), other than the main one, is kept as a plain way in: not in the middle of a front drawn by hand. */
	public boolean keepsDoor(int x, int z) {
		return true;
	}

	/** Where whoever works in it stands, on the paving of its door: {x, z, the way they look: 0 north, 1 east, 2 south, 3 west}. */
	public List<int[]> posts() {
		return List.of();
	}

	/** Where who comes waits: {x, z, the way they look, 1 for a seat}. */
	public List<int[]> guests() {
		return List.of();
	}

	/** The column of the monument at (x, z), from an empty one. */
	public final Column plan(int x, int z, Column out) {
		column(x, z, out.reset());
		return out;
	}

	/**
	 * Whether the ground of the column is the monument's: its floor, its courtyards. What is inside the building of OSM and
	 * is not covered (the plateau of a castle in ruins) stays open ground, on the natural terrain.
	 */
	public boolean covers(int x, int z) {
		return inside(x, z);
	}

	/** Other buildings of OSM the plan draws too, by their index. */
	public int[] also() {
		return new int[0];
	}

	/**
	 * How high the natural ground of the column is over the level the monument stands on (less than 0 below it): what a
	 * castle that follows its rock measures its walls from. The same terrain the generator builds.
	 */
	protected final int ground(int x, int z) {
		return terrain(x, z) - base();
	}

	/** The ground block the plan is measured from, for a monument that follows the terrain ({@link #level} gives it back). */
	protected int base() {
		int[] e = entrance();
		return terrain(e[0], e[1]);
	}

	/** The ground block of the natural terrain (CityTerrain without the game, for the importer). */
	protected static int terrain(int x, int z) {
		return it.trapanimafia.world.TerrainModel.groundBlock(x + 0.5, z + 0.5);
	}

	/** Whether the monument follows the terrain of its crag instead of the street before its door. */
	public boolean onCrag() {
		return false;
	}

	/** Whether it floats: its heights are counted from the surface of the sea, and the water under it stays water. */
	public boolean afloat() {
		return false;
	}

	/** Whether the plan takes the whole building of OSM; otherwise the rest is built like any other, with its lots and their doors. */
	public boolean whole() {
		return true;
	}

	/** One of many small things of a kind (a bust, a stone, a tower of the walls): the autotest looks at one of them, not at all. */
	public boolean minor() {
		return false;
	}

	/** How far from its outline the monument reaches, in blocks (steps, balconies). */
	public int margin() {
		return 3;
	}

	/** The name on the plaque where OSM has another one, or null. */
	public String title() {
		return null;
	}

	/** The words on the plaque beside the main door: the title, unless the palace houses an office whose plaque says its name (phase 13 [9]). */
	public String plaqueText() {
		return title();
	}

	/** Where the marble plaque with its name hangs: {x, height, z} of its cell and the facing; null for none. */
	public Plaque plaque() {
		return null;
	}

	public record Plaque(int x, int y, int z, String facing) {
	}

	/** A plaque on the first wall met {@code s} blocks from the middle of a front, coming from the street. */
	protected final Plaque plaqueOn(Front front, double s, int y) {
		Column c = new Column();
		for (int t = -4; t <= 2; t++) {
			int[] wall = front.column(s, t);
			if (plan(wall[0], wall[1], c).solid(y)) {
				int[] cell = front.column(s, t - 1);
				return new Plaque(cell[0], y, cell[1], front.out);
			}
		}
		return null;
	}

	/** The building it is built on, or -1. */
	public final int index() {
		return index;
	}

	public final Building building() {
		return building;
	}

	public final Landmark landmark() {
		return building == null ? Landmark.NONE : building.landmark();
	}

	/** The name the previews and the checks use. */
	public String name() {
		return (landmark() != Landmark.NONE ? landmark().name() : getClass().getSimpleName()).toLowerCase(java.util.Locale.ROOT);
	}

	public int minX() {
		return Math.floorDiv(shape.minX, 10) - margin();
	}

	public int maxX() {
		return Math.floorDiv(shape.maxX, 10) + margin();
	}

	public int minZ() {
		return Math.floorDiv(shape.minZ, 10) - margin();
	}

	public int maxZ() {
		return Math.floorDiv(shape.maxZ, 10) + margin();
	}

	// ------------------------------------------------------------------ the outline

	/** Whether the middle of the column is inside the outline. */
	protected final boolean inside(int x, int z) {
		return shape.containsBlock(x, z);
	}

	/** Whether the column is inside the outline and on its edge (a side neighbour is outside). */
	protected final boolean edge(int x, int z) {
		return inside(x, z) && !(inside(x - 1, z) && inside(x + 1, z) && inside(x, z - 1) && inside(x, z + 1));
	}

	/** How far from the outline the middle of the column is, in blocks. */
	protected final double distance(int x, int z) {
		return shape.distanceToEdge(x * 10.0 + 5, z * 10.0 + 5) / 10.0;
	}

	/** Corner {@code k} of the outline, in blocks. */
	protected final double[] corner(int k) {
		return new double[] {shape.ringX(0)[k] / 10.0, shape.ringZ(0)[k] / 10.0};
	}

	/** The corner of the outline nearest to a point: the plans name the corners by where they are, not by their order. */
	protected final double[] cornerNear(double x, double z) {
		double[] best = corner(0);
		for (int k = 1; k < shape.ringX(0).length; k++) {
			double[] c = corner(k);
			if (Math.hypot(c[0] - x, c[1] - z) < Math.hypot(best[0] - x, best[1] - z)) {
				best = c;
			}
		}
		return best;
	}

	/** The frame of a front between the corners nearest to two points, left and right as seen from the street. */
	protected final Frame frame(double leftX, double leftZ, double rightX, double rightZ, double depth) {
		double[] l = cornerNear(leftX, leftZ), r = cornerNear(rightX, rightZ);
		return Frame.of(l[0], l[1], r[0], r[1], depth);
	}

	protected static int hash(int x, int z, int salt) {
		int h = x * 73428767 ^ z * 912931 ^ salt * 42317861;
		return (h ^ h >>> 13) & 0x7FFFFFFF;
	}

	// ------------------------------------------------------------------ the pieces

	/**
	 * A round piece three blocks wide on a front (a dial, a rose window), its middle {@code s} blocks from the middle of
	 * the front at height {@code y}: {@code plate} behind it, null for none, the nine parts of the piece before it. The
	 * parts are numbered as MultiArredoBlock places them: from the lower row up, each from the right as seen from the street.
	 *
	 * @param proud how many blocks before the wall the piece stands: 1 on the wall, 0 in its thickness
	 */
	protected static void round(Front front, int x, int z, double s, int y, int proud, String id, String plate, Column out) {
		double k = front.s(x, z) - front.snap(s);
		int t = front.depth(x, z) - front.plane(s) + proud;
		if (front.t(x, z) == FAR || Math.abs(k) > 1.01 || t != 0 && (t != 1 || plate == null)) {
			return;
		}
		for (int row = -1; row <= 1; row++) {
			out.set(y + row, t == 1 ? plate : id + "[facing=" + front.out + ",part=" + ((row + 1) * 3 + 1 - (int) Math.round(k)) + "]");
		}
	}

	/** A statue of plain draped stone, two blocks tall, that looks towards {@code facing}. */
	protected static void statue(Column c, int y, String facing) {
		c.set(y, "trapani_mafia:statua_nicchia[facing=" + facing + ",part=0]").set(y + 1, "trapani_mafia:statua_nicchia[facing=" + facing + ",part=1]");
	}

	protected static String urn(String facing) {
		return "trapani_mafia:urna_pietra[facing=" + facing + "]";
	}

	/** The stairs, the slab or the low wall of a block: the game and the mod name them in different ways. */
	private static String piece(String block, String game, String mod) {
		return block + (block.startsWith("trapani_mafia:") ? mod : game);
	}

	protected static String stairs(String block, String facing, boolean upsideDown) {
		return piece(block, "_stairs", "_scala") + "[facing=" + facing + ",half=" + (upsideDown ? "top" : "bottom") + "]";
	}

	/** The outer corner of two flights of steps, or of two slopes, that go up towards {@code a} and towards {@code b}. */
	protected static String outer(String block, String a, String b, boolean upsideDown) {
		String left = switch (a) {
			case "north" -> "west";
			case "west" -> "south";
			case "south" -> "east";
			default -> "north";
		};
		return stairs(block, a, upsideDown).replace("]", ",shape=" + (b.equals(left) ? "outer_left" : "outer_right") + "]");
	}

	/** A moulding of smooth stone under what stands out of a front: an upside-down step against the wall towards {@code wall}. */
	protected static String mould(String wall) {
		return stairs("minecraft:smooth_sandstone", wall, true);
	}

	protected static String slab(String block, boolean top) {
		return piece(block, "_slab", "_lastra") + "[type=" + (top ? "top" : "bottom") + "]";
	}

	/**
	 * A roof of round tiles that has risen {@code halves} half blocks over the bottom of the block at {@code y}: whole blocks,
	 * and on them a half slab when they are odd, so that a gentle slope goes up half a block at a time.
	 *
	 * @param alongX whether the channels run along the x axis, the way the rain goes down
	 * @param under  what shows under the tiles at the gable
	 */
	protected static void tiled(Column c, int y, int halves, boolean alongX, String tiles, String under) {
		int whole = halves / 2;
		String axis = alongX ? "axis=x" : "axis=z";
		c.fill(y, y + whole - 2, under);
		if (whole > 0) {
			c.set(y + whole - 1, tiles + "[" + axis + "]");
		}
		if (halves % 2 != 0) {
			c.set(y + whole, tiles + "_lastra[" + axis + ",type=bottom]");
		}
	}

	protected static String cap() {
		return slab("minecraft:smooth_sandstone", false);
	}

	protected static String door(String wood, String facing, boolean lower, boolean rightHinge) {
		return "minecraft:" + wood + "_door[facing=" + facing + ",half=" + (lower ? "lower" : "upper") + ",hinge=" + (rightHinge ? "right" : "left") + "]";
	}

	/** A leaf of a door that opens onto {@code out}; {@code s} blocks from its middle, to the right as seen from outside. */
	protected static Column leaf(Column c, int y, String out, double s) {
		// seen from inside, looking out, the right-hand leaf is the one on the left of the street
		return c.set(y, door("dark_oak", out, true, s < 0)).set(y + 1, door("dark_oak", out, false, s < 0));
	}

	/** Iron bars joined along a line that runs on the z axis or on the x axis. */
	protected static String bars(boolean alongZ) {
		return alongZ ? "minecraft:iron_bars[north=true,south=true]" : "minecraft:iron_bars[east=true,west=true]";
	}

	/** A balustrade of sandstone joined to the sides where {@code joined} says there is more of it (north, south, west, east). */
	protected static String balustrade(boolean n, boolean s, boolean w, boolean e) {
		return lowWall("minecraft:sandstone", n, s, w, e);
	}

	/** The low wall of a block joined to the sides where there is more of it. */
	protected static String lowWall(String block, boolean n, boolean s, boolean w, boolean e) {
		boolean straight = n && s && !w && !e || w && e && !n && !s;
		return piece(block, "_wall", "_muretto") + "[north=" + (n ? "low" : "none") + ",south=" + (s ? "low" : "none") + ",west=" + (w ? "low" : "none")
				+ ",east=" + (e ? "low" : "none") + ",up=" + !straight + "]";
	}

	/** The same along a straight line. */
	protected static String balustrade(boolean alongZ) {
		return balustrade(alongZ, alongZ, !alongZ, !alongZ);
	}

	/** Whether a round arch is open at height {@code y}, {@code d} blocks from its middle: straight up to {@code spring}, then a half circle. */
	protected static boolean arch(double d, double half, int spring, int y) {
		d = Math.abs(d);
		return d <= half && (y <= spring || (y - spring - 0.35) * (y - spring - 0.35) + d * d <= (half + 0.25) * (half + 0.25));
	}

	/**
	 * A stair round a square pillar, sunwise as one climbs, on the ring two blocks from the middle: from the corner to the
	 * south-east three steps to a side and a landing at each corner, twelve blocks a turn. It starts on the paving at
	 * {@code foot} and comes out at {@code top}, whose floor it leaves open over the last steps.
	 *
	 * @param start the corner it starts from: 0 north-west, 1 north-east, 2 south-east, 3 south-west
	 */
	protected static void spiral(int dx, int dz, int foot, int top, int start, String stone, Column c) {
		if (Math.max(Math.abs(dx), Math.abs(dz)) != 2) {
			return;
		}
		// the sides from the north-western corner: east along the north, south along the east, west along the south, north along the west
		int side = dz == -2 && dx < 2 ? 0 : dx == 2 && dz < 2 ? 1 : dz == 2 && dx > -2 ? 2 : 3;
		int step = side == 0 ? dx + 2 : side == 1 ? dz + 2 : side == 2 ? 2 - dx : 2 - dz; // 0 on the landing
		String facing = new String[] {"east", "south", "west", "north"}[side];
		int gained = Math.floorMod(side - start, 4) * 3 + step; // the paving it has reached, over the foot
		for (int y = foot + gained; y <= top; y += 12) {
			if (step == 0) {
				if (y > foot) {
					c.set(y, stone);
				}
			} else {
				c.set(y, stairs(stone, facing, false));
				if (y - 1 > foot) {
					c.set(y - 1, stairs(stone, opposite(facing), true));
				}
			}
			if (y + 3 > top && y < top) {
				c.set(top, AIR); // the head of whoever comes up
			}
			if (step == 0 && y - 1 > foot + 3) {
				c.set(y - 1, LANTERNA);
			}
		}
	}

	protected static String opposite(String facing) {
		return switch (facing) {
			case "north" -> "south";
			case "south" -> "north";
			case "west" -> "east";
			default -> "west";
		};
	}

	// ------------------------------------------------------------------ the monuments of the city

	private record City(List<Monument> list, Map<Integer, Monument> byBuilding) {
	}

	private static final Derivato<City> KEPT = new Derivato<>((data, index) -> find(data));

	private static City city(CityData data) {
		return KEPT.of(data);
	}

	private static City find(CityData data) {
		List<Monument> list = new ArrayList<>(all(data.buildings()));
		Map<Integer, Monument> by = new HashMap<>();
		for (Monument m : list) {
			by.put(m.index(), m);
			for (int b : m.also()) {
				by.put(b, m);
			}
		}
		addPlaces(data, list);
		if (data.city()) {
			// the cableway of Erice: the upper station on an outline of its own, the pylons
			FuniviaMonte monte = new FuniviaMonte(data);
			list.add(monte);
			for (int b : monte.also()) {
				by.put(b, monte); // the small building of the map it stands on
			}
			for (it.trapanimafia.world.live.funivia.Linea.Pilone p : it.trapanimafia.world.live.funivia.Linea.PILONI) {
				list.add(new Pilone(p));
			}
		}
		addHeaps(data, list);
		ZonaMilitare.add(data, list);
		CampoManovra.add(data, list);
		SezioneTiro.add(data, list);
		CampoPiattelli.add(data, list);
		CasaMaestrale.add(data, list);
		ServizioDipendenze.add(data, list);
		if (data.city()) {
			Porto.add(data, list);
			list.add(new PiazzaleAbate()); // the forecourt of the hospital of Casa Santa
			// the confiscated concrete works, an invention, in an industrial lot with no name
			list.add(new Calcestruzzi());
		} else {
			Campestre.add(data, list);
		}
		return new City(List.copyOf(list), Map.copyOf(by));
	}

	/** The monuments of a list of buildings that have a plan of their own. */
	public static List<Monument> all(List<Building> buildings) {
		List<Monument> found = new ArrayList<>();
		for (int b = 0; b < buildings.size(); b++) {
			Monument m = of(buildings, b);
			if (m != null) {
				found.add(m);
			}
		}
		return List.copyOf(found);
	}

	/** The Venus of the fish market, built with the square (FishMarket). */
	private static final long VENERE = 560965305L;

	/** The fountains, the statue of the square and the places of the Villa, which are no buildings: by their reference in OSM. */
	private static void addPlaces(CityData data, List<Monument> list) {
		for (it.trapanimafia.world.city.CityFeatures.Area a : data.areas()) {
			if (a.osmRef() == FontanaTritone.OSM) {
				list.add(new FontanaTritone(a.shape()));
			} else if (a.osmRef() == Laghetto.OSM) {
				list.add(new Laghetto(a.shape()));
			} else if (a.osmRef() == FontanaLucatelli.SQUARE) {
				list.add(new FontanaLucatelli());
			}
		}
		for (it.trapanimafia.world.city.CityFeatures.Poi p : data.pois()) {
			if (p.osmRef() == FontanaSaturno.OSM) {
				list.add(new FontanaSaturno(p.blockX(), p.blockZ()));
			} else if (p.osmRef() == Garibaldi.OSM) {
				list.add(new Garibaldi(p.blockX(), p.blockZ()));
			} else if (p.osmRef() == StatuaRe.OSM) {
				list.add(new StatuaRe(p.blockX(), p.blockZ()));
			} else if (PortaErice.of(p) != null) {
				list.add(PortaErice.of(p));
			} else if (p.kind() == it.trapanimafia.world.city.CityEnums.PoiKind.WINDMILL) {
				list.add(Mulino.of(data, p));
			} else if (p.osmRef() != FontanaTritone.OSM && p.osmRef() != Laghetto.OSM && p.osmRef() != VENERE) {
				Memoria memoria = Memoria.of(data, p);
				if (memoria != null) {
					list.add(memoria);
				}
				Chiosco kiosk = Chiosco.of(data, p);
				if (kiosk != null) {
					list.add(kiosk);
				}
			}
		}
		for (it.trapanimafia.world.city.CityFeatures.Road r : data.roads()) {
			if (r.osmRef() == it.trapanimafia.world.gen.HarbourWorks.SMALL_DOCK) {
				list.add(new BacinoGalleggiante(r.line()));
			} else if (r.osmRef() == TeatroVilla.OSM) {
				list.add(new TeatroVilla(r.line()));
			} else if (r.osmRef() == ArcoVescovado.OSM) {
				list.add(new ArcoVescovado(data));
			} else if (r.osmRef() == FontanaOcchio.OSM) {
				list.add(FontanaOcchio.of(r.line()));
			} else if (PortaErice.of(r) != null) {
				list.add(PortaErice.of(r));
			}
		}
	}

	/** The heaps of salt of the salt pans, where SaltWorks has them. */
	private static void addHeaps(CityData data, List<Monument> list) {
		int number = 0;
		for (it.trapanimafia.world.gen.SaltWorks.Heap h : it.trapanimafia.world.gen.SaltPans.of(data).works(data).heaps()) {
			list.add(new Cumulo(h, ++number));
		}
	}

	/** The monuments of the city data that have a plan of their own. */
	public static List<Monument> all(CityData data) {
		return city(data).list();
	}

	/** The monuments that reach the rectangle of blocks. */
	public static List<Monument> near(CityData data, int x0, int z0, int x1, int z1) {
		List<Monument> near = new ArrayList<>(1);
		for (Monument m : all(data)) {
			if (m.minX() <= x1 && m.maxX() >= x0 && m.minZ() <= z1 && m.maxZ() >= z0) {
				near.add(m);
			}
		}
		return near;
	}

	/** The monument that draws building {@code b}, or null when it is built like any other. */
	public static Monument ofBuilding(CityData data, int b) {
		return city(data).byBuilding().get(b);
	}

	/** The plan of a building, or null when it is built like any other. */
	private static Monument of(List<Building> buildings, int b) {
		return switch (buildings.get(b).landmark()) {
			case PALAZZO_SENATORIO -> new PalazzoSenatorio(buildings, b);
			case TORRE_OROLOGIO -> new TorreOrologio(buildings, b);
			case CATTEDRALE_SAN_LORENZO -> new Cattedrale(buildings, b);
			case COLOMBAIA -> new Colombaia(buildings, b);
			case CHIESA_PURGATORIO -> new Purgatorio(buildings, b);
			case CHIESA_COLLEGIO_GESUITI -> new Collegio(buildings, b);
			case SANTUARIO_ANNUNZIATA -> new Annunziata(buildings, b);
			case CHIESA_SANT_AGOSTINO -> Capanna.santAgostino(buildings, b);
			case CHIESA_SAN_DOMENICO -> buildings.get(b).shape().minX < 0 ? Capanna.sanDomenico(buildings, b) : null; // not the one of Erice
			case CHIESA_SAN_FRANCESCO -> new SanFrancesco(buildings, b);
			case PALAZZO_GIUDECCA -> new Giudecca(buildings, b);
			case LAZZARETTO -> new Lazzaretto(buildings, b);
			case NONE -> unnamed(buildings, b);
			default -> null;
		};
	}

	/** The monuments without a name among the landmarks of the importer, by their reference in OSM. */
	private static Monument unnamed(List<Building> buildings, int b) {
		long ref = buildings.get(b).osmRef();
		return ref == SanPietro.OSM ? new SanPietro(buildings, b)
				: ref == SantaMariaDiGesu.OSM ? new SantaMariaDiGesu(buildings, b)
				: ref == PalazzoPoste.OSM ? new PalazzoPoste(buildings, b)
				: ref == PalazzoDAli.OSM ? new PalazzoDAli(buildings, b)
				: ref == Stazione.OSM ? new Stazione(buildings, b)
				: ref == Terminal.OSM ? new Terminal(buildings, b)
				: ref == Vele.OSM ? new Vele(buildings, b)
				: ref == Casina.OSM ? new Casina(buildings, b)
				: PalazzoVisto.of(buildings, b) != null ? PalazzoVisto.of(buildings, b)
				: ref == Questura.OSM ? new Questura(buildings, b)
				: ref == CasermaMilo.OSM ? new CasermaMilo(buildings, b)
				: ref == PiantaPronto.OSM ? new ProntoSoccorso(buildings, b)
				: ref == StazioneMarittima.OSM ? new StazioneMarittima(buildings, b)
				: ref == PalazzoLucatelli.OSM ? new PalazzoLucatelli(buildings, b)
				: ref == PalazzoTrifore.OSM ? new PalazzoTrifore(buildings, b)
				: ref == PalazzoMilo.OSM ? new PalazzoMilo(buildings, b)
				: ref == PalazzoMorana.OSM ? new PalazzoMorana(buildings, b)
				: ref == Voliere.OSM ? new Voliere(buildings, b)
				: ref == CastelloVenere.OSM ? new CastelloVenere(buildings, b)
				: ref == TorriBalio.OSM ? new TorriBalio(buildings, b)
				: ref == TorrettaPepoli.OSM ? new TorrettaPepoli(buildings, b)
				: ref == DuomoErice.OSM ? new DuomoErice(buildings, b)
				: ref == TorreFederico.OSM ? new TorreFederico(buildings, b)
				: ref == SanGiovanniErice.OSM ? new SanGiovanniErice(buildings, b)
				: ref == MuseoSale.OSM ? new MuseoSale(buildings, b)
				: ref == Palasport.OSM ? new Palasport(buildings, b)
				: ref == FuniviaValle.OSM ? new FuniviaValle(buildings, b)
				: ref == Chiosco.STAND ? Chiosco.of(buildings, b)
				: Lido.of(buildings, b) != null ? Lido.of(buildings, b)
				: ref == BacinoGalleggiante.OSM ? new BacinoGalleggiante(buildings, b)
				: ChiesaErice.of(buildings, b) != null ? ChiesaErice.of(buildings, b)
				: TorreMura.of(buildings, b) != null ? TorreMura.of(buildings, b)
				: Bastione.of(buildings, b);
	}
}
