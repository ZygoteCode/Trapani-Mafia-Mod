package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How things stand between who plays and those who go out in the morning (phase 29 [AR-25, AR-27]): the invitation of these days, how many mornings together, the dog one has, the drive one is written down for. Pure.
 *
 * @param giorno   the day of the morning it is about, {@code fase} how far it has got
 * @param mattine  how many mornings one has gone out with them to the end
 * @param cane     the name of one's own dog, or nothing
 * @param iscritto the day of the drive one is written down for, -1 for none; {@code firmato} whether one has signed the register there
 * @param escluso  the season one may not take part in drives any more, as {@link Tesserino#stagione} counts them
 * @param battute  how many drives one has done as one should
 */
record Uscita(long giorno, Fase fase, int mattine, String cane, long iscritto, boolean firmato, long escluso, int battute) {
	enum Fase {
		NIENTE, INVITO, VIENE, NO, BAR, CAMPAGNA, FINITA;

		boolean fuori() {
			return this == BAR || this == CAMPAGNA;
		}
	}

	static final Uscita NESSUNA = new Uscita(-1, Fase.NIENTE, 0, "", -1, false, Long.MIN_VALUE, 0);
	/** Until when one may say yes on the evening before; from when they are below, when they leave the bar, when they come back. */
	static final double RISPOSTA = 22, SOTTO_CASA = 4.3, PARTENZA = 6.4, RITORNO = 12;
	/** After how many mornings one of the puppies is for you. */
	static final int CUCCIOLO = 3;
	static final Codec<Uscita> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("giorno", -1L).forGetter(Uscita::giorno), Codec.STRING.xmap(Fase::valueOf, Fase::name).optionalFieldOf("fase", Fase.NIENTE).forGetter(Uscita::fase),
			Codec.INT.optionalFieldOf("mattine", 0).forGetter(Uscita::mattine), Codec.STRING.optionalFieldOf("cane", "").forGetter(Uscita::cane), Codec.LONG.optionalFieldOf("iscritto", -1L).forGetter(Uscita::iscritto),
			Codec.BOOL.optionalFieldOf("firmato", false).forGetter(Uscita::firmato), Codec.LONG.optionalFieldOf("escluso", Long.MIN_VALUE).forGetter(Uscita::escluso), Codec.INT.optionalFieldOf("battute", 0).forGetter(Uscita::battute)).apply(i, Uscita::new));

	Uscita fase(long day, Fase f) {
		return new Uscita(day, f, mattine, cane, iscritto, firmato, escluso, battute);
	}

	Uscita finita() {
		return new Uscita(giorno, Fase.FINITA, mattine + 1, cane, iscritto, firmato, escluso, battute);
	}

	Uscita cane(String name) {
		return new Uscita(giorno, fase, mattine, name, iscritto, firmato, escluso, battute);
	}

	Uscita iscritto(long day) {
		return new Uscita(giorno, fase, mattine, cane, day, false, escluso, battute);
	}

	Uscita firma() {
		return new Uscita(giorno, fase, mattine, cane, iscritto, true, escluso, battute);
	}

	/** Sent away: no more drives until the season is over. */
	Uscita esclusa(long season) {
		return new Uscita(giorno, fase, mattine, cane, -1, false, season, battute);
	}

	Uscita battutaFatta() {
		return new Uscita(giorno, fase, mattine, cane, -1, false, escluso, battute + 1);
	}

	boolean fuoriGioco(long day) {
		return escluso == Tesserino.stagione(day);
	}

	/** What time does by itself. */
	Fase passa(long day, double hour) {
		return switch (fase) {
			case INVITO -> day >= giorno || day == giorno - 1 && hour >= RISPOSTA ? Fase.NO : fase;
			case VIENE -> day > giorno || day == giorno && hour >= PARTENZA + 1.6 ? Fase.NO : fase;
			case BAR -> day > giorno || hour >= PARTENZA + 1.6 ? Fase.NO : fase;
			case CAMPAGNA -> day > giorno || hour >= RITORNO ? Fase.FINITA : fase;
			default -> fase;
		};
	}
}
