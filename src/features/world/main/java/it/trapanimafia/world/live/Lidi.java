package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.world.Beaches;
import it.trapanimafia.world.Beaches.Beach;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Building;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.monument.Lido;
import it.trapanimafia.world.signals.Premises;
import it.trapanimafia.world.signals.Premises.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The beaches in summer (E-59…E-63). Before the huts that the map has on the sand of San Giuliano, and at the bathing establishment it
 * has under the Mura, the lidi put up their rows of umbrellas with two sunbeds each, the bathing huts, the walkway down to the water,
 * the shower, the lifeguard's chair with the red boat and the flag that tells how the sea is; the umbrellas are opened in the morning
 * and rolled up in the evening. On the rest of the sand, which is free, people bring their own umbrella and towels and take them home.
 * When the maestrale blows the flag is red and the umbrellas stay shut. The rest of the year there is only the sand.
 * <p>
 * Where everything stands follows from the shape of the beach; the names and the colours of the lidi are not those of any real one.
 */
public final class Lidi {
	public static final double OPENS = 8.4, CLOSES = 19.5;
	/** From one umbrella to the next along the shore, and from one row to the other. */
	private static final double ALONG = 3.6, ROWS = 3.8;
	private static final String[] CANVAS = {"blu", "giallo", "verde", "rosso", "arancio"}, TOWELS = {"righe", "onde", "sole", "pesci"}, HUTS = {"azzurra", "gialla", "verde"};

	/** One umbrella and what lies beside it: {x, z} of each thing. Ground level under all of them. */
	private record Umbrella(int number, int x, int z, int y, int way, String canvas, List<int[]> beds) {
	}

	/** One thing that stands there all summer. */
	private record Fixed(String name, Supplier<Map<BlockPos, BlockState>> blocks, int x, int z) {
	}

	/** A stretch of sand, known by a column of it: a lido, or a piece of the free beach. */
	public static final class Stretch {
		public final int number, x, z;
		/** Whether it is a lido, with its umbrellas in rows. */
		public final boolean lido;
		/** The side the sea is on: 0 north, 1 east, 2 south, 3 west. */
		public final int way;
		/** Where the lifeguard stands, null for the free beach. */
		public final Spot post;
		private final List<Umbrella> umbrellas;
		private final List<Fixed> fixed;
		private final List<Spot> shore;

		private Stretch(int number, int x, int z, boolean lido, int way, Spot post, List<Umbrella> umbrellas, List<Fixed> fixed, List<Spot> shore) {
			this.number = number;
			this.x = x;
			this.z = z;
			this.lido = lido;
			this.way = way;
			this.post = post;
			this.umbrellas = umbrellas;
			this.fixed = fixed;
			this.shore = shore;
		}

		private String id(String what) {
			return "spiaggia/" + number + "/" + what;
		}

		public int umbrellas() {
			return umbrellas.size();
		}
	}

	private record Known(CityData data, List<Stretch> stretches) {
	}

	private static volatile List<Lido> huts;
	private static final java.util.function.Function<CityData, List<Lido>> HUTS_ON_SAND = data -> {
		List<Lido> all = huts;
		if (all == null) {
			huts = all = it.trapanimafia.world.gen.monument.Monument.all(data).stream().filter(m -> m instanceof Lido).map(m -> (Lido) m).toList();
		}
		return all;
	};

	private static volatile Known known;

	private Lidi() {
	}

	public static void register() {
		SetUps.register(Lidi::setUps);
		Premises.open(Lidi::at);
	}

	/** Every stretch of the beaches. */
	public static List<Stretch> all() {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? List.of() : all(city.data(), city.index());
	}

	static List<Stretch> all(CityData data, CityIndex index) {
		Known k = known;
		if (k == null || k.data != data) {
			synchronized (Lidi.class) {
				k = known;
				if (k == null || k.data != data) {
					known = k = new Known(data, new Plan(data, index).make());
				}
			}
		}
		return k.stretches;
	}

