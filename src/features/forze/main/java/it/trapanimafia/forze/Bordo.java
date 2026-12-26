package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.Colture;
import it.trapanimafia.world.live.SetUps;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio.Ormeggio;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * What one walks on aboard the «Zefira» while she lies at the quay (phase 28 [FA-39]): her mesh is drawn by the screen, and here is what is hard of it, from the plan the same script writes (zefira.json): the decks, the walls of the rooms with
 * their doors, the rails, the ladders, the gangway. The places are hers: right of the middle, ahead of it, how high over the main deck, in blocks. Pure.
 */
final class Bordo {
	/** The height of the feet on the main deck. */
	static final int COPERTA = 65;
	private static final int PIENO = 0, SOFFITTO = 8, RINGHIERA = 9;

	private record Ponte(double da, double a, double sinistra, double destra, int h) {
	}

	private record Muro(double r0, double r1, double a0, double a1, double h, double alto, double[][] porte) {
		boolean qui(double r, double a) {
			double thick = 0.5;
			boolean along = r0 == r1;
			if (along ? Math.abs(r - r0) > thick || a < a0 - thick || a > a1 + thick : Math.abs(a - a0) > thick || r < r0 - thick || r > r1 + thick) {
				return false;
			}
			for (double[] d : porte) {
				double u = along ? a : r;
				if (u > d[0] && u < d[1]) {
					return false;
				}
			}
			return true;
		}
	}

	private static double[][] mezza;
	private static List<Ponte> ponti;
	private static List<Muro> muri, cose;
	private static List<double[]> scale;
	private static double[] passerella;
	private static Map<BlockPos, Integer> hard;

	private Bordo() {
	}

	private static double[] due(JsonObject o, String key) {
		JsonArray a = o.getAsJsonArray(key);
		return new double[] {Math.min(a.get(0).getAsDouble(), a.get(1).getAsDouble()), Math.max(a.get(0).getAsDouble(), a.get(1).getAsDouble())};
	}

