package it.trapanimafia.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The mod's own translation tables: the lang files merged by the build ({@code assets/trapani_mafia/lang/it_it.json},
 * {@code en_us.json}, {@code scn_it.json}), read from the classpath on both sides without Minecraft's {@code Language}.
 * The server uses them to write a text in the language of each player (a dedicated server loads only English), the
 * client to show the Italian of a Sicilian text (docs/studi/SICILIANIZZAZIONE.md).
 */
public final class ModLang {
	public static final String ITALIAN = "it_it";
	public static final String ENGLISH = "en_us";
	public static final String SICILIAN = "scn_it";
	/** Placeholders as Minecraft reads them: %s, %1$s, %% (the same pattern as {@code TranslatableContents}). */
	private static final Pattern FORMAT = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|$)");
	private static final Map<String, Map<String, String>> TABLES = new ConcurrentHashMap<>();

	private ModLang() {
	}

	/** The table of the mod for a language the mod ships (it_it, en_us, scn_it); empty for any other. */
	public static Map<String, String> table(String code) {
		return TABLES.computeIfAbsent(code, ModLang::load);
	}

	private static Map<String, String> load(String code) {
		Map<String, String> out = new HashMap<>();
		try (InputStream in = ModLang.class.getResourceAsStream("/assets/trapani_mafia/lang/" + code + ".json")) {
			if (in == null) {
				return Map.of();
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : root.entrySet()) {
				if (e.getValue().isJsonPrimitive()) {
					out.put(e.getKey(), e.getValue().getAsString());
				}
			}
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.error("Tabella di lingua {} non leggibile", code, e);
			return Map.of();
		}
		return Map.copyOf(out);
	}

	/**
	 * The mod's language for a client language code: Sicilian and Italian as they are, English for everything else
	 * (the mod has no other language, and Minecraft falls back to English for the mod's keys).
	 */
	public static String code(String clientLanguage) {
		String l = clientLanguage == null ? "" : clientLanguage.toLowerCase(Locale.ROOT);
		if (l.equals(SICILIAN)) {
			return SICILIAN;
		}
		return l.startsWith("it") ? ITALIAN : ENGLISH;
	}

	/** The mod's language of a player, from the language their client declared. */
	public static String code(ServerPlayer player) {
		return code(player.clientInformation().language());
	}

	/** The text of a key in a language, falling back on English; null when the mod does not know the key. */
	public static String raw(String code, String key) {
		String v = table(code).get(key);
		if (v == null && !ENGLISH.equals(code)) {
			v = table(ENGLISH).get(key);
		}
		return v;
	}

	/** True when the key is one of the mod's keys (it has an Italian text). */
	public static boolean known(String key) {
		return table(ITALIAN).containsKey(key);
	}

	/** True when the Sicilian text of the key exists and is not the Italian one. */
	public static boolean sicilianDiffers(String key) {
		String it = table(ITALIAN).get(key);
		String scn = table(SICILIAN).get(key);
		return it != null && scn != null && !it.equals(scn);
	}

	/** A key with plain arguments in a language (arguments that are keys of the mod are not translated here). */
	public static String text(String code, String key, Object... args) {
		String pattern = raw(code, key);
		return format(code, pattern == null ? key : pattern, args);
	}

	/**
	 * A component of the mod in a language: translatable parts with the mod's tables (their arguments too), literal
	 * parts as they are, keys the mod does not know with their fallback or their key.
	 */
	public static String text(String code, Component component) {
		StringBuilder out = new StringBuilder();
		append(code, component, out);
		return out.toString();
	}

	private static void append(String code, Component c, StringBuilder out) {
		ComponentContents contents = c.getContents();
		if (contents instanceof TranslatableContents t) {
			String pattern = raw(code, t.getKey());
			if (pattern == null) {
				// not a key of the mod (a key name, a vanilla text): as Minecraft shows it here
				pattern = t.getFallback() != null ? t.getFallback() : Language.getInstance().getOrDefault(t.getKey());
			}
			Object[] args = t.getArgs();
			Object[] resolved = new Object[args.length];
			for (int i = 0; i < args.length; i++) {
				resolved[i] = args[i] instanceof Component arg ? text(code, arg) : args[i];
			}
			out.append(format(t.getKey().startsWith("trapani_mafia.") ? code : null, pattern, resolved));
		} else if (contents instanceof PlainTextContents p) {
			out.append(p.text());
		}
		for (Component sibling : c.getSiblings()) {
			append(code, sibling, out);
		}
	}

	/**
	 * Fills a pattern as Minecraft does: {@code %s} takes the next argument, {@code %2$s} the second, {@code %%} is a
	 * percent sign; a missing argument leaves an empty string, an unknown conversion stays as written.
	 */
	public static String format(String pattern, Object... args) {
		return format(null, pattern, args);
	}

	/** The same in a language of the mod, where what follows a number that is one is in the singular ({@link Singolare}). */
	static String format(String code, String pattern, Object[] args) {
		Matcher m = FORMAT.matcher(pattern);
		StringBuilder out = new StringBuilder();
		int next = 0;
		int from = 0;
		boolean one = false;
		while (m.find()) {
			String words = pattern.substring(from, m.start());
			out.append(one ? Singolare.dopo(code, words) : words);
			one = false;
			from = m.end();
			String conv = m.group(2);
			if ("%".equals(conv)) {
				out.append('%');
			} else if ("s".equals(conv)) {
				int index = m.group(1) != null ? Integer.parseInt(m.group(1)) - 1 : next++;
				if (index >= 0 && index < args.length && args[index] != null) {
					String arg = String.valueOf(args[index]);
					one = arg.equals("1");
					if (one) {
						String before = Singolare.prima(code, out.toString());
						out.setLength(0);
						out.append(before);
					}
					out.append(arg);
				}
			} else {
				out.append(m.group());
			}
		}
		out.append(one ? Singolare.dopo(code, pattern.substring(from)) : pattern.substring(from));
		return out.toString();
	}
}
