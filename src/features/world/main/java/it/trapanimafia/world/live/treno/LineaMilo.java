package it.trapanimafia.world.live.treno;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.TerrainModel;
import it.trapanimafia.world.geo.TrapaniGrid;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The railway from Trapani to Alcamo by Milo and Segesta (phase 20 [PV-8]), forty-seven kilometres as OpenStreetMap has them, shut and waiting (data/trapani_mafia/provincia/ferrovia_milo.json,
 * tools/gen_ferrovia_milo.py). A railway does not go up and down with the hills: its bed is a line of its own, never steeper than two metres in a hundred, and the ground makes way for it: a
 * cutting, a bank of earth, a viaduct, a tunnel. The first two kilometres are those of the line of Marsala ({@link Ferrovia}). Pure.
 */
public final class LineaMilo {
	/** What the line runs in at a place. */
	public enum Sezione {
		/** On tracks that were there already. */
		ALTRUI, TERRA, VIADOTTO, GALLERIA
	}

	/** Where a column is along the line, in metres from the station of Trapani, and how far to its right (or left, less than 0). */
	public record Posto(double s, double d) {
		public double lontano() {
			return Math.abs(d);
		}
	}

	public record Stazione(String id, String nome, double s) {
	}

	/** How steep it may be; from sample to sample; how wide the bed is on each side of the axis. */
	private static final double PENDENZA = 0.021, PASSO = 4;
	public static final double LETTO = 3;
	/** How deep a cutting may be, how high a bank, before it is better to dig or to build. */
	private static final double SCAVO = 11, RIPORTO = 9;
	/** How far from the axis the ground still makes way. */
	public static final double FASCIA = 26;
	private static final int CELLA = 32;

	private static final double[] X, Z, LUNGO;
	private static final int[] TIPO;
	/** Where it has its own track. */
	public static final double DA, A, LUNGA;
	private static final List<Stazione> STAZIONI = new ArrayList<>();
	private static final Map<Long, int[]> CELLE = new HashMap<>();
	private static volatile double[] quota;

