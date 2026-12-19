package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.NameDays;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.gen.SaltPans;
import it.trapanimafia.world.gen.SaltWorks;
import it.trapanimafia.world.gen.SaltWorks.Heap;
import it.trapanimafia.world.gen.monument.Cumulo;

import java.util.ArrayList;
import java.util.List;

/**
 * The year of the salt pans (docs/studi/TRAPANI.md, idea 3): in winter they rest under the rain, in spring the banks and the sluices are mended, from May on the
 * water goes from basin to basin and thickens; in July and August the crust is broken and raked up in rows, and the heaps grow on the yards; in September they are
 * covered with tiles before the rains, and through the winter they are sold. What one sees of it are the heaps on the open yards and the rows in the white
 * basins: they are put up and taken down day by day ({@link SetUps}).
 */
public final class SaltYear {
	public enum Tempo {
		/** November to February: the rain washes the basins, the salt is sold. */
		RIPOSO,
		/** March and April: the mud is taken out, the banks are mended. */
		CURA,
		/** May and June: the water thickens from the cold basin to the hot ones. */
		ACQUA,
		/** July and August: the harvest. */
		RACCOLTA,
		/** September and October: the tiles on the heaps. */
		TEGOLE
	}

	/** Where the work is done by hand for who wants to learn it: so many columns of crust of a basin by a mill. */
	public record Casella(int area, int x, int z, int wide, int deep) {
		public boolean has(int bx, int bz) {
			return bx >= x && bx < x + wide && bz >= z && bz < z + deep;
		}
	}

	private static CityData of;
	private static List<Heap> yards = List.of();
	private static Casella casella;

	private SaltYear() {
	}

	public static void register() {
		SetUps.register(SaltYear::setUps);
	}

	public static Tempo of(long day) {
		int doy = NameDays.dayOfYear(CityCalendar.cycleDay(day));
		return doy < 59 || doy >= 305 ? Tempo.RIPOSO : doy < 120 ? Tempo.CURA : doy < 181 ? Tempo.ACQUA : doy < 244 ? Tempo.RACCOLTA : Tempo.TEGOLE;
	}

	/** How far into its season a day is, above 0 and up to 1 on its last day. */
	private static double through(long day) {
		Tempo t = of(day);
		int before = 0, after = 0;
		while (before < 20 && of(day - before - 1) == t) {
			before++;
		}
		while (after < 20 && of(day + after + 1) == t) {
			after++;
		}
		return (before + 1) / (double) (before + after + 1);
	}

	/** How much salt is on an open yard, 0 to 1. In winter one yard after the other is sold. */
	public static double grown(long day, int yard) {
		return switch (of(day)) {
			case RACCOLTA -> Math.max(0.2, through(day));
			case TEGOLE -> 1;
			case RIPOSO -> Math.floorMod(CityHash.mix(yard * 37L + 11), 100L) / 100.0 < through(day) ? 0 : 1;
			default -> 0;
		};
	}

	/** How much of a heap is under its tiles. */
	public static double tiled(long day) {
		return switch (of(day)) {
			case TEGOLE -> Math.min(1, through(day) + 0.25);
			case RIPOSO -> 1;
			default -> 0;
		};
	}

	/** How much of the white basins has been raked up, 0 to 1. */
	public static double harvested(long day) {
		return of(day) == Tempo.RACCOLTA ? through(day) : 0;
	}

	/**
	 * How good the harvest of the year was: the dry wind and the sun make it. -1 a poor one, 0 one like the others, 1 a good one. Looked at from any
	 * day of the cycle that comes after it.
	 */
	public static int harvest(long day) {
		long first = day;
		for (int k = 0; k < CityCalendar.CYCLE && of(first) != Tempo.RACCOLTA; k++) {
			first--;
		}
		int dry = 0, days = 0;
		for (long d = first; of(d) == Tempo.RACCOLTA; d--) {
			dry += CityWeather.of(d) == CityWeather.Wind.CALMO ? 0 : 1;
			days++;
		}
		return dry * 10 >= days * 4 ? 1 : dry == 0 ? -1 : 0;
	}

	// ------------------------------------------------------------------ the places

	/** The yards where the heaps grow: those without a heap of their own all the year. */
	public static synchronized List<Heap> yards(CityRepository.Loaded city) {
		look(city);
		return yards;
	}

	/** Where one learns to break the crust, or null when no basin has room for it. */
	public static synchronized Casella casella(CityRepository.Loaded city) {
		look(city);
		return casella;
	}

