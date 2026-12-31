package it.trapanimafia.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * «1 giorno», and not «1 giorni» (phase 33). The sentences of the lang files name what they count in the plural; when the number that comes in is one, the word after it follows, with what is said of
 * it, and so does the verb before it («Restano 3 colpi», «Resta 1 colpo»). The words are in data/trapani_mafia/singolari.json, by language; SingolareTest reads every sentence and stops at a word that
 * nobody has put there. Used where the mod puts a text together ({@link ModLang}) and where the game does (TranslatableContentsMixin).
 */
public final class Singolare {
	/** The key that says, in each lang file, which language it is. */
	static final String CODE = "trapani_mafia.lingua.codice";
	private static final String END = "(?![\\p{L}\\p{M}’'])";

	/** The words of a language: the thing after the number, what is said of it right after, the verb before. */
	record Parole(Map<String, String> dopo, Map<String, String> poi, Map<String, String> prima, Pattern after, Pattern before) {
	}

	private static final Map<String, Parole> LINGUE = load();

	private Singolare() {
	}

	private static Map<String, Parole> load() {
		Map<String, Parole> out = new HashMap<>();
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Singolare.class.getResourceAsStream("/data/trapani_mafia/singolari.json")), StandardCharsets.UTF_8)) {
			for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
				Map<String, String> dopo = words(e.getValue().getAsJsonObject(), "dopo"), poi = words(e.getValue().getAsJsonObject(), "poi"), prima = words(e.getValue().getAsJsonObject(), "prima");
				out.put(e.getKey(), new Parole(dopo, poi, prima, Pattern.compile("([ \u00a0])(" + either(dopo) + ")" + END + (poi.isEmpty() ? "()()" : "(?:( )(" + either(poi) + ")" + END + ")?")),
						Pattern.compile("(?<![\\p{L}\\p{M}’'])(" + either(prima) + ")([ \u00a0])$", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)));
			}
		} catch (Exception e) {
			throw new IllegalStateException("singolari.json", e);
		}
		return Map.copyOf(out);
	}

	private static Map<String, String> words(JsonObject language, String which) {
		Map<String, String> out = new HashMap<>();
		language.getAsJsonObject(which).entrySet().forEach(e -> out.put(e.getKey(), e.getValue().getAsString()));
		return Map.copyOf(out);
	}

	/** Any of the words, the longest first. */
	private static String either(Map<String, String> words) {
		return words.keySet().stream().sorted(Comparator.comparingInt(String::length).reversed().thenComparing(Comparator.naturalOrder())).map(Pattern::quote).collect(Collectors.joining("|"));
	}

	static Parole parole(String code) {
		return LINGUE.get(code);
	}

	/** What is written after a number that is one, in a language of the mod. */
	public static String dopo(String code, String words) {
		Parole p = code == null ? null : LINGUE.get(code);
		if (p == null || words.isEmpty()) {
			return words;
		}
		Matcher m = p.after.matcher(words);
		if (!m.lookingAt()) {
			return words;
		}
		return m.group(1) + p.dopo.get(m.group(2)) + (m.group(4) == null || m.group(4).isEmpty() ? "" : m.group(3) + p.poi.get(m.group(4))) + words.substring(m.end());
	}

	/** What is written before it. */
	public static String prima(String code, String words) {
		Parole p = code == null ? null : LINGUE.get(code);
		if (p == null || words.isEmpty()) {
			return words;
		}
		Matcher m = p.before.matcher(words);
		if (!m.find()) {
			return words;
		}
		String one = p.prima.get(m.group(1).toLowerCase(Locale.ROOT));
		return words.substring(0, m.start()) + (Character.isUpperCase(m.group(1).charAt(0)) ? one.substring(0, 1).toUpperCase(Locale.ROOT) + one.substring(1) : one) + m.group(2);
	}

	/** The pieces of a sentence of the mod as the game has cut it: the arguments, and the words between them. */
	public static List<FormattedText> pezzi(List<FormattedText> parts) {
		String code = null;
		List<FormattedText> out = null;
		for (int i = 0; i < parts.size(); i++) {
			if (!parts.get(i).getString(2).equals("1")) {
				continue;
			}
			if (code == null) {
				code = Language.getInstance().getOrDefault(CODE);
				out = new ArrayList<>(parts);
			}
			if (i > 0 && !(out.get(i - 1) instanceof Component)) {
				String before = out.get(i - 1).getString(Integer.MAX_VALUE), one = prima(code, before);
				if (!one.equals(before)) {
					out.set(i - 1, FormattedText.of(one));
				}
			}
			if (i + 1 < parts.size() && !(out.get(i + 1) instanceof Component)) {
				String after = out.get(i + 1).getString(Integer.MAX_VALUE), one = dopo(code, after);
				if (!one.equals(after)) {
					out.set(i + 1, FormattedText.of(one));
				}
			}
		}
		return out == null ? parts : out;
	}
}
