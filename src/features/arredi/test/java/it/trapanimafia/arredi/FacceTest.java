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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Two faces on the same plane with different drawings flicker in the game [NC2-10]: no model of the mod has any. tools/facce.py moves them apart on their way in. */
class FacceTest {
	private static final Map<String, Integer> AXIS = Map.of("west", 0, "east", 0, "down", 1, "up", 1, "north", 2, "south", 2);

	private record Face(double a0, double a1, double b0, double b1, String drawing) {
		boolean over(Face o) {
			return Math.min(a1, o.a1) - Math.max(a0, o.a0) > 0.02 && Math.min(b1, o.b1) - Math.max(b0, o.b0) > 0.02;
		}
	}

	private static double[] corner(JsonObject e, String name) {
		JsonArray a = e.getAsJsonArray(name);
		return new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
	}

	private static int flicker(JsonArray elements) {
		Map<String, List<Face>> planes = new HashMap<>();
		int n = 0;
		for (JsonElement q : elements) {
			JsonObject e = q.getAsJsonObject();
			double[] from = corner(e, "from"), to = corner(e, "to");
			String turned = e.has("rotation") ? e.get("rotation").toString() : "";
			for (Map.Entry<String, JsonElement> f : e.getAsJsonObject("faces").entrySet()) {
				int axis = AXIS.get(f.getKey()), a = axis == 0 ? 1 : 0, b = axis == 2 ? 1 : 2;
				double plane = List.of("west", "down", "north").contains(f.getKey()) ? from[axis] : to[axis];
				JsonObject face = f.getValue().getAsJsonObject();
				Face mine = new Face(from[a], to[a], from[b], to[b], face.get("texture") + " " + face.get("uv"));
				List<Face> there = planes.computeIfAbsent(turned + f.getKey() + Math.round(plane * 1000), k -> new ArrayList<>());
				n += (int) there.stream().filter(o -> !o.drawing.equals(mine.drawing) && o.over(mine)).count();
				there.add(mine);
			}
		}
		return n;
	}

	@Test
	void noFaceFlickers() throws IOException {
		List<String> wrong = new ArrayList<>();
		int seen = 0;
		try (Stream<Path> all = Files.walk(Path.of(System.getProperty("user.dir")).resolve(Path.of("src", "features")))) {
			for (Path p : all.filter(f -> f.toString().endsWith(".json") && f.toString().replace('\\', '/').contains("/models/")).toList()) {
				JsonObject model = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
				if (model.has("elements")) {
					seen++;
					int n = flicker(model.getAsJsonArray("elements"));
					if (n > 0) {
						wrong.add(p.getFileName() + " (" + n + ")");
					}
				}
			}
		}
		System.out.println(seen + " modelli, " + wrong.size() + " con facce sullo stesso piano");
		assertTrue(seen > 1500, "models: " + seen);
		assertEquals(List.of(), wrong, "python tools/sync_arredi.py, or python tools/facce.py correggi");
	}
}
