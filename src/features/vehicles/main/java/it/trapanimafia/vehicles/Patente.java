package it.trapanimafia.vehicles;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.world.gen.CityHash;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The driving licence (phase 19 [UL-22]): the moped licence AM and the car licence B, the theory exam of true-or-false questions, the learner permit
 * («foglio rosa») with how long it lasts and how many practical exams it allows, the lessons one must have had, the route of the practical exam
 * through the real streets around the driving school and what the examiner counts on it. The figures of the game are in
 * {@code data/trapani_mafia/patente/patente.json}; the true rules (thirty questions with three mistakes, twelve months, six hours of lessons) are
 * squeezed into the compressed time of the game, and said so there. Pure.
 */
public final class Patente {
	static final String FILE = "/data/trapani_mafia/patente/patente.json", QUIZ = "/data/trapani_mafia/patente/quiz.json";

	public enum Categoria {
		AM, B
	}

	/** What a licence asks for: the age, the vehicles it is for, what enrolling, the exam and each lesson cost (cents), how many lessons before the exam. */
	public record Regola(int age, Set<VehicleType> vehicles, long enrol, int lessons, long exam) {
	}

	/** A question of the theory exam, true or false, with why. */
	public record Domanda(String it, String en, boolean vero, String why, String whyEn) {
	}

	/** A stop of the practical exam: a point of a street; at the one marked {@code stop} one halts as at a STOP sign; the last is back at the school. */
	public record Tappa(int x, int z, String street, boolean stop, boolean last) {
	}

	/** A point of a street that carries cars, a candidate for a stop. */
	public record Punto(int x, int z, String street) {
	}

	/** What the examiner counts, with its weight; a fault of weight {@link #FAIL} ends the exam at once. */
	public enum Errore {
		STRISCE(1), MARCIAPIEDE(2), URTO(2), STOP(2), PEDONE(Errore.FAIL), SCESO(Errore.FAIL), TEMPO(Errore.FAIL);

		static final int FAIL = 100;
		public final int weight;

		Errore(int weight) {
			this.weight = weight;
		}
	}

	static final Map<Categoria, Regola> RULES = new EnumMap<>(Categoria.class);
	static final int QUESTIONS, MISTAKES, PERMIT_DAYS, ATTEMPTS, STOPS, NEAR, FAR, FAIL_AT, CROSSING_KMH, CROSSING_RADIUS, SECONDS;
	static final long RETAKE, LESSON, WITHOUT;
	static final List<Domanda> BANK;

	static {
		JsonObject root = read(FILE);
		JsonObject cats = root.getAsJsonObject("categorie");
		for (Categoria c : Categoria.values()) {
			JsonObject o = cats.getAsJsonObject(c.name());
			Set<VehicleType> kinds = EnumSet.noneOf(VehicleType.class);
			for (JsonElement e : o.getAsJsonArray("mezzi")) {
				kinds.add(VehicleType.valueOf(e.getAsString()));
			}
			RULES.put(c, new Regola(o.get("eta").getAsInt(), Set.copyOf(kinds), o.get("iscrizione").getAsLong(), o.get("guide").getAsInt(), o.get("esame").getAsLong()));
		}
		JsonObject quiz = root.getAsJsonObject("quiz");
		QUESTIONS = quiz.get("domande").getAsInt();
		MISTAKES = quiz.get("errori").getAsInt();
		RETAKE = quiz.get("ripetizione").getAsLong();
		PERMIT_DAYS = root.get("foglio_rosa_giorni").getAsInt();
		ATTEMPTS = root.get("prove").getAsInt();
		LESSON = root.get("guida").getAsLong();
		JsonObject route = root.getAsJsonObject("percorso");
		STOPS = route.get("tappe").getAsInt();
		NEAR = route.get("da").getAsInt();
		FAR = route.get("a").getAsInt();
		JsonObject exam = root.getAsJsonObject("prova");
		FAIL_AT = exam.get("bocciatura").getAsInt();
		CROSSING_KMH = exam.get("strisce_kmh").getAsInt();
		CROSSING_RADIUS = exam.get("strisce_raggio").getAsInt();
		SECONDS = exam.get("tempo_secondi").getAsInt();
		WITHOUT = root.get("senza_patente").getAsLong();
		List<Domanda> bank = new ArrayList<>();
		for (JsonElement e : read(QUIZ).getAsJsonArray("domande")) {
			JsonObject q = e.getAsJsonObject();
			bank.add(new Domanda(q.get("it").getAsString(), q.get("en").getAsString(), q.get("vero").getAsBoolean(), q.get("perche").getAsString(), q.get("perche_en").getAsString()));
		}
		BANK = List.copyOf(bank);
	}

	private Patente() {
	}

	private static JsonObject read(String file) {
		try (var in = Patente.class.getResourceAsStream(file)) {
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		} catch (Exception e) {
			throw new IllegalStateException(file, e);
		}
	}

	public static Regola rule(Categoria c) {
		return RULES.get(c);
	}

	/** The licence a vehicle asks for, or null for those players do not drive (the buses of the city). */
	public static Categoria needed(VehicleType kind) {
		for (Categoria c : Categoria.values()) {
			if (RULES.get(c).vehicles().contains(kind)) {
				return c;
			}
		}
		return null;
	}

	/** Whether the licences held let one drive a vehicle: the car licence covers the moped too, as the true one does. */
	public static boolean covers(Set<Categoria> held, VehicleType kind) {
		Categoria need = needed(kind);
		return need == null || held.contains(need) || need == Categoria.AM && held.contains(Categoria.B);
	}

