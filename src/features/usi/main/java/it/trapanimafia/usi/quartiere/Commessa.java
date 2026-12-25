package it.trapanimafia.usi.quartiere;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Something being done for somebody in a shop of the quarter: where, what, by when; how many times one still has to come and try it on, and when one came last; the thing one has left, and what one
 * has chosen. What is not fetched within a month stays, and costs a little for the room it takes. Pure.
 */
public record Commessa(String negozio, String servizio, long pronta, int prove, long ultima, String oggetto, int scelta, boolean detto) {
	public static final Codec<Commessa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("negozio").forGetter(Commessa::negozio), Codec.STRING.fieldOf("servizio").forGetter(Commessa::servizio),
			Codec.LONG.fieldOf("pronta").forGetter(Commessa::pronta), Codec.INT.optionalFieldOf("prove", 0).forGetter(Commessa::prove), Codec.LONG.optionalFieldOf("ultima", 0L).forGetter(Commessa::ultima),
			Codec.STRING.optionalFieldOf("oggetto", "").forGetter(Commessa::oggetto), Codec.INT.optionalFieldOf("scelta", 0).forGetter(Commessa::scelta), Codec.BOOL.optionalFieldOf("detto", false).forGetter(Commessa::detto)).apply(i, Commessa::new));
	/** After how many days the room it takes is to be paid, and how much, in cents. */
	public static final int DEPOSITO = 30;
	public static final long GIACENZA = 200;

	/** Whether one may try it on today: a day after the last time, and after the order. */
	public boolean daProvare(long day) {
		return prove > 0 && day > ultima;
	}

	public boolean pronta(long day) {
		return prove == 0 && day >= pronta;
	}

	/** It has been tried on. Without the fittings it is never ready: each that is late moves the day. */
	public Commessa provata(long day) {
		return new Commessa(negozio, servizio, Math.max(pronta, day + 1), prove - 1, day, oggetto, scelta, detto);
	}

	public Commessa avvisata() {
		return new Commessa(negozio, servizio, pronta, prove, ultima, oggetto, scelta, true);
	}

	public long giacenza(long day) {
		return day - pronta > DEPOSITO ? GIACENZA : 0;
	}
}
