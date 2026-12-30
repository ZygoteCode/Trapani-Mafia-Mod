package it.trapanimafia.world;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.io.IOException;
import java.io.InputStream;

/**
 * The datasets of the world with their spatial index, read the first time they are needed (thread-safe: world generation workers may ask for them at once).
 * <p>
 * The city of Trapani is one ({@link #get}), read once and kept: everything that lives in the city uses it. The rest of the province is in squares of
 * {@link #SIDE} blocks made by the same importer (phase 20 [PV-2]): {@link #at} gives the one of a place, reading it when somebody gets there. The last
 * {@link #LATELY} asked for are kept; the others as long as there is memory for them.
 */
public final class CityRepository {
	public static final String RESOURCE = "/data/trapani_mafia/city/trapani_city.tpcd";

	/** About the middle of the city, and how far it goes. */
	private static final int CITTA_X = 500, CITTA_Z = -100, CITTA = 2_400;

	public record Loaded(CityData data, CityIndex index) {
		@Override
		public boolean equals(Object o) {
			return this == o;
		}

		@Override
		public int hashCode() {
			return data.hashCode();
		}

		/** Midpoint of the named street, or null. The map of the city holds the towns next to it too, each with its Via Torrearsa: the one of Trapani comes first. */
		public int[] streetMidpoint(String name) {
			int[] own = data.city() ? streetMidpointNear(name, CITTA_X, CITTA_Z, CITTA) : null;
			if (own != null) {
				return own;
			}
			Road best = null;
			for (Road r : data.roads()) {
				if (name.equals(data.string(r.name())) && (best == null || r.line().lengthMetres() > best.line().lengthMetres())) {
					best = r;
				}
			}
			if (best == null) {
				return null;
			}
			int mid = best.line().size() / 2;
			return new int[]{Math.floorDiv(best.line().x(mid), 10), Math.floorDiv(best.line().z(mid), 10)};
		}

		/**
		 * Like {@link #streetMidpoint(String)}, but only among the roads with that name whose midpoint lies within
		 * {@code radius} blocks of (x, z): the dataset covers several towns, each with its own Via Garibaldi.
		 */
		public int[] streetMidpointNear(String name, int x, int z, int radius) {
			Road best = null;
			for (Road r : data.roads()) {
				if (!name.equals(data.string(r.name()))) {
					continue;
				}
				int mid = r.line().size() / 2;
				double d = Math.hypot(r.line().x(mid) / 10.0 - x, r.line().z(mid) / 10.0 - z);
				if (d <= radius && (best == null || r.line().lengthMetres() > best.line().lengthMetres())) {
					best = r;
				}
			}
			if (best == null) {
				return null;
			}
			int mid = best.line().size() / 2;
			return new int[]{Math.floorDiv(best.line().x(mid), 10), Math.floorDiv(best.line().z(mid), 10)};
		}
	}

	/** The side of the squares of the province; square (c, r) goes from (c * SIDE, r * SIDE). Each has some blocks of the next ones around it. */
	public static final int SIDE = 8192;
	private static final String SQUARE = "/data/trapani_mafia/provincia/r_%d_%d.tpcd";
	/** How many squares are kept in any case, some twenty megabytes each: the four of whoever is near a corner, and as many for somebody else. */
	private static final int LATELY = 9;

	private static final class Square {
		private volatile java.lang.ref.SoftReference<Loaded> known;
		private volatile boolean none;
	}

	private static final java.util.concurrent.ConcurrentHashMap<Long, Square> SQUARES = new java.util.concurrent.ConcurrentHashMap<>();
	private static final java.util.ArrayDeque<Loaded> RECENT = new java.util.ArrayDeque<>();
	private static volatile Loaded last;

	private static volatile Loaded loaded;
	private static volatile boolean failed;
	/** What went wrong reading the map, or null: a file that is there and cannot be read, not the sea where there is none [NC2-11]. */
	private static volatile Exception broken;

	/** For who is about to write a chunk for good: when the map cannot be read it is better to stop than to save open sea where a town is. */
	public static void intera() {
		Exception e = broken;
		if (e != null) {
			throw new IllegalStateException("La mappa di Trapani Mafia non si legge: il file della mod è rovinato o è stato sostituito mentre si giocava. Il mondo non è stato toccato: chiudi il gioco, rimetti la mod e riaprilo.", e);
		}
	}

	private CityRepository() {
	}

	/** @return the dataset, or null if it could not be loaded (the generator then produces open sea). */
	public static Loaded get() {
		Loaded l = loaded;
		if (l != null || failed) {
			return l;
		}
		synchronized (CityRepository.class) {
			if (loaded == null && !failed) {
				long t0 = System.nanoTime();
				try (InputStream in = CityRepository.class.getResourceAsStream(RESOURCE)) {
					if (in == null) {
						throw new IOException("Resource missing: " + RESOURCE);
					}
					CityData data = CityDataIO.read(in);
					loaded = new Loaded(data, new CityIndex(data));
					TrapaniMafiaMod.LOGGER.info("Dati città caricati in {} ms: {} edifici, {} strade, {} aree, {} POI (OSM {})",
							(System.nanoTime() - t0) / 1_000_000, data.buildings().size(), data.roads().size(),
							data.areas().size(), data.pois().size(), data.osmTimestamp());
				} catch (IOException | RuntimeException e) {
					failed = true;
					broken = e;
					TrapaniMafiaMod.LOGGER.error("Impossibile caricare i dati della città di Trapani", e);
				}
			}
			return loaded;
		}
	}

	/** The dataset of a place: the city where it reaches, elsewhere the square of the province; null in the open sea and beyond the province. */
	public static Loaded at(int x, int z) {
		return over(x, z, x, z);
	}

