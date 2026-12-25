package it.trapanimafia.viaggi;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Corriere;
import it.trapanimafia.core.provincia.Fermate;
import it.trapanimafia.core.provincia.Fermate.Mezzo;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import it.trapanimafia.world.live.treno.Ferrovia;
import it.trapanimafia.world.live.treno.Treni;
import it.trapanimafia.world.live.treno.TreniMilo;
import it.trapanimafia.world.signals.Linee;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Who goes where in the province, from every stop to every other (phase 20 [PV-6, PV-8, PV-9]): the coaches along their lines, the trains along theirs, the boats of the
 * islands and the night ferry. The towns are all there now, so a trip ends in one: one gets off at its stop ({@link Fermate}) and comes home with a run from there. Pure.
 */
public final class Rotte {
	public static final String TRAPANI = "trapani";

	/** A place one leaves from. */
	public record Luogo(String comune, Mezzo mezzo) {
	}

	/**
	 * A run.
	 *
	 * @param codice the line: C5, or empty for the trains and the boats
	 * @param parte  when it leaves and gets there, in minutes from midnight of its day; {@code arriva} may be past the next midnight
	 * @param prezzo the fare, in cents
	 */
	public record Corsa(String da, String a, Mezzo mezzo, String codice, int parte, int arriva, long prezzo) {
		public int minuti() {
			return arriva - parte;
		}
	}

	/** A run and its day. */
	public record Prossima(long day, Corsa corsa) {
	}

	/** How far from the stop one may be when the run leaves. */
	public static final double HERE = 48;
	/** Minutes from Trapani: the stations of the line by Marsala; the islands. */
	private static final Map<String, Integer> TRENO = Map.of("paceco", 7, "misiliscemi", 14, "mozia", 21, "spagnuola", 30, "marsala", 37, "petrosino", 49, "mazara_del_vallo", 60, "campobello_di_mazara", 74, "castelvetrano", 90);
	/** And those of the line by Milo, when it is open (TreniMilo, LineaMilo). */
	private static final Map<String, Integer> MILO = Map.of("calatafimi_segesta", 37, "alcamo", 52);
	private static final Map<String, Integer> NAVE = Map.of("levanzo", 25, "favignana", 35, "marettimo", 75, "pantelleria", 450);
	/** The night ferry: leaves Trapani at eleven, and Pantelleria at half past ten in the morning. */
	private static final int SERA = 23 * 60, MATTINA = 10 * 60 + 30;

	private Rotte() {
	}

	/** The stops one is at: of Trapani the Terminal, the station, the quays; the stops of a town. None far from all of them. */
	public static List<Luogo> qui(double x, double z) {
		List<Luogo> out = new ArrayList<>();
		if (Math.hypot(Linee.TERMINAL_X + 1.5 - x, Linee.TERMINAL_Z + 1.5 - z) < HERE) {
			out.add(new Luogo(TRAPANI, Mezzo.CORRIERA));
		}
		double[] rail = Ferrovia.at(Treni.TRAPANI);
		if (Math.hypot(rail[0] - x, rail[1] - z) < HERE) {
			out.add(new Luogo(TRAPANI, Mezzo.TRENO));
		}
		if (Math.hypot(-109.5 - x, 488 - z) < HERE + 20) {
			out.add(new Luogo(TRAPANI, Mezzo.NAVE));
		}
		for (Fermate.Fermata f : Fermate.all()) {
			if (Math.hypot(f.x() + 0.5 - x, f.z() + 0.5 - z) < HERE) {
				out.add(new Luogo(f.comune(), f.mezzo()));
			}
		}
		return out;
	}

