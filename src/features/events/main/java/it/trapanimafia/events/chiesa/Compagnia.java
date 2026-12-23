package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * A lay brotherhood of the kind there are in every town (phase 23 [CC-23]), invented: the Compagnia del Lume. Its statute hangs on the wall and anybody can read it; one comes in by lending a hand and pays a
 * small fee; the money goes out every month where the members decide. No oath, no secret, no rite, no rank over anybody. Pure.
 *
 * @param dal since which day; {@code servizi} the days one has lent a hand; {@code ultimo} the last of them; {@code pagato} the last cycle paid; {@code scelta} the last cycle one has voted in
 */
public record Compagnia(long dal, int servizi, long ultimo, long pagato, long scelta) {
	public static final Codec<Compagnia> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("dal").forGetter(Compagnia::dal), Codec.INT.optionalFieldOf("servizi", 0).forGetter(Compagnia::servizi), Codec.LONG.optionalFieldOf("ultimo", -1L).forGetter(Compagnia::ultimo),
			Codec.LONG.optionalFieldOf("pagato", -1L).forGetter(Compagnia::pagato), Codec.LONG.optionalFieldOf("scelta", -1L).forGetter(Compagnia::scelta)).apply(i, Compagnia::new));

	/** The fee of a month; how long one is on trial, and after how many days of service one is a member. */
	public static final long QUOTA = 1_000;
	public static final int PROVA = 7, SERVIZI = 5;
	/** Where the money of the month may go. */
	public static final Rete.Filo[] USI = {Rete.Filo.CIBO, Rete.Filo.RIPARO, Rete.Filo.BAMBINI};

	public static Compagnia nuova(long day) {
		return new Compagnia(day, 0, -1, -1, -1);
	}

	private static long mese(long day) {
		return Math.floorDiv(day, (long) CityCalendar.CYCLE);
	}

	/** A day on which one has lent a hand: it counts once. */
	public Compagnia servizio(long day) {
		return ultimo == day ? this : new Compagnia(dal, servizi + 1, day, pagato, scelta);
	}

	public boolean confratello(long day) {
		return day - dal >= PROVA && servizi >= SERVIZI;
	}

	public boolean inRegola(long day) {
		return pagato >= mese(day);
	}

	public Compagnia paga(long day) {
		return new Compagnia(dal, servizi, ultimo, mese(day), scelta);
	}

	public boolean puoScegliere(long day) {
		return confratello(day) && inRegola(day) && scelta < mese(day);
	}

	public Compagnia sceglie(long day) {
		return new Compagnia(dal, servizi, ultimo, pagato, mese(day));
	}

	/** What there is in the chest in a month, in cents: the fees of the members, the offerings, what is left from before. Written on the sheet for everybody to see. */
	public static long cassa(long day) {
		return 24_000 + Math.floorMod(CityHash.mix(mese(day) * 71), 90L) * 100;
	}
}
