package it.trapanimafia.events.chiesa;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * A certificate asked for at the office of a parish (phase 23 [CC-4]): one says what it is for and where one was baptised, comes back when it is ready, signs, and leaves what one likes. Pure.
 *
 * @param uso    what it is for: {@code padrino}, to stand godparent, or {@code lontano}, for a cousin who marries far away
 * @param pronta the day it is ready; once posted, the day it gets there
 * @param stato  one of {@link #CHIESTA}, {@link #AVVISATA}, {@link #SPEDITA}
 */
public record Pratica(String uso, long chiesa, String nome, long pronta, int stato) {
	public static final int CHIESTA = 0, AVVISATA = 1, SPEDITA = 2;
	/** Where one was baptised: here, in another church of the town, far away. */
	public static final int QUI = 0, ALTRA = 1, LONTANO = 2;
	/** What is suggested to who asks how much one leaves; nothing is always an answer. */
	public static final long[] OFFERTE = {0, 500, 1_000, 2_000};
	private static final double DALLE = 9;
	private static final int POSTA = 2;
	public static final Codec<Pratica> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("uso").forGetter(Pratica::uso), Codec.LONG.fieldOf("chiesa").forGetter(Pratica::chiesa),
			Codec.STRING.optionalFieldOf("nome", "").forGetter(Pratica::nome), Codec.LONG.fieldOf("pronta").forGetter(Pratica::pronta), Codec.INT.optionalFieldOf("stato", 0).forGetter(Pratica::stato)).apply(i, Pratica::new));

	/** For how many days one waits: the registers are here, or somebody has to write to another parish. */
	public static int attesa(int where) {
		return where == LONTANO ? 3 : 1;
	}

	public static Pratica nuova(String use, long church, String name, int where, long day) {
		return new Pratica(use, church, name, day + attesa(where), CHIESTA);
	}

	public boolean pronta(long day, double hour) {
		return day > pronta || day == pronta && hour >= DALLE;
	}

	/** Whether there is something to tell now: that it is ready, that it has got there. */
	public boolean daDire(long day, double hour) {
		return stato != AVVISATA && pronta(day, hour);
	}

	public Pratica avvisata() {
		return new Pratica(uso, chiesa, nome, pronta, AVVISATA);
	}

	public Pratica spedita(long day) {
		return new Pratica(uso, chiesa, nome, day + POSTA, SPEDITA);
	}
}