	private static synchronized void leggi() {
		if (mezza != null) {
			return;
		}
		try (InputStream in = Bordo.class.getResourceAsStream("/data/trapani_mafia/forze/zefira.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			List<double[]> half = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("mezza")) {
				half.add(new double[] {e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble()});
			}
			List<Ponte> decks = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("ponti")) {
				JsonObject d = e.getAsJsonObject();
				double[] wide = d.has("r") ? due(d, "r") : new double[] {-99, 99};
				double a = d.get("da").getAsDouble(), b = d.get("a").getAsDouble();
				decks.add(new Ponte(a, b, wide[0], wide[1], d.get("h").getAsInt()));
			}
			ponti = decks;
			muri = muri(o.getAsJsonArray("muri"));
			cose = muri(o.getAsJsonArray("cose"));
			List<double[]> stairs = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("scale")) {
				JsonObject s = e.getAsJsonObject();
				double[] r = due(s, "r");
				stairs.add(new double[] {r[0], r[1], s.get("da").getAsDouble(), s.get("a").getAsDouble(), s.get("h0").getAsDouble(), s.get("h1").getAsDouble()});
			}
			scale = stairs;
			JsonObject g = o.getAsJsonObject("passerella");
			passerella = new double[] {g.get("a").getAsDouble(), g.get("largo").getAsDouble(), g.getAsJsonArray("r").get(0).getAsDouble(), g.getAsJsonArray("r").get(1).getAsDouble(), g.getAsJsonArray("h").get(0).getAsDouble(), g.getAsJsonArray("h").get(1).getAsDouble()};
			mezza = half.toArray(double[][]::new);
		} catch (IOException | NullPointerException e) {
			throw new IllegalStateException("zefira.json", e);
		}
	}

	private static List<Muro> muri(JsonArray all) {
		List<Muro> out = new ArrayList<>();
		for (JsonElement e : all) {
			JsonObject w = e.getAsJsonObject();
			double[] r = due(w, "r"), a = due(w, "a");
			List<double[]> doors = new ArrayList<>();
			if (w.has("porte")) {
				for (JsonElement d : w.getAsJsonArray("porte")) {
					double p = d.getAsJsonArray().get(0).getAsDouble(), q = d.getAsJsonArray().get(1).getAsDouble();
					doors.add(new double[] {Math.min(p, q), Math.max(p, q)});
				}
			}
			out.add(new Muro(r[0], r[1], a[0], a[1], w.get("h").getAsDouble(), w.get("alto").getAsDouble(), doors.toArray(double[][]::new)));
		}
		return List.copyOf(out);
	}

	// ------------------------------------------------------------------ from her places to those of the world

	/** A point of her in the world, {x, z}. */
	static double[] punto(double right, double ahead) {
		Ormeggio o = Navigazione.ZEFIRA;
		double a = Math.toRadians(o.yaw()), fx = -Math.sin(a), fz = Math.cos(a);
		return new double[] {o.x() + fx * ahead - fz * right, o.z() + fz * ahead + fx * right};
	}

	/** A point of the world as a place of hers, {right, ahead}. */
	static double[] nave(double x, double z) {
		Ormeggio o = Navigazione.ZEFIRA;
		double a = Math.toRadians(o.yaw()), fx = -Math.sin(a), fz = Math.cos(a), dx = x - o.x(), dz = z - o.z();
		return new double[] {-dx * fz + dz * fx, dx * fx + dz * fz};
	}

	/** The way of the plans in which somebody aboard looks who looks ahead (0), to her right (1), astern (2), to her left (3). */
	static int verso(int turn) {
		double a = Math.toRadians(Navigazione.ZEFIRA.yaw());
		return Residuato.verso(-Math.sin(a), Math.cos(a)) + turn & 3;
	}

	/** Half the width of the deck at a place along her. */
	static double mezza(double ahead) {
		leggi();
		for (int k = 1; k < mezza.length; k++) {
			double[] p = mezza[k - 1], q = mezza[k];
			if (ahead <= p[0] && ahead >= q[0]) {
				return p[1] + (q[1] - p[1]) * (p[0] - ahead) / (p[0] - q[0]);
			}
		}
		return -1;
	}

	/** Whether somebody is aboard, or on her gangway over the water. */
	static boolean aBordo(double x, double y, double z) {
		double[] at = nave(x, z);
		return y > COPERTA - 0.6 && y < COPERTA + 12 && Math.abs(at[1]) < 27 && Math.abs(at[0]) <= Math.max(0, mezza(Math.clamp(at[1], -26, 26))) + 0.8;
	}

	// ------------------------------------------------------------------ what is hard

	/** What is hard of her: each block and its shape ({@link Colture#FORMA}). */
	static synchronized Map<BlockPos, Integer> duro() {
		leggi();
		if (hard != null) {
			return hard;
		}
		Map<BlockPos, Integer> out = new HashMap<>();
		Ormeggio o = Navigazione.ZEFIRA;
		int cx = (int) Math.floor(o.x()), cz = (int) Math.floor(o.z());
		for (int x = cx - 32; x <= cx + 32; x++) {
			for (int z = cz - 14; z <= cz + 14; z++) {
				double[] at = nave(x + 0.5, z + 0.5);
				colonna(out, x, z, at[0], at[1]);
			}
		}
		return hard = Map.copyOf(out);
	}

	private static void metti(Map<BlockPos, Integer> out, int x, double feet, int z, int shape) {
		out.put(new BlockPos(x, COPERTA + (int) Math.floor(feet), z), shape);
	}

	private static void colonna(Map<BlockPos, Integer> out, int x, int z, double r, double a) {
		double half = mezza(a);
		boolean in = half >= 0 && Math.abs(r) <= half;
		double[] g = passerella;
		boolean way = Math.abs(a - g[0]) <= 1.0;
		if (!in) {
			if (way && r >= g[2] && r < -half) { // the gangway, from the quay up to the deck
				double h = g[4] + (g[5] - g[4]) * Math.clamp((r - g[2]) / (g[3] - g[2]), 0, 1);
				int eighths = Math.clamp((int) Math.round((h + 1) * 8), 1, 8);
				metti(out, x, -1, z, eighths == 8 ? PIENO : eighths);
			} else if (Math.abs(a - g[0]) <= 2.0 && r > g[2] + 1.4 && r < -half) {
				metti(out, x, -1, z, RINGHIERA);
				metti(out, x, 0, z, RINGHIERA);
			} else if (half >= 0 ? Math.abs(r) <= half + 1.05 : Math.abs(a) < 27.2 && Math.abs(r) <= Math.max(0, mezza(Math.clamp(a, -26, 26))) + 1.05) {
				boolean bow = a > 8.4; // from where the two steps begin
				metti(out, x, bow ? 1 : 0, z, RINGHIERA); // the rail all round, the bulwark at the bow
				metti(out, x, bow ? 0 : -1, z, PIENO);
			}
			for (Muro w : muri) { // the wings of the bridge go beyond her side
				for (int k = 0; w.h == 3 && k < w.alto && w.qui(r, a); k++) {
					metti(out, x, w.h + k, z, PIENO);
				}
			}
			return;
		}
		for (Ponte d : ponti) {
			if (d.h < 3 && a >= Math.min(d.da, d.a) && a <= Math.max(d.da, d.a)) {
				metti(out, x, d.h - 1, z, PIENO);
			}
		}
		boolean upstairs = false, bridge = false;
		for (Ponte d : ponti) {
			if (d.h == 3 && a >= Math.min(d.da, d.a) && a <= Math.max(d.da, d.a) && r >= d.sinistra - 0.5 && r <= d.destra + 0.5) {
				upstairs = true;
				bridge |= d.destra > 4;
			}
		}
		for (Muro w : muri) {
			if (w.qui(r, a)) {
				for (int k = 0; k < w.alto; k++) {
					metti(out, x, w.h + k, z, PIENO);
				}
			}
		}
		if (upstairs) {
			out.putIfAbsent(new BlockPos(x, COPERTA + 2, z), SOFFITTO);
			if (bridge) {
				metti(out, x, 6, z, PIENO); // nobody jumps through the roof
			}
		}
		for (double[] s : scale) {
			if (r >= s[0] - 0.1 && r <= s[1] + 0.1 && a >= Math.min(s[2], s[3]) && a <= Math.max(s[2], s[3])) {
				double long_ = Math.abs(s[3] - s[2]), t = (a - s[2]) / (s[3] - s[2]);
				int steps = (int) Math.round((s[5] - s[4]) * 2), n = Math.min(steps, (int) (t * steps) + 1);
				double feet = s[4] + n * 0.5;
				for (int k = 0; k + 1 <= feet; k++) {
					metti(out, x, k, z, PIENO);
				}
				if (feet % 1 != 0) {
					metti(out, x, Math.floor(feet), z, 4);
				}
				if (long_ > 3 && feet < 3) {
					out.remove(new BlockPos(x, COPERTA + 2, z)); // room for the head on the way up
					if (feet > 2) {
						metti(out, x, 2, z, 4);
					}
				}
				return;
			}
		}
		// the rail round the deck of the boats: over the passages below it, and at its end but for the ladder
		if (a > -10.5 && a <= 4.5 && Math.abs(r) > 3.46 || a > -10.5 && a <= -9.5 && !(r >= 0.9 && r <= 3.1)) {
			metti(out, x, 3, z, RINGHIERA);
		}
		for (Muro w : cose) {
			if (r >= w.r0 && r <= w.r1 && a >= w.a0 && a <= w.a1) {
				for (int k = 0; k < (int) w.alto; k++) {
					metti(out, x, w.h + k, z, PIENO);
				}
				if (w.alto % 1 != 0) {
					metti(out, x, w.h + (int) w.alto, z, 4);
				}
			}
		}
	}

	/** Where one stands on a deck of hers, as a block of the world, the feet at its bottom: the nearest free one to a place. */
	static BlockPos piedi(double right, double ahead, int h) {
		double[] at = punto(right, ahead);
		Map<BlockPos, Integer> all = duro();
		BlockPos best = null;
		double near = 9;
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos p = new BlockPos((int) Math.floor(at[0]) + dx, COPERTA + h, (int) Math.floor(at[1]) + dz);
				double far = Math.hypot(p.getX() + 0.5 - at[0], p.getZ() + 0.5 - at[1]);
				Integer under = all.get(p.below());
				if (far < near && under != null && (under == PIENO || under == SOFFITTO) && !all.containsKey(p) && !all.containsKey(p.above())) {
					near = far;
					best = p;
				}
			}
		}
		return best;
	}

	/** The pieces that go up with her, a slice of her length at a time; and the chain across the gangway when there are no visits. */
	static List<SetUps.SetUp> cose(double from, double to) {
		Map<Integer, Map<BlockPos, BlockState>> slices = new TreeMap<>();
		duro().forEach((at, shape) -> slices.computeIfAbsent(Math.floorDiv(at.getX(), 5), k -> new LinkedHashMap<>()).put(at, Colture.PONTE_NAVE.defaultBlockState().setValue(Colture.FORMA, shape)));
		List<SetUps.SetUp> out = new ArrayList<>();
		slices.forEach((k, blocks) -> {
			BlockPos any = blocks.keySet().iterator().next();
			out.add(new SetUps.SetUp("zefira/ponte/" + k, any.getX(), any.getZ(), from, to, () -> blocks));
		});
		return out;
	}

	/** The chain across the head of the gangway. */
	static SetUps.SetUp catena(String id, double from, double to) {
		double[] g = passerella();
		Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
		for (double a = g[0] - 0.9; a <= g[0] + 0.9; a += 0.45) {
			double[] at = punto(-mezza(g[0]) + 0.2, a);
			blocks.put(BlockPos.containing(at[0], COPERTA + 0.5, at[1]), Colture.PONTE_NAVE.defaultBlockState().setValue(Colture.FORMA, RINGHIERA));
		}
		BlockPos any = blocks.keySet().iterator().next();
		return new SetUps.SetUp("zefira/catena/" + id, any.getX(), any.getZ(), from, to, () -> blocks);
	}

	static double[] passerella() {
		leggi();
		return passerella;
	}
}