	private static void look(CityRepository.Loaded city) {
		CityData data = city.data();
		if (of == data) {
			return;
		}
		of = data;
		SaltPans pans = SaltPans.of(data);
		yards = List.copyOf(pans.works(data).heaps().stream().filter(h -> !h.covered()).toList());
		// the white basin nearest to a mill, and in it the piece of crust nearest to the bank
		List<Poi> mills = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (p.kind() == PoiKind.WINDMILL) {
				mills.add(p);
			}
		}
		casella = null;
		double best = Double.MAX_VALUE;
		for (SaltPans.Pan pan : pans.all()) {
			if (pan.kind() != SaltPans.Basin.CRUST || pan.whole() || pan.size() < 250) {
				continue;
			}
			double[] c = pan.shape().centroid();
			for (Poi m : mills) {
				double d = Math.hypot(c[0] / 10 - m.blockX(), c[1] / 10 - m.blockZ());
				Casella here = d < best ? piece(pans, pan, m.blockX(), m.blockZ()) : null;
				if (here != null) {
					best = d;
					casella = here;
				}
			}
		}
	}

	private static Casella piece(SaltPans pans, SaltPans.Pan pan, int mx, int mz) {
		double[] c = pan.shape().centroid();
		int cx = (int) (c[0] / 10), cz = (int) (c[1] / 10), reach = (int) Math.sqrt(pan.size()) + 6;
		Casella found = null;
		double best = Double.MAX_VALUE;
		for (int z = cz - reach; z <= cz + reach; z++) {
			for (int x = cx - reach; x <= cx + reach; x++) {
				double d = Math.hypot(x - mx, z - mz);
				if (d < best && whole(pans, pan, x, z, 6, 4)) {
					best = d;
					found = new Casella(pan.area(), x, z, 6, 4);
				}
			}
		}
		return found;
	}

	private static boolean whole(SaltPans pans, SaltPans.Pan pan, int x0, int z0, int wide, int deep) {
		for (int z = z0; z < z0 + deep; z++) {
			for (int x = x0; x < x0 + wide; x++) {
				SaltPans.Cell c = pans.at(x, z);
				if (c == null || c.pan() != pan) {
					return false;
				}
			}
		}
		return true;
	}

	/** The crust of that piece of basin, plate by plate, as it is on a morning of the harvest. */
	public static java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> crust(Casella c) {
		Pieces p = new Pieces();
		for (int x = c.x(); x < c.x() + c.wide(); x++) {
			for (int z = c.z(); z < c.z() + c.deep(); z++) {
				p.add("crosta_salina", x, CityTerrain.streetY(x, z), z, x * 7 + z * 3);
			}
		}
		return p.blocks();
	}

	// ------------------------------------------------------------------ day by day

	private static List<SetUps.SetUp> setUps(long day) {
		CityRepository.Loaded city = CityRepository.get();
		if (city == null) {
			return List.of();
		}
		List<SetUps.SetUp> out = new ArrayList<>();
		List<Heap> all = yards(city);
		double tiled = tiled(day);
		for (int k = 0; k < all.size(); k++) {
			Heap h = all.get(k);
			double grown = grown(day, k);
			if (grown > 0) {
				out.add(new SetUps.SetUp("sale/cumulo" + k, h.x(), h.z(), 0, 24, () -> Cumulo.salt(h, CityTerrain.streetY(h.x(), h.z()), grown, tiled)));
			}
		}
		double harvested = harvested(day);
		if (harvested > 0) {
			SaltPans pans = SaltPans.of(city.data());
			SaltWorks works = pans.works(city.data());
			Casella own = casella(city);
			for (SaltPans.Pan pan : pans.all()) {
				if (pan.kind() == SaltPans.Basin.CRUST && pan.size() >= 250 && !pan.whole() && (own == null || own.area() != pan.area())) {
					double[] c = pan.shape().centroid();
					int x = (int) (c[0] / 10), z = (int) (c[1] / 10);
					out.add(new SetUps.SetUp("sale/mucchi" + pan.area(), x, z, 0, 24, () -> rows(pans, works, pan, harvested)));
				}
			}
		}
		return out;
	}

	private static java.util.Map<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState> rows(SaltPans pans, SaltWorks works, SaltPans.Pan pan, double harvested) {
		Pieces p = new Pieces();
		double[] c = pan.shape().centroid();
		int cx = (int) (c[0] / 10), cz = (int) (c[1] / 10), reach = (int) (Math.sqrt(pan.size()) * 1.4) + 4;
		for (int z = cz - reach; z <= cz + reach; z++) {
			for (int x = cx - reach; x <= cx + reach; x++) {
				SaltPans.Cell cell = pans.at(x, z);
				if (cell != null && cell.pan() == pan && works.pile(pan, x, z, harvested)) {
					p.add("mucchio_sale", x, CityTerrain.streetY(x, z), z, CityHash.at(x, z, 0x5A7) & 3);
				}
			}
		}
		return p.blocks();
	}
}
