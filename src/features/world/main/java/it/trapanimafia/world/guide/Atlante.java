package it.trapanimafia.world.guide;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Atlante (NC-11): the places of Trapani worth the walk, each told in two lines with the source of what is said, from
 * {@code data/trapani_mafia/atlante/mete.json}. Where it is comes from the map: a monument, or the place with that name.
 */
public final class Atlante {
	public static final String FILE = "/data/trapani_mafia/atlante/mete.json";

	/** What a place is; its colour on the map and in the lists. */
	public enum Kind {
		MARE(0x2F86B8), MURA(0x8E7B63), CHIESA(0xB5763C), PALAZZO(0xB0493A), PIAZZA(0xC79A3B), MUSEO(0x8A5FA8), VERDE(0x4C9A4A), SALE(0x4FB0AE), ERICE(0x6C7A89),
		VIAGGIO(0x3D6FB5), QUARTIERE(0x9A7B52);

		public final int colour;

		Kind(int colour) {
			this.colour = colour;
		}

		public String key() {
			return "trapani_mafia.atlante.tipo." + name().toLowerCase(Locale.ROOT);
		}
	}

	/**
	 * A place of the Atlante.
	 *
	 * @param landmark the monument it is, or {@link Landmark#NONE}
	 * @param inData   the name it has in the data of OpenStreetMap, or null
	 * @param x        where one walks to (the street in front of a monument)
	 */
	public record Meta(String id, Kind kind, Landmark landmark, String inData, int x, int z, Map<String, String> names, Map<String, String> texts, String source, String url) {
		/** The name in a language of the game ("it_it", "scn_it", anything else is English). */
		public String name(String language) {
			return pick(names, language);
		}

		public String text(String language) {
			return pick(texts, language);
		}

		private static String pick(Map<String, String> of, String language) {
			return of.get(language.startsWith("it") ? "it" : language.startsWith("scn") ? "scn" : "en");
		}
	}

	private static volatile List<Meta> all;

	private Atlante() {
	}

	/** Every place, in the order of the file: from the point of Ligny to the top of Erice. */
	public static List<Meta> all() {
		List<Meta> a = all;
		if (a == null) {
			synchronized (Atlante.class) {
				a = all;
				if (a == null) {
					CityRepository.Loaded city = CityRepository.get();
					a = city == null ? List.of() : read(city);
					all = a;
				}
			}
		}
		return a;
	}

	public static Meta get(String id) {
		for (Meta m : all()) {
			if (m.id.equals(id)) {
				return m;
			}
		}
		return null;
	}

	private static List<Meta> read(CityRepository.Loaded city) {
		try (InputStream in = Atlante.class.getResourceAsStream(FILE)) {
			if (in == null) {
				return List.of();
			}
			List<Meta> out = new ArrayList<>();
			for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("mete")) {
				JsonObject o = e.getAsJsonObject();
				Landmark landmark = o.has("monumento") ? Landmark.valueOf(o.get("monumento").getAsString()) : Landmark.NONE;
				int[] at = landmark == Landmark.NONE ? new int[] {o.get("x").getAsInt(), o.get("z").getAsInt()} : CityLocator.landmarkArrival(city, landmark);
				if (at == null) {
					continue; // a monument that is not in these data
				}
				out.add(new Meta(o.get("id").getAsString(), Kind.valueOf(o.get("tipo").getAsString().toUpperCase(Locale.ROOT)), landmark,
						o.has("nei_dati") ? o.get("nei_dati").getAsString() : null, at[0], at[1], texts(o, "nome"), texts(o, "testo"),
						o.getAsJsonObject("fonte").get("titolo").getAsString(), o.getAsJsonObject("fonte").get("url").getAsString()));
			}
			return List.copyOf(out);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static Map<String, String> texts(JsonObject o, String field) {
		JsonObject t = o.getAsJsonObject(field);
		return Map.of("it", t.get("it").getAsString(), "en", t.get("en").getAsString(), "scn", t.get("scn").getAsString());
	}
}
