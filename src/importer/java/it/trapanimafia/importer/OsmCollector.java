package it.trapanimafia.importer;

import it.trapanimafia.importer.pbf.PbfReader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Collects the subset of an OSM extract that touches a bounding box.
 * Nodes inside the box are stored compactly; ways are kept when any node is inside;
 * relations are kept when they are multipolygons/boundaries/buildings/bus routes with at least one kept member way.
 */
final class OsmCollector implements PbfReader.Handler {
	/** Tag keys worth keeping; everything else is dropped to save memory. */
	private static final Set<String> KEEP_KEYS = Set.of(
			"building", "building:levels", "building:part", "height", "min_height", "roof:shape", "roof:levels",
			"highway", "name", "name:it", "name:scn", "alt_name", "old_name", "official_name",
			"addr:street", "addr:housenumber", "addr:place",
			"amenity", "shop", "tourism", "historic", "leisure", "landuse", "natural", "man_made", "waterway",
			"water", "place", "barrier", "railway", "public_transport", "surface", "width", "lanes", "oneway",
			"junction", "layer", "bridge", "tunnel", "area", "area:highway", "religion", "denomination", "office",
			"craft", "cuisine", "operator", "boundary", "admin_level", "type", "ref:ISTAT", "wikidata", "service",
			"parking", "sport", "harbour", "seamark:type", "memorial", "power", "footway", "covered",
			"route", "ref", "from", "to", "network",
			// what stands in the streets (Fixtures): road signs, posts, machines
			"traffic_sign", "maxspeed", "direction", "note", "distance", "information", "emergency", "vending", "support", "display",
			// the trees (TF-13): species, genus or taxon in Latin or Italian, and the type of the leaves
			"species", "species:it", "genus", "genus:it", "taxon", "taxon:it", "leaf_type", "leaf_cycle", "denotation");

	final int minLatE7, maxLatE7, minLonE7, maxLonE7;

	long replicationTimestamp;
	String writingProgram = "";
	long nodesSeen, waysSeen, relationsSeen;

	// node id -> slot, compact open addressing
	private long[] nodeKeys = new long[1 << 22];
	private int[] nodeSlots = new int[1 << 22];
	private int nodeMask = nodeKeys.length - 1;
	private int nodeCount;
	int[] lat = new int[1 << 20];
	int[] lon = new int[1 << 20];

	final List<OsmElement> taggedNodes = new ArrayList<>();
	final Map<Long, OsmElement> ways = new HashMap<>();
	final List<OsmElement> relations = new ArrayList<>();

	OsmCollector(double minLat, double minLon, double maxLat, double maxLon) {
		this.minLatE7 = (int) Math.round(minLat * 1e7);
		this.maxLatE7 = (int) Math.round(maxLat * 1e7);
		this.minLonE7 = (int) Math.round(minLon * 1e7);
		this.maxLonE7 = (int) Math.round(maxLon * 1e7);
		Arrays.fill(nodeKeys, Long.MIN_VALUE);
	}

	/** A way, relation or tagged node with filtered tags. */
	static final class OsmElement {
		final long id;
		final Map<String, String> tags;
		long[] refs;           // way node refs, or relation member ids
		int[] memberTypes;     // relations only
		String[] roles;        // relations only
		int latE7, lonE7;      // nodes only

		OsmElement(long id, Map<String, String> tags) {
			this.id = id;
			this.tags = tags;
		}

		String tag(String key) {
			return tags.get(key);
		}

		boolean has(String key) {
			return tags.containsKey(key);
		}
	}

	@Override
	public void onHeader(long replicationTimestampSeconds, String writingProgram) {
		this.replicationTimestamp = replicationTimestampSeconds;
		this.writingProgram = writingProgram;
	}

	@Override
	public void onNode(long id, int latE7, int lonE7, String[] keys, String[] values) {
		nodesSeen++;
		if (latE7 < minLatE7 || latE7 > maxLatE7 || lonE7 < minLonE7 || lonE7 > maxLonE7) {
			return;
		}
		putNode(id, latE7, lonE7);
		if (keys.length > 0) {
			Map<String, String> tags = filter(keys, values);
			if (!tags.isEmpty()) {
				OsmElement e = new OsmElement(id, tags);
				e.latE7 = latE7;
				e.lonE7 = lonE7;
				taggedNodes.add(e);
			}
		}
	}

	@Override
	public void onWay(long id, long[] refs, String[] keys, String[] values) {
		waysSeen++;
		boolean touches = false;
		for (long ref : refs) {
			if (slot(ref) >= 0) {
				touches = true;
				break;
			}
		}
		if (!touches) {
			return;
		}
		OsmElement e = new OsmElement(id, filter(keys, values));
		e.refs = refs;
		ways.put(id, e);
	}

	@Override
	public void onRelation(long id, long[] memberIds, int[] memberTypes, String[] roles, String[] keys, String[] values) {
		relationsSeen++;
		Map<String, String> tags = filter(keys, values);
		String type = tags.get("type");
		boolean busLine = "route".equals(type) && "bus".equals(tags.get("route"));
		boolean interesting = "multipolygon".equals(type) || "boundary".equals(type) || tags.containsKey("building") || busLine;
		if (!interesting) {
			return;
		}
		boolean anyMember = false;
		for (int i = 0; i < memberIds.length; i++) {
			if (memberTypes[i] == 1 && ways.containsKey(memberIds[i])) {
				anyMember = true;
				break;
			}
		}
		if (!anyMember) {
			return;
		}
		OsmElement e = new OsmElement(id, tags);
		e.refs = memberIds;
		e.memberTypes = memberTypes;
		e.roles = roles;
		relations.add(e);
	}

