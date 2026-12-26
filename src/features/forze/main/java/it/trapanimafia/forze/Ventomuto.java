package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * «Ventomuto», the exercise of the autumn (phase 28 [FA-46, FA-48]): a Saturday afternoon on which the tents go up, a Sunday on which those of the fields come to the gate with their tractors and then to the table of the Prefettura, a Tuesday
 * morning on which it is done, with the road shut, and the money some days after. The name, the days and the hours are of the game (forze/ventomuto.json). Pure.
 */
public final class Ventomuto {
	enum Giorno {
		NESSUNO, ARRIVO, CAMPI, GRANDE;

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** From an hour to another. */
	record Ore(double da, double a) {
		boolean ora(double hour) {
			return hour >= da && hour < a;
		}

		private static Ore di(JsonArray a) {
			return new Ore(a.get(0).getAsDouble(), a.get(1).getAsDouble());
		}
	}

	/**
	 * What the data file says: of the days, which of the twenty-eight; of the hours, from when to when.
	 *
	 * @param avviso     how many days before the first one it is announced
	 * @param paga       the day the money for the damages is paid
	 * @param strada     when the road is shut on the first and on the last day; {@code corta} on the last day when that has been agreed on
	 * @param via        the road that is shut; {@code tratto} the two ends of the piece, in blocks
	 * @param danni      what is paid to the co-operative, in cents, by how the talks went
	 */
	record Regole(int arrivo, int campi, int grande, int avviso, int paga, Ore strada, Ore stradaGrande, Ore corta, Ore protesta, Ore tavolo, Ore cielo, String via, int[][] tratto, long[] danni, boolean verificato) {
	}

	/** How long the model aeroplane takes to come up from the grass and to go down on it, in hours. */
	private static final double SALE = 0.12;
	private static Regole rules;

	private Ventomuto() {
	}

	static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = Ventomuto.class.getResourceAsStream("/data/trapani_mafia/forze/ventomuto.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), h = o.getAsJsonObject("ore");
				JsonArray t = o.getAsJsonArray("tratto"), d = o.getAsJsonArray("danni");
				int[][] piece = new int[2][];
				for (int k = 0; k < 2; k++) {
					piece[k] = new int[] {t.get(k).getAsJsonArray().get(0).getAsInt(), t.get(k).getAsJsonArray().get(1).getAsInt()};
				}
				rules = new Regole(o.get("arrivo").getAsInt(), o.get("campi").getAsInt(), o.get("grande").getAsInt(), o.get("avviso").getAsInt(), o.get("paga").getAsInt(), Ore.di(h.getAsJsonArray("strada_arrivo")), Ore.di(h.getAsJsonArray("strada_grande")),
						Ore.di(h.getAsJsonArray("strada_corta")), Ore.di(h.getAsJsonArray("protesta")), Ore.di(h.getAsJsonArray("tavolo")), Ore.di(h.getAsJsonArray("cielo")), o.get("via").getAsString(), piece,
						new long[] {d.get(0).getAsLong(), d.get(1).getAsLong(), d.get(2).getAsLong()}, o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("ventomuto.json", e);
			}
		}
		return rules;
	}

	static Giorno giorno(long day) {
		int c = CityCalendar.cycleDay(day);
		Regole r = regole();
		return c == r.arrivo ? Giorno.ARRIVO : c == r.campi ? Giorno.CAMPI : c == r.grande ? Giorno.GRANDE : Giorno.NESSUNO;
	}

	/** Which year of the game a day is of. */
	static long anno(long day) {
		return Math.floorDiv(day, 28L);
	}

	/** Whether the tents are up at the training ground: from the afternoon of the first day to that of the last. */
	static boolean tende(long day, double hour) {
		int c = CityCalendar.cycleDay(day);
		return c == regole().arrivo ? hour >= regole().strada.da : c > regole().arrivo && c < regole().grande || c == regole().grande && hour < 17;
	}

	/** When the road by the gate is shut on a day, or null; {@code agreed} whether the hours have been shortened at the table. */
	static Ore strada(long day, boolean agreed) {
		return switch (giorno(day)) {
			case ARRIVO -> regole().strada;
			case GRANDE -> agreed ? regole().corta : regole().stradaGrande;
			default -> null;
		};
	}

	static boolean protesta(long day, double hour) {
		return giorno(day) == Giorno.CAMPI && regole().protesta.ora(hour);
	}

	static boolean tavolo(long day, double hour) {
		return giorno(day) == Giorno.CAMPI && regole().tavolo.ora(hour);
	}

	/** Whether anybody may come in and look: the morning of the last day. */
	static boolean aperto(long day, double hour) {
		return giorno(day) == Giorno.GRANDE && hour >= regole().cielo.da - 0.25 && hour < regole().cielo.a + 0.25;
	}

	/** When the model aeroplane flies on a day, or null: on the morning of the exercise, and on the Thursdays of the range for who learns. */
	static Ore cielo(long day) {
		return giorno(day) == Giorno.GRANDE ? regole().cielo : Poligono.giorno(day) && CityCalendar.weekday(day) == 3 ? new Ore(Poligono.DALLE + 0.25, Poligono.ALLE - 0.25) : null;
	}

	/** How much of its height it has: nothing when it is on the grass. */
	public static double vola(long day, double hour) {
		Ore o = cielo(day);
		return o == null ? 0 : Math.clamp(Math.min((hour - o.da) / SALE, (o.a - hour) / SALE), 0, 1);
	}
}
