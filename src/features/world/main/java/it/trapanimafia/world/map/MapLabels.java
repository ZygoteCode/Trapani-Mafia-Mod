package it.trapanimafia.world.map;

import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityEnums.RoadKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.guide.Atlante;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;

/**
 * The names written on the map: the towns from afar, then the quarters and the places of the Atlante, the squares and the streets
 * when one looks closer. The important ones first, and none over another. Pure; the client draws them.
 */
public final class MapLabels {
	public enum Kind {
		TOWN, QUARTER, PLACE, SQUARE, STREET
	}

	/**
	 * A name on the map.
	 *
	 * @param x     its middle, in pixels of the picture
	 * @param angle how it is turned, in radians clockwise: a street's name runs along it
	 * @param meta  the place of the Atlante it names, or null
	 */
	public record Label(String text, Kind kind, double x, double y, double angle, Atlante.Meta meta) {
	}

	private record Wanted(Label label, double rank, double length) {
	}

	private MapLabels() {
	}

	/**
	 * The names for a map with the north up.
	 *
	 * @param cx     the middle of the picture, in blocks
	 * @param blocks how many blocks a pixel covers
	 * @param width  how wide a text is, in the same pixels
	 * @param height how high a line is
	 */
	/** The names written large: the towns with a Comune of their own. */
	private static final java.util.Set<String> TOWNS = it.trapanimafia.core.provincia.Comuni.all().stream().map(it.trapanimafia.core.provincia.Comuni.Profilo::nome).collect(java.util.stream.Collectors.toUnmodifiableSet());

	public static List<Label> of(CityRepository.Loaded city, double cx, double cz, double blocks, int w, int h, String language, ToIntFunction<String> width, int height) {
		CityData data = city.data();
		double x0 = cx - w / 2.0 * blocks, z0 = cz - h / 2.0 * blocks;
		int bx0 = (int) x0, bz0 = (int) z0, bx1 = (int) (x0 + w * blocks), bz1 = (int) (z0 + h * blocks);
		List<Wanted> wanted = new ArrayList<>();
		for (int i : city.index().pois(bx0, bz0, bx1, bz1)) {
			Poi p = data.pois().get(i);
			String name = data.string(p.name());
			if (p.kind() != PoiKind.QUARTIERE || name == null) {
				continue;
			}
			boolean town = TOWNS.contains(name);
			if (town ? blocks >= 2.5 : blocks < 14 && blocks > 0.9) {
				wanted.add(new Wanted(new Label(name, town ? Kind.TOWN : Kind.QUARTER, (p.blockX() + 0.5 - x0) / blocks, (p.blockZ() + 0.5 - z0) / blocks, 0, null), town ? 0 : 3, 0));
			}
		}
		if (blocks < 6) {
			for (Atlante.Meta m : Atlante.all()) {
				if (m.x() >= bx0 && m.x() <= bx1 && m.z() >= bz0 && m.z() <= bz1 && m.kind() != Atlante.Kind.QUARTIERE) {
					boolean great = m.landmark() != it.trapanimafia.world.city.CityEnums.Landmark.NONE;
					if (great || blocks < 3) {
						// under its pin
						wanted.add(new Wanted(new Label(m.name(language), Kind.PLACE, (m.x() + 0.5 - x0) / blocks, (m.z() + 0.5 - z0) / blocks + height * 1.5, 0, m), great ? 1 : 2, 0));
					}
				}
			}
		}
		if (blocks < 2) {
			for (int i : city.index().areas(bx0, bz0, bx1, bz1)) {
				Area a = data.areas().get(i);
				String name = data.string(a.name());
				if (name != null && (a.kind() == AreaKind.PEDESTRIAN || a.kind() == AreaKind.PARK)) {
					double[] c = a.shape().centroid();
					wanted.add(new Wanted(new Label(name, Kind.SQUARE, (c[0] / 10 - x0) / blocks, (c[1] / 10 - z0) / blocks, 0, null), 4, 0));
				}
			}
		}
		if (blocks < 5) {
			streets(city, x0, z0, blocks, w, h, width, wanted);
		}
		wanted.sort(Comparator.comparingDouble(Wanted::rank).thenComparingDouble(k -> -k.length));
		List<Label> out = new ArrayList<>();
		List<double[]> taken = new ArrayList<>();
		Set<String> written = new HashSet<>();
		for (Wanted k : wanted) {
			Label l = k.label;
			int tw = width.applyAsInt(l.text);
			if (l.kind != Kind.TOWN && !written.add(l.text)) {
				continue;
			}
			if (l.angle == 0 && tw + 4 < w) {
				// a name near the border moves in a little rather than be missing
				l = new Label(l.text, l.kind, Math.clamp(l.x, tw / 2.0 + 2, w - tw / 2.0 - 2), Math.clamp(l.y, height / 2.0 + 2, h - height / 2.0 - 2), 0, l.meta);
			}
			// its room: the box round it, turned; a long slanted name as a row of small boxes
			int parts = l.angle == 0 ? 1 : Math.max(1, tw / Math.max(1, height));
			List<double[]> mine = new ArrayList<>();
			boolean free = true;
			for (int p = 0; p < parts && free; p++) {
				double s = parts == 1 ? 0 : (p + 0.5) / parts * tw - tw / 2.0, hw = parts == 1 ? tw / 2.0 : tw / 2.0 / parts + height * 0.4;
				double mx = l.x + Math.cos(l.angle) * s, my = l.y + Math.sin(l.angle) * s;
				double[] box = {mx - hw - 1, my - height / 2.0 - 1, mx + hw + 1, my + height / 2.0 + 1};
				free = box[0] >= 0 && box[1] >= 0 && box[2] <= w && box[3] <= h;
				for (double[] t : taken) {
					free &= box[2] < t[0] || box[0] > t[2] || box[3] < t[1] || box[1] > t[3];
				}
				mine.add(box);
			}
			if (free) {
				taken.addAll(mine);
				out.add(l);
			} else {
				written.remove(l.text);
			}
		}
		return out;
	}