	/** Whether someone of that age may take that licence. */
	public static boolean oldEnough(Categoria c, int age) {
		return age >= RULES.get(c).age();
	}

	// ------------------------------------------------------------------ the theory exam

	/** The questions of one exam: {@link #QUESTIONS} different ones of the bank, the same for the same seed. */
	public static int[] draw(long seed) {
		int n = Math.min(QUESTIONS, BANK.size());
		List<Integer> all = new ArrayList<>();
		for (int k = 0; k < BANK.size(); k++) {
			all.add(k);
		}
		all.sort(Comparator.comparingLong(k -> CityHash.mix(seed * 31L + k)));
		int[] out = new int[n];
		for (int k = 0; k < n; k++) {
			out[k] = all.get(k);
		}
		return out;
	}

	public static boolean passed(int mistakes) {
		return mistakes <= MISTAKES;
	}

	/** Whether the learner permit given on a day still holds on another. */
	public static boolean permitHolds(long given, long day) {
		return given >= 0 && day - given <= PERMIT_DAYS;
	}

	/** Whether the practical exam may be taken: the theory passed, the permit still good, the lessons done, an attempt left. */
	public static boolean mayTakeExam(Categoria c, long theory, long day, int lessons, int attempts) {
		return permitHolds(theory, day) && lessons >= RULES.get(c).lessons() && attempts < ATTEMPTS;
	}

	// ------------------------------------------------------------------ the route

	/**
	 * The route of a drive from the street in front of the school: up to {@link #STOPS} points of streets that carry cars, one in each quarter of the
	 * compass around the start (from a turn given by the seed), between {@link #NEAR} and {@link #FAR} blocks away, visited going round; the second is
	 * the STOP one, and the last stop is back at the start. Null when the streets around do not make a round.
	 */
	public static List<Tappa> route(List<Punto> streets, int startX, int startZ, String startStreet, long seed) {
		double turn = Math.floorMod(CityHash.mix(seed), 360L);
		double middle = (NEAR + FAR) / 2.0;
		List<Punto> chosen = new ArrayList<>();
		List<Double> angles = new ArrayList<>();
		for (int q = 0; q < STOPS; q++) {
			double from = turn + q * 360.0 / STOPS, to = from + 360.0 / STOPS;
			Punto best = null;
			double score = Double.MAX_VALUE, angle = 0;
			for (Punto p : streets) {
				double d = Math.hypot(p.x() - startX, p.z() - startZ);
				if (d < NEAR || d > FAR) {
					continue;
				}
				double a = Math.toDegrees(Math.atan2(p.z() - startZ, p.x() - startX));
				double rel = Math.floorMod((long) Math.floor((a - from) * 1000), 360_000L) / 1000.0;
				if (rel >= to - from) {
					continue;
				}
				// near the middle distance, and not on the street of the start when another will do
				double s = Math.abs(d - middle) + (p.street().equals(startStreet) ? 12 : 0) + Math.floorMod(CityHash.mix(seed ^ (p.x() * 73_856_093L) ^ (p.z() * 19_349_663L)), 100L) / 50.0;
				if (s < score) {
					score = s;
					best = p;
					angle = from + rel;
				}
			}
			if (best != null) {
				chosen.add(best);
				angles.add(angle);
			}
		}
		if (chosen.size() < 2) {
			return null;
		}
		List<Tappa> out = new ArrayList<>();
		for (int k = 0; k < chosen.size(); k++) {
			Punto p = chosen.get(k);
			out.add(new Tappa(p.x(), p.z(), p.street(), k == 1, false));
		}
		out.add(new Tappa(startX, startZ, startStreet, false, true));
		return out;
	}

	// ------------------------------------------------------------------ the practical exam

	/** A drive under way: where one is on the route, the points of the faults, which faults. Lessons count nothing but say what went wrong. */
	public static final class Prova {
		private final List<Tappa> stops;
		private final boolean exam;
		private int next, points;
		private boolean failed;
		private final List<Errore> faults = new ArrayList<>();

		public Prova(List<Tappa> stops, boolean exam) {
			this.stops = List.copyOf(stops);
			this.exam = exam;
		}

		public boolean exam() {
			return exam;
		}

		public List<Tappa> stops() {
			return stops;
		}

		/** The stop to reach now, or null when the route is done. */
		public Tappa next() {
			return next < stops.size() ? stops.get(next) : null;
		}

		public int reachedCount() {
			return next;
		}

		/** The stop in front was reached. */
		public void reached() {
			if (next < stops.size()) {
				next++;
			}
		}

		public void fault(Errore e) {
			faults.add(e);
			points += e.weight;
			if (exam && points >= FAIL_AT || e.weight >= Errore.FAIL) {
				failed = true;
			}
		}

		public int points() {
			return points;
		}

		public List<Errore> faults() {
			return List.copyOf(faults);
		}

		/** Over: failed, or every stop reached. */
		public boolean over() {
			return failed || next >= stops.size();
		}

		/** Passed: every stop reached with fewer points than fail the exam, and nothing that ends it. */
		public boolean passed() {
			return !failed && next >= stops.size() && points < FAIL_AT;
		}

		public boolean failed() {
			return failed;
		}
	}

	/** Speed in kilometres an hour from blocks a tick, as the game counts it (a block a metre, twenty ticks a second). */
	public static double kmh(double blocksPerTick) {
		return blocksPerTick * 20 * 3.6;
	}
}
