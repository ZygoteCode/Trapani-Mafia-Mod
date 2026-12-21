package it.trapanimafia.importer;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.city.CityDataIO;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import it.trapanimafia.world.route.StreetRoute;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Turns the lines of the buses as the company publishes them, street after street (city-data/atm/linee.json), into what the game drives along: the way on the map,
 * point by point, and the stops, those of the map where there are and otherwise one where the line turns into a new street. Run with {@code gradlew importBus}.
 */
public final class BusImporter {
	/** How near the way a stop of the map has to be, how far apart two stops are, and how long a stretch without one can be, in blocks. */
	private static final double BESIDE = 15, APART = 170, LONGEST = 520, EXPRESS = 1100;

	private BusImporter() {
	}

	public static void main(String[] args) throws Exception {
		// the urban lines, then those of the coaches of the towns (tools/gen_orari_corriere.py)
		Path in = Path.of(args[0]), city = Path.of(args[1]), out = Path.of(args[2]), coaches = args.length > 3 ? Path.of(args[3]) : null;
		CityData data;
		try (InputStream stream = Files.newInputStream(city)) {
			data = CityDataIO.read(stream);
		}
		CityIndex index = new CityIndex(data);
		int[] zone = {-1900, -4600, 13800, 10900};
		JsonObject all = JsonParser.parseString(Files.readString(in)).getAsJsonObject();
		if (coaches != null) {
			JsonParser.parseString(Files.readString(coaches)).getAsJsonObject().getAsJsonArray("linee").forEach(all.getAsJsonArray("linee")::add);
		}
		JsonArray lines = new JsonArray();
		for (JsonElement e : all.getAsJsonArray("linee")) {
			JsonObject line = e.getAsJsonObject();
			List<StreetRoute.Step> steps = new ArrayList<>();
			for (JsonElement s : line.getAsJsonArray("passi")) {
				String step = s.getAsString();
				if (step.startsWith("@")) {
					String[] at = step.substring(1).split(",");
					steps.add(StreetRoute.Step.at(Integer.parseInt(at[0]), Integer.parseInt(at[1])));
				} else {
					steps.add(StreetRoute.Step.street(step));
				}
			}
			long t = System.nanoTime();
			StreetRoute.Way way = StreetRoute.drive(data, index, steps, zone);
			if (way == null) {
				System.out.println("Linea " + line.get("linea").getAsString() + ": nessuna strada");
				continue;
			}
			int left = 0;
			StringBuilder without = new StringBuilder();
			for (int k = 0; k < steps.size(); k++) {
				if (steps.get(k).street() != null && way.steps()[k] < 0) {
					left++;
					without.append(' ').append(steps.get(k).street()).append(';');
				}
			}
			JsonArray stops = stops(data, way, steps, line.get("mezzo").getAsString().equals("pullman"));
			System.out.printf("Linea %s: %.1f km, %d punti, %d fermate, %d vie saltate%s (%.1f s)%n", line.get("linea").getAsString(), way.length() / 1000, way.line().size(), stops.size(), left, without, (System.nanoTime() - t) / 1e9);
			JsonObject made = new JsonObject();
			for (String key : List.of("linea", "capolinea", "mezzo", "solo_estate", "solo_inverno", "fonte")) {
				made.add(key, line.get(key));
			}
			JsonArray points = new JsonArray();
			for (double[] p : way.line()) {
				points.add(Math.round(p[0] * 10));
				points.add(Math.round(p[1] * 10));
			}
			made.add("via", points);
			made.add("fermate", stops);
			made.add("orari", line.get("orari"));
			lines.add(made);
		}
		JsonObject root = new JsonObject();
		root.addProperty("_", "Scritto da importBus a partire da city-data/atm/linee.json: non modificare a mano. I punti sono in decimi di blocco, le partenze in minuti dalla mezzanotte.");
		root.add("linee", lines);
		Files.createDirectories(out.getParent());
		// a line of the file for each line of the buses
		Gson gson = new Gson();
		StringBuilder text = new StringBuilder("{\n \"_\": " + gson.toJson(root.get("_")) + ",\n \"linee\": [\n");
		for (int i = 0; i < lines.size(); i++) {
			text.append("  ").append(gson.toJson(lines.get(i))).append(i + 1 < lines.size() ? ",\n" : "\n");
		}
		Files.write(out, text.append(" ]\n}\n").toString().getBytes(StandardCharsets.UTF_8));
		System.out.println(out + ": " + Files.size(out) / 1024 + " KB");
	}

