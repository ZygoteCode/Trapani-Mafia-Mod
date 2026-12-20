package it.trapanimafia.civic;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What the «Viabilità» app shows (phase 19 [UL-13]); pure: it simulates nothing, it gathers what the town already knows — the traffic of the hour, the
 * ordinances of the day, the cleaning of the street, the water turns and the tanker, tonight's bin, the blackout, the lamps out — into lines in order of
 * importance: what stops one now first, then what comes today, then the rest.
 */
final class ViabilitaStato {
	/** A line: its text key and arguments, how important (lower first). */
	record Riga(String key, List<String> args, int rank) {
	}

	/** What one place and moment of the town is: what the parts of the game already say about it. */
	record Situazione(double traffic, List<Ordinanze.Ordinanza> ordinances, double hour, String street, boolean sweepingNow, boolean sweepingTomorrow,
					  double[] sweepHours, String waterPhase, boolean waterToday, boolean waterTomorrow, String tankerWhere, String fraction, String blackout,
					  int[] blackoutHours, int lampsOut) {
	}

	private ViabilitaStato() {
	}

	static List<Riga> righe(Situazione s) {
		List<Riga> out = new ArrayList<>();
		String flow = s.traffic() >= 0.85 ? "intenso" : s.traffic() >= 0.5 ? "moderato" : "scorrevole";
		out.add(new Riga("trapani_mafia.viabilita.traffico." + flow, List.of(), 5));
		for (Ordinanze.Ordinanza o : s.ordinances()) {
			boolean now = s.hour() >= o.from() && s.hour() < o.to();
			out.add(new Riga("trapani_mafia.viabilita.ordinanza." + o.reason(), List.of(o.street(), String.valueOf((int) o.from()), String.valueOf((int) o.to())), now ? 1 : 3));
		}
		if (s.street() != null && s.sweepingNow()) {
			out.add(new Riga("trapani_mafia.viabilita.pulizia_ora", List.of(s.street(), String.valueOf((int) s.sweepHours()[1])), 0));
		} else if (s.street() != null && s.sweepingTomorrow()) {
			out.add(new Riga("trapani_mafia.viabilita.pulizia_domani", List.of(s.street(), String.valueOf((int) s.sweepHours()[0]), String.valueOf((int) s.sweepHours()[1])), 2));
		}
		if (s.blackout() != null) {
			out.add(new Riga("trapani_mafia.viabilita.blackout", List.of(s.blackout(), String.valueOf(s.blackoutHours()[0]), String.valueOf(s.blackoutHours()[1])), 1));
		}
		if (!"NESSUNA".equals(s.waterPhase())) {
			out.add(new Riga("trapani_mafia.viabilita.acqua." + s.waterPhase().toLowerCase(java.util.Locale.ROOT), List.of(), 2));
			if ("TURNI".equals(s.waterPhase())) {
				out.add(new Riga(s.waterToday() ? "trapani_mafia.viabilita.acqua_oggi_si" : "trapani_mafia.viabilita.acqua_oggi_no", List.of(), 1));
				out.add(new Riga(s.waterTomorrow() ? "trapani_mafia.viabilita.acqua_domani_si" : "trapani_mafia.viabilita.acqua_domani_no", List.of(), 3));
			}
			if (s.tankerWhere() != null) {
				out.add(new Riga("trapani_mafia.viabilita.autobotte", List.of(s.tankerWhere()), 2));
			}
		}
		if (s.fraction() != null) {
			out.add(new Riga("trapani_mafia.viabilita.rifiuti", List.of("trapani_mafia.rifiuti.frazione." + s.fraction()), 4));
		}
		if (s.lampsOut() > 0) {
			out.add(new Riga("trapani_mafia.viabilita.lampioni", List.of(String.valueOf(s.lampsOut())), 4));
		}
		out.sort(Comparator.comparingInt(Riga::rank));
		return List.copyOf(out);
	}
}
