package it.trapanimafia.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the game refuses, or spoils, when it reads the files of the mod (phase 33: the first start in fifteen days found all of it at once). None of it stops the build, and none of it can be seen without the game.
 */
class FileDelGiocoTest {
	private static List<Path> files(String what, Predicate<Path> which) throws IOException {
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			return all.filter(p -> p.toString().replace('\\', '/').contains("/assets/trapani_mafia/" + what + "/")).filter(which).toList();
		}
	}

	/** A box longer than three blocks, or a colour taken out of the drawing: the model is not made, and there is a purple cube in its place. */
	@Test
	void everyModelCanBeMade() throws IOException {
		List<String> wrong = new ArrayList<>();
		List<Path> all = files("models", p -> p.toString().endsWith(".json"));
		for (Path p : all) {
			JsonObject m = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
			if (!m.has("elements")) {
				continue;
			}
			for (JsonElement x : m.getAsJsonArray("elements")) {
				JsonObject e = x.getAsJsonObject();
				if (out(e.getAsJsonArray("from"), -16, 32) || out(e.getAsJsonArray("to"), -16, 32)) {
					wrong.add(p.getFileName() + ": " + e.get("name") + " from " + e.get("from") + " to " + e.get("to"));
				}
				for (var f : e.getAsJsonObject("faces").entrySet()) {
					JsonArray uv = f.getValue().getAsJsonObject().getAsJsonArray("uv");
					if (uv != null && out(uv, 0, 16)) {
						wrong.add(p.getFileName() + ": " + e.get("name") + " " + f.getKey() + " " + uv);
					}
				}
			}
		}
		assertTrue(all.size() > 5000, "models " + all.size());
		assertEquals(List.of(), wrong);
	}

	private static boolean out(JsonArray n, double lo, double hi) {
		for (JsonElement v : n) {
			if (v.getAsDouble() < lo || v.getAsDouble() > hi) {
				return true;
			}
		}
		return false;
	}

	/** One drawing of a block with a side that sixteen does not divide, and none of the others has its small copies for the distance any more: tools/sedici.py puts it right. */
	@Test
	void everyDrawingOfABlockKeepsTheOthersSharp() throws IOException {
		List<String> wrong = new ArrayList<>();
		List<Path> all = files("textures/block", p -> p.toString().endsWith(".png"));
		for (Path p : all) {
			int[] size = size(p);
			boolean moving = Files.exists(Path.of(p + ".mcmeta"));
			if (size[0] % 16 != 0 || !moving && size[1] % 16 != 0) {
				wrong.add(p.getFileName() + " " + size[0] + "x" + size[1]);
			}
		}
		assertTrue(all.size() > 800, "drawings " + all.size());
		assertEquals(List.of(), wrong);
	}

	/**
	 * An object made while the classes are being loaded, or while a renderer is being born: the game does not know yet what it is made of, throws away all the files of the mod and shows a black screen (30 December 2026,
	 * the clay of the shooting ground). It is made the first time it is needed.
	 */
	@Test
	void noObjectIsMadeTooEarly() throws IOException {
		Pattern field = Pattern.compile("^\\t(public |private |protected |static |final )+[\\w<>\\[\\], .]+ \\w+ = .*(new ItemStack\\(|getDefaultInstance\\(\\)).*");
		List<String> wrong = new ArrayList<>();
		try (Stream<Path> all = Files.walk(Path.of("src/features"))) {
			for (Path p : all.filter(f -> f.toString().endsWith(".java") && !f.toString().replace('\\', '/').contains("/test/")).toList()) {
				for (String line : Files.readAllLines(p)) {
					if (field.matcher(line).matches() && !line.contains("->")) {
						wrong.add(p.getFileName() + ": " + line.strip());
					}
				}
			}
		}
		assertEquals(List.of(), wrong);
	}

	/** Some words of Minecraft no file may change, those that say who has written a window: the game leaves them out and complains. */
	@Test
	void theWordsOfTheGameThatNobodyMayChange() throws IOException {
		String sicilian = Files.readString(Path.of("src/features/core/client/resources/assets/minecraft/lang/scn_it.json"));
		assertTrue(!sicilian.contains("\"menu.custom_"), "menu.custom_…");
	}

	private static int[] size(Path png) {
		try (DataInputStream in = new DataInputStream(Files.newInputStream(png))) {
			in.skipNBytes(16);
			return new int[] {in.readInt(), in.readInt()};
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
