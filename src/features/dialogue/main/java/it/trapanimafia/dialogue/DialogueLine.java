package it.trapanimafia.dialogue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.residents.model.Activity;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.residents.model.Trait;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * One line of dialogue in Sicilian ({@code scn}), Italian and English, with the conditions under which a
 * resident may say it. {@code certainty} marks whether the Sicilian form is a common, well-attested
 * expression ("comune") or still needs review by a native speaker ("da_verificare").
 */
public record DialogueLine(String id, String topic, String scn, String it, String en, Conditions when, String certainty,
						   double weight) {

	public record Conditions(double hourFrom, double hourTo, Set<String> traitsAny, Set<String> professions,
							 int minAffinity, int maxAffinity, int ageMin, int ageMax, Boolean female,
							 Set<String> activities, boolean knownOnly) {
		static final Conditions ANY = new Conditions(-1, -1, Set.of(), Set.of(), -100, 100, 0, 200, null, Set.of(), false);

		public boolean test(Resident r, int affinity, boolean known, double hour, Activity activity) {
			if (hourFrom >= 0) {
				boolean inside = hourFrom <= hourTo ? (hour >= hourFrom && hour < hourTo) : (hour >= hourFrom || hour < hourTo);
				if (!inside) {
					return false;
				}
			}
			if (!traitsAny.isEmpty()) {
				boolean any = false;
				for (Trait t : r.traits()) {
					if (traitsAny.contains(t.name())) {
						any = true;
						break;
					}
				}
				if (!any) {
					return false;
				}
			}
			if (!professions.isEmpty() && !professions.contains(r.profession().name())) {
				return false;
			}
			if (affinity < minAffinity || affinity > maxAffinity) {
				return false;
			}
			int age = r.identity().age();
			if (age < ageMin || age > ageMax) {
				return false;
			}
			if (female != null && female != r.identity().female()) {
				return false;
			}
			if (!activities.isEmpty() && (activity == null || !activities.contains(activity.name()))) {
				return false;
			}
			return !knownOnly || known;
		}
	}

	static DialogueLine parse(JsonObject o, String fallbackTopic) {
		String id = str(o, "id", "");
		String topic = str(o, "topic", fallbackTopic);
		String scn = str(o, "scn", "");
		String it = str(o, "it", scn);
		String en = str(o, "en", it);
		Conditions c = Conditions.ANY;
		if (o.has("when") && o.get("when").isJsonObject()) {
			JsonObject w = o.getAsJsonObject("when");
			double from = -1, to = -1;
			if (w.has("hours")) {
				JsonArray h = w.getAsJsonArray("hours");
				from = h.get(0).getAsDouble();
				to = h.get(1).getAsDouble();
			}
			Boolean female = w.has("female") ? w.get("female").getAsBoolean() : null;
			c = new Conditions(from, to, set(w, "traits_any"), set(w, "professions"),
					w.has("min_affinity") ? w.get("min_affinity").getAsInt() : -100,
					w.has("max_affinity") ? w.get("max_affinity").getAsInt() : 100,
					w.has("age_min") ? w.get("age_min").getAsInt() : 0,
					w.has("age_max") ? w.get("age_max").getAsInt() : 200,
					female, set(w, "activities"), w.has("known_only") && w.get("known_only").getAsBoolean());
		}
		return new DialogueLine(id, topic, scn, it, en, c, str(o, "certainty", "da_verificare"),
				o.has("weight") ? o.get("weight").getAsDouble() : 1.0);
	}

	private static String str(JsonObject o, String key, String def) {
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? def : e.getAsString();
	}

	private static Set<String> set(JsonObject o, String key) {
		if (!o.has(key)) {
			return Set.of();
		}
		Set<String> out = new HashSet<>();
		for (JsonElement e : o.getAsJsonArray(key)) {
			out.add(e.getAsString().toUpperCase(Locale.ROOT));
		}
		return Set.copyOf(out);
	}
}
