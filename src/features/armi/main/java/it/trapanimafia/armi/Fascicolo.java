package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the offices keep about somebody and their things (phase 29 [AR-17, AR-18, AR-31, AR-32]): what lies in their store, the judge's sheets on their way, what has been stolen, for how many nights each thing has been left about.
 * Pure.
 *
 * @param notti    for how many nights in a row, by number
 * @param guardato the last morning somebody has looked
 */
public record Fascicolo(List<Deposito> deposito, List<Decreto> decreti, List<Rubata> rubate, Map<Integer, Integer> notti, long guardato) {
	/** One that lies in the store: which, since when, why, whether it goes back to who had it once their papers are right. */
	public record Deposito(int matricola, String arma, long dal, String perche, boolean torna) {
		static final Codec<Deposito> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("matricola").forGetter(Deposito::matricola), Codec.STRING.fieldOf("arma").forGetter(Deposito::arma), Codec.LONG.fieldOf("dal").forGetter(Deposito::dal),
				Codec.STRING.optionalFieldOf("perche", "").forGetter(Deposito::perche), Codec.BOOL.optionalFieldOf("torna", true).forGetter(Deposito::torna)).apply(i, Deposito::new));
	}

	/** A sheet of the judge: for which offence of the record, on which morning it comes, how much. */
	public record Decreto(int reato, long giorno, long multa) {
		static final Codec<Decreto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("reato").forGetter(Decreto::reato), Codec.LONG.fieldOf("giorno").forGetter(Decreto::giorno), Codec.LONG.fieldOf("multa").forGetter(Decreto::multa)).apply(i, Decreto::new));
	}

	/** One that somebody has taken: which, when, on which day it is found again. */
	public record Rubata(int matricola, String arma, long giorno, long ritrovata) {
		static final Codec<Rubata> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("matricola").forGetter(Rubata::matricola), Codec.STRING.fieldOf("arma").forGetter(Rubata::arma), Codec.LONG.fieldOf("giorno").forGetter(Rubata::giorno),
				Codec.LONG.fieldOf("ritrovata").forGetter(Rubata::ritrovata)).apply(i, Rubata::new));
	}

	public static final Fascicolo VUOTO = new Fascicolo(List.of(), List.of(), List.of(), Map.of(), 0);
	public static final Codec<Fascicolo> CODEC = RecordCodecBuilder.create(i -> i.group(Deposito.CODEC.listOf().optionalFieldOf("deposito", List.of()).forGetter(Fascicolo::deposito), Decreto.CODEC.listOf().optionalFieldOf("decreti", List.of()).forGetter(Fascicolo::decreti),
			Rubata.CODEC.listOf().optionalFieldOf("rubate", List.of()).forGetter(Fascicolo::rubate), Codec.unboundedMap(Codec.STRING.xmap(Integer::parseInt, String::valueOf), Codec.INT).optionalFieldOf("notti", Map.of()).forGetter(Fascicolo::notti),
			Codec.LONG.optionalFieldOf("guardato", 0L).forGetter(Fascicolo::guardato)).apply(i, Fascicolo::new));
	/** What the store asks for when one takes a thing back, and after how many days what has been stolen turns up. */
	static final long CUSTODIA = 4_000;
	static final int RITROVATA = 5;

	public Fascicolo {
		deposito = List.copyOf(deposito);
		decreti = List.copyOf(decreti);
		rubate = List.copyOf(rubate);
		notti = Map.copyOf(notti);
	}

	private static <T> List<T> piu(List<T> all, T one) {
		List<T> out = new ArrayList<>(all);
		out.add(one);
		return out;
	}

	public Fascicolo deposita(int number, String what, long day, String why, boolean back) {
		return new Fascicolo(piu(deposito.stream().filter(d -> d.matricola != number).toList(), new Deposito(number, what, day, why, back)), decreti, rubate.stream().filter(r -> r.matricola != number).toList(), notti, guardato);
	}

	public Deposito in(int number) {
		return deposito.stream().filter(d -> d.matricola == number).findFirst().orElse(null);
	}

	public Fascicolo ritira(int number) {
		return new Fascicolo(deposito.stream().filter(d -> d.matricola != number).toList(), decreti, rubate, notti, guardato);
	}

	public Fascicolo decreto(int offence, long day, long cents) {
		return new Fascicolo(deposito, piu(decreti, new Decreto(offence, day, cents)), rubate, notti, guardato);
	}

	public Fascicolo senza(Decreto d) {
		return new Fascicolo(deposito, decreti.stream().filter(x -> x != d).toList(), rubate, notti, guardato);
	}

	/** Somebody has taken it: it turns up again within five to nine days. */
	public Fascicolo rubata(int number, String what, long day) {
		return new Fascicolo(deposito, decreti, piu(rubate, new Rubata(number, what, day, day + RITROVATA + Math.floorMod(number * 31L + day, 5L))), senzaNotti(number), guardato);
	}

	/** One that was never theirs: wherever it turns up it is taken, and it does not come back. */
	public Fascicolo cerca(int number, String what, long day) {
		return new Fascicolo(deposito, decreti, piu(rubate, new Rubata(number, what, day, Long.MAX_VALUE)), senzaNotti(number), guardato);
	}

	public boolean cercata(int number) {
		return rubate.stream().anyMatch(r -> r.matricola == number);
	}

	private Map<Integer, Integer> senzaNotti(int number) {
		Map<Integer, Integer> out = new HashMap<>(notti);
		out.remove(number);
		return out;
	}

	/** One night more, or none any longer. */
	public Fascicolo notte(int number, boolean out) {
		Map<Integer, Integer> all = senzaNotti(number);
		if (out) {
			all.put(number, notti.getOrDefault(number, 0) + 1);
		}
		return new Fascicolo(deposito, decreti, rubate, all, guardato);
	}

	public Fascicolo guardato(long day) {
		return new Fascicolo(deposito, decreti, rubate, notti, day);
	}
}
