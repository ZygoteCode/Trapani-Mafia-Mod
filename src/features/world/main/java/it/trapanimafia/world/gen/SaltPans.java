package it.trapanimafia.world.gen;

import it.trapanimafia.world.Derivato;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.Polygon2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The salt pans of Trapani and Paceco (TF-22) as they are: OSM has the sixteen saline by name and, inside them and round
 * Nubia, a hundred and sixty basins one by one; the terrain at two metres of the Regione Siciliana shows the embankments
 * between the others, dry over the water. A column of a salina is an embankment or part of a basin, and a basin has one of
 * the kinds the brine goes through: the sea water comes into the great cold basins (the <em>fridde</em>, blue-green on the
 * clay), warms and turns pink in the middle ones (the <em>ruffiane</em> and the <em>caure</em>, with their alga), and leaves
 * its salt in the small ones (the <em>caselle</em>), milky with brine or white with the crust before the harvest. The kind
 * follows the size, as the salt makers laid them out; which basin of a size is which is a guess of ours.
 * <p>
 * Pure function of the dataset and of the terrain.
 */
public final class SaltPans {
	/** Over this the terrain of a salina is an embankment, in metres over the sea: the water of the basins is below zero in it. */
	private static final double DRY_LAND = 0.12;
	/** The part of a salina that must be mapped basin by basin for what is left between them to be all embankment. */
	private static final double MAPPED = 0.6;

	/** The kinds of basin, in the order the brine goes through them, and the ones left to dry. */
	public enum Basin {
		/** Evaporation basin: sea water on the clay, blue-green. */
		EVAPORATION,
		/** Concentration basin: the brine turns pink. */
		CONCENTRATION,
		/** Crystallisation basin with its brine: milky turquoise over the salt. */
		BRINE,
		/** Crystallisation basin dried before the harvest: the white crust of salt. */
		CRUST,
		/** A basin no longer flooded: cracked clay with a little salt. */
		DRY
	}

	/**
	 * A basin, or a salina OSM has only the outline of.
	 *
	 * @param area   its index among the areas of the dataset
	 * @param whole  the outline of a salina with its name, not a basin of its own
	 * @param mapped whether the basins of the salina are mapped one by one
	 * @param kind   what is in it
	 */
	public record Pan(int area, Polygon2 shape, double size, boolean whole, boolean mapped, Basin kind) {
	}

	/** A column of a salina: an embankment when {@code pan} is null, otherwise in that basin. */
	public record Cell(Pan pan) {
		public boolean bank() {
			return pan == null;
		}
	}

	/**
	 * What the salt makers call a basin, by its place on the way of the water: the <em>fridda</em>, where the sea comes in; the <em>vasu cultivu</em>; the <em>ruffiana</em>, which stands between them
	 * and the <em>càura</em>; the <em>casedda</em>, where the salt is born. The names and their order are those of the salt works of Trapani; which basin is which follows from its size, and only a
	 * salt maker could say it for sure. {@code gradi}: about how salty the water is there, in degrees Baumé (the sea is at three and a half, the salt falls from twenty-five and a half on).
	 */
	public enum Nome {
		FRIDDA(4, 6), VASU_CULTIVU(6, 11), RUFFIANA(11, 18), CAURA(18, 25), CASEDDA(25, 29), ABBANDONATA(0, 0);

		public final int da, a;

		Nome(int da, int a) {
			this.da = da;
			this.a = a;
		}

		public static Nome di(Pan p) {
			return switch (p.kind()) {
				case EVAPORATION -> p.whole() || p.size() >= 30000 ? FRIDDA : VASU_CULTIVU;
				case CONCENTRATION -> p.size() >= 8000 ? RUFFIANA : CAURA;
				case BRINE, CRUST -> CASEDDA;
				case DRY -> ABBANDONATA;
			};
		}
	}

	/** The basin on a side of a point of an embankment (a sluice): the first one going that way within a few blocks, or null. */
	public Pan accanto(int x, int z, int dx, int dz) {
		for (int far = 1; far <= 6; far++) {
			Cell c = at(x + dx * far, z + dz * far);
			if (c == null) {
				return null;
			}
			if (!c.bank()) {
				return c.pan();
			}
		}
		return null;
	}

	private static final Cell BANK = new Cell(null);

	private static final Derivato<SaltPans> KEPT = new Derivato<>((data, index) -> new SaltPans(data));

	/** Side of the cells the basins are looked up by, in blocks. */
	private static final int CELL = 32;
	private static final List<Pan> NONE = List.of();

	private final List<Pan> all = new ArrayList<>();
	private final Map<Long, List<Pan>> cells = new HashMap<>();
	private volatile SaltWorks works;

	public static SaltPans of(CityData data) {
		return KEPT.of(data);
	}

