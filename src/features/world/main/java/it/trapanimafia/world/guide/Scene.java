package it.trapanimafia.world.guide;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.world.CityIndex;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.StreetLevels;
import it.trapanimafia.world.city.CityData;
import it.trapanimafia.world.live.OpenGround;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The scenes of place (NC-18): at six places of the atlas somebody of the town tells about them, asks a question with three answers, or
 * has something to swap. Every answer has its source, read when it was written; no question on faith, none on the victims, nothing
 * that is only an opinion. {@code data/trapani_mafia/atlante/scene.json}. Pure.
 */
public final class Scene {
	public static final String FILE = "/data/trapani_mafia/atlante/scene.json";

	/** A text in the three languages of the mod. */
	public record Text(String scn, String it, String en) {
		static Text of(JsonObject o) {
			return new Text(o.get("scn").getAsString(), o.get("it").getAsString(), o.get("en").getAsString());
		}

		/** In the language of somebody (it_it, en_us, scn_it). */
		public String in(String language) {
			return language.startsWith("scn") ? scn : language.startsWith("it") ? it : en;
		}
	}

	/** A question with its answers, which one is right, why, and where that is written. */
	public record Quiz(Text question, List<Text> answers, int right, Text why, String source, String url) {
	}

	/** Some things for others: what is asked for and how many, what is given for them. */
	public record Swap(Text text, String wants, int many, String gives, int back) {
	}

	/**
	 * A place where somebody tells something.
	 *
	 * @param meta  the place of the atlas
	 * @param jobs  who stands there: somebody of the census with one of these trades
	 * @param from  from which hour to which
	 * @param prize the thing one gets with the first right answer of the day
	 */
	public record Luogo(String id, String meta, int x, int z, List<String> jobs, double from, double to, String prize, List<Quiz> quizzes, List<Swap> swaps) {
	}

	private static volatile List<Luogo> all;
	private static CityData placed;
	private static final Map<String, int[]> SPOTS = new HashMap<>();

	private Scene() {
	}

	public static List<Luogo> all() {
		List<Luogo> l = all;
		if (l == null) {
			all = l = read();
		}
		return l;
	}

	/** The one at a place of the atlas, or null. */
	public static Luogo at(String meta) {
		for (Luogo l : all()) {
			if (l.meta.equals(meta)) {
				return l;
			}
		}
		return null;
	}

	private static List<Luogo> read() {
		List<Luogo> out = new ArrayList<>();
		try (InputStream in = Scene.class.getResourceAsStream(FILE)) {
			JsonArray places = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("luoghi");
			for (JsonElement e : places) {
				JsonObject o = e.getAsJsonObject();
				List<Quiz> quizzes = new ArrayList<>();
				List<Swap> swaps = new ArrayList<>();
				for (JsonElement s : o.getAsJsonArray("scene")) {
					JsonObject q = s.getAsJsonObject();
					if (q.get("tipo").getAsString().equals("quiz")) {
						List<Text> answers = new ArrayList<>();
						q.getAsJsonArray("risposte").forEach(a -> answers.add(Text.of(a.getAsJsonObject())));
						JsonObject source = q.getAsJsonObject("fonte");
						quizzes.add(new Quiz(Text.of(q.getAsJsonObject("domanda")), List.copyOf(answers), q.get("giusta").getAsInt(), Text.of(q.getAsJsonObject("perche")),
								source.get("titolo").getAsString(), source.get("url").getAsString()));
					} else {
						swaps.add(new Swap(Text.of(q.getAsJsonObject("testo")), q.get("chiede").getAsString(), q.get("quanti").getAsInt(), q.get("offre").getAsString(), q.get("resto").getAsInt()));
					}
				}
				List<String> jobs = new ArrayList<>();
				o.getAsJsonArray("mestieri").forEach(j -> jobs.add(j.getAsString()));
				String meta = o.get("meta").getAsString();
				Atlante.Meta at = Atlante.get(meta);
				int x = o.has("x") ? o.get("x").getAsInt() : at == null ? 0 : at.x(), z = o.has("z") ? o.get("z").getAsInt() : at == null ? 0 : at.z();
				JsonArray hours = o.getAsJsonArray("ore");
				out.add(new Luogo(o.get("id").getAsString(), meta, x, z, List.copyOf(jobs), hours.get(0).getAsDouble(), hours.get(1).getAsDouble(), o.get("premio").getAsString(),
						List.copyOf(quizzes), List.copyOf(swaps)));
			}
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.error("Scene di luogo non leggibili", e);
			return List.of();
		}
		return List.copyOf(out);
	}

	/** Where who tells stands, {x, z}: the free ground nearest to the place, off the traffic; null without any. */
	public static int[] spot(Luogo l) {
		CityRepository.Loaded city = CityRepository.get();
		return city == null ? null : spot(city.data(), city.index(), l);
	}

	static synchronized int[] spot(CityData data, CityIndex index, Luogo l) {
		if (placed != data) {
			placed = data;
			SPOTS.clear();
		}
		return SPOTS.computeIfAbsent(l.id, k -> {
			// a monument knows where one arrives; the others are looked for round their point
			int x = l.x, z = l.z;
			for (int r = 0; r <= 45; r++) {
				for (int dz = -r; dz <= r; dz++) {
					for (int dx = -r; dx <= r; dx++) {
						if (Math.max(Math.abs(dx), Math.abs(dz)) == r && OpenGround.level(data, index, x + dx - 1, z + dz - 1, x + dx + 1, z + dz + 1, OpenGround.Where.ANYWHERE) != Integer.MIN_VALUE) {
							int road = StreetLevels.pick(data, index, x + dx, z + dz, true).road();
							if (road < 0 || !StreetLevels.carriageway(data.roads().get(road))) {
								return new int[] {x + dx, z + dz};
							}
						}
					}
				}
			}
			return null;
		});
	}
}
