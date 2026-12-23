package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The night of the count (phase 24 [PE-19]): from ten in the evening the polling stations come in one by one, and what the board says gets nearer to how it has gone; the last one at midnight. The result is
 * that of the province (Elezioni), only told a little at a time. Pure.
 *
 * @param sezioni how many stations there are, {@code arrivate} how many have come in; {@code quote} the shares so far, in thousandths, by candidate
 */
public record Spoglio(int sezioni, int arrivate, int[] quote, int affluenza, boolean ballottaggio) {
	public static final double DALLE = 22, ALLE = 23.9;
	private static final int PER_SEZIONE = 1_500;

	/** How it stands at an hour of the day of the vote; null before the polls close, or when there is no vote. */
	public static Spoglio di(StatoProvincia.Paese p, Comuni.Profilo c, long day, double hour) {
		boolean second = p.attesa == day;
		if (hour < DALLE || !second && Elezioni.prossima(c, day) != day) {
			return null;
		}
		Elezioni.Turno t = StatoProvincia.esito(c, p, day);
		int all = Math.max(4, Math.min(48, c.abitanti() / PER_SEZIONE)), in = Math.clamp((int) Math.floor((hour - DALLE) / (ALLE - DALLE) * all) + 1, 1, all);
		double left = 1 - in / (double) all;
		double[] w = new double[t.quote().length];
		double sum = 0;
		for (int i = 0; i < w.length; i++) {
			double noise = (Math.floorMod(CityHash.mix(day * 131 + c.istat().hashCode() * 17L + i * 7L + in / 3), 1_000L) / 1_000.0 - 0.5) * 0.55 * left;
			w[i] = t.quote()[i] * Math.max(0.1, 1 + noise);
			sum += w[i];
		}
		int[] out = new int[w.length];
		for (int i = 0; i < w.length; i++) {
			out[i] = in == all ? t.quote()[i] : (int) Math.round(w[i] / sum * 1_000);
		}
		return new Spoglio(all, in, out, t.affluenza(), second);
	}

	public boolean finito() {
		return arrivate == sezioni;
	}

	/** The candidates from the first to the last, as they stand. */
	List<Integer> ordine() {
		List<Integer> out = new ArrayList<>();
		for (int i = 0; i < quote.length; i++) {
			if (quote[i] > 0) {
				out.add(i);
			}
		}
		out.sort(Comparator.comparingInt(i -> -quote[i]));
		return out;
	}

	public Pagina pagina(Comuni.Profilo c, StatoProvincia.Paese p) {
		String k = "trapani_mafia.spoglio.";
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(Component.translatable(k + "titolo", c.nome()));
		w.dato(Component.translatable(k + "sezioni"), Component.literal(arrivate + " / " + sezioni));
		w.dato(Component.translatable(k + "affluenza"), Component.literal(affluenza + "%"));
		List<Elezioni.Candidato> run = Elezioni.candidati(c, p);
		for (int i : ordine()) {
			Amministrazione.Lista list = Elezioni.lista(c, p, run.get(i));
			w.dato(Component.literal(run.get(i).persona().intero()), Component.literal(String.format(java.util.Locale.ITALY, "%.1f%%", quote[i] / 10.0)));
			w.piccolo(Component.literal("«" + list.nome() + "»"));
		}
		w.riga();
		int first = ordine().getFirst();
		if (!finito()) {
			w.avviso(Component.translatable(k + "si_conta"));
		} else if (ballottaggio || quote[first] >= Elezioni.SOGLIA) {
			w.buono(Component.translatable(k + (run.get(first).persona().donna() ? "eletta" : "eletto"), run.get(first).persona().intero()));
		} else {
			w.avviso(Component.translatable(k + "ballottaggio", run.get(first).persona().intero(), run.get(ordine().get(1)).persona().intero()));
		}
		return w.pagina("spoglio");
	}
}
