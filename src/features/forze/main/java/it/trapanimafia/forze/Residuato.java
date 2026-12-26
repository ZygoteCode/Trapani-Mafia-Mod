package it.trapanimafia.forze;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.CityTerrain;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.city.CityFeatures.Road;
import it.trapanimafia.world.city.Polyline2;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.guide.Luoghi;
import it.trapanimafia.world.live.OpenGround;
import it.trapanimafia.world.live.Pieces;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.route.RouteFinder;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Something of the war found where people were digging (phase 28 [FA-35]): once in eighty days or so, on a Sunday, three hundred metres of the town are empty from half past eight to three in the afternoon. What it is, who sees to it and how is
 * none of the game's business: only the streets that are shut, and where one waits with a chair and a coffee. Pure but for the map.
 */
final class Residuato {
	/** One: the day, the middle of the ground that is emptied. */
	record Sgombero(long day, int x, int z) {
		boolean dentro(double px, double pz) {
			return Math.hypot(px - x, pz - z) < regole().raggio;
		}
	}

	/** Where a street comes in: a point on the edge, the way out along it, half its width. */
	record Varco(double x, double z, double ux, double uz, double half) {
	}

	/** Where one waits: the middle of a piece of level ground before a church, and the way who sits there looks. */
	record Attesa(int x, int z, int way) {
		private static final int[][] AVANTI = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

		int x(int right, int ahead) {
			return x - AVANTI[way][1] * right + AVANTI[way][0] * ahead;
		}

		int z(int right, int ahead) {
			return z + AVANTI[way][0] * right + AVANTI[way][1] * ahead;
		}

		/** The k-th of the ten chairs: two rows of five. */
		int[] sedia(int k) {
			return new int[] {x((k % 5 - 2) * 2, k / 5 == 0 ? 0 : -2), z((k % 5 - 2) * 2, k / 5 == 0 ? 0 : -2)};
		}
	}

	record Regole(int ogni, int raggio, double esce, double chiude, double lontano, double riapre, List<int[]> cantieri, boolean verificato) {
	}

	static final int SEDIE = 10;
	private static Regole rules;

	private Residuato() {
	}

