package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Who plays as somebody who stands at the door of a bank (phase 29 [AR-41]): the day they asked the Prefect, the shifts done, how they went. Pure.
 *
 * @param domanda  the day of the application, -1 without one; the decree itself is among the papers
 * @param cortesia the points of all the shifts together, {@code controllo} the same; {@code reclami} how many letters have come
 * @param ultimo   the day of the last shift
 */
record Giurato(long domanda, int turni, int cortesia, int controllo, int reclami, long ultimo) {
	static final Giurato NESSUNO = new Giurato(-1, 0, 0, 0, 0, -1);
	static final Codec<Giurato> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("domanda", -1L).forGetter(Giurato::domanda), Codec.INT.optionalFieldOf("turni", 0).forGetter(Giurato::turni),
			Codec.INT.optionalFieldOf("cortesia", 0).forGetter(Giurato::cortesia), Codec.INT.optionalFieldOf("controllo", 0).forGetter(Giurato::controllo), Codec.INT.optionalFieldOf("reclami", 0).forGetter(Giurato::reclami),
			Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Giurato::ultimo)).apply(i, Giurato::new));

	Giurato chiede(long day) {
		return new Giurato(day, turni, cortesia, controllo, reclami, ultimo);
	}

	/** The paper is taken back, or it has been signed: there is no application any more. */
	Giurato senzaDomanda() {
		return new Giurato(-1, turni, cortesia, controllo, reclami, ultimo);
	}

	/** One has gone to the door on a day: whatever comes of it, that is the shift of that day. */
	Giurato comincia(long day) {
		return new Giurato(domanda, turni, cortesia, controllo, reclami, day);
	}

	Giurato finisce(int courtesy, int watch, boolean letter) {
		return new Giurato(domanda, turni + 1, cortesia + courtesy, controllo + watch, reclami + (letter ? 1 : 0), ultimo);
	}
}