	/** Whether people bathe on a day: the season, and no maestrale. */
	public static boolean bathing(long day) {
		return DailyEvents.bathing(day) && CityWeather.of(day) != CityWeather.Wind.MAESTRALE;
	}

	// ------------------------------------------------------------------ where everything stands

	private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

	private static final class Plan {
		private final CityData data;
		private final CityIndex index;
		private final Set<Long> taken = new HashSet<>();
		private final List<Stretch> out = new ArrayList<>();
		private Beach beach;

		Plan(CityData data, CityIndex index) {
			this.data = data;
			this.index = index;
		}

		private static long key(int x, int z) {
			return (long) x << 32 | z & 0xFFFFFFFFL;
		}

		/** Dry sand with nothing on it. */
		private boolean free(int x, int z) {
			return beach.inland(x, z) > 2.5 && !taken.contains(key(x, z)) && OpenGround.free(data, index, x, z, OpenGround.Where.ANYWHERE)
					&& HUTS_ON_SAND.apply(data).stream().noneMatch(h -> h.takes(x, z));
		}

		/** Takes some cells when they are all free and level; their level, or MIN_VALUE. */
		private int take(int[]... cells) {
			int level = Integer.MIN_VALUE;
			for (int[] c : cells) {
				int y = CityTerrain.groundY(c[0], c[1]);
				if (!free(c[0], c[1]) || level != Integer.MIN_VALUE && y != level) {
					return Integer.MIN_VALUE;
				}
				level = y;
			}
			for (int[] c : cells) {
				taken.add(key(c[0], c[1]));
			}
			return level;
		}

		/** The way down to the water from a point: {dx, dz, how far}; null when it is not on the sand. */
		private double[] down(double x, double z) {
			int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
			double least = beach.inland(cx, cz);
			if (least < 0) {
				return null;
			}
			for (int step = 0; step < 200 && least > 1; step++) {
				int bx = cx, bz = cz;
				for (int dz = -3; dz <= 3; dz++) {
					for (int dx = -3; dx <= 3; dx++) {
						double d = beach.inland(cx + dx, cz + dz);
						if (d >= 0 && d < least) {
							least = d;
							bx = cx + dx;
							bz = cz + dz;
						}
					}
				}
				if (bx == cx && bz == cz) {
					break;
				}
				cx = bx;
				cz = bz;
			}
			double dx = cx + 0.5 - x, dz = cz + 0.5 - z, far = Math.hypot(dx, dz);
			return far < 1 ? null : new double[] {dx / far, dz / far, far};
		}

		List<Stretch> make() {
			for (Beach b : Beaches.of(data)) {
				beach = b;
				List<double[]> houses = new ArrayList<>();
				for (Building h : data.buildings()) {
					double x = (h.shape().minX + h.shape().maxX) / 20.0, z = (h.shape().minZ + h.shape().maxZ) / 20.0;
					if (b.area.shape().contains(x * 10, z * 10)) {
						houses.add(new double[] {x, z});
					}
				}
				for (Poi p : data.pois()) {
					if (p.kind() == PoiKind.BEACH_RESORT && b.area.shape().contains(p.xDm(), p.zDm())) {
						houses.add(new double[] {p.xDm() / 10.0, p.zDm() / 10.0});
					}
				}
				houses.sort(Comparator.comparingDouble(h -> h[0]));
				for (int k = 0; k < houses.size(); k++) {
					double room = 26;
					for (double[] other : houses) {
						if (other != houses.get(k)) {
							room = Math.min(room, Math.hypot(other[0] - houses.get(k)[0], other[1] - houses.get(k)[1]) / 2 - 2.5);
						}
					}
					lido(houses.get(k), room);
				}
				open();
			}
			return List.copyOf(out);
		}

