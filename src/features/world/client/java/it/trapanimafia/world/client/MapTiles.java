package it.trapanimafia.world.client;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.map.MapTile;
import it.trapanimafia.world.map.MapView;
import net.minecraft.util.Util;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The tiles of the map drawn lately: each is made on another thread the first time it is asked for, and whoever draws the map sees
 * plain paper there until it comes. Only from the render thread.
 */
public final class MapTiles implements MapView.Tiles {
	public static final MapTiles INSTANCE = new MapTiles();
	/** Ten megabytes: what the minimap and the map of the phone go over in a walk. */
	private static final int MOST = 160;

	private record Made(long key, int[] px) {
	}

	private final Map<Long, int[]> done = new LinkedHashMap<>(64, 0.75f, true) {
		@Override
		protected boolean removeEldestEntry(Map.Entry<Long, int[]> eldest) {
			return size() > MOST;
		}
	};
	private final Set<Long> asked = new HashSet<>();
	private final Queue<Made> arrived = new ConcurrentLinkedQueue<>();
	private int version;

	private MapTiles() {
	}

	/** Grows each time a tile arrives: a map drawn before that has to be drawn again. */
	public int version() {
		for (Made m = arrived.poll(); m != null; m = arrived.poll()) {
			asked.remove(m.key);
			if (m.px != null) {
				done.put(m.key, m.px);
				version++;
			}
		}
		return version;
	}

	@Override
	public int[] tile(int level, int tx, int tz) {
		long key = (long) level << 56 | (tx & 0xFFFFFFFL) << 28 | tz & 0xFFFFFFFL;
		int[] px = done.get(key);
		if (px == null && asked.size() < 48 && asked.add(key)) {
			CityRepository.Loaded city = CityRepository.get();
			Util.backgroundExecutor().execute(() -> {
				int[] made = null;
				try {
					made = city == null ? null : MapTile.draw(city.data(), city.index(), level, tx, tz);
				} finally {
					arrived.add(new Made(key, made));
				}
			});
		}
		return px;
	}
}