	/** The runs of a day from a stop to a place, the first to leave first. Whether the boats sail is another matter ({@link Provincia#sails}). */
	public static List<Corsa> corse(Luogo da, String a, long day) {
		List<Corsa> out = new ArrayList<>();
		if (da.comune().equals(a)) {
			return out;
		}
		switch (da.mezzo()) {
			case CORRIERA -> Corriere.tra(da.comune(), a, day).forEach(c -> out.add(new Corsa(da.comune(), a, Mezzo.CORRIERA, c.linea().codice(), c.parte(), c.arriva(), c.tappa().prezzo())));
			case TRENO -> {
				boolean home = a.equals(TRAPANI), out1 = da.comune().equals(TRAPANI);
				Integer from2 = out1 ? Integer.valueOf(0) : MILO.get(da.comune()), to2 = home ? Integer.valueOf(0) : MILO.get(a);
				if (from2 != null && to2 != null) {
					int minutes = Math.abs(to2 - from2);
					for (double t : to2 > from2 ? TreniMilo.departures(day) : TreniMilo.arrivals(day)) {
						int leaves = to2 > from2 ? minute(t, day) + from2 : minute(t, day) - from2;
						out.add(new Corsa(da.comune(), a, Mezzo.TRENO, "", leaves, leaves + minutes, 10 * Math.round((190 + minutes * 6.5) / 10)));
					}
					break;
				}
				Integer from = out1 ? Integer.valueOf(0) : TRENO.get(da.comune()), to = home ? Integer.valueOf(0) : TRENO.get(a);
				if (from == null || to == null) {
					break;
				}
				int minutes = Math.abs(to - from);
				for (double t : to > from ? Treni.departures(day) : Treni.arrivals(day)) {
					int trapani = minute(t, day), leaves = to > from ? trapani + from : trapani - from;
					if (leaves >= 5 * 60) {
						out.add(new Corsa(da.comune(), a, Mezzo.TRENO, "", leaves, leaves + minutes, 10 * Math.round((190 + minutes * 6.5) / 10)));
					}
				}
			}
			case NAVE -> {
				if (a.equals("pantelleria") || da.comune().equals("pantelleria")) {
					if (a.equals(TRAPANI) || da.comune().equals(TRAPANI)) {
						int leaves = a.equals(TRAPANI) ? MATTINA : SERA;
						out.add(new Corsa(da.comune(), a, Mezzo.NAVE, "", leaves, leaves + NAVE.get("pantelleria"), 4_500));
					}
					break;
				}
				Integer from = da.comune().equals(TRAPANI) ? Integer.valueOf(0) : NAVE.get(da.comune()), to = a.equals(TRAPANI) ? Integer.valueOf(0) : NAVE.get(a);
				if (from == null || to == null) {
					break;
				}
				int minutes = Math.abs(to - from);
				for (Viaggio v : Navigazione.hydrofoils(day)) {
					int leaves = to > from ? minute(v.leaves, day) + from : minute(v.arrives, day) - from;
					if (leaves >= 5 * 60) {
						out.add(new Corsa(da.comune(), a, Mezzo.NAVE, "", leaves, leaves + minutes, 10 * Math.round((420 + minutes * 24.0) / 10)));
					}
				}
			}
		}
		out.sort(Comparator.comparingInt(Corsa::parte));
		return out;
	}

	private static int minute(double clock, long day) {
		return (int) Math.round((clock - (day * 24000.0 - 6000)) * 60 / 1000);
	}

	/** The next run to a place from the stops one is at, today or on one of the next three days; null when none goes there. The boats that stay in are left out. */
	public static Prossima prossima(List<Luogo> qui, String a, long day, double hour) {
		int now = (int) Math.floor(hour * 60);
		for (long d = day; d < day + 4; d++) {
			Corsa best = null;
			for (Luogo l : qui) {
				if (l.mezzo() == Mezzo.CORRIERA && Linee.sciopero(d) || l.mezzo() == Mezzo.NAVE && !Provincia.sails.test(isola(l.comune(), a), d)) {
					continue;
				}
				for (Corsa c : corse(l, a, d)) {
					if ((d > day || c.parte() > now) && (best == null || c.parte() < best.parte())) {
						best = c;
					}
				}
			}
			if (best != null) {
				return new Prossima(d, best);
			}
		}
		return null;
	}

	/** The island a boat serves: Pantelleria, or the Egadi, by the name of their comune. */
	private static String isola(String da, String a) {
		return da.equals("pantelleria") || a.equals("pantelleria") ? "pantelleria" : "favignana";
	}

	/** Where one can go from the stops one is at, in the order of the comuni, the islands last. */
	public static List<String> mete(List<Luogo> qui, long day) {
		List<String> all = new ArrayList<>();
		Comuni.all().forEach(c -> all.add(c.id()));
		all.addAll(List.of("levanzo", "marettimo", "mozia", "spagnuola"));
		all.removeIf(a -> qui.stream().noneMatch(l -> !corse(l, a, day).isEmpty() || !corse(l, a, day + 1).isEmpty()));
		return all;
	}

	/** The comune whose page one reads on the way to a halt that is not one: the two of the Stagnone are in Marsala (phase 12 [SO 2]). */
	static String pagina(String id) {
		return id.equals("mozia") || id.equals("spagnuola") ? "marsala" : id;
	}

	/** The name of a place: of a comune, or of an island or a halt that is not one. */
	public static String nome(String id) {
		return switch (id) {
			case "levanzo" -> "Levanzo";
			case "marettimo" -> "Marettimo";
			case "mozia" -> "Mozia-Birgi";
			case "spagnuola" -> "Spagnuola";
			default -> Comuni.of(id).nome();
		};
	}

	/** What one waits for at a moment from a place, for the panel of a stop: {destination, run} for every place of the lines, the next one of each. */
	public static List<Prossima> tabellone(Luogo da, long day, double hour) {
		List<Prossima> out = new ArrayList<>();
		for (String a : mete(List.of(da), day)) {
			Prossima p = prossima(List.of(da), a, day, hour);
			if (p != null) {
				out.add(p);
			}
		}
		out.sort(Comparator.comparingLong((Prossima p) -> p.day()).thenComparingInt(p -> p.corsa().parte()));
		return out;
	}

	/** The hour of the clock now, for a day that counts from midnight. */
	static double hour(long clock) {
		return CityCalendar.hour(clock);
	}
}