	private record Stop(double way, int x, int z, String name) {
	}

	/** The stops along a way: {how far along, x, z, name}; a coach that goes far (express) has few, and none where the map has none. */
	private static JsonArray stops(CityData data, StreetRoute.Way way, List<StreetRoute.Step> steps, boolean express) {
		double apart = express ? EXPRESS : APART;
		List<double[]> line = way.line();
		double[] at = new double[line.size()];
		for (int i = 1; i < at.length; i++) {
			at[i] = at[i - 1] + Math.hypot(line.get(i)[0] - line.get(i - 1)[0], line.get(i)[1] - line.get(i - 1)[1]);
		}
		List<Stop> found = new ArrayList<>();
		for (Poi p : data.pois()) {
			if (p.kind() != PoiKind.BUS_STOP) {
				continue;
			}
			// a line may pass the same place twice, there and back
			for (int i = 1; i < at.length; i++) {
				double[] a = line.get(i - 1), b = line.get(i);
				double dx = b[0] - a[0], dz = b[1] - a[1], l = dx * dx + dz * dz, t = l == 0 ? 0 : Math.clamp(((p.blockX() - a[0]) * dx + (p.blockZ() - a[1]) * dz) / l, 0, 1);
				double d = Math.hypot(a[0] + dx * t - p.blockX(), a[1] + dz * t - p.blockZ()), w = at[i - 1] + Math.sqrt(l) * t;
				// on the right of who drives, or nearly
				boolean right = dx * (p.blockZ() - a[1]) - dz * (p.blockX() - a[0]) >= -4 * Math.sqrt(l);
				if (d < BESIDE && right && found.stream().noneMatch(s -> Math.abs(s.way - w) < apart)) {
					String name = data.string(p.name());
					found.add(new Stop(w, p.blockX(), p.blockZ(), name == null || name.matches("[0-9 ]*|Linea.*") ? street(way, steps, w) : name.replace(".", "")));
				}
			}
		}
		// where the map has none: one a little after the line has turned into a street
		for (int k = 0; k < steps.size() && !express; k++) {
			double w = way.steps()[k] < 0 ? -1 : way.steps()[k] + 30;
			if (steps.get(k).street() != null && w > 0 && w < at[at.length - 1] - 40 && found.stream().noneMatch(s -> Math.abs(s.way - w) < LONGEST / 2)) {
				double[] p = point(line, at, w);
				found.add(new Stop(w, (int) Math.floor(p[0]), (int) Math.floor(p[1]), steps.get(k).street()));
			}
		}
		for (double w = 60; w < at[at.length - 1] - 60 && !express; w += 40) {
			double here = w;
			if (found.stream().noneMatch(s -> Math.abs(s.way - here) < LONGEST)) {
				double[] p = point(line, at, w);
				found.add(new Stop(w, (int) Math.floor(p[0]), (int) Math.floor(p[1]), street(way, steps, w)));
			}
		}
		found.sort(java.util.Comparator.comparingDouble(Stop::way));
		JsonArray out = new JsonArray();
		for (Stop s : found) {
			JsonArray a = new JsonArray();
			a.add(Math.round(s.way));
			a.add(s.x);
			a.add(s.z);
			a.add(s.name);
			out.add(a);
		}
		return out;
	}

	private static double[] point(List<double[]> line, double[] at, double w) {
		int i = 1;
		while (i < at.length - 1 && at[i] < w) {
			i++;
		}
		double t = at[i] - at[i - 1] < 1e-6 ? 0 : Math.clamp((w - at[i - 1]) / (at[i] - at[i - 1]), 0, 1);
		return new double[] {line.get(i - 1)[0] + (line.get(i)[0] - line.get(i - 1)[0]) * t, line.get(i - 1)[1] + (line.get(i)[1] - line.get(i - 1)[1]) * t};
	}

	/** The street a line is in at a point of its way. */
	private static String street(StreetRoute.Way way, List<StreetRoute.Step> steps, double w) {
		String name = "Fermata";
		for (int k = 0; k < steps.size(); k++) {
			if (steps.get(k).street() != null && way.steps()[k] >= 0 && way.steps()[k] <= w) {
				name = steps.get(k).street();
			}
		}
		return name;
	}
}
