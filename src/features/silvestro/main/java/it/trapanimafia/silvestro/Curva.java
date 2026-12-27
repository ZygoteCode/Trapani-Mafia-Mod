package it.trapanimafia.silvestro;

import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Ordinanza.Regola;

import java.util.List;
import java.util.SplittableRandom;

/**
 * How much goes off in a town, moment by moment (phase 31 [CB-18, CB-19]): the first ones at half past eleven, all of them together at midnight, and then fewer and fewer until half past one. Less in the middle of the old towns than at their
 * edges; and where there is an ordinance it is mostly light, though never only light. Pure.
 */
public final class Curva {
	/** One in so many of those who let something off does what the ordinance forbids. */
	static final double CHI_NON_RISPETTA = 0.22;

	private Curva() {
	}

	/** What part of the town is at it, {@code h} hours from midnight: from 0 to 1, the most in the first minutes of the year. */
	public static double parte(double h) {
		if (Double.isNaN(h) || h < -0.6 || h > 2.2) {
			return 0;
		}
		if (h < 0) {
			return 0.02 + 0.10 * Math.pow((h + 0.6) / 0.6, 3);
		}
		return h < 0.25 ? 0.8 + 0.8 * h : Math.exp(-(h - 0.25) * 2.4);
	}

	/** How much of it there is by where one is: {@code far} from the middle of the town, {@code houses} how many buildings there are within a hundred and twenty blocks. */
	public static double zona(double far, int houses) {
		double people = Math.min(1, houses / 60.0);
		return people * (far < 350 ? 0.7 : far < 1_600 ? 1.15 : 0.8);
	}

	/** How many go off in a second within earshot. */
	public static double alSecondo(double h, double zone, Regola rule, boolean quiet) {
		return 5.5 * parte(h) * zone * (quiet ? 0.35 : rule == Regola.NESSUNA ? 1 : 0.7);
	}

	/** How loud the rest of the town is, from far away, for who listens: from 0 to 1. */
	public static double fondo(double h, boolean quiet) {
		return quiet ? 0 : Math.sqrt(parte(h));
	}

	/** What somebody lets off: nearly always what they may, where there is a rule; at the edges of a town larger things than in a lane. */
	static Prodotto cosa(SplittableRandom r, Regola rule, boolean quiet, boolean lane) {
		boolean breaks = rule == Regola.NESSUNA ? r.nextDouble() < 0.72 : !quiet && r.nextDouble() < CHI_NON_RISPETTA;
		List<Prodotto> all = Catalogo.tutti().stream().filter(p -> p.inVendita() && p.vietato() == breaks && !p.mano() && p.famiglia() != Famiglia.GRILLI && p.famiglia() != Famiglia.PALLINE && p.categoria() != Catalogo.Categoria.P1
				&& !(lane && p.famiglia() == Famiglia.BATTERIA)).toList();
		double sum = all.stream().mapToDouble(Curva::peso).sum(), roll = r.nextDouble() * sum;
		for (Prodotto p : all) {
			roll -= peso(p);
			if (roll <= 0) {
				return p;
			}
		}
		return all.getLast();
	}

	/** How often one sees each: what is dear is rare, what goes up is seen from afar. */
	private static double peso(Prodotto p) {
		return (p.alto() > 8 ? 2.4 : 1) / Math.sqrt(p.prezzo());
	}

	/** So many of something that happens so often on average. */
	static int quanti(double mean, SplittableRandom r) {
		double limit = Math.exp(-Math.min(20, mean)), p = 1;
		int n = -1;
		do {
			n++;
			p *= r.nextDouble();
		} while (p > limit && n < 40);
		return n;
	}
}
