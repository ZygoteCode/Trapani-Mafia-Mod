package it.trapanimafia.usi.sera;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The pact on the music (phase 22 [CO-13]): who lives over the pubs would like to sleep, who keeps them would like to work, and both are right. Each morning the night weighs on one side or on the
 * other; the vigili measure: a warning, a fine, three days shut. Whoever listens to both may put a pact on the table, and it holds for a year. The numbers are ours: no real limit in decibels is
 * used. Pure.
 *
 * @param casa   how fed up those who live there are, from 0 to 100; {@code locali} the same of those who keep the pubs
 * @param fino   until what hour there may be music, from the midnight before: 24, 25 or 26 (at the weekend; one the other days)
 * @param vetri  whether the town helps to pay for double glazing
 * @param firmato the day of the pact, -1 when there is none; {@code proposto} the last day one put something on the table
 * @param avvisi how many times each pub has gone over; {@code chiusi} until which day one is shut
 */
public record Rumore(int casa, int locali, int fino, boolean vetri, long firmato, long proposto, Map<String, Integer> avvisi, Map<String, Long> chiusi, long giorno) {
	public static final Codec<Rumore> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.fieldOf("casa").forGetter(Rumore::casa), Codec.INT.fieldOf("locali").forGetter(Rumore::locali),
			Codec.INT.fieldOf("fino").forGetter(Rumore::fino), Codec.BOOL.optionalFieldOf("vetri", false).forGetter(Rumore::vetri), Codec.LONG.optionalFieldOf("firmato", -1L).forGetter(Rumore::firmato),
			Codec.LONG.optionalFieldOf("proposto", -100L).forGetter(Rumore::proposto), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("avvisi", Map.of()).forGetter(Rumore::avvisi),
			Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("chiusi", Map.of()).forGetter(Rumore::chiusi), Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Rumore::giorno)).apply(i, Rumore::new));

	/** As a world begins: nobody has agreed on anything, and both sides have been grumbling for a while. */
	public static final Rumore NUOVO = new Rumore(58, 34, 25, false, -1, -100, Map.of(), Map.of(), -1);
	/** What the vigili ask for the second time, in cents; for how many days they shut the third; from when the sheets are on the balconies; how long a pact holds; how long between two proposals. */
	public static final long MULTA = 30_000;
	static final int GIORNI_CHIUSO = 3, LENZUOLA = 56, ACCORDO = 52, DURATA = CityCalendar.CYCLE, ATTESA = 3;

	/** What one may put on the table: until what hour, and whether with the glazing. */
	public enum Proposta {
		MEZZANOTTE(24, false, -14, 16), L_UNA(25, false, -2, -2), LE_DUE(26, false, 16, -16), L_UNA_E_VETRI(25, true, -16, -4);

		final int fino, casa, locali;
		final boolean vetri;

		Proposta(int until, boolean glazing, int home, int pubs) {
			fino = until;
			vetri = glazing;
			casa = home;
			locali = pubs;
		}

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** What the vigili have done in a night. */
	public enum Atto {
		AVVISO, MULTA, CHIUSO
	}

	/** A night gone by: how things are now, and which pub has been told what. */
	public record Notte(Rumore dopo, Map<String, Atto> atti) {
	}

	public boolean patto(long day) {
		return firmato >= 0 && day - firmato < DURATA;
	}

	public boolean chiuso(String pub, long day) {
		return chiusi.getOrDefault(pub, -1L) >= day;
	}

	/** Until what hour there may be music in the evening of a day. */
	public double fino(long day) {
		return fino == 26 && !Posti.finesettimana(day) ? 25 : fino;
	}

	/** How many sheets hang from the balconies. */
	public int lenzuola() {
		return casa < LENZUOLA ? 0 : 1 + (casa - LENZUOLA) / 12;
	}

	private static int entro(int n) {
		return Math.clamp(n, 0, 100);
	}

	/** The morning after: the night of the day before, with the pubs that had music. */
	public Notte passa(long day, List<Posti.Locale> all) {
		long night = day - 1;
		// a quiet night lets some of it go: the more there is the more goes
		int home = casa - 1 - Math.round(casa * 0.07f), pubs = locali - Math.round(locali * 0.07f);
		Map<String, Integer> warned = new HashMap<>(avvisi);
		Map<String, Long> shut = new HashMap<>(chiusi);
		shut.values().removeIf(until -> until < day);
		Map<String, Atto> acts = new HashMap<>();
		for (Posti.Locale l : all) {
			if (!Posti.suona(l, night) || chiuso(l.id(), night)) {
				continue;
			}
			double until = fino(night);
			home += Math.round((until <= 24 ? 2 : until <= 25 ? 5 : 9) * (vetri ? 0.5f : 1));
			pubs += until <= 24 ? 5 : until <= 25 ? 1 : -2;
			// who has the shorter time is more often tempted to go on; with a pact signed, less
			int chance = (until <= 24 ? 24 : until <= 25 ? 14 : 8) / (patto(day) ? 3 : 1);
			if (Math.floorMod(CityHash.mix(l.id().hashCode() * 31L ^ night * 0x9E3779B97F4A7C15L), 100L) < chance) {
				home += 6;
				int n = warned.merge(l.id(), 1, Integer::sum);
				Atto act = n == 1 ? Atto.AVVISO : n == 2 ? Atto.MULTA : Atto.CHIUSO;
				acts.put(l.id(), act);
				pubs += act == Atto.AVVISO ? 1 : act == Atto.MULTA ? 4 : 8;
				if (act == Atto.CHIUSO) {
					warned.remove(l.id());
					shut.put(l.id(), day + GIORNI_CHIUSO - 1);
				}
			}
		}
		return new Notte(new Rumore(entro(home), entro(pubs), fino, vetri, firmato, proposto, Map.copyOf(warned), Map.copyOf(shut), day), Map.copyOf(acts));
	}

	/** Somebody has listened to one side: they are less angry already. */
	public Rumore ascoltato(boolean home) {
		return new Rumore(entro(casa - (home ? 9 : 0)), entro(locali - (home ? 0 : 9)), fino, vetri, firmato, proposto, avvisi, chiusi, giorno);
	}

	public boolean puoProporre(long day) {
		return !patto(day) && day - proposto >= ATTESA;
	}

	public boolean accettaCasa(Proposta p) {
		return casa + p.casa <= ACCORDO;
	}

	public boolean accettanoLocali(Proposta p) {
		return locali + p.locali <= ACCORDO;
	}

	/** Something on the table: when both sides can live with it, it is signed. */
	public Rumore propone(Proposta p, long day) {
		boolean yes = accettaCasa(p) && accettanoLocali(p);
		return yes ? new Rumore(entro(casa - 22), entro(locali - 18), p.fino, p.vetri || vetri, day, day, avvisi, chiusi, giorno) : new Rumore(entro(casa + 2), entro(locali + 2), fino, vetri, firmato, day, avvisi, chiusi, giorno);
	}
}