	/** Each street once, along the longest straight stretch of it that can be seen and holds its name. */
	private static void streets(CityRepository.Loaded city, double x0, double z0, double blocks, int w, int h, ToIntFunction<String> width, List<Wanted> wanted) {
		CityData data = city.data();
		Map<String, Wanted> best = new HashMap<>();
		for (int i : city.index().roads((int) x0, (int) z0, (int) (x0 + w * blocks), (int) (z0 + h * blocks))) {
			Road r = data.roads().get(i);
			String name = data.string(r.name());
			int rank = switch (r.kind()) {
				case MOTORWAY, TRUNK, PRIMARY -> 0;
				case SECONDARY -> 1;
				case TERTIARY, PEDESTRIAN -> 2;
				case RESIDENTIAL, UNCLASSIFIED, LIVING_STREET -> 3;
				default -> 4;
			};
			if (name == null || r.kind() == RoadKind.RAIL || blocks > 3.5 && rank > 1 || blocks > 1.8 && rank > 2) {
				continue;
			}
			Polyline2 l = r.line();
			for (int a = 0; a + 1 < l.size(); a++) {
				// as far as it goes straight on
				int b = a + 1;
				double dx = l.x(b) - l.x(a), dz = l.z(b) - l.z(a);
				double heading = Math.atan2(dz, dx);
				while (b + 1 < l.size() && Math.abs(turn(heading, Math.atan2(l.z(b + 1) - l.z(b), l.x(b + 1) - l.x(b)))) < 0.16) {
					b++;
				}
				double ax = (l.x(a) / 10.0 - x0) / blocks, ay = (l.z(a) / 10.0 - z0) / blocks, bx = (l.x(b) / 10.0 - x0) / blocks, by = (l.z(b) / 10.0 - z0) / blocks;
				double[] seen = clip(ax, ay, bx, by, w, h);
				if (seen != null) {
					double length = Math.hypot(seen[2] - seen[0], seen[3] - seen[1]);
					int tw = width.applyAsInt(name);
					if (length >= tw * 0.8) {
						double angle = Math.atan2(by - ay, bx - ax);
						angle = angle > Math.PI / 2 ? angle - Math.PI : angle <= -Math.PI / 2 ? angle + Math.PI : angle;
						Wanted old = best.get(name);
						if (old == null || length > old.length) {
							best.put(name, new Wanted(new Label(name, Kind.STREET, (seen[0] + seen[2]) / 2, (seen[1] + seen[3]) / 2, angle, null), 5 + rank, length));
						}
					}
				}
				a = b - 1;
			}
		}
		wanted.addAll(best.values());
	}

	private static double turn(double a, double b) {
		double d = (b - a) % (2 * Math.PI);
		return d > Math.PI ? d - 2 * Math.PI : d < -Math.PI ? d + 2 * Math.PI : d;
	}

	/** The part of a line inside of the picture, or null. */
	private static double[] clip(double ax, double ay, double bx, double by, double w, double h) {
		double t0 = 0, t1 = 1, dx = bx - ax, dy = by - ay;
		double[][] sides = {{-dx, ax}, {dx, w - ax}, {-dy, ay}, {dy, h - ay}};
		for (double[] s : sides) {
			if (s[0] == 0) {
				if (s[1] < 0) {
					return null;
				}
				continue;
			}
			double t = s[1] / s[0];
			if (s[0] < 0) {
				t0 = Math.max(t0, t);
			} else {
				t1 = Math.min(t1, t);
			}
		}
		return t0 >= t1 ? null : new double[] {ax + t0 * dx, ay + t0 * dy, ax + t1 * dx, ay + t1 * dy};
	}
}
