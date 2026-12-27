package it.trapanimafia.quotidiano.motori;

import it.trapanimafia.vehicles.Danni;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.UUID;

/**
 * What is wrong with a vehicle, piece by piece (phase 32 [AD-20]): the points it has lost are shared out among some of its parts, always the same ones while it stays as it is; each has its price and its time, and all together they cost what the
 * garage has always asked. Pure.
 */
public final class Guasti {
	/** The parts that wear out, with how much of the work each is. */
	public enum Pezzo {
		FRENI(3), GOMME(3), BATTERIA(2), MARMITTA(2), CINGHIA(3), FARI(1), FRIZIONE(4), PARAURTI(2);

		final int peso;

		Pezzo(int weight) {
			peso = weight;
		}

		public String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** One thing to put right: how many points it gives back, what it costs in cents, how many minutes of the town it takes. */
	public record Voce(Pezzo pezzo, int punti, long costo, int minuti) {
	}

	/** Under this a vehicle is weak: what brings it over is what cannot wait. */
	static final int INDISPENSABILE = 65;
	/** More for who is in a hurry; less for each tool handed over at the right moment. */
	public static final double FRETTA = 0.20, AIUTO = 0.07;

	private Guasti() {
	}

	/** What there is to do: nothing for a vehicle that is as new. */
	public static List<Voce> diagnosi(UUID id, int state) {
		int lost = 100 - Math.clamp(state, 0, 100);
		if (lost == 0) {
			return List.of();
		}
		SplittableRandom r = new SplittableRandom(id.getLeastSignificantBits() ^ id.getMostSignificantBits() * 31 + state);
		List<Pezzo> left = new ArrayList<>(List.of(Pezzo.values())), take = new ArrayList<>();
		int many = Math.min(Math.min(5, lost), 1 + lost / 20), sum = 0;
		for (int k = 0; k < many; k++) {
			Pezzo p = left.remove(r.nextInt(left.size()));
			take.add(p);
			sum += p.peso;
		}
		take.sort(null);
		List<Voce> out = new ArrayList<>();
		int given = 0;
		for (int k = 0; k < take.size(); k++) {
			int rest = lost - given, mine = k == take.size() - 1 ? rest : Math.clamp(Math.round(lost * take.get(k).peso / (float) sum), 1, rest - (take.size() - 1 - k));
			given += mine;
			out.add(new Voce(take.get(k), mine, mine * Danni.POINT, 10 + mine * 2));
		}
		return out;
	}

	/** Only what cannot wait: the fewest things, the first ones first, that make it sound enough. */
	public static List<Voce> urgenti(List<Voce> all, int state) {
		List<Voce> out = new ArrayList<>();
		int now = state;
		for (Voce v : all.stream().sorted((a, b) -> b.punti - a.punti).toList()) {
			if (now >= INDISPENSABILE) {
				break;
			}
			out.add(v);
			now += v.punti;
		}
		return out;
	}

	public static long costo(List<Voce> what) {
		return what.stream().mapToLong(Voce::costo).sum();
	}

	public static int punti(List<Voce> what) {
		return what.stream().mapToInt(Voce::punti).sum();
	}

	/** Two hands work on two things at once: the longest, and half of the rest. */
	public static int minuti(List<Voce> what) {
		int most = what.stream().mapToInt(Voce::minuti).max().orElse(0), sum = what.stream().mapToInt(Voce::minuti).sum();
		return most + (sum - most) / 2;
	}
}
