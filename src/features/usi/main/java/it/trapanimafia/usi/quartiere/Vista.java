package it.trapanimafia.usi.quartiere;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/** The eye test of the optician (phase 22 [CO-29]): one reads letters off the chart that stands beside the door, smaller and smaller; so one has to look at it. Pure. */
public final class Vista {
	/** The chart, as it is painted (tools/gen_quartiere.py). */
	public static final String[] RIGHE = {"T", "RA", "PAN", "IFEL", "COZAS", "MULINU", "SALIEVENTU"};
	public static final int DOMANDE = 4;

	/** A question: which row and which letter, from one; the three letters among which to choose, and where the right one is. */
	public record Domanda(int riga, int posto, List<String> lettere, int giusta) {
	}

	private Vista() {
	}

	/** The questions of a visit, from the third row down. */
	public static List<Domanda> visita(long seed) {
		List<Domanda> out = new ArrayList<>();
		for (int k = 0; k < DOMANDE; k++) {
			String row = RIGHE[3 + k];
			int place = (int) Math.floorMod(CityHash.mix(seed + k * 7_919L), (long) row.length());
			String right = String.valueOf(row.charAt(place));
			String like = "AEFHILMNOPRSTUVZ".replace(right, "");
			int a = (int) Math.floorMod(CityHash.mix(seed + k * 31L + 5), (long) like.length()), b = (a + 1 + (int) Math.floorMod(CityHash.mix(seed + k * 37L + 9), like.length() - 1L)) % like.length();
			List<String> all = new ArrayList<>(List.of(String.valueOf(like.charAt(a)), String.valueOf(like.charAt(b))));
			int where = (int) Math.floorMod(CityHash.mix(seed + k * 41L + 3), 3L);
			all.add(where, right);
			out.add(new Domanda(4 + k, place + 1, List.copyOf(all), where));
		}
		return List.copyOf(out);
	}
}
