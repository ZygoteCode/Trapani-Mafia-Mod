package it.trapanimafia.importer;

import it.trapanimafia.importer.OsmCollector.OsmElement;
import it.trapanimafia.importer.pbf.PbfReader;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.nio.file.Path;
import java.util.Locale;

/**
 * Diagnostic tool for data audits: prints how a relation or named feature was collected.
 * {@code ./gradlew probeOsm -PprobeArgs="relation=39404 name=gennaio"}, or everything in a rectangle of blocks that has
 * one of some keys, with all its tags: {@code -PprobeArgs="area=-1800,200,1000,1300 keys=man_made,leisure,seamark:type"};
 * with {@code points=yes} the ways come with all their points.
 */
public final class OsmProbe {
	private static boolean points;

	private OsmProbe() {
	}

	public static void main(String[] args) throws Exception {
		Path pbf = Path.of(args[0]);
		long relationId = -1;
		String name = null;
		double[] area = null;
		String[] wanted = {};
		for (int i = 1; i < args.length; i++) {
			String[] kv = args[i].split("=", 2);
			if (kv[0].equals("relation")) {
				relationId = Long.parseLong(kv[1]);
			} else if (kv[0].equals("name")) {
				name = kv[1].toLowerCase(Locale.ROOT);
			} else if (kv[0].equals("area")) {
				area = java.util.Arrays.stream(kv[1].split(",")).mapToDouble(Double::parseDouble).toArray();
				OsmCollector.keepEveryTag = true;
			} else if (kv[0].equals("points")) {
				points = kv[1].equals("yes");
			} else if (kv[0].equals("keys")) {
				wanted = kv[1].split(",");
			}
		}
		OsmCollector c = new OsmCollector(CityImporter.MIN_LAT, CityImporter.MIN_LON, CityImporter.MAX_LAT, CityImporter.MAX_LON);
		PbfReader.read(pbf, c);
		if (area != null) {
			area(c, area, wanted);
		}
		if (relationId > 0) {
			for (OsmElement rel : c.relations) {
				if (rel.id != relationId) {
					continue;
				}
				System.out.println("relation " + rel.id + " tags=" + rel.tags);
				for (int i = 0; i < rel.refs.length; i++) {
					OsmElement way = rel.memberTypes[i] == 1 ? c.ways.get(rel.refs[i]) : null;
					int resolved = 0;
					if (way != null) {
						for (long ref : way.refs) {
							if (c.slot(ref) >= 0) {
								resolved++;
							}
						}
					}
					System.out.printf("  member %s %d role=%s present=%s nodes=%d resolved=%d first=%s last=%s%n",
							rel.memberTypes[i] == 0 ? "node" : rel.memberTypes[i] == 1 ? "way" : "rel", rel.refs[i], rel.roles[i],
							way != null, way == null ? 0 : way.refs.length, resolved,
							way == null ? "-" : where(c, way.refs[0]), way == null ? "-" : where(c, way.refs[way.refs.length - 1]));
				}
			}
		}
		if (name != null) {
			int shown = 0;
			for (OsmElement way : c.ways.values()) {
				String n = way.tag("name");
				if (n != null && n.toLowerCase(Locale.ROOT).contains(name) && shown++ < 40) {
					System.out.println("way " + way.id + " " + way.tags + " first=" + where(c, way.refs[0]));
				}
			}
			for (OsmElement node : c.taggedNodes) {
				String n = node.tag("name");
				if (n != null && n.toLowerCase(Locale.ROOT).contains(name) && shown++ < 60) {
					System.out.println("node " + node.id + " " + node.tags);
				}
			}
		}
	}

	private static void area(OsmCollector c, double[] box, String[] wanted) {
		for (OsmElement node : c.taggedNodes) {
			double[] b = TrapaniGrid.toBlock(node.latE7 / 1e7, node.lonE7 / 1e7);
			if (b[0] >= box[0] && b[0] <= box[2] && b[1] >= box[1] && b[1] <= box[3] && java.util.Arrays.stream(wanted).anyMatch(node::has)) {
				System.out.printf(Locale.ROOT, "node %d %.1f,%.1f %s%n", node.id, b[0], b[1], node.tags);
			}
		}
		for (OsmElement way : c.ways.values()) {
			int slot = way.refs.length == 0 ? -1 : c.slot(way.refs[0]);
			double[] b = slot < 0 ? null : TrapaniGrid.toBlock(c.lat[slot] / 1e7, c.lon[slot] / 1e7);
			if (b != null && b[0] >= box[0] && b[0] <= box[2] && b[1] >= box[1] && b[1] <= box[3] && java.util.Arrays.stream(wanted).anyMatch(way::has)) {
				System.out.printf(Locale.ROOT, "way %d %s .. %s (%d) %s%n", way.id, where(c, way.refs[0]), where(c, way.refs[way.refs.length - 1]), way.refs.length, way.tags);
				if (points) {
					StringBuilder all = new StringBuilder("   ");
					for (long ref : way.refs) {
						int at = c.slot(ref);
						double[] q = at < 0 ? null : TrapaniGrid.toBlock(c.lat[at] / 1e7, c.lon[at] / 1e7);
						all.append(q == null ? " missing" : String.format(Locale.ROOT, " (%.1f,%.1f)", q[0], q[1]));
					}
					System.out.println(all);
				}
			}
		}
	}

	private static String where(OsmCollector c, long ref) {
		int slot = c.slot(ref);
		if (slot < 0) {
			return "missing";
		}
		double[] b = TrapaniGrid.toBlock(c.lat[slot] / 1e7, c.lon[slot] / 1e7);
		return String.format(Locale.ROOT, "(%.0f,%.0f)", b[0], b[1]);
	}
}
