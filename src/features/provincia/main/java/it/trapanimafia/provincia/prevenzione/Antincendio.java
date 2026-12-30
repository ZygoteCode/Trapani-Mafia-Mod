package it.trapanimafia.provincia.prevenzione;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.world.gen.CityHash;

import java.util.ArrayList;
import java.util.List;

/**
 * How a player's shop is against fire (phase 26 [VF-10, VF-36, VF-46, VF-47]): the extinguishers and when they were last looked over, the signs, the paper of the prevention office, the insurance; the inspector who comes now and then, the
 * basket that catches fire once in a blue moon, the report one asks for and the money that comes back. It lives a day at a time. Pure.
 *
 * @param estintori  the day they were bought or last looked over, -1 for none
 * @param pratica    the day the paper was handed in, -1 for never; {@code certificato} whether it has been accepted
 * @param visita     the last visit; {@code diffida} since when one has been told to put things right, -1 for no
 * @param danno      what a fire has cost, in cents, still to be asked back; {@code quando} the day; {@code rapporto} the day the report was asked for, -1 for no
 * @param ultimo     the last day lived
 */
public record Antincendio(long estintori, boolean cartelli, long pratica, boolean certificato, boolean polizza, long visita, long diffida, long danno, long quando, long rapporto, long ultimo) {
	public static final Antincendio NUOVO = new Antincendio(-1, false, -1, false, false, -99, -1, 0, -99, -1, -1);
	public static final Codec<Antincendio> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("estintori", -1L).forGetter(Antincendio::estintori), Codec.BOOL.optionalFieldOf("cartelli", false).forGetter(Antincendio::cartelli),
			Codec.LONG.optionalFieldOf("pratica", -1L).forGetter(Antincendio::pratica), Codec.BOOL.optionalFieldOf("certificato", false).forGetter(Antincendio::certificato), Codec.BOOL.optionalFieldOf("polizza", false).forGetter(Antincendio::polizza),
			Codec.LONG.optionalFieldOf("visita", -99L).forGetter(Antincendio::visita), Codec.LONG.optionalFieldOf("diffida", -1L).forGetter(Antincendio::diffida), Codec.LONG.optionalFieldOf("danno", 0L).forGetter(Antincendio::danno),
			Codec.LONG.optionalFieldOf("quando", -99L).forGetter(Antincendio::quando), Codec.LONG.optionalFieldOf("rapporto", -1L).forGetter(Antincendio::rapporto), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Antincendio::ultimo)).apply(i, Antincendio::new));

	/** After how many days the extinguishers are to be looked over (six months are half a cycle); how long the office takes; how long one has to put things right; between a visit and the next, a fire and the next; to ask for the report. */
	static final int SEMESTRE = 14, ISTRUTTORIA = 3, RIMEDIO = 7, TRA_VISITE = 10, TRA_FUOCHI = 20, PER_CHIEDERE = 10;
	/** Out of a thousand, how likely a visit and a fire are on a day; how much of the damage the insurance gives back, in hundredths. */
	private static final int VISITA = 60, FUOCO = 11, RIMBORSO = 90;

	/** What a day has brought: the state after it, what has happened by its name, what is to be paid and what comes in. */
	public record Giorno(Antincendio dopo, List<String> fatti, long paga, long riceve) {
	}

	private static long tiro(String key, long day, int salt) {
		return Math.floorMod(CityHash.mix(key.hashCode() * 0x9E3779B9L + salt * 7_919L ^ day * 0x5DEECE66DL), 1000L);
	}

	public boolean scaduti(long day) {
		return estintori >= 0 && day - estintori > SEMESTRE;
	}

	/** Whether there is an extinguisher that works. */
	public boolean pronti(long day) {
		return estintori >= 0 && !scaduti(day);
	}

	/** What is not in order, by its name. */
	public List<String> manca(long day) {
		List<String> out = new ArrayList<>();
		if (estintori < 0) {
			out.add("estintori");
		} else if (scaduti(day)) {
			out.add("revisione");
		}
		if (!cartelli) {
			out.add("cartelli");
		}
		if (!certificato) {
			out.add(pratica >= 0 ? "in_esame" : "pratica");
		}
		return out;
	}

	/** In order: what is still at the office does not count against one. */
	public boolean inRegola(long day) {
		return manca(day).stream().allMatch(m -> m.equals("in_esame"));
	}

	/** A day more. */
	public Giorno avanza(String key, long day) {
		List<String> what = new ArrayList<>();
		long pay = polizza ? Divieto.numero("premio_al_giorno") : 0, get = 0, paper = pratica, visit = visita, told = diffida, damage = danno, report = rapporto;
		boolean good = certificato;
		if (paper >= 0 && !good && day - paper >= ISTRUTTORIA) {
			good = estintori >= 0 && cartelli;
			paper = good ? paper : -1;
			what.add(good ? "pratica_ok" : "pratica_no");
		}
		boolean order = new Antincendio(estintori, cartelli, paper, good, polizza, visit, told, damage, quando, report, day).inRegola(day);
		if (told >= 0 && day - told >= RIMEDIO) {
			if (order) {
				what.add("diffida_chiusa");
				told = -1;
			} else {
				what.add("multa");
				pay += Divieto.numero("multa_bottega");
				told = day;
			}
		} else if (told < 0 && day - visit >= TRA_VISITE && tiro(key, day, 1) < VISITA) {
			visit = day;
			what.add(order ? "visita_bene" : "visita_diffida");
			told = order ? -1 : day;
		}
		if (damage > 0 && report >= 0 && day > report) {
			get = polizza ? damage * RIMBORSO / 100 : 0;
			what.add(polizza ? "risarcito" : "rapporto_solo");
			damage = 0;
			report = -1;
		} else if (damage > 0 && report < 0 && day - quando > PER_CHIEDERE) {
			what.add("danno_perso");
			damage = 0;
		}
		return new Giorno(new Antincendio(estintori, cartelli, paper, good, polizza, visit, told, damage, quando, report, day), List.copyOf(what), pay, get);
	}

	/** Whether the basket by the door catches fire on a day, and at what hour. */
	public boolean brucia(String key, long day) {
		return day - quando > TRA_FUOCHI && tiro(key, day, 2) < FUOCO;
	}

	static double ora(String key, long day) {
		return 10 + tiro(key, day, 3) / 1000.0 * 7.5;
	}

	/** What a fire costs, in cents: with an extinguisher at hand the basket and a coat of paint. */
	static long costo(String key, long day, boolean out) {
		return out ? 2_500 + tiro(key, day, 4) * 2 : 58_000 + tiro(key, day, 4) * 80;
	}

	Antincendio bruciato(long day, long cents) {
		return new Antincendio(estintori, cartelli, pratica, certificato, polizza, visita, diffida, cents, day, -1, ultimo);
	}

	// ------------------------------------------------------------------ what the owner does

	Antincendio compra(long day) {
		return new Antincendio(day, cartelli, pratica, certificato, polizza, visita, diffida, danno, quando, rapporto, ultimo);
	}

	Antincendio appende() {
		return new Antincendio(estintori, true, pratica, certificato, polizza, visita, diffida, danno, quando, rapporto, ultimo);
	}

	Antincendio presenta(long day) {
		return new Antincendio(estintori, cartelli, day, false, polizza, visita, diffida, danno, quando, rapporto, ultimo);
	}

	/** A policy of today does not cover the fire of yesterday. */
	Antincendio assicura(boolean on) {
		return new Antincendio(estintori, cartelli, pratica, certificato, on, visita, diffida, on && !polizza ? 0 : danno, quando, on && !polizza ? -1 : rapporto, ultimo);
	}

	Antincendio chiede(long day) {
		return new Antincendio(estintori, cartelli, pratica, certificato, polizza, visita, diffida, danno, quando, day, ultimo);
	}

	Antincendio dal(long day) {
		return new Antincendio(estintori, cartelli, pratica, certificato, polizza, visita, diffida, danno, quando, rapporto, day);
	}
}