		/** @param room how far on each side it goes */
		private void lido(double[] hut, double room) {
			// the hut itself is no sand: from the first step out of it
			double[] down = null;
			double hx = hut[0], hz = hut[1];
			for (double r = 0; r < 14 && down == null; r += 1.5) {
				for (int k = 0; k < 16 && down == null; k++) {
					double x = hut[0] + r * Math.cos(k * Math.PI / 8), z = hut[1] + r * Math.sin(k * Math.PI / 8);
					down = down(x, z);
					hx = x;
					hz = z;
				}
			}
			if (down == null || down[2] < 14) {
				return;
			}
			double sx = down[0], sz = down[1], far = down[2], wx = hx + sx * far, wz = hz + sz * far, ax = -sz, az = sx;
			int n = out.size(), way = Math.abs(sx) > Math.abs(sz) ? sx > 0 ? 1 : 3 : sz > 0 ? 2 : 0, rx = -DZ[way], rz = DX[way];
			int own = (int) Math.floorMod(CityHash.mix(n * 7919L + beach.number), 1000);
			String canvas = CANVAS[n % CANVAS.length], paint = HUTS[own % HUTS.length];
			List<Fixed> fixed = new ArrayList<>();
			// the walkway, from the hut almost to the water
			List<int[]> boards = new ArrayList<>();
			int px = Integer.MIN_VALUE, pz = 0;
			for (double t = 3; t < far - 3; t += 0.25) {
				int x = (int) Math.floor(hx + sx * t), z = (int) Math.floor(hz + sz * t);
				if (px != Integer.MIN_VALUE && x != px && z != pz && free(x, pz)) {
					taken.add(key(x, pz));
					boards.add(new int[] {x, pz});
				}
				if ((x != px || z != pz) && free(x, z)) {
					taken.add(key(x, z));
					boards.add(new int[] {x, z});
				}
				px = x;
				pz = z;
			}
			if (!boards.isEmpty()) {
				int[] first = boards.getFirst();
				fixed.add(new Fixed("passerella", () -> {
					Pieces p = new Pieces();
					boards.forEach(c -> p.add("pedana_lido", c[0], CityTerrain.groundY(c[0], c[1]) + 1, c[1], way));
					return p.blocks();
				}, first[0], first[1]));
			}
			// the lifeguard near the water, with the flag and the boat
			Spot post = null;
			for (double side : new double[] {4, -4, 7, -7}) {
				int x = (int) Math.floor(wx - sx * 5 + ax * side), z = (int) Math.floor(wz - sz * 5 + az * side);
				int y = take(new int[][] {{x, z}, {x + rx, z + rz}, {x + 2 * rx, z + 2 * rz}});
				if (y != Integer.MIN_VALUE) {
					post = new Spot(x + rx, y + 1, z + rz, way, false);
					fixed.add(new Fixed("torretta", () -> new Pieces().add("torretta_bagnino", x, y + 1, z, way).blocks(), x, z));
					fixed.add(new Fixed("bandiera", null, x + 2 * rx, z + 2 * rz));
					break;
				}
			}
			for (double side : new double[] {-9, 9, -12, 12}) {
				int x = (int) Math.floor(wx - sx * 8 + ax * side), z = (int) Math.floor(wz - sz * 8 + az * side);
				int[][] cells = new int[6][];
				for (int k = 0; k < 6; k++) {
					cells[k] = new int[] {x + rx * (k % 2) + DX[way] * (k / 2), z + rz * (k % 2) + DZ[way] * (k / 2)};
				}
				int y = take(cells);
				if (y != Integer.MIN_VALUE) {
					fixed.add(new Fixed("pattino", () -> new Pieces().add("pattino_salvataggio", x, y + 1, z, way).blocks(), x, z));
					break;
				}
			}
			// the huts in a row and the shower, on either side of the house
			row:
			for (double side : new double[] {12, -12, 15, -15}) {
				for (int length = 7; length >= 4; length--) {
					int x = (int) Math.floor(hx + ax * side - rx * (length / 2.0)), z = (int) Math.floor(hz + az * side - rz * (length / 2.0));
					int[][] cells = new int[length][];
					for (int k = 0; k < length; k++) {
						cells[k] = new int[] {x + rx * k, z + rz * k};
					}
					int y = take(cells);
					if (y != Integer.MIN_VALUE) {
						int many = length;
						fixed.add(new Fixed("cabine", () -> {
							Pieces p = new Pieces();
							for (int k = 0; k < many; k++) {
								p.add("cabina_lido_" + paint, x + rx * k, y + 1, z + rz * k, way);
							}
							return p.blocks();
						}, x, z));
						break row;
					}
				}
			}
			for (double side : new double[] {-7, 7, -10, 10}) {
				int x = (int) Math.floor(hx + ax * side + sx * 4), z = (int) Math.floor(hz + az * side + sz * 4);
				int y = take(new int[][] {{x, z}});
				if (y != Integer.MIN_VALUE) {
					fixed.add(new Fixed("doccia", () -> new Pieces().add("doccia_lido", x, y + 1, z, way).blocks(), x, z));
					break;
				}
			}
			// the rows of umbrellas, parallel to the shore
			List<Umbrella> umbrellas = new ArrayList<>();
			for (int row = 0; row < 4; row++) {
				double back = 9.5 + ROWS * row;
				if (back > far - 7) {
					break;
				}
				for (int k = 0; (k / 2) * ALONG + 3 < room; k++) {
					double side = (k % 2 == 0 ? 1 : -1) * (3 + ALONG * (k / 2));
					int x = (int) Math.floor(wx - sx * back + ax * side), z = (int) Math.floor(wz - sz * back + az * side);
					if (beach.inland(x, z) < 6) {
						continue;
					}
					umbrella(umbrellas, x, z, way, rx, rz, canvas);
				}
			}
			out.add(new Stretch(n, boards.isEmpty() ? (int) Math.floor(hx) : boards.getFirst()[0], boards.isEmpty() ? (int) Math.floor(hz) : boards.getFirst()[1], true, way, post,
					List.copyOf(umbrellas), List.copyOf(fixed), shore(wx - sx * 1.5, wz - sz * 1.5, way, room)));
		}

