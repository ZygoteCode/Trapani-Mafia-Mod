package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Allerte;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.provincia.Piazze;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * Who is unwell on a day, in every town of the province (phase 27 [OS-17, OS-30, OS-31, OS-32, OS-33]): the old man on the wet steps, the boy on his moped, the grandmother in the sun of the controra, a
 * jellyfish, a child that will not wait. The same day gives the same people troubles to everybody: the weights are those of {@code sanita/casi.json}, a guess of the game. Pure.
 */
public final class GeneratoreCasi {
	/**
	 * A kind of trouble.
	 *
	 * @param condizioni what it may be, with its weight; {@code ore} {from, to, weight}; {@code mesi} the weight of each month
	 * @param sabato     how much more on a Saturday; {@code pioggia} when it rains; {@code feriali} only on working days
	 * @param inAuto     whether the family takes them there by itself
	 */
	record Tipo(String id, Map<String, Double> condizioni, int eta0, int eta1, boolean donna, List<double[]> ore, double[] mesi, double sabato, double pioggia, boolean feriali, String dove, double peso, boolean inAuto) {
	}

	/**
	 * One of the day.
	 *
	 * @param ora       when it happens; {@code x, z} about where: whoever puts it in the world looks for the nearest pavement, or for the beach
	 * @param ambulanza whether somebody calls for an ambulance; otherwise they get there on their own
	 * @param seme      a number of its own, for whatever has to be chosen for it
	 */
	public record Caso(String id, long giorno, double ora, String tipo, String condizione, String comune, int x, int z, int eta0, int eta1, boolean donna, String dove, boolean ambulanza, long seme) {
		public Condizione cosa() {
			return Condizione.di(condizione);
		}
	}

	/** The night of the fireworks. */
	static final String CAPODANNO = "capodanno";
	private static List<Tipo> tipi;
	/** Those of the last days asked for. */
	private static final Map<Long, List<Caso>> NOTI = new LinkedHashMap<>();

	private GeneratoreCasi() {
	}

