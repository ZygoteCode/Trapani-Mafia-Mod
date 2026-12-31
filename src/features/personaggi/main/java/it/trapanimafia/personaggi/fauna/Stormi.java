package it.trapanimafia.personaggi.fauna;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.Polygon2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.SaltPans;
import it.trapanimafia.world.gen.SaltPans.Basin;
import it.trapanimafia.world.gen.SaltPans.Pan;
import it.trapanimafia.world.guide.Atlante;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * Where the birds of Trapani are (E-70): the flamingos in the basins of the salt pans, as many as the naturalists count there in the
 * season, and the gulls over the port, the fish market and the beaches. The same for everybody on the same day. Nobody says in which
 * basins the flocks stand, and the reserve does not tell where they nest: that is left to chance, far from the embankments.
 * <p>
 * Pure function of the dataset and of the day.
 */
public final class Stormi {
	/**
	 * The most flamingos seen together in each month, from January on: the check-list of the birds of the reserve (S. Surdo, Naturalista
	 * siciliano, 2018), and from April to July the six hundred that stayed in 2026, when they bred there for the first time.
	 */
	private static final int[] COUNTED = {821, 415, 360, 600, 600, 600, 700, 1600, 900, 550, 500, 1000};
	/** How long a flamingo goes on doing the same thing, in ticks. */
	public static final int SPELL = 300;
	/** The least basin they come to, in square metres; how far a flock keeps from the embankments and from another flock, in blocks. */
	private static final double SMALLEST = 6500, FROM_BANK = 6, APART = 64;
	/** The turn from one to the next of a bunch of seeds: the birds of a flock stand as evenly as they do. */
	private static final double GOLDEN = Math.PI * (3 - Math.sqrt(5));

	/**
	 * A flock on a day.
	 *
	 * @param radius how far from its middle the outermost birds stand
	 */
	public record Stormo(int number, double x, double z, double radius, int birds, Specie specie) {
		public Stormo(int number, double x, double z, double radius, int birds) {
			this(number, x, z, radius, birds, Specie.FENICOTTERO);
		}
	}

	/** From this number on the groups of the other waders ({@link #altri}). */
	public static final int ALTRI = 10_000;
	/** How many groups of each there may be at most. */
	private static final int GRUPPI = 34;

	/** A place with its gulls: some in the air, some on the roofs, on the quays or on the water. */
	public record Posto(String meta, int x, int z, int flying, int standing) {
	}

	private record Made(CityData data, long day, List<Stormo> flocks) {
	}

	private static final Map<Long, Made> FENICOTTERI = new java.util.concurrent.ConcurrentHashMap<>(), ALTRI_STORMI = new java.util.concurrent.ConcurrentHashMap<>();

	private Stormi() {
	}

	// ------------------------------------------------------------------ the flamingos

	/** How many flamingos there are in the salt pans on a day. */
	public static int present(long day) {
		double month = NameDays.dayOfYear(CityCalendar.cycleDay(day)) * 12 / 365.0 - 0.5;
		int m = (int) Math.floor(month);
		double f = month - m, most = COUNTED[Math.floorMod(m, 12)] * (1 - f) + COUNTED[Math.floorMod(m + 1, 12)] * f;
		// the count is the largest ever made in the month: on most days there are from half of them to nine in ten
		return (int) Math.round(most * (0.5 + 0.4 * (CityHash.mix(day + 0xFE0L) >>> 1) / (double) Long.MAX_VALUE));
	}

	/** Every flock of a day, the same for whoever asks. */
	public static List<Stormo> of(CityData data, long day) {
		return delGiorno(FENICOTTERI, data, day, Stormi::make);
	}

	/** The same at once, whoever asks: for who wants to be taken to them now, on a day that has only just begun. */
	public static List<Stormo> subito(CityData data, long day) {
		FENICOTTERI.computeIfPresent(day, (d, made) -> made.data == data ? made : null);
		return FENICOTTERI.computeIfAbsent(day, d -> new Made(data, d, make(data, d))).flocks;
	}

