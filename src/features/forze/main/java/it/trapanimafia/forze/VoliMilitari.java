package it.trapanimafia.forze;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;
import it.trapanimafia.world.live.cielo.Voli;
import it.trapanimafia.world.live.cielo.Volo;
import it.trapanimafia.world.live.cielo.Volo.Aereo;
import it.trapanimafia.world.live.mare.Navigazione;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * When the jets of the base of Birgi fly, and where (phase 28 [FA-37]): two by two, on working days, in the middle of the morning and in the middle of the afternoon; never while people sleep or eat, never on a Saturday, a Sunday or a day
 * the town keeps for something else. More of them in the two days of the exercise. Pure, the same on both sides: nobody has to carry them, the clock says where they are.
 */
public final class VoliMilitari {
	/** Two that pass near the town at an hour, along one of the ways. */
	record Uscita(double ora, int rotta) {
	}

	/** What the data file says. */
	record Regole(double[][] finestre, int uscite, List<Integer> esercitazione, int inEsercitazione, Giornata giornata, boolean verificato) {
	}

	/** The day of the air: which one, how often, from when; where people stand, which way the sea is, how much of the seafront is shut. */
	record Giornata(int giorno, int ogni, double comincia, double chiude, double riapre, int[] gente, double[] mare, String via, double lungo) {
	}

	/** The town the hours are about: the middle of its old streets. */
	private static final double TX = -500, TZ = 200;
	/** How long before and after the hour it passes a flight is in the sky, at the most, in hours: no window is left. */
	private static final double PRIMA = 1.8, DOPO = 0.8;
	private static Regole rules;
	private static double[][][] ways;

	private VoliMilitari() {
	}

	static synchronized Regole regole() {
		if (rules == null) {
			try (InputStream in = VoliMilitari.class.getResourceAsStream("/data/trapani_mafia/forze/cielo.json")) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(), e = o.getAsJsonObject("esercitazione"), g = o.getAsJsonObject("giornata");
				List<double[]> open = new ArrayList<>();
				for (JsonElement w : o.getAsJsonArray("finestre")) {
					open.add(new double[] {w.getAsJsonArray().get(0).getAsDouble(), w.getAsJsonArray().get(1).getAsDouble()});
				}
				JsonArray at = g.getAsJsonArray("gente"), sea = g.getAsJsonArray("mare");
				rules = new Regole(open.toArray(double[][]::new), o.get("uscite").getAsInt(), e.getAsJsonArray("giorni").asList().stream().map(JsonElement::getAsInt).toList(), e.get("uscite").getAsInt(),
						new Giornata(g.get("giorno").getAsInt(), g.get("ogni").getAsInt(), g.get("comincia").getAsDouble(), g.get("chiude").getAsDouble(), g.get("riapre").getAsDouble(), new int[] {at.get(0).getAsInt(), at.get(1).getAsInt()},
								new double[] {sea.get(0).getAsDouble(), sea.get(1).getAsDouble()}, g.get("via").getAsString(), g.get("lungo").getAsDouble()), o.get("verificato").getAsBoolean());
			} catch (IOException | NullPointerException e) {
				throw new IllegalStateException("cielo.json", e);
			}
		}
		return rules;
	}

	/** Out over the gulf and away; out beyond the islands; back from the north, over the sea. */
	private static synchronized double[][][] rotte() {
		if (ways == null) {
			double[] r = Voli.pista();
			ways = new double[][][] {{r, {-4600, 420, 9200}, {-6600, 600, 4200}, {-5200, 560, -900}, {-1200, 720, -3300}, {4200, 1300, -6500}}, {r, {-5200, 480, 9400}, {-9500, 760, 5200}, {-10_500, 900, -1500}, {-7000, 1300, -8000}},
					{{-8600, 1700, -8600}, {-5200, 900, -2600}, {-5600, 640, 2200}, {-6200, 420, 7000}, {r[0] - 1400, r[1] + 130, r[2] - 1200}, r}};
		}
		return ways;
	}

	/** A day on which nobody flies: the end of the week, the feasts, the days one remembers somebody. */
	static boolean silenzio(long day) {
		int cycle = CityCalendar.cycleDay(day);
		return CityCalendar.weekday(day) >= 5 || CityCalendar.holiday(day) || CityCalendar.solemn(day) || CityCalendar.quiet(day) || cycle == 21 || cycle == 23 || cycle == 24 || cycle == 25;
	}

	/** Whether it is one of the days of the exercise: in February, as it is. */
	static boolean esercitazione(long day) {
		return regole().esercitazione.contains(CityCalendar.cycleDay(day));
	}

	/** Those of a day: as many in the morning as in the afternoon. */
	static List<Uscita> uscite(long day) {
		if (silenzio(day)) {
			return List.of();
		}
		boolean more = esercitazione(day) || Ventomuto.giorno(day) == Ventomuto.Giorno.GRANDE;
		long h = CityHash.mix(day * 0x51ED270B7F4A7C15L + 37);
		if (!more && Math.floorMod(h, 5L) == 0) {
			return List.of(); // the day they stay in the hangar
		}
		int each = (more ? regole().inEsercitazione : regole().uscite) / regole().finestre.length;
		List<Uscita> out = new ArrayList<>();
		for (double[] w : regole().finestre) {
			double from = w[0] + PRIMA, room = w[1] - DOPO - from;
			for (int k = 0; k < each; k++) {
				long q = CityHash.mix(h + out.size() * 31L);
				double part = each == 1 ? Math.floorMod(q, 100L) / 100.0 : k / (each - 1.0);
				out.add(new Uscita(from + room * part, (int) Math.floorMod(q >>> 9, 3L)));
			}
		}
		return out;
	}

	/** The flights of a day, two for each time. */
	public static List<Volo> voli(long day) {
		if (!Sistema.VOLI.acceso()) {
			return List.of();
		}
		List<Volo> out = new ArrayList<>();
		for (Uscita u : uscite(day)) {
			double[][] way = rotte()[u.rotta];
			Volo first = new Volo(Aereo.CACCIA, way, 0, 0, 0);
			double from = Navigazione.clock(day, u.ora) - first.nearest(TX, TZ);
			out.add(new Volo(Aereo.CACCIA, way, from, 0, 0, 0));
			out.add(new Volo(Aereo.CACCIA, way, from, 24, 30, 0));
		}
		return out;
	}
}