	private static Tipo tipo(String id, JsonObject o) {
		Map<String, Double> what = new LinkedHashMap<>();
		o.getAsJsonObject("condizioni").entrySet().forEach(e -> what.put(e.getKey(), e.getValue().getAsDouble()));
		List<double[]> hours = new ArrayList<>();
		for (JsonElement e : o.getAsJsonArray("ore")) {
			JsonArray a = e.getAsJsonArray();
			hours.add(new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()});
		}
		double[] months = new double[12];
		for (int k = 0; k < 12; k++) {
			months[k] = o.has("mesi") ? o.getAsJsonArray("mesi").get(k).getAsDouble() : 1;
		}
		return new Tipo(id, what, o.getAsJsonArray("eta").get(0).getAsInt(), o.getAsJsonArray("eta").get(1).getAsInt(), o.has("donna") && o.get("donna").getAsBoolean(), hours, months, o.has("sabato") ? o.get("sabato").getAsDouble() : 1,
				o.has("pioggia") ? o.get("pioggia").getAsDouble() : 1, o.has("feriali") && o.get("feriali").getAsBoolean(), o.has("dove") ? o.get("dove").getAsString() : "strada", o.has("peso") ? o.get("peso").getAsDouble() : 1, o.has("in_auto") && o.get("in_auto").getAsBoolean());
	}

	static synchronized List<Tipo> tipi() {
		if (tipi == null) {
			List<Tipo> out = new ArrayList<>();
			for (JsonElement e : Dati.leggi("casi").getAsJsonArray("tipi")) {
				out.add(tipo(e.getAsJsonObject().get("id").getAsString(), e.getAsJsonObject()));
			}
			tipi = List.copyOf(out);
		}
		return tipi;
	}

	/** About where the houses of a town are. */
	static int[] centro(String town) {
		JsonObject own = Dati.leggi("casi").getAsJsonObject("centri");
		if (own.has(town)) {
			return new int[] {own.getAsJsonArray(town).get(0).getAsInt(), own.getAsJsonArray(town).get(1).getAsInt()};
		}
		return Piazze.centro(town);
	}

	/** How likely a kind is on a day, against the others. */
	static double peso(Tipo t, Comuni.Profilo town, long day, boolean rain) {
		int weekday = CityCalendar.weekday(day);
		if (t.feriali && weekday == 6 || t.dove.equals("spiaggia") && !town.costa()) {
			return 0;
		}
		return t.peso * t.mesi[Tempo.mese(day) - 1] * (weekday == 5 ? t.sabato : 1) * (rain ? t.pioggia : 1);
	}

	private static <T> T scegli(Map<T, Double> of, SplittableRandom rng) {
		double all = of.values().stream().mapToDouble(d -> d).sum(), roll = rng.nextDouble() * all;
		T last = null;
		for (Map.Entry<T, Double> e : of.entrySet()) {
			last = e.getKey();
			roll -= e.getValue();
			if (roll < 0) {
				break;
			}
		}
		return last;
	}

	/** How many things happen when so many are expected: seldom many, often none (Poisson). */
	static int quanti(double mean, SplittableRandom rng) {
		double limit = Math.exp(-mean), p = 1;
		int k = 0;
		do {
			p *= rng.nextDouble();
			k++;
		} while (p > limit && k < 60);
		return k - 1;
	}

	/** Those of one town, on a day. */
	static List<Caso> comune(Comuni.Profilo town, long day) {
		SplittableRandom rng = new SplittableRandom(day * 0x9E3779B97F4A7C15L ^ town.id().hashCode() * 0x5DEECE66DL ^ 0x118L);
		JsonObject data = Dati.leggi("casi");
		boolean rain = Allerte.pioggia(day) != null;
		Map<Tipo, Double> weights = new LinkedHashMap<>();
		double season = 0, year = 0;
		for (Tipo t : tipi()) {
			double w = peso(t, town, day, rain);
			weights.put(t, w);
			season += w;
			year += t.dove.equals("spiaggia") && !town.costa() ? 0 : t.peso;
		}
		int month = Tempo.mese(day);
		double mean = town.abitanti() / data.get("abitanti_per_caso").getAsDouble() * (0.5 + 0.5 * season / year) * (town.costa() && month >= 7 && month <= 8 ? data.get("estate_costa").getAsDouble() : 1);
		double asked = it.trapanimafia.core.TrapaniConfig.get().health.casesPercent / 100.0;
		mean *= asked;
		List<Caso> out = new ArrayList<>();
		int many = quanti(mean, rng);
		for (int k = 0; k < many; k++) {
			out.add(uno(town, day, k, scegli(weights, rng), rng));
		}
		if (it.trapanimafia.core.SanSilvestro.primeOre(day)) { // the fireworks of the night: only light things, and more of them
			JsonObject night = data.getAsJsonObject(CAPODANNO);
			Tipo sparks = tipo(CAPODANNO, night);
			int burnt = quanti(town.abitanti() / night.get("ogni_abitanti").getAsDouble() * asked, rng);
			for (int k = 0; k < burnt; k++) {
				out.add(uno(town, day, 50 + k, sparks, rng));
			}
		}
		return out;
	}

	private static Caso uno(Comuni.Profilo town, long day, int k, Tipo t, SplittableRandom rng) {
		String what = scegli(t.condizioni, rng);
		Map<double[], Double> hours = new LinkedHashMap<>();
		t.ore.forEach(h -> hours.put(h, h[2]));
		double[] window = scegli(hours, rng);
		double hour = window[0] + rng.nextDouble() * (window[1] - window[0]);
		int[] middle = centro(town.id());
		double far = (town.abitanti() > 20_000 ? 330 : town.abitanti() > 6_000 ? 190 : 110) * Math.sqrt(rng.nextDouble()), a = rng.nextDouble() * Math.PI * 2;
		int level = Condizione.di(what).livello();
		boolean called = level <= 3 || !t.inAuto && rng.nextDouble() < (level == 4 ? 0.55 : 0.15);
		return new Caso(town.id() + "/" + day + "/" + k, day, hour, t.id, what, town.id(), middle[0] + (int) Math.round(Math.cos(a) * far), middle[1] + (int) Math.round(Math.sin(a) * far), t.eta0, t.eta1, t.donna, t.dove, called, rng.nextLong());
	}

	/** Everybody of the province on a day, by the clock. */
	public static synchronized List<Caso> giorno(long day) {
		List<Caso> known = NOTI.get(day);
		if (known == null) {
			List<Caso> out = new ArrayList<>();
			for (Comuni.Profilo c : Comuni.all()) {
				out.addAll(comune(c, day));
			}
			out.addAll(InPiazza.casi(day)); // near the posts of the great feasts
			out.sort(Comparator.comparingDouble(Caso::ora));
			known = List.copyOf(out);
			if (NOTI.size() > 4) {
				NOTI.remove(NOTI.keySet().iterator().next());
			}
			NOTI.put(day, known);
		}
		if (Telefonata.scuola()) { // where children play, nobody has taken anything
			return known.stream().filter(c -> !c.tipo().equals("sostanze")).toList();
		}
		return known;
	}
}
