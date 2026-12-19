package it.trapanimafia.phone.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import it.trapanimafia.TrapaniMafiaMod;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The places the player keeps in the guide and the last ones they went to. The town is the same in every world, so they are kept
 * with the game and not with the world: {@code config/trapani-mafia-preferiti.json}.
 */
final class Preferiti {
	private static final int LATELY = 8;

	private static final class Kept {
		List<String> preferiti = new ArrayList<>();
		List<String> recenti = new ArrayList<>();
	}

	private static Kept kept;

	private Preferiti() {
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("trapani-mafia-preferiti.json");
	}

	private static Kept kept() {
		if (kept == null) {
			kept = new Kept();
			try {
				if (Files.exists(file())) {
					Kept read = new Gson().fromJson(Files.readString(file(), StandardCharsets.UTF_8), Kept.class);
					if (read != null) {
						kept.preferiti.addAll(read.preferiti == null ? List.of() : read.preferiti);
						kept.recenti.addAll(read.recenti == null ? List.of() : read.recenti);
					}
				}
			} catch (IOException | RuntimeException e) {
				TrapaniMafiaMod.LOGGER.warn("Preferiti della guida non leggibili: si riparte da zero", e);
			}
		}
		return kept;
	}

	private static void save() {
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(kept()), StandardCharsets.UTF_8);
		} catch (IOException e) {
			TrapaniMafiaMod.LOGGER.warn("Preferiti della guida non salvati", e);
		}
	}

	static List<String> all() {
		return List.copyOf(kept().preferiti);
	}

	/** The last places one was led to, the latest first. */
	static List<String> lately() {
		return List.copyOf(kept().recenti);
	}

	static boolean has(String id) {
		return kept().preferiti.contains(id);
	}

	static void toggle(String id) {
		if (!kept().preferiti.remove(id)) {
			kept().preferiti.add(id);
		}
		save();
	}

	static void went(String id) {
		kept().recenti.remove(id);
		kept().recenti.addFirst(id);
		while (kept().recenti.size() > LATELY) {
			kept().recenti.removeLast();
		}
		save();
	}
}
