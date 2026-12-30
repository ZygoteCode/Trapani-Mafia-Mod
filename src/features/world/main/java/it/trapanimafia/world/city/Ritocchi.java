package it.trapanimafia.world.city;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.city.CityEnums.AreaKind;
import it.trapanimafia.world.city.CityFeatures.Area;
import it.trapanimafia.world.city.CityFeatures.Barrier;
import it.trapanimafia.world.city.CityFeatures.Tree;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Small corrections to the map, where a photograph says more than OpenStreetMap (phase 33): a parapet that is lower than a wall of two metres, a pavement nobody has drawn, a tree that has a name. They
 * are in {@code city/ritocchi.json}, each with the photograph it comes from. What the map has keeps its place in the lists; what is added goes at the end of them.
 */
final class Ritocchi {
	/** The reference of what is added. */
	private static final long NOSTRO = -30_000_000L;
	private static volatile JsonObject all;

	private Ritocchi() {
	}

	private static JsonObject tutti() {
		JsonObject known = all;
		if (known == null) {
			try (InputStream in = Ritocchi.class.getResourceAsStream("/data/trapani_mafia/city/ritocchi.json")) {
				all = known = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return known;
	}

	private static int dm(JsonElement metres) {
		return (int) Math.round(metres.getAsDouble() * 10);
	}

	/** @return the words of the dataset, with those that have been added */
	static String[] adatta(String[] strings, List<Area> areas, List<Barrier> barriers, List<Tree> trees, int minX, int minZ, int maxX, int maxZ) {
		JsonObject o = tutti();
		for (JsonElement e : o.getAsJsonArray("muri")) {
			long ref = e.getAsJsonObject().get("osm").getAsLong();
			int high = e.getAsJsonObject().get("alto").getAsInt();
			for (int k = 0; k < barriers.size(); k++) {
				Barrier b = barriers.get(k);
				if (b.osmRef() == ref) {
					barriers.set(k, new Barrier(b.osmRef(), b.kind(), b.line(), high, b.flags()));
				}
			}
		}
		int n = 0;
		for (JsonElement e : o.getAsJsonArray("pavimenti")) {
			JsonArray points = e.getAsJsonObject().getAsJsonArray("punti");
			int[] xs = new int[points.size()], zs = new int[points.size()];
			for (int k = 0; k < xs.length; k++) {
				xs[k] = dm(points.get(k).getAsJsonArray().get(0));
				zs[k] = dm(points.get(k).getAsJsonArray().get(1));
			}
			n++;
			if (dentro(xs[0], zs[0], minX, minZ, maxX, maxZ)) {
				areas.add(new Area(NOSTRO - n, AreaKind.valueOf(e.getAsJsonObject().get("genere").getAsString()), new Polygon2(new int[][] {xs}, new int[][] {zs}), -1, 0));
			}
		}
		String[] words = strings;
		for (JsonElement e : o.getAsJsonArray("alberi")) {
			JsonObject t = e.getAsJsonObject();
			int x = dm(t.get("x")), z = dm(t.get("z"));
			if (!dentro(x, z, minX, minZ, maxX, maxZ)) {
				continue;
			}
			words = Arrays.copyOf(words, words.length + 1);
			words[words.length - 1] = t.get("specie").getAsString();
			double room = t.get("sgombra").getAsDouble() * 10;
			Tree found = null;
			for (Tree one : trees) {
				if (Math.hypot(one.xDm() - x, one.zDm() - z) < 5) {
					found = one;
				}
			}
			Tree kept = found == null ? new Tree(NOSTRO - 100 - words.length, x, z, words.length - 1, 0, 0) : new Tree(found.osmRef(), found.xDm(), found.zDm(), words.length - 1, 0, 0);
			trees.removeIf(one -> Math.hypot(one.xDm() - x, one.zDm() - z) < room); // the others were the same one, or stood under it
			trees.add(kept);
		}
		return words;
	}

	private static boolean dentro(int xDm, int zDm, int minX, int minZ, int maxX, int maxZ) {
		int x = Math.floorDiv(xDm, 10), z = Math.floorDiv(zDm, 10);
		return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
	}
}