	/** Set by the probe: every tag is kept, not only the ones the city is built from. */
	static boolean keepEveryTag;

	private static Map<String, String> filter(String[] keys, String[] values) {
		Map<String, String> out = new HashMap<>(Math.max(2, keys.length));
		for (int i = 0; i < keys.length; i++) {
			if (keepEveryTag || KEEP_KEYS.contains(keys[i])) {
				out.put(keys[i], values[i]);
			}
		}
		return out;
	}

	/** The part of another collector that touches a box: the same nodes, fewer ways and relations. */
	private OsmCollector(OsmCollector all, double minLat, double minLon, double maxLat, double maxLon) {
		this.minLatE7 = (int) Math.round(minLat * 1e7);
		this.maxLatE7 = (int) Math.round(maxLat * 1e7);
		this.minLonE7 = (int) Math.round(minLon * 1e7);
		this.maxLonE7 = (int) Math.round(maxLon * 1e7);
		replicationTimestamp = all.replicationTimestamp;
		writingProgram = all.writingProgram;
		nodeKeys = all.nodeKeys;
		nodeSlots = all.nodeSlots;
		nodeMask = all.nodeMask;
		nodeCount = all.nodeCount;
		lat = all.lat;
		lon = all.lon;
		for (OsmElement e : all.taggedNodes) {
			if (e.latE7 >= minLatE7 && e.latE7 <= maxLatE7 && e.lonE7 >= minLonE7 && e.lonE7 <= maxLonE7) {
				taggedNodes.add(e);
			}
		}
		for (OsmElement w : all.ways.values()) {
			int[] b = all.box(w);
			if (b[0] <= maxLatE7 && b[1] >= minLatE7 && b[2] <= maxLonE7 && b[3] >= minLonE7) {
				ways.put(w.id, w);
			}
		}
		for (OsmElement r : all.relations) {
			boolean near = false;
			for (int i = 0; i < r.refs.length && !near; i++) {
				near = r.memberTypes[i] == 1 && ways.containsKey(r.refs[i]);
			}
			if (near) {
				relations.add(r);
				// a polygon needs all its pieces, also those that are elsewhere
				for (int i = 0; i < r.refs.length; i++) {
					OsmElement w = r.memberTypes[i] == 1 && !"administrative".equals(r.tag("boundary")) ? all.ways.get(r.refs[i]) : null;
					if (w != null) {
						ways.putIfAbsent(w.id, w);
					}
				}
			}
		}
	}

	OsmCollector within(double minLat, double minLon, double maxLat, double maxLon) {
		return new OsmCollector(this, minLat, minLon, maxLat, maxLon);
	}

	private final Map<Long, int[]> boxes = new java.util.concurrent.ConcurrentHashMap<>();

	/** Where a way is: {south, north, west, east}, worked out once. */
	private int[] box(OsmElement w) {
		return boxes.computeIfAbsent(w.id, k -> {
			int[] b = {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE};
			for (long ref : w.refs) {
				int s = slot(ref);
				if (s >= 0) {
					b[0] = Math.min(b[0], lat[s]);
					b[1] = Math.max(b[1], lat[s]);
					b[2] = Math.min(b[2], lon[s]);
					b[3] = Math.max(b[3], lon[s]);
				}
			}
			return b;
		});
	}

	// ------------------------------------------------------------ node storage

	int nodeCount() {
		return nodeCount;
	}

	/** @return slot index or -1 */
	int slot(long id) {
		int h = mix(id) & nodeMask;
		while (true) {
			long k = nodeKeys[h];
			if (k == Long.MIN_VALUE) {
				return -1;
			}
			if (k == id) {
				return nodeSlots[h];
			}
			h = (h + 1) & nodeMask;
		}
	}

	private void putNode(long id, int latE7, int lonE7) {
		if (nodeCount * 2 >= nodeKeys.length) {
			rehash();
		}
		int h = mix(id) & nodeMask;
		while (nodeKeys[h] != Long.MIN_VALUE) {
			if (nodeKeys[h] == id) {
				return;
			}
			h = (h + 1) & nodeMask;
		}
		if (nodeCount == lat.length) {
			lat = Arrays.copyOf(lat, lat.length * 2);
			lon = Arrays.copyOf(lon, lon.length * 2);
		}
		nodeKeys[h] = id;
		nodeSlots[h] = nodeCount;
		lat[nodeCount] = latE7;
		lon[nodeCount] = lonE7;
		nodeCount++;
	}

	private void rehash() {
		long[] oldKeys = nodeKeys;
		int[] oldSlots = nodeSlots;
		nodeKeys = new long[oldKeys.length * 2];
		nodeSlots = new int[oldKeys.length * 2];
		nodeMask = nodeKeys.length - 1;
		Arrays.fill(nodeKeys, Long.MIN_VALUE);
		for (int i = 0; i < oldKeys.length; i++) {
			if (oldKeys[i] != Long.MIN_VALUE) {
				int h = mix(oldKeys[i]) & nodeMask;
				while (nodeKeys[h] != Long.MIN_VALUE) {
					h = (h + 1) & nodeMask;
				}
				nodeKeys[h] = oldKeys[i];
				nodeSlots[h] = oldSlots[i];
			}
		}
	}

	private static int mix(long id) {
		long h = id * 0x9E3779B97F4A7C15L;
		return (int) (h ^ (h >>> 32));
	}
}