	static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Residuato.class.getResourceAsStream("/data/trapani_mafia/forze/residuato.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				List<int[]> sites = new ArrayList<>();
				for (JsonElement e : o.getAsJsonArray("cantieri")) {
					sites.add(new int[] {e.getAsJsonArray().get(0).getAsInt(), e.getAsJsonArray().get(1).getAsInt()});
				}
				rules = new Regole(o.get("ogni").getAsInt(), o.get("raggio").getAsInt(), o.get("esce").getAsDouble(), o.get("chiude").getAsDouble(), o.get("lontano").getAsDouble(), o.get("riapre").getAsDouble(), List.copyOf(sites), o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("residuato.json", e);
			}
		}
		return rules;
	}

	/** The one of a stretch of eighty days: a Sunday that is not a feast. */
	private static Sgombero della(long stretch) {
		Regole r = regole();
		long h = CityHash.mix(stretch * 0x9E3779B97F4A7C15L + 0x35), day = stretch * r.ogni + 12 + Math.floorMod(h, r.ogni - 40L);
		while (CityCalendar.weekday(day) != 6 || CityCalendar.holiday(day) || CityCalendar.quiet(day)) {
			day++;
		}
		int[] at = r.cantieri.get((int) Math.floorMod(h >>> 17, (long) r.cantieri.size()));
		return new Sgombero(day, at[0], at[1]);
	}

	/** That of a day, or null: hardly ever is there one. */
	static Sgombero di(long day) {
		Sgombero s = della(Math.floorDiv(day, (long) regole().ogni));
		return s.day == day ? s : null;
	}

	/** Whether people have been told of it: from the Thursday before. */
	static Sgombero annunciato(long day) {
		for (int n = 1; n <= 3; n++) {
			Sgombero s = di(day + n);
			if (s != null) {
				return s;
			}
		}
		return null;
	}

	/** Whether nobody may be there now. */
	static boolean chiuso(double hour) {
		return hour >= regole().chiude && hour < regole().riapre;
	}

	// ------------------------------------------------------------------ the edge

	/** The streets cars go along that cross the edge, one mark for each. */
	static List<Varco> varchi(CityRepository.Loaded city, Sgombero s) {
		return varchi(city, s.x, s.z, regole().raggio, road -> RouteFinder.drivable(road) && road.layer() == 0);
	}

	/** Where some streets cross the edge of a circle. */
	static List<Varco> varchi(CityRepository.Loaded city, int cx, int cz, double r, java.util.function.Predicate<Road> which) {
		int reach = (int) r + 4;
		List<Varco> out = new ArrayList<>();
		for (int k : city.index().roads(cx - reach, cz - reach, cx + reach, cz + reach)) {
			Road road = city.data().roads().get(k);
			if (!which.test(road)) {
				continue;
			}
			Polyline2 l = road.line();
			for (int i = 1; i < l.size(); i++) {
				double ax = l.x(i - 1) / 10.0 - cx, az = l.z(i - 1) / 10.0 - cz, bx = l.x(i) / 10.0 - cx, bz = l.z(i) / 10.0 - cz;
				if (Math.hypot(ax, az) < r == Math.hypot(bx, bz) < r) {
					continue;
				}
				// where on this leg the distance is just that
				double lo = 0, hi = 1;
				boolean in = Math.hypot(ax, az) < r;
				for (int n = 0; n < 24; n++) {
					double t = (lo + hi) / 2, d = Math.hypot(ax + (bx - ax) * t, az + (bz - az) * t);
					if (d < r == in) {
						lo = t;
					} else {
						hi = t;
					}
				}
				double x = cx + ax + (bx - ax) * lo, z = cz + az + (bz - az) * lo, len = Math.max(1e-6, Math.hypot(bx - ax, bz - az)), way = in ? 1 : -1;
				if (out.stream().noneMatch(v -> Math.hypot(v.x - x, v.z - z) < 8)) {
					out.add(new Varco(x, z, (bx - ax) / len * way, (bz - az) / len * way, road.widthDm() / 20.0));
				}
			}
		}
		return List.copyOf(out);
	}

	/** Before the churches round about, farther than the edge but not by much: as many as three. */
	static List<Attesa> attese(CityRepository.Loaded city, Sgombero s) {
		List<Attesa> out = new ArrayList<>();
		int[][] ahead = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
		for (Poi p : Luoghi.vicini(city, s.x, s.z, 1_500, k -> k == PoiKind.PLACE_OF_WORSHIP)) {
			if (Math.hypot(p.blockX() - s.x, p.blockZ() - s.z) < regole().raggio + 40 || out.stream().anyMatch(a -> Math.hypot(a.x - p.blockX(), a.z - p.blockZ()) < 160)) {
				continue;
			}
			Attesa best = null;
			double near = 46;
			for (int dx = -44; dx <= 44; dx += 2) {
				for (int dz = -44; dz <= 44; dz += 2) {
					double far = Math.hypot(dx, dz);
					if (far >= near) {
						continue;
					}
					for (int way = 0; way < 4; way++) {
						int cx = p.blockX() + dx, cz = p.blockZ() + dz, rx = -ahead[way][1], rz = ahead[way][0], fx = ahead[way][0], fz = ahead[way][1];
						int x0 = Math.min(cx - 5 * rx - 3 * fx, cx + 5 * rx + 3 * fx), x1 = Math.max(cx - 5 * rx - 3 * fx, cx + 5 * rx + 3 * fx), z0 = Math.min(cz - 5 * rz - 3 * fz, cz + 5 * rz + 3 * fz), z1 = Math.max(cz - 5 * rz - 3 * fz, cz + 5 * rz + 3 * fz);
						if (OpenGround.level(city.data(), city.index(), x0, z0, x1, z1, OpenGround.Where.PEOPLE) != Integer.MIN_VALUE) {
							best = new Attesa(cx, cz, way);
							near = far;
							break;
						}
					}
				}
			}
			if (best != null && !s.dentro(best.x, best.z)) {
				out.add(best);
				if (out.size() == 3) {
					break;
				}
			}
		}
		return List.copyOf(out);
	}

	/** The way of the plans somebody looks who looks along a direction. */
	static int verso(double ux, double uz) {
		return Math.abs(ux) > Math.abs(uz) ? ux > 0 ? 1 : 3 : uz > 0 ? 2 : 0;
	}

	/** The barriers, the signs; the chairs and the tables where one waits. */
	static List<SetUps.SetUp> cose(CityRepository.Loaded city, Sgombero s) {
		List<SetUps.SetUp> out = new ArrayList<>();
		Regole r = regole();
		int n = 0;
		for (Varco v : varchi(city, s)) {
			int many = Math.max(1, (int) Math.round(v.half)), way = verso(v.ux, v.uz);
			for (int k = 0; k < many; k++) {
				double across = (k - (many - 1) / 2.0) * 2;
				int x = (int) Math.floor(v.x - v.uz * across), z = (int) Math.floor(v.z + v.ux * across);
				out.add(new SetUps.SetUp("residuato/transenna/" + n + "/" + k, x, z, r.chiude, r.riapre, () -> new Pieces().add("transenna", x, CityTerrain.streetStandY(x, z), z, way).blocks()).vicino(1));
			}
			int x = (int) Math.floor(v.x - v.uz * (v.half + 1.4) + v.ux * 1.6), z = (int) Math.floor(v.z + v.ux * (v.half + 1.4) + v.uz * 1.6);
			out.add(new SetUps.SetUp("residuato/cartello/" + n++, x, z, r.esce, r.riapre + 0.3, () -> new Pieces().add("cartello_sgomberato", x, CityTerrain.standY(x, z), z, way).blocks()).vicino(2));
		}
		n = 0;
		for (Attesa a : attese(city, s)) {
			int here = n++;
			for (int k = 0; k < SEDIE; k++) {
				int[] at = a.sedia(k);
				out.add(new SetUps.SetUp("residuato/sedia/" + here + "/" + k, at[0], at[1], r.esce, r.riapre + 0.6, () -> new Pieces().add("sedia_bistrot", at[0], CityTerrain.standY(at[0], at[1]), at[1], a.way).blocks()));
			}
			int x = a.x(0, 3), z = a.z(0, 3);
			out.add(new SetUps.SetUp("residuato/tavolo/" + here, x, z, r.esce, r.riapre + 0.6, () -> new Pieces().add("tavolo_ristoro", x, CityTerrain.standY(x, z), z, a.way + 2 & 3).blocks()));
		}
		return out;
	}
}
