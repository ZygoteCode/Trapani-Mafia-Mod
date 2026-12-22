package it.trapanimafia.core.provincia;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Map;
import java.util.TreeMap;

/**
 * Where the sea of a comune is (phase 20 [PV-18]): the middle of its fullest beach, that for Castelvetrano, Alcamo or Campobello is a village of its own, miles from the town. Worked out from
 * the beaches of the map (TurismoTest writes it) and kept as data, so that nobody has to read the whole province to know it.
 */
public final class Marine {
	/** @param ombrelloni how many umbrellas there are within walking distance on a full day */
	public record Marina(int x, int z, int ombrelloni) {
	}

	private static volatile Map<String, Marina> all;

	private Marine() {
	}

	/** Whether a place is where people go to the sea in a comune: within a walk of its beach. */
	public static boolean vicino(String comune, double x, double z) {
		Marina m = di(comune);
		return m != null && Math.hypot(m.x() - x, m.z() - z) < 2_800;
	}

	/** That of a comune, or null where there is no sand. */
	public static Marina di(String comune) {
		Map<String, Marina> m = all;
		if (m == null) {
			m = new TreeMap<>();
			for (Map.Entry<String, JsonElement> e : Comuni.json("marine").getAsJsonObject("marine").entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject();
				m.put(e.getKey(), new Marina(o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("ombrelloni").getAsInt()));
			}
			all = m;
		}
		return m.get(comune);
	}
}
