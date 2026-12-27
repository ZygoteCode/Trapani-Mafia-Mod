package it.trapanimafia.quotidiano.mare;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.quotidiano.Dati;
import it.trapanimafia.quotidiano.tempo.Previsione.Mare;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * What bites (phase 32 [NC3-118]): it depends on where one casts, on the hour, on the month and on the sea. The small are many and the large are few; the length follows from the weight. Under its measure a fish goes back. The figures are in
 * {@code quotidiano/pesca.json}, with what of them has been checked. Pure.
 */
public final class Pesca {
	/** Where the float lies: before a quay, over the rocks, off the sand, in still water. */
	public enum Luogo {
		BANCHINA, SCOGLIO, SABBIA, CANALE;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/**
	 * A species.
	 *
	 * @param misura the least length one may keep, in centimetres (0: the law does not say)
	 * @param forma  how much it weighs for its length: grams for every cubic centimetre of it
	 * @param dove   how often one meets it in each place; {@code ore} at dawn, by day, at dusk, by night
	 * @param dal    from which month to which it is about; {@code mosso} how much more it bites when the sea is up
	 */
	public record Specie(String id, int misura, int da, int a, double forma, Map<Luogo, Integer> dove, int[] ore, int dal, int al, double mosso) {
		boolean mese(int month) {
			return dal <= al ? month >= dal && month <= al : month >= dal || month <= al;
		}

		public int lungo(int grams) {
			return (int) Math.round(Math.cbrt(grams / forma));
		}
	}

	/** One that has been caught. */
	public record Preso(Specie specie, int grammi, int cm) {
		public boolean sotto() {
			return cm < specie.misura;
		}
	}

	/** What one may take home in a day, in grams: unless one fish alone is more. */
	public static final int AL_GIORNO = 5_000;
	private static List<Specie> tutte;

	private Pesca() {
	}

	public static synchronized List<Specie> specie() {
		if (tutte == null) {
			List<Specie> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("pesca").getAsJsonArray("specie")) {
				JsonObject o = e.getAsJsonObject();
				Map<Luogo, Integer> where = new EnumMap<>(Luogo.class);
				o.getAsJsonObject("dove").entrySet().forEach(w -> where.put(Luogo.valueOf(w.getKey().toUpperCase(java.util.Locale.ROOT)), w.getValue().getAsInt()));
				int[] hours = new int[4];
				for (int k = 0; k < 4; k++) {
					hours[k] = o.getAsJsonArray("ore").get(k).getAsInt();
				}
				out.add(new Specie(o.get("id").getAsString(), o.get("misura").getAsInt(), o.getAsJsonArray("grammi").get(0).getAsInt(), o.getAsJsonArray("grammi").get(1).getAsInt(), o.get("forma").getAsDouble(), where, hours,
						o.getAsJsonArray("mesi").get(0).getAsInt(), o.getAsJsonArray("mesi").get(1).getAsInt(), o.get("mosso").getAsDouble()));
			}
			tutte = List.copyOf(out);
		}
		return tutte;
	}

	public static Specie di(String id) {
		return specie().stream().filter(s -> s.id.equals(id)).findFirst().orElse(null);
	}

	/** Dawn, day, dusk, night: 0 to 3. */
	static int parte(double hour) {
		return hour >= 4.5 && hour < 8 ? 0 : hour >= 8 && hour < 17 ? 1 : hour >= 17 && hour < 20.5 ? 2 : 3;
	}

	/** How often a species bites there and then. */
	static double peso(Specie s, Luogo where, double hour, int month, Mare sea) {
		if (!s.mese(month)) {
			return 0;
		}
		double up = sea.ordinal() >= Mare.MOSSO.ordinal() ? s.mosso : 1;
		return s.dove.getOrDefault(where, 0) * s.ore[parte(hour)] * up;
	}

	/** What is on the hook; null when nothing lives there at that hour. */
	public static Preso prende(Luogo where, double hour, int month, Mare sea, SplittableRandom luck) {
		double all = 0;
		for (Specie s : specie()) {
			all += peso(s, where, hour, month, sea);
		}
		double at = luck.nextDouble() * all;
		for (Specie s : specie()) {
			at -= peso(s, where, hour, month, sea);
			if (at < 0) {
				double r = luck.nextDouble();
				int grams = (int) Math.round(s.da + (s.a - s.da) * Math.pow(r, 5.5)); // the large ones are few
				return new Preso(s, grams, s.lungo(grams));
			}
		}
		return null;
	}

	/** Whether one can stand there with a rod in that sea: under the walls, on the rocks and on the sand not when it is rough; behind the pier always. */
	public static boolean si_puo(Luogo where, boolean open, Mare sea) {
		return sea.ordinal() < Mare.MOLTO_MOSSO.ordinal() || !open && (where == Luogo.BANCHINA || where == Luogo.CANALE);
	}

	/** Whether one may take home one more: five kilos a day, or a single one that is more. */
	public static boolean ancora(int today, int grams) {
		return today == 0 || today + grams <= AL_GIORNO;
	}

	/** How long a fish is said to be, after it has been told so many times. */
	public static int racconto(int cm, int times) {
		return (int) Math.round(cm * Math.pow(1.17, Math.min(times, 9)));
	}
}