	/** The dataset a rectangle is built from: the city when it is all inside its region, or else the square of its middle, which reaches a little beyond its sides. */
	public static Loaded over(int x0, int z0, int x1, int z1) {
		Loaded city = get();
		if (city != null && city.data().inRegion(x0, z0) && city.data().inRegion(x1, z1)) {
			return city;
		}
		return square(Math.floorDiv((x0 + x1) / 2, SIDE), Math.floorDiv((z0 + z1) / 2, SIDE));
	}

	/** Like {@link #at}, for whoever cannot wait a second (the screen): null while the square is being read aside. */
	public static Loaded ready(int x, int z) {
		Loaded city = get();
		if (city != null && city.data().inRegion(x, z)) {
			return city;
		}
		int c = Math.floorDiv(x, SIDE), r = Math.floorDiv(z, SIDE);
		Square s = SQUARES.get(key(c, r));
		Loaded known = s == null || s.known == null ? null : s.known.get();
		if (known == null && (s == null || !s.none) && READING.add(key(c, r))) {
			Thread.ofVirtual().name("trapani-riquadro").start(() -> {
				try {
					square(c, r);
				} finally {
					READING.remove(key(c, r));
				}
			});
		}
		return known;
	}

	/** The pieces of the map within some blocks of a place that are in memory already: the city, and the squares of the province somebody has asked for. It reads none. */
	public static java.util.List<Loaded> vicini(double x, double z, double reach) {
		java.util.List<Loaded> out = new java.util.ArrayList<>();
		if (loaded != null) {
			out.add(loaded);
		}
		for (Square s : SQUARES.values()) {
			Loaded l = s.known == null ? null : s.known.get();
			if (l != null && l.data().regionMinX() < x + reach && l.data().regionMaxX() > x - reach && l.data().regionMinZ() < z + reach && l.data().regionMaxZ() > z - reach) {
				out.add(l);
			}
		}
		return out;
	}

	/** How far ahead of who travels the map is read, in blocks: half a minute by car. */
	private static final int AVANTI = 900;

	/** The squares for which what will be asked of them has been worked out, or is being. */
	private static final java.util.Set<CityData> PREPARATI = java.util.Collections.synchronizedSet(java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>()));

	/** Whoever is at a place will soon ask for what is next to it: the squares about them are read aside, and what is asked of a square is worked out, before they get there. */
	public static void intorno(int x, int z) {
		for (int dx = -AVANTI; dx <= AVANTI; dx += 2 * AVANTI) {
			for (int dz = -AVANTI; dz <= AVANTI; dz += 2 * AVANTI) {
				Loaded l = ready(x + dx, z + dz);
				if (l != null && !l.data().city() && PREPARATI.add(l.data())) {
					Thread.ofVirtual().name("trapani-preparativi").start(() -> Derivato.prepara(l.data(), l.index()));
				}
			}
		}
	}

	private static final java.util.Set<Long> READING = java.util.concurrent.ConcurrentHashMap.newKeySet();

	/** Whether the square of a place is being read aside just now: {@link #ready} will know it in a moment. */
	public static boolean leggendo(int x, int z) {
		return READING.contains(key(Math.floorDiv(x, SIDE), Math.floorDiv(z, SIDE)));
	}

	private static long key(int c, int r) {
		return (long) c << 32 | r & 0xFFFFFFFFL;
	}

	/** Square (c, r) of the province, or null when there is none: only the sea is there, or another province. */
	public static Loaded square(int c, int r) {
		Loaded l = last;
		if (l != null && Math.floorDiv((l.data().regionMinX() + l.data().regionMaxX()) / 2, SIDE) == c && Math.floorDiv((l.data().regionMinZ() + l.data().regionMaxZ()) / 2, SIDE) == r) {
			return l;
		}
		Square s = SQUARES.computeIfAbsent(key(c, r), k -> new Square());
		if (s.none) {
			return null;
		}
		l = s.known == null ? null : s.known.get();
		if (l == null) {
			synchronized (s) {
				l = s.known == null ? null : s.known.get();
				if (l == null && !s.none) {
					if (Preparativi.gioco()) {
						TrapaniMafiaMod.LOGGER.info("Riquadro {} {} letto mentre il gioco aspetta, per {}", c, r, Preparativi.chi());
					}
					l = read(c, r);
					s.none = l == null;
					s.known = new java.lang.ref.SoftReference<>(l);
				}
			}
		}
		if (l != null) {
			last = l;
			synchronized (RECENT) {
				if (RECENT.peekFirst() != l) {
					RECENT.remove(l);
					RECENT.addFirst(l);
					while (RECENT.size() > LATELY) {
						RECENT.removeLast();
					}
				}
			}
		}
		return l;
	}

	private static Loaded read(int c, int r) {
		long t0 = System.nanoTime();
		String name = String.format(java.util.Locale.ROOT, SQUARE, c, r);
		try (InputStream in = CityRepository.class.getResourceAsStream(name)) {
			if (in == null) {
				return null;
			}
			CityData data = CityDataIO.read(in);
			Loaded l = new Loaded(data, new CityIndex(data));
			TrapaniMafiaMod.LOGGER.info("Riquadro {} {} della provincia caricato in {} ms: {} edifici, {} strade", c, r, (System.nanoTime() - t0) / 1_000_000, data.buildings().size(), data.roads().size());
			return l;
		} catch (IOException | RuntimeException e) {
			broken = e;
			TrapaniMafiaMod.LOGGER.error("Impossibile caricare il riquadro {} {} della provincia", c, r, e);
			return null;
		}
	}
}
