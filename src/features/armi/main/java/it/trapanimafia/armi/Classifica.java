package it.trapanimafia.armi;

import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/** The races of a Sunday (phase 29 [AR-14, AR-15]): nine members with their own hand, a little better or worse by the day, and who plays among them. Points and esteem, never money. Pure. */
final class Classifica {
	/** Who shoots: ten at the paper, twenty-five at the clays. */
	enum Gara {
		CARTA(100), PIATTELLI(25);

		final int massimo;

		Gara(int most) {
			massimo = most;
		}
	}

	record Riga(String nome, int punti, boolean gioca) {
	}

	static final int SOCI = 9;

	private Classifica() {
	}

	/** What the k-th member does on a day. */
	static int socio(Gara g, long day, int k) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(day * 131 + k * 7919L + g.ordinal()));
		double hand = 0.93 - 0.047 * k, today = hand + (rng.nextDouble() - 0.5) * 0.16;
		return (int) Math.round(Math.clamp(today, 0.25, 0.99) * g.massimo);
	}

	/** All of them, the best first; who plays goes before a member with the same points. */
	static List<Riga> di(Gara g, long day, List<String> members, List<Riga> players) {
		List<Riga> all = new ArrayList<>(players);
		for (int k = 0; k < Math.min(SOCI, members.size()); k++) {
			all.add(new Riga(members.get(k), socio(g, day, k), false));
		}
		all.sort(Comparator.comparingInt((Riga r) -> -r.punti).thenComparing(r -> !r.gioca).thenComparing(Riga::nome));
		return all;
	}

	/** The place of somebody, from 1; 0 when they were not there. */
	static int posto(List<Riga> all, String name) {
		for (int k = 0; k < all.size(); k++) {
			if (all.get(k).gioca && all.get(k).nome.equals(name)) {
				return k + 1;
			}
		}
		return 0;
	}

	/** The class of who shoots at clays, by the best of twenty-five: first, second, third. */
	static int categoria(int best) {
		return best >= 21 ? 1 : best >= 15 ? 2 : 3;
	}
}