		/** An umbrella with a sunbed on each side, its foot towards the sea. */
		private void umbrella(List<Umbrella> list, int x, int z, int way, int rx, int rz, String canvas) {
			int[] l = {x - rx, z - rz}, r = {x + rx, z + rz};
			int y = take(new int[][] {{x, z}, l, {l[0] + DX[way], l[1] + DZ[way]}, r, {r[0] + DX[way], r[1] + DZ[way]}});
			if (y != Integer.MIN_VALUE) {
				list.add(new Umbrella(list.size(), x, z, y, way, canvas, List.of(l, r)));
			}
		}

		/** Where one stands with the feet in the water, along the edge of it. */
		private List<Spot> shore(double x, double z, int way, double room) {
			List<Spot> spots = new ArrayList<>();
			for (int k = 0; k < 400 && spots.size() < 8; k++) {
				long h = CityHash.mix(k * 31L + (long) x * 7 + (long) z);
				int cx = (int) Math.floor(x + (Math.floorMod(h, 1000) / 500.0 - 1) * room), cz = (int) Math.floor(z + (Math.floorMod(h >> 12, 1000) / 500.0 - 1) * room);
				double in = beach.inland(cx, cz);
				if (in >= 0 && in <= 2 && spots.stream().noneMatch(s -> Math.hypot(s.x() - cx, s.z() - cz) < 3)) {
					spots.add(new Spot(cx, CityTerrain.groundY(cx, cz) + 1, cz, way, false));
				}
			}
			return List.copyOf(spots);
		}

