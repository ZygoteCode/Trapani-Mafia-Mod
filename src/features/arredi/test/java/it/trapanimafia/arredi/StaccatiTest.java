package it.trapanimafia.arredi;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Nothing floats by itself (phase 15 [NC2-10, NC3-224]): in every piece as Blockbench exports it, each box touches another, or the ground, or the wall behind; what is meant to be apart is declared in
 * art/blockbench/staccati.json with its reason. tools/collauda_modello.py says the same and more, and hangs what floats on a pin ({@code unisci}).
 */
class StaccatiTest {
	private static final Path ART = Path.of("art/blockbench"), EXPORT = ART.resolve("export/block/arredi");
	/** How far two boxes may be and still be said to touch, in sixteenths of a block. */
	private static final double TOUCH = 0.36;

	private record Box(double[] mid, double[][] axes, double[] half, String name) {
	}

	@Test
	void nothingFloats() throws IOException {
		Set<String> declared = JsonParser.parseString(Files.readString(ART.resolve("staccati.json"))).getAsJsonObject().keySet();
		List<String> bad = Collections.synchronizedList(new ArrayList<>());
		List<Path> all;
		try (Stream<Path> files = Files.list(EXPORT)) {
			all = files.filter(f -> f.toString().endsWith(".json")).sorted().toList();
		}
		assertTrue(all.size() > 700, "only " + all.size());
		all.parallelStream().forEach(file -> {
			String name = file.getFileName().toString().replace(".json", "");
			try {
				String floats = declared.contains(name) ? null : floating(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
				if (floats != null) {
					bad.add(name + ": " + floats);
				}
			} catch (IOException e) {
				bad.add(name + ": " + e);
			}
		});
		Collections.sort(bad);
		assertTrue(bad.isEmpty(), "boxes in the air (python tools/collauda_modello.py unisci):\n" + String.join("\n", bad));
	}

	private static String floating(JsonObject model) {
		JsonArray elements = model.getAsJsonArray("elements");
		if (elements == null || elements.isEmpty()) {
			return null;
		}
		List<Box> boxes = new ArrayList<>();
		for (JsonElement e : elements) {
			boxes.add(box(e.getAsJsonObject()));
		}
		int n = boxes.size();
		int[] of = new int[n + 1];
		for (int k = 0; k <= n; k++) {
			of[k] = k;
		}
		for (int i = 0; i < n; i++) {
			Box a = boxes.get(i);
			for (int j = i + 1; j < n; j++) {
				if (find(of, i) != find(of, j) && touch(a, boxes.get(j))) {
					of[find(of, i)] = find(of, j);
				}
			}
			double low = a.mid[1], back = a.mid[2];
			for (int k = 0; k < 3; k++) {
				low -= Math.abs(a.axes[k][1]) * a.half[k];
				back += Math.abs(a.axes[k][2]) * a.half[k];
			}
			if (low <= TOUCH || Math.abs(back - 16) <= TOUCH) {
				of[find(of, i)] = find(of, n);
			}
		}
		// all in one group, whether it stands on the ground or hangs from something else
		Set<Integer> groups = new HashSet<>();
		int held = find(of, n);
		String last = null;
		for (int k = 0; k < n; k++) {
			int g = find(of, k);
			groups.add(g);
			if (g != held) {
				last = boxes.get(k).name;
			}
		}
		return groups.size() < 2 ? null : last;
	}

	private static int find(int[] of, int k) {
		while (of[k] != k) {
			of[k] = of[of[k]];
			k = of[k];
		}
		return k;
	}

	private static double[] numbers(JsonArray a) {
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
	}

	private static double[] turned(double[] p, JsonObject r) {
		if (r == null) {
			return p;
		}
		double[] o = numbers(r.getAsJsonArray("origin")), q = {p[0] - o[0], p[1] - o[1], p[2] - o[2]};
		for (int axis = 0; axis < 3; axis++) {
			String name = "xyz".substring(axis, axis + 1);
			double degrees = r.has(name) ? r.get(name).getAsDouble() : r.has("angle") && r.get("axis").getAsString().equals(name) ? r.get("angle").getAsDouble() : 0;
			if (degrees != 0) {
				double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
				int u = (axis + 1) % 3, v = (axis + 2) % 3;
				double a = q[u] * c - q[v] * s, b = q[u] * s + q[v] * c;
				q[u] = a;
				q[v] = b;
			}
		}
		return new double[] {q[0] + o[0], q[1] + o[1], q[2] + o[2]};
	}

	private static Box box(JsonObject e) {
		double[] a = numbers(e.getAsJsonArray("from")), b = numbers(e.getAsJsonArray("to"));
		JsonObject r = e.has("rotation") ? e.getAsJsonObject("rotation") : null;
		double[] base = turned(new double[3], r), half = new double[3];
		double[][] axes = new double[3][];
		for (int k = 0; k < 3; k++) {
			double[] unit = new double[3];
			unit[k] = 1;
			double[] to = turned(unit, r);
			axes[k] = new double[] {to[0] - base[0], to[1] - base[1], to[2] - base[2]};
			half[k] = Math.abs(b[k] - a[k]) / 2;
		}
		return new Box(turned(new double[] {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2, (a[2] + b[2]) / 2}, r), axes, half, e.has("name") ? e.get("name").getAsString() : "?");
	}

	/** Whether two boxes touch: no axis keeps them farther apart than that. */
	private static boolean touch(Box p, Box q) {
		for (int i = 0; i < 3; i++) {
			if (apart(p, q, p.axes[i]) || apart(p, q, q.axes[i])) {
				return false;
			}
			for (int j = 0; j < 3; j++) {
				double[] a = p.axes[i], b = q.axes[j], n = {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
				double size = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
				if (size > 1e-3 && apart(p, q, new double[] {n[0] / size, n[1] / size, n[2] / size})) {
					return false;
				}
			}
		}
		return true;
	}

	private static double dot(double[] a, double[] b) {
		return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
	}

	private static boolean apart(Box p, Box q, double[] n) {
		double gap = Math.abs(dot(new double[] {q.mid[0] - p.mid[0], q.mid[1] - p.mid[1], q.mid[2] - p.mid[2]}, n));
		for (int k = 0; k < 3; k++) {
			gap -= Math.abs(dot(p.axes[k], n)) * p.half[k] + Math.abs(dot(q.axes[k], n)) * q.half[k];
		}
		return gap > TOUCH;
	}
}
