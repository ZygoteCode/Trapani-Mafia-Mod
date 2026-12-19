package it.trapanimafia.world;

import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityFeatures.Road;

import java.io.IOException;
import java.io.InputStream;

/**
 * Lazily loads the bundled city dataset and its spatial index exactly once (thread-safe: world generation
 * workers may request it concurrently).
 */
public final class CityRepository {
	public static final String RESOURCE = "/data/trapani_mafia/city/trapani_city.tpcd";

	public record Loaded(CityData data, CityIndex index) {
		/** Midpoint of the named street, or null. */
		public int[] streetMidpoint(String name) {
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

	private static volatile Loaded loaded;
	private static volatile boolean failed;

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
					TrapaniMafiaMod.LOGGER.error("Impossibile caricare i dati della città di Trapani", e);
				}
			}
			return loaded;
		}
	}
}
