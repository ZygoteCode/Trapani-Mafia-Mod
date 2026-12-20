package it.trapanimafia.events.storia;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * The walk of the Liberty and of the Novecento (phase 19 [UL-36]): stops at the palaces of the late nineteenth and early twentieth century that the data of
 * the town has by their name, each with its card (when, what, the detail to look for, the sources); who stands before the palace and looks up at its front
 * finds the detail; all of them, and a postcard. From {@code data/trapani_mafia/storia/percorso_liberty.json}; dates and details to be checked. Pure.
 */
public final class PercorsoArchitettura {
	static final String FILE = "/data/trapani_mafia/storia/percorso_liberty.json";
	/** How near the palace one stands, how far up one looks (pitch, degrees) and for how long (ticks) to find the detail. */
	public static final double NEAR = 22, LOOK_UP = -22;
	public static final int LOOK_TICKS = 40;

	/** A stop: the name of the building in the data, the street, the years, the card and the detail, the first source. */
	public record Tappa(String building, String street, String years, String titleIt, String titleEn, String textIt, String textEn, String detailIt, String detailEn,
						String source) {
	}

	public static final List<Tappa> TAPPE;

	static {
		List<Tappa> out = new ArrayList<>();
		try (var in = PercorsoArchitettura.class.getResourceAsStream(FILE)) {
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement e : root.getAsJsonArray("tappe")) {
				JsonObject t = e.getAsJsonObject();
				out.add(new Tappa(t.get("building").getAsString(), t.get("street").getAsString(), t.get("years").getAsString(), t.get("title_it").getAsString(),
						t.get("title_en").getAsString(), t.get("text_it").getAsString(), t.get("text_en").getAsString(), t.get("detail_it").getAsString(),
						t.get("detail_en").getAsString(), t.getAsJsonArray("sources").get(0).getAsJsonObject().get("url").getAsString()));
			}
		} catch (Exception e) {
			throw new IllegalStateException(FILE, e);
		}
		TAPPE = List.copyOf(out);
	}

	private PercorsoArchitettura() {
	}

	/** Whether a player standing so far from a palace and looking with that pitch is looking up at its front. */
	public static boolean looking(double distance, float pitch) {
		return distance <= NEAR && pitch <= LOOK_UP;
	}

	/** The stops still to find, by index, from the bits of those found. */
	public static List<Integer> left(int found) {
		List<Integer> out = new ArrayList<>();
		for (int k = 0; k < TAPPE.size(); k++) {
			if ((found >> k & 1) == 0) {
				out.add(k);
			}
		}
		return out;
	}

	public static boolean done(int found) {
		return left(found).isEmpty();
	}
}