	private SaltPans(CityData data) {
		List<Integer> salt = new ArrayList<>();
		for (int a = 0; a < data.areas().size(); a++) {
			if (data.areas().get(a).kind() == AreaKind.SALT_POND) {
				salt.add(a);
			}
		}
		for (int a : salt) {
			Area area = data.areas().get(a);
			boolean whole = area.name() >= 0 && !data.string(area.name()).isBlank();
			double size = area.shape().areaSquareMetres(), covered = 0;
			for (int b : salt) {
				Area other = data.areas().get(b);
				double[] middle = other.shape().centroid();
				if (whole && b != a && (other.name() < 0 || data.string(other.name()).isBlank()) && area.shape().contains(middle[0], middle[1])) {
					covered += other.shape().areaSquareMetres();
				}
			}
			Pan pan = new Pan(a, area.shape(), size, whole, covered > size * MAPPED, kind(area, size, whole, dry(area.shape())));
			all.add(pan);
			for (int cz = Math.floorDiv(pan.shape().minZ, 10 * CELL); cz <= Math.floorDiv(pan.shape().maxZ, 10 * CELL); cz++) {
				for (int cx = Math.floorDiv(pan.shape().minX, 10 * CELL); cx <= Math.floorDiv(pan.shape().maxX, 10 * CELL); cx++) {
					cells.computeIfAbsent(key(cx, cz), k -> new ArrayList<>(2)).add(pan);
				}
			}
		}
	}

	private static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	/** The sluices, the heaps and the mills on the embankments. */
	public SaltWorks works(CityData data) {
		SaltWorks w = works;
		if (w == null) {
			synchronized (this) {
				w = works;
				if (w == null) {
					works = w = new SaltWorks(this, data);
				}
			}
		}
		return w;
	}

	/** Whether most of an outline is over the water in the terrain: a basin filled up or left to itself. */
	private static boolean dry(Polygon2 shape) {
		TerrainModel terrain = TerrainModel.get();
		int in = 0, high = 0;
		for (int i = 0; i < 14 && terrain != null; i++) {
			for (int k = 0; k < 14; k++) {
				double x = shape.minX + (shape.maxX - shape.minX) * (i + 0.5) / 14, z = shape.minZ + (shape.maxZ - shape.minZ) * (k + 0.5) / 14;
				if (shape.contains(x, z)) {
					in++;
					high += terrain.heightAt(x / 10, z / 10) >= DRY_LAND ? 1 : 0;
				}
			}
		}
		return high * 2 > in;
	}

	private static Basin kind(Area area, double size, boolean whole, boolean dry) {
		int h = (int) Math.floorMod(CityHash.mix(area.osmRef()), 10);
		if (dry) {
			return size < 8000 ? Basin.CRUST : Basin.DRY;
		}
		return whole || size >= 30000 ? Basin.EVAPORATION
				: size >= 8000 ? h < 4 ? Basin.EVAPORATION : Basin.CONCENTRATION
				: size >= 3000 ? h < 5 ? Basin.CONCENTRATION : Basin.BRINE
				: h < 4 ? Basin.BRINE : Basin.CRUST;
	}

	/** Every basin and every salina. */
	public List<Pan> all() {
		return all;
	}

	/** The basin of its own that column (x, z) is in, or null. */
	public Pan basin(int x, int z) {
		return find(x, z, false);
	}

	private Pan salina(int x, int z) {
		return find(x, z, true);
	}

	/** Whether a salina or a basin may reach the rectangle: its box is looked at, by cells. */
	boolean near(int x0, int z0, int x1, int z1) {
		for (int cz = Math.floorDiv(z0, CELL); cz <= Math.floorDiv(z1, CELL); cz++) {
			for (int cx = Math.floorDiv(x0, CELL); cx <= Math.floorDiv(x1, CELL); cx++) {
				for (int oz = -1; oz <= 1; oz++) {
					for (int ox = -1; ox <= 1; ox++) {
						if (cells.containsKey(key(cx + ox, cz + oz))) {
							return true;
						}
					}
				}
			}
		}
		return false;
	}

	private Pan find(int x, int z, boolean whole) {
		for (Pan p : cells.getOrDefault(key(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)), NONE)) {
			if (p.whole() == whole && p.shape().containsBlock(x, z)) {
				return p;
			}
		}
		return null;
	}

	/** What column (x, z) is, or null outside the salt pans. */
	public Cell at(int x, int z) {
		Pan basin = basin(x, z), salina = salina(x, z);
		Pan pan = basin != null ? basin : salina;
		if (pan == null) {
			return null;
		}
		TerrainModel terrain = TerrainModel.get();
		if (terrain != null && pan.kind() != Basin.DRY && pan.kind() != Basin.CRUST && terrain.heightAt(x + 0.5, z + 0.5) >= DRY_LAND) {
			return BANK;
		}
		if (basin != null) {
			// two basins drawn edge to edge still have their embankment, and so has the rim towards the land
			for (int[] d : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
				Pan next = basin(x + d[0], z + d[1]);
				if (next != basin && (next == null ? salina(x + d[0], z + d[1]) == null : next.area() < basin.area())) {
					return BANK;
				}
			}
			return new Cell(basin);
		}
		if (salina.mapped()) {
			return BANK;
		}
		for (int[] d : new int[][] {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}) {
			if (basin(x + 2 * d[0], z + 2 * d[1]) != null || salina(x + d[0], z + d[1]) == null && basin(x + d[0], z + d[1]) == null) {
				return BANK;
			}
		}
		return new Cell(salina);
	}
}
