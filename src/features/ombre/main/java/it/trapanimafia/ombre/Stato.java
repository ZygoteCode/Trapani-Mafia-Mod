package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.ombre.Catalogo.Famiglia;
import it.trapanimafia.ombre.Catalogo.Sostanza;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * How somebody is (phase 30 [DD-3, DD-22]). Nothing in it is chemistry: how used to it one is, how much one misses it, how much strength is left, how long one has been well, what one has learnt on the way out. It has no dead end: with nothing
 * but time everything goes back to where it was, sooner with somebody's help. Whoever falls again loses the count of the days, not what they have learnt. Pure.
 *
 * @param abitudine how used to each family one is, out of a hundred
 * @param bisogno   how much one misses it now, out of a hundred
 * @param forze     what is left of one's strength, {@code volonta} how firm one is: it grows with every no
 * @param recupero  what one has learnt on the way out: a fall takes a tenth of it, no more
 * @param quando    the days of the last {@link #RICORDA} on which it has happened, one for each time
 * @param cosa      the last thing, {@code da} since which tick of the town; empty when it was long ago
 * @param giorno    the last day that has been counted, {@code ora} the last tick
 * @param pulito    the first day of being well again, or -1 when it has never happened
 */
record Stato(Map<Famiglia, Integer> abitudine, double bisogno, int forze, int volonta, int recupero, List<Long> quando, String cosa, long da, long giorno, long ora, long pulito, int volte) {
	/** From here on one trembles; over this one is used to it, and misses it. */
	static final int ASTINENZA = 70, ABITUATO = 30;
	/** How many days are remembered; how much firmer a no makes one. */
	static final int RICORDA = 28, NO = 2;
	/** An hour of the town in ticks; how much one misses it more, and less, in one; how much of what is missed one gets used to each time. */
	private static final double ORA = 1_000, MANCA = 6, PASSA = 5, CRESCE = 0.42;
	static final Stato MAI = new Stato(Map.of(), 0, 100, 0, 0, List.of(), "", 0, Long.MIN_VALUE, 0, -1, 0);
	private static final Codec<Map<Famiglia, Integer>> ABITUDINE = Codec.unboundedMap(Codec.STRING.xmap(Famiglia::di, Famiglia::id), Codec.INT);
	static final Codec<Stato> CODEC = RecordCodecBuilder.create(i -> i.group(ABITUDINE.optionalFieldOf("abitudine", Map.of()).forGetter(Stato::abitudine), Codec.DOUBLE.optionalFieldOf("bisogno", 0.0).forGetter(Stato::bisogno),
			Codec.INT.optionalFieldOf("forze", 100).forGetter(Stato::forze), Codec.INT.optionalFieldOf("volonta", 0).forGetter(Stato::volonta), Codec.INT.optionalFieldOf("recupero", 0).forGetter(Stato::recupero),
			Codec.LONG.listOf().optionalFieldOf("quando", List.of()).forGetter(Stato::quando), Codec.STRING.optionalFieldOf("cosa", "").forGetter(Stato::cosa), Codec.LONG.optionalFieldOf("da", 0L).forGetter(Stato::da),
			Codec.LONG.optionalFieldOf("giorno", Long.MIN_VALUE).forGetter(Stato::giorno), Codec.LONG.optionalFieldOf("ora", 0L).forGetter(Stato::ora), Codec.LONG.optionalFieldOf("pulito", -1L).forGetter(Stato::pulito),
			Codec.INT.optionalFieldOf("volte", 0).forGetter(Stato::volte)).apply(i, Stato::new));

	enum Fase {
		NIENTE, EFFETTO, CROLLO, ASTINENZA;

		/** Whether one had better not drive, work or decide anything. */
		boolean storto() {
			return this != NIENTE;
		}
	}

	boolean mai() {
		return volte == 0;
	}

	int massima() {
		return abitudine.values().stream().mapToInt(v -> v).max().orElse(0);
	}

	Sostanza sostanza() {
		return cosa.isEmpty() ? null : Catalogo.di(cosa);
	}

	/** How one is at a tick of the town. */
	Fase fase(long now) {
		Sostanza s = sostanza();
		long gone = now - da;
		if (s != null && gone >= 0 && gone < Effetto.lungo(s)) {
			return gone < s.dura() ? Fase.EFFETTO : Fase.CROLLO;
		}
		return bisogno >= ASTINENZA ? Fase.ASTINENZA : Fase.NIENTE;
	}

	/** How many times in the last so many days. */
	int volteIn(long day, int days) {
		return (int) quando.stream().filter(d -> d > day - days).count();
	}

	/** How many days one has been well; 0 on the day it has happened, -1 when it never has. */
	long giorniPuliti(long day) {
		return pulito < 0 ? -1 : Math.max(0, day - pulito);
	}

	/** It has happened. Who is firm gets used to it less; who was on the way out keeps nine parts out of ten of what they had learnt. */
	Stato usa(Sostanza s, long now, long day) {
		Map<Famiglia, Integer> habit = new EnumMap<>(Famiglia.class);
		habit.putAll(abitudine);
		habit.merge(s.famiglia(), (int) Math.round(s.bisogno() * CRESCE * Math.max(0.4, 1 - volonta / 100.0)), (a, b) -> Math.min(100, a + b));
		List<Long> days = new ArrayList<>(quando.stream().filter(d -> d > day - RICORDA).toList());
		days.add(day);
		return new Stato(Map.copyOf(habit), 0, Math.max(0, forze - 14), volonta, recupero * 9 / 10, List.copyOf(days), s.id(), now, day, now, day + 1, volte + 1);
	}

	/** Whether one has fallen again yesterday, after some days of being well and having learnt something: the morning after there is a page about it. */
	boolean ricaduto(long day) {
		if (volte < 2 || recupero < 3 || quando.isEmpty() || quando.getLast() != day - 1) {
			return false;
		}
		return quando.stream().filter(d -> d < day - 1).max(Long::compare).map(d -> day - 1 - d > 3).orElse(true);
	}

	/** One has said no. */
	Stato rifiuta() {
		return new Stato(abitudine, bisogno, forze, Math.min(100, volonta + NO), recupero, quando, cosa, da, giorno, ora, pulito, volte);
	}

	/** Something that helps: a talk, a dinner, somebody who stays: the need goes down, what one has learnt goes up. */
	Stato aiuta(int need, int learnt) {
		return new Stato(abitudine, Math.max(0, bisogno - need), forze, volonta, Math.clamp(recupero + learnt, 0, 100), quando, cosa, da, giorno, ora, pulito, volte);
	}

	Stato forze(int more) {
		return new Stato(abitudine, bisogno, Math.clamp(forze + more, 0, 100), volonta, recupero, quando, cosa, da, giorno, ora, pulito, volte);
	}

	/**
	 * The hours go by, and the days. Once one has fallen, whoever is used to it misses it more and more, never more than they are used to it; whoever is not, less and less.
	 *
	 * @param cura whether somebody helps: the habit goes twice as fast
	 */
	Stato passa(long now, long day, boolean cura) {
		double hours = Math.clamp((now - ora) / ORA, 0, 24 * 40);
		Fase f = fase(now);
		double need = bisogno;
		int most = massima();
		if (f == Fase.NIENTE || f == Fase.ASTINENZA) {
			need = most > ABITUATO ? need + MANCA * hours : need - PASSA * hours;
		}
		long days = giorno == Long.MIN_VALUE ? 0 : Math.clamp(day - giorno, 0L, 400L);
		if (days == 0) {
			return new Stato(abitudine, Math.clamp(need, 0, most), forze, volonta, recupero, quando, cosa, da, giorno == Long.MIN_VALUE ? day : giorno, now, pulito, volte);
		}
		Map<Famiglia, Integer> habit = new EnumMap<>(Famiglia.class);
		int less = (int) days * (cura ? 4 : 2);
		abitudine.forEach((k, v) -> {
			if (v > less) {
				habit.put(k, v - less);
			}
		});
		int clean = (int) Math.clamp(day - Math.max(giorno, pulito), 0L, days);
		int left = habit.values().stream().mapToInt(v -> v).max().orElse(0);
		return new Stato(Map.copyOf(habit), Math.clamp(need, 0, left), Math.min(100, forze + (int) days * 3 + clean * 10), volonta, mai() ? 0 : Math.min(100, recupero + clean), quando.stream().filter(d -> d > day - RICORDA).toList(), f == Fase.NIENTE || f == Fase.ASTINENZA ? "" : cosa, da, day, now, pulito, volte);
	}
}
