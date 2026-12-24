package it.trapanimafia.provincia.prevenzione;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.fuoco.Bosco;
import it.trapanimafia.provincia.pompieri.Posto;
import it.trapanimafia.world.CityRepository;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * The months in which nobody lights a fire in the open (phase 26 [VF-34, VF-35]), and the figures of the prevention: {@code data/trapani_mafia/pompieri/prevenzione.json}, numbers of the game. The fields have to be clean by the day it begins.
 * Pure.
 */
public final class Divieto {
	private static JsonObject numeri;

	private Divieto() {
	}

	static synchronized long numero(String key) {
		if (numeri == null) {
			try (InputStream in = Divieto.class.getResourceAsStream("/data/trapani_mafia/pompieri/prevenzione.json")) {
				numeri = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
		return numeri.get(key).getAsLong();
	}

	/** One of the figures, in cents. */
	public static long costo(String key) {
		return numero(key);
	}

	/** The day of the cycle it begins, and the last one. */
	public static int dal() {
		return (int) numero("divieto_dal_giorno");
	}

	public static int al() {
		return (int) numero("divieto_al_giorno");
	}

	public static boolean vale(long day) {
		int c = CityCalendar.cycleDay(day);
		return c >= dal() && c <= al();
	}

	/** Where the board of a wood stands: by the road nearest to it, {x, z, way}, looking at who goes by; null where no road is near. */
	public static int[] cartello(CityRepository.Loaded data, Bosco b) {
		for (int within = 160; within <= 640; within *= 2) {
			int[] at = Posto.accantoAllaStrada(data, b.x(), b.z(), within);
			if (at != null) {
				return at;
			}
		}
		return null;
	}

	/** How many days there are until it begins; 0 while it holds. */
	public static int mancano(long day) {
		return vale(day) ? 0 : Math.floorMod(dal() - CityCalendar.cycleDay(day), CityCalendar.CYCLE);
	}
}