	static {
		try (var in = LineaMilo.class.getResourceAsStream("/data/trapani_mafia/provincia/ferrovia_milo.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(java.util.Objects.requireNonNull(in, "ferrovia_milo.json"), StandardCharsets.UTF_8)).getAsJsonObject();
			DA = o.get("da").getAsDouble();
			A = o.get("a").getAsDouble();
			JsonArray p = o.getAsJsonArray("punti");
			int n = p.size();
			X = new double[n];
			Z = new double[n];
			LUNGO = new double[n];
			TIPO = new int[n];
			for (int k = 0; k < n; k++) {
				JsonArray q = p.get(k).getAsJsonArray();
				X[k] = q.get(0).getAsDouble();
				Z[k] = q.get(1).getAsDouble();
				TIPO[k] = q.get(2).getAsInt();
				LUNGO[k] = k == 0 ? 0 : LUNGO[k - 1] + Math.hypot(X[k] - X[k - 1], Z[k] - Z[k - 1]);
			}
			LUNGA = LUNGO[n - 1];
			for (JsonElement e : o.getAsJsonArray("stazioni")) {
				JsonArray q = e.getAsJsonArray();
				STAZIONI.add(new Stazione(q.get(0).getAsString(), q.get(1).getAsString(), q.get(2).getAsDouble()));
			}
		} catch (IOException e) {
			throw new IllegalStateException("unreadable data: provincia/ferrovia_milo.json", e);
		}
		Map<Long, java.util.TreeSet<Integer>> cells = new HashMap<>();
		for (int k = 1; k < X.length; k++) {
			double long_ = LUNGO[k] - LUNGO[k - 1];
			for (double t = 0; t <= long_ + 8; t += 8) {
				double f = Math.min(1, t / Math.max(long_, 1e-6)), x = X[k - 1] + (X[k] - X[k - 1]) * f, z = Z[k - 1] + (Z[k] - Z[k - 1]) * f;
				for (int cz = Math.floorDiv((int) Math.floor(z - FASCIA), CELLA); cz <= Math.floorDiv((int) Math.floor(z + FASCIA), CELLA); cz++) {
					for (int cx = Math.floorDiv((int) Math.floor(x - FASCIA), CELLA); cx <= Math.floorDiv((int) Math.floor(x + FASCIA), CELLA); cx++) {
						cells.computeIfAbsent(key(cx, cz), q -> new java.util.TreeSet<>()).add(k);
					}
				}
			}
		}
		cells.forEach((c, all) -> CELLE.put(c, all.stream().mapToInt(Integer::intValue).toArray()));
	}

	private LineaMilo() {
	}

	private static long key(int cx, int cz) {
		return (long) cx << 32 | cz & 0xFFFFFFFFL;
	}

	public static List<Stazione> stazioni() {
		return List.copyOf(STAZIONI);
	}

	public static Stazione stazione(String id) {
		return STAZIONI.stream().filter(s -> s.id.equals(id)).findFirst().orElseThrow();
	}

	/** The point of the line so far from Trapani, {x, z}, and which way it goes there, {dx, dz}. */
	public static double[] at(double s) {
		s = Math.clamp(s, 0, LUNGA);
		int low = 0, high = X.length - 2;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (LUNGO[mid] <= s) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		double leg = Math.max(1e-6, LUNGO[low + 1] - LUNGO[low]), f = (s - LUNGO[low]) / leg;
		return new double[] {X[low] + (X[low + 1] - X[low]) * f, Z[low] + (Z[low + 1] - Z[low]) * f, (X[low + 1] - X[low]) / leg, (Z[low + 1] - Z[low]) / leg};
	}

	private static int tipo(double s) {
		int low = 0, high = X.length - 2;
		while (low < high) {
			int mid = (low + high + 1) >>> 1;
			if (LUNGO[mid] <= s) {
				low = mid;
			} else {
				high = mid - 1;
			}
		}
		return TIPO[low];
	}

	/** Whether a rectangle may touch the line. */
	public static boolean vicina(int x0, int z0, int x1, int z1) {
		for (int cz = Math.floorDiv(z0, CELLA); cz <= Math.floorDiv(z1, CELLA); cz++) {
			for (int cx = Math.floorDiv(x0, CELLA); cx <= Math.floorDiv(x1, CELLA); cx++) {
				if (CELLE.containsKey(key(cx, cz))) {
					return true;
				}
			}
		}
		return false;
	}

	/** Where a point is along the line, or null when it is farther than its strip. */
	public static Posto proietta(double x, double z) {
		int[] near = CELLE.get(key(Math.floorDiv((int) Math.floor(x), CELLA), Math.floorDiv((int) Math.floor(z), CELLA)));
		if (near == null) {
			return null;
		}
		double best = FASCIA, at = 0, side = 0;
		for (int k : near) {
			double dx = X[k] - X[k - 1], dz = Z[k] - Z[k - 1], l = Math.max(1e-9, dx * dx + dz * dz), t = Math.clamp(((x - X[k - 1]) * dx + (z - Z[k - 1]) * dz) / l, 0, 1);
			double ox = x - X[k - 1] - dx * t, oz = z - Z[k - 1] - dz * t, d = Math.hypot(ox, oz);
			if (d < best) {
				best = d;
				at = LUNGO[k - 1] + (LUNGO[k] - LUNGO[k - 1]) * t;
				side = Math.signum(-dz * ox + dx * oz);
			}
		}
		return best >= FASCIA ? null : new Posto(at, best * (side == 0 ? 1 : side));
	}

	// ------------------------------------------------------------------ the profile

	private static double suolo(double s) {
		double[] p = at(s);
		TerrainModel t = TerrainModel.get();
		double h = t == null ? Double.NaN : t.heightAt(p[0], p[1]);
		return Double.isNaN(h) ? TrapaniGrid.GROUND_Y : TrapaniGrid.SEA_SURFACE_Y + Math.max(1, h);
	}

	private static double[] profilo() {
		double[] known = quota;
		if (known != null) {
			return known;
		}
		synchronized (LineaMilo.class) {
			if (quota != null) {
				return quota;
			}
			int n = (int) Math.ceil(LUNGA / PASSO) + 2;
			double[] t = new double[n];
			for (int k = 0; k < n; k++) {
				t[k] = suolo(k * PASSO);
			}
			// over a bridge and under a hill the ground does not count: from one end to the other
			for (int k = 1; k < n; k++) {
				if (tipo(k * PASSO) != 0) {
					int from = k - 1, to = k;
					while (to < n - 1 && tipo(to * PASSO) != 0) {
						to++;
					}
					for (int j = k; j < to; j++) {
						t[j] = t[from] + (t[to] - t[from]) * (j - from) / (to - from);
					}
					k = to;
				}
			}
			t = media(t, 10);
			// halfway between the line that only fills and the one that only digs, neither steeper than it may
			double[] up = t.clone(), low = t.clone();
			double step = PENDENZA * PASSO;
			for (int k = 1; k < n; k++) {
				up[k] = Math.max(up[k], up[k - 1] - step);
				low[k] = Math.min(low[k], low[k - 1] + step);
			}
			for (int k = n - 2; k >= 0; k--) {
				up[k] = Math.max(up[k], up[k + 1] - step);
				low[k] = Math.min(low[k], low[k + 1] + step);
			}
			double[] mid = new double[n];
			for (int k = 0; k < n; k++) {
				mid[k] = (up[k] + low[k]) / 2;
			}
			mid = media(mid, 16);
			// where it leaves the tracks of the others, and where it comes back to them, it is at their height
			double[] at = {DA, A};
			for (int e = 0; e < 2; e++) {
				double off = suolo(at[e]) - mid[(int) Math.round(at[e] / PASSO)];
				for (int k = 0; k < n; k++) {
					double far = Math.abs(k * PASSO - at[e]), run = Math.max(400, Math.abs(off) / 0.008);
					mid[k] += off * Math.max(0, 1 - far / run);
				}
			}
			quota = mid;
			return mid;
		}
	}

	private static double[] media(double[] v, int round) {
		double[] sum = new double[v.length + 1], out = new double[v.length];
		for (int k = 0; k < v.length; k++) {
			sum[k + 1] = sum[k] + v[k];
		}
		for (int k = 0; k < v.length; k++) {
			int a = Math.max(0, k - round), b = Math.min(v.length - 1, k + round);
			out[k] = (sum[b + 1] - sum[a]) / (b - a + 1);
		}
		return out;
	}

	/** The height of the bed so far along the line: its ballast lies on this block. */
	public static double quota(double s) {
		double[] q = profilo();
		double i = Math.clamp(s / PASSO, 0, q.length - 1.001);
		int k = (int) i;
		return q[k] + (q[k + 1] - q[k]) * (i - k);
	}

	/** The block of the bed so far along the line: the last whole one. */
	public static int letto(double s) {
		return (int) Math.floor(quota(s) + 0.125);
	}

	/** How many quarters of a block the ballast goes on over that block, 0 to 3. */
	public static int quarti(double s) {
		return (int) Math.floor((quota(s) + 0.125 - letto(s)) * 4);
	}

	public static Sezione sezione(double s) {
		if (s < DA || s > A) {
			return Sezione.ALTRUI;
		}
		int kind = tipo(s);
		double over = suolo(s) - quota(s);
		return over > SCAVO || kind == 2 && over > 6 ? Sezione.GALLERIA : over < -RIPORTO || kind == 1 && over < -2 ? Sezione.VIADOTTO : Sezione.TERRA;
	}

	/** How far from its middle a station has its platform, how wide it is, from where: on the right of who goes to Alcamo. */
	public static final double BANCHINA = 36, BANCHINA_DA = 2.6, BANCHINA_A = 6.6;

	/** The station whose platform a place is on, or null: not where the line runs on the tracks of the others, that have their own. */
	public static Stazione marciapiede(Posto p) {
		if (p.d < BANCHINA_DA || p.d > BANCHINA_A) {
			return null;
		}
		for (Stazione q : STAZIONI) {
			if (Math.abs(p.s - q.s) <= BANCHINA && sezione(q.s) == Sezione.TERRA) {
				return q;
			}
		}
		return null;
	}

	/** A road whose level is so far from that of the bed goes over it, or under it, on a bridge; nearer than this the two meet on the level. */
	public static final int SCAVALCA = 6;

	/**
	 * The ground block of a column beside the line, given what it would be without it: the bed in the middle, the sides of a cutting or of a bank, gentler where a road crosses.
	 *
	 * @param strada whether it is a road
	 */
	public static int livello(int x, int z, int natural, boolean strada) {
		Posto p = proietta(x + 0.5, z + 0.5);
		if (p == null || sezione(p.s) != Sezione.TERRA) {
			return natural;
		}
		int bed = letto(p.s);
		if (!strada && marciapiede(p) != null) {
			return bed + 1;
		}
		if (strada && Math.abs(natural - bed) >= SCAVALCA) {
			return natural;
		}
		double far = Math.max(0, p.lontano() - LETTO), down = strada ? 0.3 : 0.9, up = strada ? 0.3 : 1.3;
		return Math.clamp(natural, bed - (int) Math.ceil(far * down), bed + (int) Math.ceil(far * up));
	}
}
