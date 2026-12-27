package it.trapanimafia.realestate.compra;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes the pages of the phone as they are read in Italian, for tools/preview_casa.py; and says which texts are missing. */
public final class PagineScritte {
	private static final Map<String, String> IT = new LinkedHashMap<>();

	static { // some things of the game itself, that the mod does not name
		IT.put("item.minecraft.sugar", "Zucchero");
		IT.put("item.minecraft.honey_bottle", "Bottiglia di miele");
		IT.put("item.minecraft.egg", "Uovo");
		for (String feature : tutte()) {
			Path file = radice().resolve("src/features/" + feature + "/main/lang/it_it.json");
			if (Files.exists(file)) {
				try {
					new Gson().fromJson(Files.readString(file), JsonObject.class).entrySet().forEach(e -> IT.put(e.getKey(), e.getValue().getAsString()));
				} catch (IOException e) {
					throw new java.io.UncheckedIOException(e);
				}
			}
		}
	}

	private PagineScritte() {
	}

	/** Every part of the mod that has texts. */
	private static List<String> tutte() {
		try (var all = Files.list(radice().resolve("src/features"))) {
			return all.map(f -> f.getFileName().toString()).sorted().toList();
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	static Path radice() {
		Path p = Path.of("").toAbsolutePath();
		while (p != null && !Files.exists(p.resolve("src/features"))) {
			p = p.getParent();
		}
		return p;
	}

	public static String testo(Component c) {
		StringBuilder out = new StringBuilder();
		if (c.getContents() instanceof TranslatableContents t) {
			String s = IT.get(t.getKey());
			if (s == null) {
				throw new AssertionError("no text for " + t.getKey());
			}
			int next = 0;
			for (int k = 0; k < t.getArgs().length; k++) {
				String arg = t.getArgs()[k] instanceof Component a ? testo(a) : String.valueOf(t.getArgs()[k]);
				s = s.replace("%" + (k + 1) + "$s", arg);
				if (s.contains("%s")) {
					s = s.replaceFirst("%s", java.util.regex.Matcher.quoteReplacement(arg));
				}
				next++;
			}
			if (s.matches(".*%(\\d\\$)?s.*")) {
				throw new AssertionError("too few pieces (" + next + ") for " + t.getKey() + ": " + s);
			}
			out.append(s.replace("%%", "%"));
		} else {
			out.append(c.plainCopy().getString());
		}
		c.getSiblings().forEach(more -> out.append(testo(more))); // what has been put after it
		return out.toString();
	}

	/** One file with some pages, each by its name. */
	public static void scrive(String file, Map<String, Pagina> pages) throws IOException {
		Map<String, List<List<String>>> all = new LinkedHashMap<>();
		pages.forEach((name, page) -> {
			List<List<String>> lines = new ArrayList<>();
			page.voci().forEach(v -> lines.add(List.of(v.tipo().name(), testo(v.testo()), testo(v.valore()), v.azione())));
			all.put(name, lines);
		});
		Path out = radice().resolve("build/pagine/" + file + ".json");
		Files.createDirectories(out.getParent());
		Files.writeString(out, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(all), StandardCharsets.UTF_8);
	}
}
