package it.trapanimafia.sanita;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * The queue of an emergency room (phase 27 [OS-7, OS-8]): who comes in at what minute of the day and with which of the five numbers, who is called first, how long one waits. The same day gives the same
 * queue to everybody; whoever really comes in is put in it. The numbers are the game's ({@code sanita/pronto.json}). Pure.
 */
public final class TriageSala {
	/** The colours beside the five numbers: red, orange, blue, green, white. */
	public static final int[] COLORI = {0, 0xD8392E, 0xF08A2C, 0x4FA8E0, 0x57B86A, 0xE8E8E4};
	public static final String[] NOMI = {"", "rosso", "arancione", "azzurro", "verde", "bianco"};

	/** Somebody who comes in; {@code mio} the one we ask about. */
	public record Arrivo(int minuto, int codice, boolean mio) {
	}

	/** When somebody was called, and until when they were looked at. */
	public record Visita(Arrivo chi, int chiamata, int fine) {
		public int attesa() {
			return chiamata - chi.minuto;
		}
	}

	/** How long one of us will wait: minutes, and how many go in before. */
	public record Attesa(int minuti, int davanti) {
	}

	private TriageSala() {
	}

	private static JsonObject dati() {
		return Dati.leggi("pronto");
	}

	private static double numero(String table, String presidio, double otherwise) {
		JsonObject t = dati().getAsJsonObject(table);
		return t.has(presidio) ? t.get(presidio).getAsDouble() : otherwise;
	}

	/** How much fuller than usual a day is: Monday, the evening of a Sunday, the great heat, the first of the year. */
	public static double folla(long day, int hour) {
		int weekday = CityCalendar.weekday(day), cycle = CityCalendar.cycleDay(day);
		double k = weekday == 0 && hour >= 8 && hour < 14 ? 1.35 : weekday == 6 && hour >= 17 && hour < 23 ? 1.3 : 1;
		if (cycle == 0) {
			k *= hour < 8 ? 2.2 : 1.35; // the night after the fireworks, and the day after the dinner
		}
		return cycle >= 14 && cycle <= 18 && hour >= 11 && hour < 21 ? k * 1.2 : k;
	}

	/** Who comes in on a day, by the clock. */
	public static List<Arrivo> giornata(String presidio, long day) {
		JsonArray hours = dati().getAsJsonArray("ore"), codes = dati().getAsJsonArray("codici");
		double size = numero("grandezza", presidio, 0.3);
		int all = 0;
		for (int k = 0; k < 5; k++) {
			all += codes.get(k).getAsInt();
		}
		List<Arrivo> out = new ArrayList<>();
		long seed = CityHash.mix(presidio.hashCode() * 31L + day * 7_919L);
		for (int h = 0; h < 24; h++) {
			double want = hours.get(h).getAsDouble() * size * folla(day, h);
			int many = (int) want + (Math.floorMod(CityHash.mix(seed + h * 101L), 1000L) < (want - (int) want) * 1000 ? 1 : 0);
			for (int k = 0; k < many; k++) {
				long roll = CityHash.mix(seed + h * 1_009L + k * 13L);
				int code = (int) Math.floorMod(roll >>> 8, (long) all), c = 1;
				while (code >= codes.get(c - 1).getAsInt()) {
					code -= codes.get(c - 1).getAsInt();
					c++;
				}
				out.add(new Arrivo(h * 60 + (int) Math.floorMod(roll, 60L), c, false));
			}
		}
		out.sort(Comparator.comparingInt(Arrivo::minuto).thenComparingInt(Arrivo::codice));
		return out;
	}

	private static int medici(String presidio, int minute) {
		int hour = minute / 60 % 24;
		return (int) numero(hour >= 8 && hour < 20 ? "medici_giorno" : "medici_notte", presidio, 1);
	}

	/**
	 * How a queue goes: the gravest first, then who has waited longest; the longer one waits the sooner it is one's turn, whatever the number. A red one never waits: somebody leaves what they are doing.
	 */
	public static List<Visita> coda(List<Arrivo> in, String presidio) {
		JsonArray last = dati().getAsJsonArray("durate");
		List<Visita> out = new ArrayList<>();
		List<Arrivo> waiting = new ArrayList<>();
		PriorityQueue<Integer> busy = new PriorityQueue<>(); // when each doctor is free again
		int next = 0;
		for (int now = 0; now < 36 * 60 && (next < in.size() || !waiting.isEmpty()); now++) {
			while (next < in.size() && in.get(next).minuto <= now) {
				Arrivo a = in.get(next++);
				if (a.codice == 1) {
					out.add(new Visita(a, now, now + last.get(0).getAsInt()));
				} else {
					waiting.add(a);
				}
			}
			while (!busy.isEmpty() && busy.peek() <= now) {
				busy.poll();
			}
			while (!waiting.isEmpty()) {
				int clock = now;
				// an orange one does not wait more than a quarter of an hour: another doctor comes down
				Arrivo late = waiting.stream().filter(a -> a.codice == 2 && clock - a.minuto >= 12).findFirst().orElse(null);
				if (late == null && busy.size() >= medici(presidio, now)) {
					break;
				}
				Arrivo first = late != null ? late : waiting.stream().min(Comparator.comparingDouble((Arrivo a) -> urgenza(a, clock)).thenComparingInt(Arrivo::minuto)).orElseThrow();
				waiting.remove(first);
				int end = now + last.get(first.codice - 1).getAsInt();
				out.add(new Visita(first, now, end));
				busy.add(end);
			}
		}
		return out;
	}

	/** Less is sooner. */
	private static double urgenza(Arrivo a, int now) {
		return a.codice - Math.max(0, now - a.minuto - 90) / 60.0;
	}

	/** How long one waits who comes in now with a number. */
	public static Attesa attesa(String presidio, long day, double hour, int code) {
		if (code <= 1) {
			return new Attesa(0, 0);
		}
		int minute = Math.clamp((int) (hour * 60), 0, 1439);
		List<Arrivo> in = new ArrayList<>(giornata(presidio, day));
		in.add(new Arrivo(minute, code, true));
		in.sort(Comparator.comparingInt(Arrivo::minuto).thenComparingInt(Arrivo::codice).thenComparing(a -> a.mio));
		List<Visita> all = coda(in, presidio);
		Visita mine = all.stream().filter(v -> v.chi.mio).findFirst().orElse(null);
		if (mine == null) {
			return new Attesa(0, 0);
		}
		int before = (int) all.stream().filter(v -> !v.chi.mio && v.chiamata >= minute && v.chiamata <= mine.chiamata && v.chi.minuto <= mine.chiamata).count();
		return new Attesa(mine.attesa(), Math.min(before, 30));
	}

	/** How many sit in the waiting room at an hour. */
	public static int presenti(String presidio, long day, double hour) {
		int minute = Math.clamp((int) (hour * 60), 0, 1439);
		return (int) coda(giornata(presidio, day), presidio).stream().filter(v -> v.chi.minuto <= minute && v.chiamata > minute).count();
	}

	/** The minutes of the clock as ticks of the game: twenty minutes are some fifteen seconds, and nobody waits more than a minute and a half. */
	public static int ticks(int minutes) {
		return minutes <= 0 ? 0 : Math.clamp(minutes * 14L, 120, 1_800);
	}

	/** The number on the slip: a letter for the hour, two figures. */
	public static String numero(double hour, int n) {
		return (char) ('A' + Math.floorMod((int) hour, 24) % 20) + String.format(java.util.Locale.ROOT, "%02d", Math.floorMod(n, 99) + 1);
	}
}