		/** The free beach: umbrellas here and there, in groups of neighbours. */
		private void open() {
			record Place(int x, int z, long order) {
			}
			List<Place> places = new ArrayList<>();
			var p = beach.area.shape();
			for (int z = Math.floorDiv(p.minZ, 10); z <= Math.floorDiv(p.maxZ, 10); z++) {
				for (int x = Math.floorDiv(p.minX, 10); x <= Math.floorDiv(p.maxX, 10); x++) {
					double in = beach.inland(x, z);
					if (in >= 6 && in <= 17) {
						places.add(new Place(x, z, CityHash.mix(x * 31L + z * 7919L)));
					}
				}
			}
			places.sort(Comparator.comparingLong(Place::order));
			int most = Math.clamp(places.size() / 190, 5, 60);
			List<int[]> chosen = new ArrayList<>();
			for (Place c : places) {
				if (chosen.size() >= most) {
					break;
				}
				boolean far = chosen.stream().allMatch(o -> Math.hypot(o[0] - c.x, o[1] - c.z) > 6.5);
				for (Stretch s : out) {
					far &= !s.lido || s.umbrellas.stream().allMatch(u -> Math.hypot(u.x - c.x, u.z - c.z) > 8);
				}
				if (far && free(c.x, c.z)) {
					chosen.add(new int[] {c.x, c.z});
				}
			}
			while (!chosen.isEmpty()) {
				int[] head = chosen.getFirst();
				List<int[]> near = new ArrayList<>(chosen.stream().filter(c -> Math.hypot(c[0] - head[0], c[1] - head[1]) < 32).sorted(Comparator.comparingDouble(c -> Math.hypot(c[0] - head[0], c[1] - head[1])))
						.limit(10).toList());
				chosen.removeAll(near);
				double[] down = down(head[0] + 0.5, head[1] + 0.5);
				if (down == null) {
					continue;
				}
				int way = Math.abs(down[0]) > Math.abs(down[1]) ? down[0] > 0 ? 1 : 3 : down[1] > 0 ? 2 : 0, rx = -DZ[way], rz = DX[way];
				List<Umbrella> umbrellas = new ArrayList<>();
				for (int[] c : near) {
					int own = (int) Math.floorMod(CityHash.mix(c[0] * 131L + c[1]), 1000);
					int[] l = {c[0] - rx, c[1] - rz}, r = {c[0] + rx, c[1] + rz};
					int y = take(own % 3 == 0 ? new int[][] {{c[0], c[1]}, l} : new int[][] {{c[0], c[1]}, l, r});
					if (y != Integer.MIN_VALUE) {
						umbrellas.add(new Umbrella(umbrellas.size(), c[0], c[1], y, way, CANVAS[own % CANVAS.length], own % 3 == 0 ? List.of(l) : List.of(l, r)));
					}
				}
				if (!umbrellas.isEmpty()) {
					out.add(new Stretch(out.size(), head[0], head[1], false, way, null, List.copyOf(umbrellas), List.of(),
							shore(head[0] + down[0] * (down[2] - 1), head[1] + down[1] * (down[2] - 1), way, 16)));
				}
			}
		}
	}

	// ------------------------------------------------------------------ what is there today

	/** Whether the owners of a place of the free beach are there today: more of them on a Sunday. */
	private static boolean came(Stretch s, Umbrella u, long day) {
		int busy = CityCalendar.weekday(day) == 6 || CityCalendar.holiday(day) ? 96 : CityCalendar.weekday(day) == 5 ? 82 : 58;
		return bathing(day) && Math.floorMod(CityHash.mix(s.number * 977L + u.number * 31L + day * 7L), 100) < busy;
	}

