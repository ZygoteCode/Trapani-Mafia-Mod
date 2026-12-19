package it.trapanimafia.world.client;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/** The places the features want on the map, the one of the phone and the one in the corner: the goals of the missions, the free shops. */
public final class MapMarkers {
	/** A point on the map. {@code stay}: shown on the rim of the minimap when it is farther away. */
	public record Marker(int x, int z, int colour, String label, boolean stay) {
	}

	private static final List<Supplier<List<Marker>>> ALL = new CopyOnWriteArrayList<>();

	private MapMarkers() {
	}

	public static void register(Supplier<List<Marker>> supplier) {
		ALL.add(supplier);
	}

	public static List<Marker> all() {
		List<Marker> out = new ArrayList<>();
		for (Supplier<List<Marker>> s : ALL) {
			out.addAll(s.get());
		}
		return out;
	}
}
