package it.trapanimafia.sanita;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The health of a player (phase 27 [OS-1, OS-10]), kept with them: what they have and since when, what the chemist must give them, what has been written of them by the hospitals. Hours are those of the world, a thousand ticks each. Pure.
 *
 * @param condizione the name of what one has, empty for nothing; {@code da} since which hour
 * @param curato     whether what the chemist gives has been taken, or somebody has looked after it
 * @param affidato   the hospital that has one in its hands now, empty for none: whoever leaves the game meanwhile wakes up there
 * @param vuote      how many calls for nothing on the day {@code giornoVuote}
 * @param ricetta    the kind of box to be asked for at the chemist's, empty for none; {@code giornoRicetta} when it was written
 * @param scelte     what one would rather not see: {@link Tutela}
 */
public record Salute(String condizione, double da, boolean curato, String affidato, int vuote, long giornoVuote, String ricetta, long giornoRicetta, List<Episodio> episodi, Set<String> scelte) {
	/** One time one has been to a hospital: when, where, for what, with which number, how it ended, what one paid, in cents. */
	public record Episodio(long giorno, double ora, String presidio, String condizione, int codice, String esito, List<String> esami, long ticket) {
		public static final Codec<Episodio> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("giorno").forGetter(Episodio::giorno), Codec.DOUBLE.fieldOf("ora").forGetter(Episodio::ora), Codec.STRING.fieldOf("presidio").forGetter(Episodio::presidio),
				Codec.STRING.fieldOf("condizione").forGetter(Episodio::condizione), Codec.INT.fieldOf("codice").forGetter(Episodio::codice), Codec.STRING.fieldOf("esito").forGetter(Episodio::esito),
				Codec.STRING.listOf().optionalFieldOf("esami", List.of()).forGetter(Episodio::esami), Codec.LONG.optionalFieldOf("ticket", 0L).forGetter(Episodio::ticket)).apply(i, Episodio::new));
	}

	/** How many times are kept. */
	static final int RICORDATI = 40;
	public static final Salute SANA = new Salute("", 0, false, "", 0, Long.MIN_VALUE / 4, "", 0, List.of(), Set.of());

	public static final Codec<Salute> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("condizione", "").forGetter(Salute::condizione), Codec.DOUBLE.optionalFieldOf("da", 0.0).forGetter(Salute::da),
			Codec.BOOL.optionalFieldOf("curato", false).forGetter(Salute::curato), Codec.STRING.optionalFieldOf("affidato", "").forGetter(Salute::affidato), Codec.INT.optionalFieldOf("vuote", 0).forGetter(Salute::vuote),
			Codec.LONG.optionalFieldOf("giorno_vuote", Long.MIN_VALUE / 4).forGetter(Salute::giornoVuote), Codec.STRING.optionalFieldOf("ricetta", "").forGetter(Salute::ricetta), Codec.LONG.optionalFieldOf("giorno_ricetta", 0L).forGetter(Salute::giornoRicetta),
			Episodio.CODEC.listOf().optionalFieldOf("episodi", List.of()).forGetter(Salute::episodi), Codec.STRING.listOf().<Set<String>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("scelte", Set.of()).forGetter(Salute::scelte)).apply(i, Salute::new));

	/** What one has, or null. */
	public Condizione cosa() {
		return Condizione.di(condizione);
	}

	/** Something happens: what one had stays when it is graver. */
	public Salute ammala(String id, double ora) {
		if (id == null || id.isEmpty() || !condizione.isEmpty() && ModelloSalute.peggiore(condizione, id).equals(condizione) && !curato) {
			return this;
		}
		return new Salute(id, ora, false, affidato, vuote, giornoVuote, ricetta, giornoRicetta, episodi, scelte);
	}

	/** What the hours do. */
	public Salute passa(double ora) {
		String now = ModelloSalute.aOra(condizione, da, ora, curato);
		return now.equals(condizione) ? this : new Salute(now, ora, false, affidato, vuote, giornoVuote, ricetta, giornoRicetta, episodi, scelte);
	}

	/** It has been looked after: it goes on by itself from here. */
	public Salute curata(double ora) {
		return condizione.isEmpty() ? this : new Salute(condizione, ora, true, affidato, vuote, giornoVuote, ricetta, giornoRicetta, episodi, scelte);
	}

	public Salute guarita() {
		return new Salute("", 0, false, affidato, vuote, giornoVuote, ricetta, giornoRicetta, episodi, scelte);
	}

	public Salute affidata(String presidio) {
		return new Salute(condizione, da, curato, presidio, vuote, giornoVuote, ricetta, giornoRicetta, episodi, scelte);
	}

	/** One more call for nothing. */
	public Salute vuota(long giorno) {
		return new Salute(condizione, da, curato, affidato, giorno == giornoVuote ? vuote + 1 : 1, giorno, ricetta, giornoRicetta, episodi, scelte);
	}

	public int vuote(long giorno) {
		return giorno == giornoVuote ? vuote : 0;
	}

	public Salute prescritta(String kind, long giorno) {
		return new Salute(condizione, da, curato, affidato, vuote, giornoVuote, kind, giorno, episodi, scelte);
	}

	/** One more time, the last first; the oldest are forgotten. */
	public Salute ricorda(Episodio e) {
		List<Episodio> all = new ArrayList<>(episodi);
		all.addFirst(e);
		return new Salute(condizione, da, curato, affidato, vuote, giornoVuote, ricetta, giornoRicetta, List.copyOf(all.subList(0, Math.min(all.size(), RICORDATI))), scelte);
	}

	/** Whether one would rather not see something. */
	public boolean vuole(Tutela t) {
		return scelte.contains(t.id());
	}

	public Salute sceglie(Tutela t, boolean on) {
		Set<String> next = new HashSet<>(scelte);
		if (on) {
			next.add(t.id());
		} else {
			next.remove(t.id());
		}
		return new Salute(condizione, da, curato, affidato, vuote, giornoVuote, ricetta, giornoRicetta, episodi, Set.copyOf(next));
	}
}
