package it.trapanimafia.armi;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The door of a bank (phase 29 [AR-41]): who comes up to it, what one may say to each, how kind and how careful that is; what one writes at the end; what a morning is paid. In none of the answers does anybody take anything out of the holster, and
 * the best one is always both kind and careful. Pure.
 */
final class Porta {
	/**
	 * Somebody at the door.
	 *
	 * @param da   from which age to which, {@code sesso} f, m or nothing
	 * @param voti for each of the three answers how kind it is and how careful, from 0 to 2
	 */
	record Caso(String id, int da, int a, String sesso, Abito abito, Accessorio testa, Accessorio mano, Gesto gesto, int[][] voti) {
		String key() {
			return K + "caso." + id;
		}
	}

	static final String K = "trapani_mafia.armi.giurata.";
	/** What one may write in the report. */
	static final int VISTO = 0, TRANQUILLA = 1, GRAVISSIMO = 2;
	private static List<Caso> casi;

	private Porta() {
	}

	static JsonObject dati() {
		return Dati.leggi("giurata");
	}

	static int n(String what) {
		return dati().get(what).getAsInt();
	}

	static String istituto() {
		return dati().get("istituto").getAsString();
	}

	private static <E extends Enum<E>> E uno(Class<E> kind, JsonObject o, String what) {
		return o.has(what) ? Enum.valueOf(kind, o.get(what).getAsString().toUpperCase(Locale.ROOT)) : null;
	}

	static synchronized List<Caso> casi() {
		if (casi == null) {
			List<Caso> out = new ArrayList<>();
			for (JsonElement e : dati().getAsJsonArray("casi")) {
				JsonObject o = e.getAsJsonObject();
				int[][] votes = o.getAsJsonArray("voti").asList().stream().map(v -> new int[] {v.getAsJsonArray().get(0).getAsInt(), v.getAsJsonArray().get(1).getAsInt()}).toArray(int[][]::new);
				out.add(new Caso(o.get("id").getAsString(), o.get("da").getAsInt(), o.get("a").getAsInt(), o.has("sesso") ? o.get("sesso").getAsString() : "", o.has("abito") ? uno(Abito.class, o, "abito") : Abito.CIVILE, uno(Accessorio.class, o, "testa"),
						uno(Accessorio.class, o, "mano"), uno(Gesto.class, o, "gesto"), votes));
			}
			casi = List.copyOf(out);
		}
		return casi;
	}

	/** Whether somebody is at the doors: on working days, in the morning; not on the days one remembers. */
	static boolean aperta(long day, double hour) {
		return giorno(day) && hour >= dati().get("dalle").getAsDouble() && hour < dati().get("alle").getAsDouble();
	}

	static boolean giorno(long day) {
		return CityCalendar.weekday(day) < 5 && !CityCalendar.holiday(day) && !CityCalendar.solemn(day);
	}

	/** Who comes in a morning: as many as the figures say, never the same twice. */
	static List<Caso> mattina(long seed) {
		List<Caso> left = new ArrayList<>(casi()), out = new ArrayList<>();
		for (int k = 0; k < n("persone") && !left.isEmpty(); k++) {
			out.add(left.remove((int) Math.floorMod(CityHash.mix(seed + 977L * k), (long) left.size())));
		}
		return out;
	}

	/** In which order the three answers are on the sheet: which one is at each place. */
	static int[] ordine(Caso c, long seed) {
		int turn = (int) Math.floorMod(CityHash.mix(seed ^ c.id.hashCode()), 6L);
		int[][] all = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
		return all[turn];
	}

	/** How a morning went. */
	enum Esito {
		BENE, COSI, MALE, FUMO, NIENTE
	}

	/** Out of so many points of each kind; what one has written weighs too: too much, and two cars come for a moth; too little, and somebody asks. */
	static Esito esito(int courtesy, int watch, int report) {
		int most = 2 * n("persone");
		if (courtesy * 2 < most || watch * 2 < most) {
			return Esito.MALE;
		}
		return report == GRAVISSIMO ? Esito.FUMO : report == TRANQUILLA ? Esito.NIENTE : courtesy + watch >= most * 2 * 5 / 6 ? Esito.BENE : Esito.COSI;
	}

	/** The pay of a shift, by how many one has done; something more when it went well, nothing less when it did not: a shift is a shift. */
	static long paga(int shifts, Esito how) {
		var steps = dati().getAsJsonArray("gradi");
		int g = 0;
		for (int k = 0; k < steps.size(); k++) {
			g = shifts >= steps.get(k).getAsInt() ? k : g;
		}
		return dati().getAsJsonArray("paga").get(g).getAsLong() + (how == Esito.BENE ? dati().get("premio").getAsLong() : 0);
	}
}