	private static List<SetUps.SetUp> setUps(long day) {
		if (!DailyEvents.bathing(day)) {
			return List.of();
		}
		boolean sea = bathing(day);
		List<SetUps.SetUp> out = new ArrayList<>();
		for (Stretch s : all()) {
			for (Fixed f : s.fixed) {
				Supplier<Map<BlockPos, BlockState>> blocks = f.blocks != null ? f.blocks : () -> new Pieces().add(sea ? "bandiera_mare_bianca" : "bandiera_mare_rossa", f.x, CityTerrain.groundY(f.x, f.z) + 1, f.z, s.way).blocks();
				out.add(new SetUps.SetUp(s.id(f.name), f.x, f.z, 0, 24, blocks));
			}
			for (Umbrella u : s.umbrellas) {
				double own = Math.floorMod(CityHash.mix(u.x * 31L + u.z + day), 100) / 100.0;
				if (!s.lido) {
					if (came(s, u, day)) {
						out.add(new SetUps.SetUp(s.id("giorno/" + u.number), u.x, u.z, 9.2 + 1.6 * own, CLOSES - 1.8 * own, () -> picnic(u)));
					}
				} else if (sea) {
					double opens = OPENS + 0.5 * own, closes = CLOSES - 0.5 * own;
					out.add(new SetUps.SetUp(s.id("notte/" + u.number), u.x, u.z, 0, opens, () -> row(u, false)));
					out.add(new SetUps.SetUp(s.id("giorno/" + u.number), u.x, u.z, opens, closes, () -> row(u, true)));
					out.add(new SetUps.SetUp(s.id("sera/" + u.number), u.x, u.z, closes, 24, () -> row(u, false)));
				} else {
					out.add(new SetUps.SetUp(s.id("notte/" + u.number), u.x, u.z, 0, 24, () -> row(u, false)));
				}
			}
		}
		return out;
	}

	/** An umbrella of a lido, open or rolled, with its sunbeds. */
	private static Map<BlockPos, BlockState> row(Umbrella u, boolean open) {
		Pieces p = new Pieces().add("ombrellone_lido_" + u.canvas, u.x, u.y + 1, u.z, u.way);
		if (open) {
			p.blocks().replaceAll((at, state) -> state.setValue(BlockStateProperties.OPEN, true));
		}
		for (int[] b : u.beds) {
			p.add("lettino_" + u.canvas, b[0], u.y + 1, b[1], u.way);
		}
		return p.blocks();
	}

	/** The umbrella of a family on the free beach: towels, sometimes a deck chair, and what the children have built. */
	private static Map<BlockPos, BlockState> picnic(Umbrella u) {
		Pieces p = new Pieces().add("ombrellone_lido_" + u.canvas, u.x, u.y + 1, u.z, u.way);
		p.blocks().replaceAll((at, state) -> state.setValue(BlockStateProperties.OPEN, true));
		int own = (int) Math.floorMod(CityHash.mix(u.x * 7L + u.z * 131L), 1000), k = 0;
		for (int[] b : u.beds) {
			p.add(k++ == 1 && own % 4 == 0 ? "sdraio_" + u.canvas : "telo_mare_" + TOWELS[(own + k) % TOWELS.length], b[0], u.y + 1, b[1], u.way);
		}
		int cx = u.x + 3 * DX[u.way], cz = u.z + 3 * DZ[u.way];
		if (own % 5 < 2 && CityTerrain.groundY(cx, cz) == u.y) {
			p.add("castello_sabbia", cx, u.y + 1, cz, own % 4);
		}
		return p.blocks();
	}

	/** The sunbeds and the towels that are out, and the edge of the water; the lifeguard at the chair. */
	private static Premises.Place at(int x, int z) {
		for (Stretch s : known == null ? List.<Stretch>of() : known.stretches) {
			if (s.x == x && s.z == z) {
				List<Spot> guests = new ArrayList<>();
				for (Umbrella u : s.umbrellas) {
					if (SetUps.up(s.id("giorno/" + u.number))) {
						for (int[] b : u.beds) {
							guests.add(new Spot(b[0], u.y + 1, b[1], u.way, true));
						}
					}
				}
				if (guests.isEmpty()) {
					return Premises.NOWHERE;
				}
				guests.addAll(s.shore);
				return new Premises.Place(0, s.post == null ? List.of() : List.of(s.post), guests);
			}
		}
		return null;
	}
}