	/** Those of a day. The game does not wait for them, a tenth of a second the first time: they are worked out aside, and meanwhile there are those of before (phase 33). */
	private static List<Stormo> delGiorno(Map<Long, Made> known, CityData data, long day, java.util.function.BiFunction<CityData, Long, List<Stormo>> make) {
		Made old = known.get(day);
		if (old != null && old.data != data) {
			known.remove(day, old); // of another map
		}
		Made m = it.trapanimafia.world.Preparativi.aparte(known, day, d -> new Made(data, d, make.apply(data, d)));
		if (m == null) {
			return known.values().stream().filter(o -> o.data == data).max(java.util.Comparator.comparingLong((Made o) -> o.day)).map(o -> o.flocks).orElse(List.of());
		}
		if (known.size() > 4) {
			known.keySet().removeIf(d -> d != day);
		}
		return m.flocks;
	}

	private static List<Stormo> make(CityData data, long day) {
		SaltPans pans = SaltPans.of(data);
		List<Pan> basins = basins(pans);
		double[] upTo = new double[basins.size()];
		double total = 0;
		for (int k = 0; k < upTo.length; k++) {
			total += basins.get(k).size();
			upTo[k] = total;
		}
		List<Stormo> out = new ArrayList<>();
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 7919 + 0xFE71C0L));
		int left = present(day);
		for (int tries = 0; left > 0 && tries < 8000 && total > 0; tries++) {
			double pick = rng.nextDouble() * total, u = rng.nextDouble();
			int k = java.util.Arrays.binarySearch(upTo, pick);
			Pan p = basins.get(Math.min(upTo.length - 1, k < 0 ? -k - 1 : k));
			int birds = Math.min(left, 14 + (int) (46 * u * u));
			Polygon2 s = p.shape();
			double x = (s.minX + rng.nextDouble() * (s.maxX - s.minX)) / 10, z = (s.minZ + rng.nextDouble() * (s.maxZ - s.minZ)) / 10, r = radius(birds);
			if (apart(out, x, z, APART) && clear(pans, x, z, r + FROM_BANK)) {
				out.add(new Stormo(out.size(), x, z, r, birds));
				left -= birds;
			}
		}
		return List.copyOf(out);
	}

	/** The egrets, the spoonbills, the avocets and the stilts of a day (phase 15): in small groups by the embankments, where the water is a palm deep, so that one sees them from the road. */
	public static List<Stormo> altri(CityData data, long day) {
		return delGiorno(ALTRI_STORMI, data, day, Stormi::fai);
	}

	private static List<Stormo> fai(CityData data, long day) {
		SaltPans pans = SaltPans.of(data);
		List<Stormo> out = new ArrayList<>();
		int month = it.trapanimafia.core.provincia.Tempo.mese(day);
		for (Specie kind : Specie.values()) {
			if (kind == Specie.FENICOTTERO) {
				continue;
			}
			SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 6151 + kind.ordinal() * 977L + 0x7A4L));
			List<Pan> basins = new ArrayList<>();
			for (Pan p : pans.all()) {
				if (p.kind() != Basin.CRUST && p.kind() != Basin.DRY && !(p.whole() && p.mapped()) && p.size() >= kind.vasca) {
					basins.add(p);
				}
			}
			int wanted = GRUPPI * kind.presenza(month) / 100, made = 0;
			for (int tries = 0; made < wanted && tries < 2500 && !basins.isEmpty(); tries++) {
				Polygon2 s = basins.get(rng.nextInt(basins.size())).shape();
				double u = rng.nextDouble(), x = (s.minX + rng.nextDouble() * (s.maxX - s.minX)) / 10, z = (s.minZ + rng.nextDouble() * (s.maxZ - s.minZ)) / 10;
				int birds = kind.da + (int) ((kind.a - kind.da + 1) * u * u);
				double r = 0.7 * radius(birds);
				// near enough to the bank to be seen, and with water all round
				if (apart(out, x, z, 22) && clear(pans, x, z, r + kind.riva) && !clear(pans, x, z, r + kind.riva + 14)) {
					out.add(new Stormo(ALTRI * (kind.ordinal()) + made, x, z, r, birds, kind));
					made++;
				}
			}
		}
		return List.copyOf(out);
	}

	/** The basins flamingos feed in: the cold ones and the pink ones, large enough to be far from everybody. */
	private static List<Pan> basins(SaltPans pans) {
		List<Pan> out = new ArrayList<>();
		for (Pan p : pans.all()) {
			if ((p.kind() == Basin.EVAPORATION || p.kind() == Basin.CONCENTRATION) && !(p.whole() && p.mapped()) && p.size() >= SMALLEST) {
				out.add(p);
			}
		}
		return out;
	}

	private static boolean apart(List<Stormo> flocks, double x, double z, double from) {
		for (Stormo f : flocks) {
			if (Math.hypot(f.x - x, f.z - z) < from) {
				return false;
			}
		}
		return true;
	}

	/** Whether a column is under the shallow water of a basin where one can stand. */
	public static boolean water(SaltPans pans, double x, double z) {
		SaltPans.Cell c = pans.at((int) Math.floor(x), (int) Math.floor(z));
		return c != null && !c.bank() && (c.pan().kind() == Basin.EVAPORATION || c.pan().kind() == Basin.CONCENTRATION || c.pan().kind() == Basin.BRINE);
	}

	/** Whether there is water all round a point, so far from it. */
	private static boolean clear(SaltPans pans, double x, double z, double r) {
		for (double q : new double[] {0, 0.5, 1}) {
			for (int k = 0; k < (q == 0 ? 1 : 12); k++) {
				if (!water(pans, x + r * q * Math.cos(k * Math.PI / 6), z + r * q * Math.sin(k * Math.PI / 6))) {
					return false;
				}
			}
		}
		return true;
	}

	private static double radius(int birds) {
		return 1.4 + 0.95 * Math.sqrt(birds);
	}

	/** The spell a bird is in: each changes at a moment of its own. */
	public static long spell(Stormo f, int bird, long tick) {
		return Math.floorDiv(tick + CityHash.at(f.number, bird, 0xF0) % SPELL, (long) SPELL);
	}

	private static int chance(Stormo f, int bird, long spell) {
		return CityHash.at((int) (spell * 131) + bird, f.number, 0xAC7) % 100;
	}

	/** What a bird of a flock at peace does in a spell. */
	public static Atto act(Stormo f, int bird, long spell, double hour) {
		int h = chance(f, bird, spell);
		if (hour < 5.5 || hour >= 21) {
			return h < 74 ? Atto.DORME : h < 90 ? Atto.RIPOSO : Atto.PASCOLO;
		}
		return h < 62 ? Atto.PASCOLO : h < 80 ? Atto.RIPOSO : h < 90 ? Atto.DORME : Atto.ALLERTA;
	}

	/** Where a bird stands in a spell, from the middle of its flock: its own place, and a few steps about it when it has been feeding. */
	public static double[] spot(Stormo f, int bird, long spell) {
		long s = spell;
		for (int k = 0; k < 8 && chance(f, bird, s) >= 62; k++) {
			s--; // who rests has stayed where it was
		}
		double r = (f.radius - 1) * Math.sqrt((bird + 0.5) / f.birds), a = bird * GOLDEN + f.number;
		int h = CityHash.at((int) (s * 17) + bird, f.number, 0x57E9);
		double step = 0.4 + (h >>> 8) % 60 / 100.0, b = h % 360 * Math.PI / 180;
		return new double[] {r * Math.cos(a) + step * Math.cos(b), r * Math.sin(a) + step * Math.sin(b)};
	}

	/** One bird in ten of the year, still grey, from the end of the summer to the winter. */
	public static boolean young(Stormo f, int bird, long day) {
		int d = NameDays.dayOfYear(CityCalendar.cycleDay(day));
		return (d >= 205 || d < 60) && CityHash.at(f.number, bird, 0x90) % 10 == 0;
	}

	/**
	 * Where a flock that has taken wing comes down again: in the nearest water far enough from whoever scared it and from the others,
	 * {x, z}; null when there is none.
	 *
	 * @param shy   the points to keep away from, {x, z}
	 * @param other the middles of the other flocks, {x, z}
	 */
	public static double[] landing(CityData data, Stormo f, double x, double z, List<double[]> shy, List<double[]> other, long seed) {
		SaltPans pans = SaltPans.of(data);
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed * 31 + f.number));
		double[] best = null;
		double least = Double.MAX_VALUE;
		for (int k = 0; k < 90; k++) {
			double a = rng.nextDouble() * Math.PI * 2, d = 46 + 110 * rng.nextDouble(), tx = x + d * Math.cos(a), tz = z + d * Math.sin(a), cost = d;
			for (double[] p : shy) {
				cost += Math.hypot(p[0] - tx, p[1] - tz) < 46 ? 1000 : 0;
			}
			for (double[] p : other) {
				cost += Math.hypot(p[0] - tx, p[1] - tz) < 30 ? 400 : 0;
			}
			if (cost < least && cost < 1000 && clear(pans, tx, tz, f.radius + 3)) {
				least = cost;
				best = new double[] {tx, tz};
			}
		}
		return best;
	}

	/** The level of the feet of who stands on the bottom of a basin at a column: the half slab under the water. */
	public static double bottom(double x, double z) {
		return CityTerrain.groundY((int) Math.floor(x), (int) Math.floor(z)) - 0.5;
	}

	// ------------------------------------------------------------------ the gulls

	private static final Posto[] PLACES = {new Posto("porto", 0, 0, 6, 6), new Posto("mercato_pesce", 0, 0, 5, 4), new Posto("torre_di_ligny", 0, 0, 4, 5), new Posto("mura_tramontana", 0, 0, 4, 3),
			new Posto("colombaia", 0, 0, 3, 4), new Posto("lazzaretto", 0, 0, 3, 3), new Posto("lungomare", 0, 0, 4, 4), new Posto("san_giuliano", 0, 0, 5, 8), new Posto("tonnara_san_giuliano", 0, 0, 3, 3),
			new Posto("museo_sale", 0, 0, 3, 3)};

	private static volatile List<Posto> places;

	/** The places with gulls, where the Atlante has them. */
	public static List<Posto> places() {
		List<Posto> p = places;
		if (p == null) {
			List<Posto> out = new ArrayList<>();
			for (Posto q : PLACES) {
				Atlante.Meta m = Atlante.get(q.meta);
				if (m != null) {
					out.add(new Posto(q.meta, m.x(), m.z(), q.flying, q.standing));
				}
			}
			p = List.copyOf(out);
			if (!p.isEmpty()) {
				places = p;
			}
		}
		return p;
	}

	/** How many gulls of a place are out at an hour: from dawn to dusk, half as many again when the boats come back with the fish. */
	public static int gulls(Posto p, double hour) {
		int all = p.flying + p.standing;
		return hour < 5.2 || hour >= 20.8 ? 0 : hour < 9 && (p.meta.equals("porto") || p.meta.equals("mercato_pesce")) ? all * 3 / 2 : all;
	}

	/** Whether a gull is on the wing in this stretch of time: they take turns, and come down for half a minute or more. */
	public static boolean aloft(Posto p, int gull, long tick) {
		long turn = Math.floorDiv(tick + CityHash.at(gull, p.x, 0x6A) % 900, 900L);
		return CityHash.at((int) turn * 29 + gull, p.z, 0x6B) % (p.flying + p.standing) < p.flying;
	}

	/**
	 * A gull on the wing: {x, y, z} from the middle of its place, y over the highest roof. It glides in rings that drift, up and down
	 * on the wind; each has its own ring, its own way round and its own height.
	 */
	public static double[] ring(Posto p, int gull, double tick) {
		double u = CityHash.at(gull, p.x, 0x71) % 1000 / 1000.0, v = CityHash.at(gull, p.z, 0x72) % 1000 / 1000.0, w = CityHash.at(gull, p.x ^ p.z, 0x73) % 6283 / 1000.0;
		double r = 9 + 12 * u, way = gull % 3 == 0 ? -1 : 1, a = w + way * tick * (0.27 + 0.06 * v) / r, wide = r + 3.2 * Math.sin(tick / 410 + w);
		double cx = 11 * Math.sin(tick / 1900 + w), cz = 11 * Math.cos(tick / 2300 + 2 * w);
		return new double[] {cx + wide * Math.cos(a), 4 + 9 * v + 2.2 * Math.sin(tick / 260 + w), cz + wide * Math.sin(a)};
	}
}
