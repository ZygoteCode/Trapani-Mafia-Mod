package it.trapanimafia.quotidiano.motori;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.silvestro.Conto;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The letters made of lamps (phase 33): what the screens of the squares and the boards of the petrol stations say is written with letters there are. On the first of January the screen over the stage showed seven boxes. */
class LuminoseTest {
	private static String lettere() throws Exception {
		StringBuilder out = new StringBuilder(" ");
		try (InputStream in = LuminoseTest.class.getResourceAsStream("/assets/trapani_mafia/font/led.json")) {
			JsonObject font = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (JsonElement p : font.getAsJsonArray("providers")) {
				if (p.getAsJsonObject().has("chars")) {
					for (JsonElement row : p.getAsJsonObject().getAsJsonArray("chars")) {
						out.append(row.getAsString());
					}
				}
			}
		}
		return out.toString();
	}

	@Test
	void theLettersAreThere() throws Exception {
		String known = lettere();
		for (int left = -4_000; left <= 26_000; left++) {
			String said = Conto.schermo(left);
			assertTrue(said.chars().allMatch(c -> known.indexOf(c) >= 0), said);
		}
		for (String said : List.of("BUONE FESTE")) {
			assertTrue(said.chars().allMatch(c -> known.indexOf(c) >= 0), said);
		}
		for (long day = 0; day < 120; day++) {
			for (String said : Totem.prezzi(day)) {
				assertTrue(said.chars().allMatch(c -> known.indexOf(c) >= 0), said);
			}
		}
	}
}
