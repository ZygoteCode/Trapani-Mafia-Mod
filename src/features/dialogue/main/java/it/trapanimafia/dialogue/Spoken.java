package it.trapanimafia.dialogue;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Resident;

import java.util.Map;
import java.util.UUID;

/**
 * A rendered line: main text in the configured dialogue language plus Italian and English subtitles,
 * with placeholders such as {@code {name}}, {@code {player}}, {@code {friend}}, {@code {street}} filled in.
 */
public record Spoken(String main, String it, String en, String certainty) {

	/** The same words in the three languages, said first in the one the player has chosen. */
	public static Spoken of(String scn, String it, String en, String certainty) {
		return new Spoken(switch (TrapaniConfig.get().dialogue.language) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		}, it, en, certainty);
	}

	public static Spoken of(DialogueLine line, Map<String, String> vars) {
		String scn = fill(line.scn(), vars);
		String it = fill(line.it(), vars);
		String en = fill(line.en(), vars);
		String lang = TrapaniConfig.get().dialogue.language;
		String main = switch (lang) {
			case "it" -> it;
			case "en" -> en;
			default -> scn;
		};
		return new Spoken(main, it, en, line.certainty());
	}

	static String fill(String text, Map<String, String> vars) {
		String out = text;
		for (Map.Entry<String, String> e : vars.entrySet()) {
			out = out.replace("{" + e.getKey() + "}", e.getValue());
		}
		return out;
	}

	/** Standard placeholders for a speaking resident. */
	public static Map<String, String> vars(Resident speaker, String playerName, Resident other) {
		java.util.HashMap<String, String> v = new java.util.HashMap<>();
		v.put("name", speaker.identity().firstName());
		v.put("fullname", speaker.fullName());
		v.put("player", playerName == null ? "picciottu" : playerName);
		v.put("street", speaker.home().street().isEmpty() ? "a me strata" : speaker.home().street());
		v.put("work", speaker.work().placeName().isEmpty() ? "u travagghiu" : speaker.work().placeName());
		v.put("other", other == null ? "" : other.identity().firstName());
		String friend = "Totò";
		for (UUID id : speaker.family().friends()) {
			Resident f = ResidentsFeature.resident(id);
			if (f != null) {
				friend = f.identity().firstName();
				break;
			}
		}
		v.put("friend", friend);
		return v;
	}
}
