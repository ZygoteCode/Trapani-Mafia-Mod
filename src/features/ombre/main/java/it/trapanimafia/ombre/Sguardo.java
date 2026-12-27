package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * How long one looks at the telephone (phase 30 [DD-43]). The map, the messages, the wallet are tools; the television, the news, the houses one will never buy are the rest. Three hours of the town of the rest without a pause and somebody says
 * so; after five one's eyes give up. It comes back by itself, sooner on foot. Pure.
 *
 * @param giorno     the day that is being counted, {@code oggi} how many ticks on it, {@code app} by app
 * @param settimana  the days before, yesterday first
 * @param fila       since how many ticks one has been at the apps of leisure without a pause, {@code ultimo} the tick one last looked
 * @param attenzione what is left of one's attention, out of a hundred
 * @param posato     until which tick one has said that one leaves it alone; 0 when one has not, {@code riuscite} how many times one has
 */
record Sguardo(long giorno, int oggi, Map<String, Integer> app, List<Integer> settimana, int fila, long ultimo, double attenzione, long posato, int riuscite) {
	/** An hour of the town in ticks; after how many one is told, and has had enough; the pause that is a pause; how long one leaves it alone. */
	static final int ORA = 1_000, AVVISO = 3 * ORA, BASTA = 5 * ORA, PAUSA = ORA / 2, UN_ORA = ORA, GIORNI = 7;
	/** In how many ticks one's attention comes back, sitting and on foot. */
	private static final int TORNA = 4 * ORA, A_PIEDI = 3 * ORA / 2;
	static final Set<String> SVAGO = Set.of("tele_drepano", "notizie", "gruppi", "giornate", "immobiliare");
	private static final long MAI = Long.MIN_VALUE / 2;
	static final Sguardo NIENTE = new Sguardo(MAI, 0, Map.of(), List.of(), 0, MAI, 100, 0, 0);
	static final Codec<Sguardo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("giorno", MAI).forGetter(Sguardo::giorno), Codec.INT.optionalFieldOf("oggi", 0).forGetter(Sguardo::oggi),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("app", Map.of()).forGetter(Sguardo::app), Codec.INT.listOf().optionalFieldOf("settimana", List.of()).forGetter(Sguardo::settimana),
			Codec.INT.optionalFieldOf("fila", 0).forGetter(Sguardo::fila), Codec.LONG.optionalFieldOf("ultimo", MAI).forGetter(Sguardo::ultimo), Codec.DOUBLE.optionalFieldOf("attenzione", 100.0).forGetter(Sguardo::attenzione),
			Codec.LONG.optionalFieldOf("posato", 0L).forGetter(Sguardo::posato), Codec.INT.optionalFieldOf("riuscite", 0).forGetter(Sguardo::riuscite)).apply(i, Sguardo::new));

	/** Another day: what was today is yesterday; the days on which one has not looked at all count too. */
	Sguardo giorno(long day) {
		if (day == giorno) {
			return this;
		}
		List<Integer> before = new ArrayList<>();
		if (giorno > MAI) {
			for (long d = day - 1; d > giorno && before.size() < GIORNI - 1; d--) {
				before.add(0);
			}
			before.add(oggi);
			before.addAll(settimana);
		}
		return new Sguardo(day, 0, Map.of(), List.copyOf(before.subList(0, Math.min(GIORNI - 1, before.size()))), fila, ultimo, attenzione, posato, riuscite);
	}

	/** One has looked at an app for so many ticks. {@code now} the tick at which it ends. */
	Sguardo guarda(String what, int ticks, long now, long day) {
		if (day != giorno) {
			return giorno(day).guarda(what, ticks, now, day);
		}
		if (ticks <= 0) {
			return this;
		}
		boolean idle = SVAGO.contains(what);
		Map<String, Integer> all = new HashMap<>(app);
		all.merge(what, ticks, Integer::sum);
		int row = idle ? (now - ticks - ultimo > PAUSA ? 0 : fila) + ticks : fila;
		return new Sguardo(giorno, oggi + ticks, Map.copyOf(all), settimana, row, idle ? now : ultimo, idle ? Math.max(0, attenzione - ticks * 100.0 / BASTA) : attenzione, idle && posato > now ? 0 : posato, riuscite);
	}

	/** Time goes by with the telephone in one's pocket. */
	Sguardo passa(int ticks, boolean walking, long now, long day) {
		if (day != giorno) {
			return giorno(day).passa(ticks, walking, now, day);
		}
		boolean done = posato > 0 && now >= posato;
		double more = done ? 100 : Math.min(100, attenzione + ticks * 100.0 / (walking ? A_PIEDI : TORNA));
		return new Sguardo(giorno, oggi, app, settimana, now - ultimo > PAUSA ? 0 : fila, ultimo, more, done ? 0 : posato, riuscite + (done ? 1 : 0));
	}

	/** One leaves it alone for an hour. */
	Sguardo posa(long now) {
		return new Sguardo(giorno, oggi, app, settimana, fila, ultimo, attenzione, now + UN_ORA, riuscite);
	}

	/** Whether one has just gone past the three hours; whether one has just had enough. */
	boolean avvisa(Sguardo before) {
		return fila >= AVVISO && before.fila < AVVISO;
	}

	boolean basta(Sguardo before) {
		return attenzione <= 0 && before.attenzione > 0;
	}

	/** Ticks as minutes of the town. */
	static int minuti(int ticks) {
		return Math.round(ticks * 60f / ORA);
	}

	/** The apps one has looked at most today, the first ones first. */
	List<Map.Entry<String, Integer>> prime(int many) {
		return app.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey())).limit(many).toList();
	}
}
