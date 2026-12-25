package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.vendita.Domanda.Genere;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * How much of what a town buys comes from who plays (phase 25 [IT-53]): what one sells there, kind by kind, against what the shops of the town sell. Who sells a lot and cheap makes the shops come down with
 * their prices, and hears about it; who takes nearly everything is asked by the Comune to leave room for the others. A day at a time; what was sold fades in a week. Saved as its fields; cents. Pure.
 */
public final class MercatoLocale {
	/** What is sold of a kind in a town: by whom, in the last days; at how many hundredths of the usual price; for how many days it has been too much; the day until when the Comune asks for room; the last day somebody complained. */
	public static final class Quota {
		public Map<String, Double> chi = new TreeMap<>();
		public double prezzo = 100;
		public int sopra;
		public long invito = -1, protesta = -100;

		double tutto() {
			return chi.values().stream().mapToDouble(Double::doubleValue).sum();
		}
	}

	/** Something that has happened: protesta or invito, in a town, about a kind of goods, because of somebody. */
	public record Fatto(String che, String comune, Genere genere, String chi) {
	}

	/** By town and kind, as "salemi/verdura". */
	public Map<String, Quota> quote = new TreeMap<>();
	public long giorno = -1;

	private static String nome(String town, Genere g) {
		return town + "/" + g.id();
	}

	/** What the shops of a town sell of a kind in a week, in cents. */
	public static double giro(String town, Genere g) {
		Comuni.Profilo c = Comuni.of(town);
		return Tabella.numero("mercato_locale.giro") * Math.pow(c == null ? 5_000 : c.abitanti(), 0.75) * Tabella.numero("mercato_locale.pesi." + g.id());
	}

	/** Somebody has sold there for so much, at so many hundredths of the usual price. */
	public void vende(String town, String who, Genere g, long cents, int pct) {
		if (cents <= 0) {
			return;
		}
		Quota q = quote.computeIfAbsent(nome(town, g), k -> new Quota());
		double before = q.tutto();
		q.prezzo = (q.prezzo * before + pct * (double) cents) / (before + cents);
		q.chi.merge(who, (double) cents, Double::sum);
	}

	/** The days go by: what was sold is forgotten, who takes too much is told. */
	public List<Fatto> fino(long day) {
		List<Fatto> out = new ArrayList<>();
		for (long d = giorno < 0 ? day : Math.max(giorno + 1, day - 60); d <= day; d++) {
			for (Map.Entry<String, Quota> e : quote.entrySet()) {
				Quota q = e.getValue();
				String town = e.getKey().substring(0, e.getKey().indexOf('/'));
				Genere g = Genere.del(e.getKey().substring(town.length() + 1));
				q.chi.replaceAll((k, x) -> x * 6 / 7);
				q.chi.values().removeIf(x -> x < 100);
				double share = quota(town, g) * 100;
				String who = q.chi.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("");
				q.sopra = share >= Tabella.numero("mercato_locale.soglia") ? q.sopra + 1 : 0;
				if (share >= Tabella.numero("mercato_locale.protesta") && q.prezzo < 90 && d - q.protesta >= 28) {
					q.protesta = d;
					out.add(new Fatto("protesta", town, g, who));
				}
				if (q.sopra >= Tabella.intero("mercato_locale.giorni") && d >= q.invito) {
					q.invito = d + Tabella.intero("mercato_locale.invito");
					q.sopra = 0;
					out.add(new Fatto("invito", town, g, who));
				}
			}
			long now = d;
			quote.values().removeIf(q -> q.chi.isEmpty() && now >= q.invito);
		}
		giorno = Math.max(giorno, day);
		return out;
	}

	/** How much of a kind of goods is sold there by who plays, from 0 to 1. */
	public double quota(String town, Genere g) {
		Quota q = quote.get(nome(town, g));
		double mine = q == null ? 0 : q.tutto();
		return mine / (mine + giro(town, g));
	}

	/** The same of somebody alone. */
	public double quota(String town, Genere g, String who) {
		Quota q = quote.get(nome(town, g));
		return q == null ? 0 : q.chi.getOrDefault(who, 0.0) / (q.tutto() + giro(town, g));
	}

	/** What the shops of the town ask for that kind, one being the usual: they follow who sells a lot, more down than up. */
	public double negozi(String town, Genere g) {
		Quota q = quote.get(nome(town, g));
		if (q == null) {
			return 1;
		}
		return Math.clamp(1 - Tabella.numero("mercato_locale.reazione") * quota(town, g) * (100 - q.prezzo) / 40, 0.8, 1.06);
	}

	/** What people think the thing is worth when they have it at home already, one being the usual. */
	public double riferimento(String town, Genere g) {
		return 1 - 0.3 * quota(town, g);
	}

	/** Whether the Comune has asked to leave room for the others in a town, for any kind of goods, and until when; -1 when it has not. */
	public long invito(String town, long day) {
		return quote.entrySet().stream().filter(e -> e.getKey().startsWith(town + "/") && e.getValue().invito > day).mapToLong(e -> e.getValue().invito).max().orElse(-1);
	}
}
