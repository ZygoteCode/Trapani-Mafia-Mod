package it.trapanimafia.provincia.giornate;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.personaggi.Accessorio;
import it.trapanimafia.residents.model.Abito;
import it.trapanimafia.residents.model.Gesto;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongPredicate;

/**
 * Something that happens in a place of the province on some days, or that is always there to be visited: a feast, a job of the season, a walk, a story, a small museum. All of them are told in
 * {@code giornate/momenti.json}: when, which pieces and which people, and what one can do; where each is, is in {@code giornate/posti.json}, found by GiornateTest on the map. Those marked {@code memoria} are for
 * the victims: nothing is earned there, nothing is counted. Pure.
 */
public record Momento(String id, String comune, List<Integer> cicli, List<Integer> settimana, String santa, boolean sempre, double dalle, double alle, String se, List<Pezzo> pezzi, List<Persona> gente,
					  Fare fare, Premio premio, boolean giornale, String suono, String terreno, int frasi, int schede, boolean prenota, boolean memoria) {
	/** A piece of the scene: {@code u} to the right of who stands in it and looks at the public, {@code v} towards the public, how high, turned by so many quarters; its card, or -1; what one does with it. */
	public record Pezzo(String nome, int u, int v, int y, int giro, int scheda, String ruolo) {
	}

	/** Somebody of the scene: where, the point they look at, how they are dressed, what they hold, what they do; {@code chi}: adulto, donna, uomo, anziano, bimbo. */
	public record Persona(double u, double v, double gu, double gv, Abito abito, Accessorio testa, Accessorio mano, Accessorio altra, Gesto gesto, String chi) {
	}

	/** One of the answers to a choice: what it changes for the town, for justice, in the pocket. */
	public record Scelta(int citta, int giustizia, long soldi, int dopo) {
	}

	/**
	 * What one can do there.
	 *
	 * @param tipo   nothing, or: porta (from the pieces of kind a to those of kind b), lavora (every piece of kind l once), assaggia, ascolta, cammina, scegli, barca (to where {@code dato} is), gara and classifica (the hill climb)
	 * @param volte  how many times; for ascolta how many lines, for cammina how many stops
	 * @param prezzo what it costs, in cents
	 * @param dato   what one is given: an item of the mod
	 */
	public record Fare(String tipo, int volte, long prezzo, String dato, List<Scelta> scelte) {
		static final Fare NIENTE = new Fare("", 0, 0, "", List.of());
	}

	/** What one gets the first time in a year: for the town, for justice, money, an item, the association of the town that notices. */
	public record Premio(int citta, int giustizia, long soldi, String dato, String associazione) {
	}

	/** Where it is: the middle of the scene and the way it looks; the stops, the lecterns of a walk {x, z, way}; the way one walks. */
	public record Posto(int x, int z, int way, List<int[]> punti, List<double[]> linea) {
		private static final int[] DX = {0, 1, 0, -1}, DZ = {-1, 0, 1, 0};

		/** A point of the scene in the world. */
		public double[] punto(double u, double v) {
			int right = way + 1 & 3;
			return new double[] {x + 0.5 + DX[right] * u + DX[way] * v, z + 0.5 + DZ[right] * u + DZ[way] * v};
		}

		public int[] cella(int u, int v) {
			int right = way + 1 & 3;
			return new int[] {x + DX[right] * u + DX[way] * v, z + DZ[right] * u + DZ[way] * v};
		}
	}

	/** Which moments somebody has brought to an end in this world, and on which day: a story that goes on from one to the other. */
	static volatile Map<String, Long> fatti = Map.of();

	/**
	 * Whether what has to be true is true on a day: names joined by a "+"; "dopo:x" when x has been brought to an end before that day, "non:x" while nobody has; the others are given by who knows.
	 */
	static boolean vale(String conditions, long day) {
		for (String c : conditions.split("\\+")) {
			boolean ok = c.startsWith("dopo:") ? fatti.getOrDefault(c.substring(5), Long.MAX_VALUE) < day : c.startsWith("non:") ? fatti.getOrDefault(c.substring(4), Long.MAX_VALUE) >= day
					: CONDIZIONI.getOrDefault(c, d -> false).test(day);
			if (!ok) {
				return false;
			}
		}
		return true;
	}

	/** When something else has to be true: by a name, given by who knows. */
	static final Map<String, LongPredicate> CONDIZIONI = new ConcurrentHashMap<>();
	private static volatile Map<String, Momento> all;
	private static volatile Map<String, Posto> posti;

	/** Whether it is there on a day. */
	public boolean on(long day) {
		if (!se.isEmpty() && !vale(se, day)) {
			return false;
		}
		if (sempre) {
			return true;
		}
		HolyWeek.Phase holy = santa.isEmpty() ? null : HolyWeek.of(day);
		return cicli.contains(CityCalendar.cycleDay(day)) || settimana.contains(CityCalendar.weekday(day)) || holy != null && holy.name().equals(santa);
	}

	/** Whether there is somebody now: for what is always there, only on the days it opens. */
	public boolean aperto(long day, double hour) {
		return on(day) && hour >= dalle && hour < alle && (!sempre || settimana.isEmpty() || settimana.contains(CityCalendar.weekday(day)));
	}

	/** The next day, from one on, on which it is there; -1 when there is none in two years. */
	public long prossimo(long day) {
		for (long d = day; d < day + 2L * CityCalendar.CYCLE; d++) {
			if (on(d) && (!sempre || settimana.isEmpty() || settimana.contains(CityCalendar.weekday(d)))) {
				return d;
			}
		}
		return -1;
	}

	public Posto posto() {
		return posti().get(id);
	}

	public String chiave(String what) {
		return Giornate.K + id + "." + what;
	}

	// ------------------------------------------------------------------ from the files

	public static Map<String, Momento> tutti() {
		Map<String, Momento> m = all;
		if (m == null) {
			m = new LinkedHashMap<>();
			for (JsonElement e : leggi("momenti").getAsJsonArray()) {
				Momento one = uno(e.getAsJsonObject());
				if (m.put(one.id, one) != null) {
					throw new IllegalStateException("two moments named " + one.id);
				}
			}
			all = m;
		}
		return m;
	}

	/** How many can be ticked off: not those of the memory. */
	static int quanti() {
		return (int) tutti().values().stream().filter(m -> !m.memoria).count();
	}

	public static Momento di(String id) {
		return tutti().get(id);
	}

	static Map<String, Posto> posti() {
		Map<String, Posto> m = posti;
		if (m == null) {
			m = new LinkedHashMap<>();
			for (Map.Entry<String, JsonElement> e : leggi("posti").getAsJsonObject().entrySet()) {
				JsonObject o = e.getValue().getAsJsonObject();
				JsonArray p = o.getAsJsonArray("p");
				List<int[]> points = new ArrayList<>();
				List<double[]> line = new ArrayList<>();
				if (o.has("punti")) {
					o.getAsJsonArray("punti").forEach(q -> points.add(new int[] {q.getAsJsonArray().get(0).getAsInt(), q.getAsJsonArray().get(1).getAsInt(), q.getAsJsonArray().get(2).getAsInt()}));
				}
				if (o.has("linea")) {
					o.getAsJsonArray("linea").forEach(q -> line.add(new double[] {q.getAsJsonArray().get(0).getAsDouble(), q.getAsJsonArray().get(1).getAsDouble()}));
				}
				m.put(e.getKey(), new Posto(p.get(0).getAsInt(), p.get(1).getAsInt(), p.get(2).getAsInt(), points, line));
			}
			posti = m;
		}
		return m;
	}

	private static JsonElement leggi(String file) {
		try (InputStream in = Momento.class.getResourceAsStream("/data/trapani_mafia/giornate/" + file + ".json")) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String testo(JsonObject o, String name) {
		return o.has(name) ? o.get(name).getAsString() : "";
	}

	private static int numero(JsonObject o, String name) {
		return o.has(name) ? o.get(name).getAsInt() : 0;
	}

	private static List<Integer> numeri(JsonObject o, String name) {
		List<Integer> out = new ArrayList<>();
		if (o.has(name)) {
			o.getAsJsonArray(name).forEach(e -> out.add(e.getAsInt()));
		}
		return List.copyOf(out);
	}

	private static <E extends Enum<E>> E uno(Class<E> kind, JsonArray a, int k) {
		String name = a.size() > k ? a.get(k).getAsString() : "";
		return name.isEmpty() ? null : Enum.valueOf(kind, name);
	}

	private static Momento uno(JsonObject o) {
		List<Pezzo> pieces = new ArrayList<>();
		int cards = 0;
		if (o.has("pezzi")) {
			for (JsonElement e : o.getAsJsonArray("pezzi")) { // name, u, v, y, quarter turns, card or kind
				JsonArray a = e.getAsJsonArray();
				// 3 is a card, "a" a kind, "fondo:3" both
				String last = a.size() > 5 ? a.get(5).getAsString() : "", number = last.substring(last.indexOf(':') + 1);
				boolean card = !number.isEmpty() && Character.isDigit(number.charAt(0));
				pieces.add(new Pezzo(a.get(0).getAsString(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.size() > 3 ? a.get(3).getAsInt() : 0, a.size() > 4 ? a.get(4).getAsInt() : 0,
						card ? Integer.parseInt(number) : -1, card ? last.substring(0, Math.max(0, last.indexOf(':'))) : last));
				cards = Math.max(cards, card ? Integer.parseInt(number) + 1 : 0);
			}
		}
		List<Persona> people = new ArrayList<>();
		if (o.has("gente")) {
			for (JsonElement e : o.getAsJsonArray("gente")) { // u, v, looks at u, v, who, dress, head, hand, other hand, gesture
				JsonArray a = e.getAsJsonArray();
				people.add(new Persona(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble(), uno(Abito.class, a, 5), uno(Accessorio.class, a, 6),
						uno(Accessorio.class, a, 7), uno(Accessorio.class, a, 8), uno(Gesto.class, a, 9), a.size() > 4 ? a.get(4).getAsString() : "adulto"));
			}
		}
		Fare doing = Fare.NIENTE;
		if (o.has("fare")) {
			JsonObject f = o.getAsJsonObject("fare");
			List<Scelta> choices = new ArrayList<>();
			if (f.has("scelte")) {
				for (JsonElement e : f.getAsJsonArray("scelte")) {
					JsonArray a = e.getAsJsonArray();
					choices.add(new Scelta(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsLong(), a.size() > 3 ? a.get(3).getAsInt() : 0));
				}
			}
			doing = new Fare(testo(f, "tipo"), numero(f, "volte"), numero(f, "prezzo"), testo(f, "dato"), List.copyOf(choices));
		}
		JsonObject p = o.has("premio") ? o.getAsJsonObject("premio") : new JsonObject();
		JsonArray hours = o.getAsJsonArray("ore");
		return new Momento(o.get("id").getAsString(), o.get("comune").getAsString(), numeri(o, "cicli"), numeri(o, "settimana"), testo(o, "santa"), o.has("sempre") && o.get("sempre").getAsBoolean(),
				hours.get(0).getAsDouble(), hours.get(1).getAsDouble(), testo(o, "se"), List.copyOf(pieces), List.copyOf(people), doing,
				new Premio(p.has("citta") ? p.get("citta").getAsInt() : 1, numero(p, "giustizia"), numero(p, "soldi"), testo(p, "dato"), testo(p, "associazione")),
				o.has("giornale") && o.get("giornale").getAsBoolean(), testo(o, "suono"), o.has("terreno") ? o.get("terreno").getAsString() : "paese", numero(o, "frasi"), Math.max(cards, numero(o, "schede")),
				o.has("prenota") && o.get("prenota").getAsBoolean(), o.has("memoria") && o.get("memoria").getAsBoolean());
	}
}
