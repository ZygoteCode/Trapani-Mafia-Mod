package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Work again (phase 30 [DD-24]): thirty days among the olive trees of the cooperative, half the wage, somebody beside one who does not look at the clock. At the end they decide: four times out of five they keep whoever has been there
 * for all the shifts that were asked. Whoever is not kept may become a member like anybody else. Pure.
 *
 * @param offerta since which day it is waiting for an answer, {@code da} the first day of work, {@code turni} the shifts there have been, {@code esito} 0 not yet, 1 they have kept one, 2 they have not
 */
record Borsa(long offerta, long da, int turni, int esito) {
	private static final long MAI = Long.MIN_VALUE / 2;
	static final int DURATA = 30, PIENI = 12, RESTA = 80;
	static final Borsa NESSUNA = new Borsa(MAI, MAI, 0, 0);
	static final Codec<Borsa> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("offerta", MAI).forGetter(Borsa::offerta), Codec.LONG.optionalFieldOf("da", MAI).forGetter(Borsa::da), Codec.INT.optionalFieldOf("turni", 0).forGetter(Borsa::turni),
			Codec.INT.optionalFieldOf("esito", 0).forGetter(Borsa::esito)).apply(i, Borsa::new));

	/** It is offered to whoever has got to the end of something, if they have not got it already. */
	Borsa offre(long day) {
		return attiva() || esito == 1 ? this : new Borsa(day, MAI, 0, 0);
	}

	boolean aspetta() {
		return offerta > MAI && !attiva() && esito == 0;
	}

	Borsa accetta(long day) {
		return aspetta() ? new Borsa(offerta, day, 0, 0) : this;
	}

	boolean attiva() {
		return da > MAI && esito == 0;
	}

	Borsa turno() {
		return attiva() ? new Borsa(offerta, da, turni + 1, 0) : this;
	}

	/** How likely it is, out of a hundred, that they keep one. */
	int probabile() {
		return RESTA * Math.min(PIENI, turni) / PIENI;
	}

	/** The thirty days are over. */
	Borsa passa(long day, long chance) {
		return !attiva() || day < da + DURATA ? this : new Borsa(offerta, da, turni, Math.floorMod(chance, 100L) < probabile() ? 1 : 2);
	}
}
