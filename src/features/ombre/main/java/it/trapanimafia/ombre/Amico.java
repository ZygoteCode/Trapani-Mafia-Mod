package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

/**
 * The story of a friend (phase 30 [DD-21, DD-25, DD-34, DD-35]), for whoever plays at the level at which there are only stories: some money that is asked for, an evening nobody knows anything of, a bench, a door one does not want to go
 * through alone, a chair that has been mended, a bad night, a table. One may cover, stay, or say the wrong thing: it goes on all the same, and it ends at that table. What changes is where one sits. Nothing is ever shown nor named. Pure.
 *
 * @param passo   which scene is next, {@code giorno} on which day; before it has begun, the day on which one was seen first
 * @param chi     who it is: the id of a resident, {@code nome} their first name
 * @param coperte how many times one has covered for them, {@code vicino} how many one has stayed beside them
 * @param scritto whether they have been in touch for this scene; {@code mancate} the scenes one was not there for
 */
record Amico(Passo passo, long giorno, String chi, String nome, int coperte, int vicino, boolean scritto, int mancate) {
	enum Passo {
		NIENTE, PRESTITO, BUCO, PANCHINA, CORSIA, DOMANDA, PORTA, CANCELLO, VISITA, INCIAMPO, TAVOLA, FINITO;

		/** Whether it is all on the telephone, or one has to go somewhere. */
		boolean telefono() {
			return this == PRESTITO || this == BUCO || this == DOMANDA;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		/** From which hour to which it is. */
		double da() {
			return switch (this) {
				case PRESTITO -> 17;
				case BUCO -> 19;
				case PANCHINA -> 21.5;
				case CORSIA, PORTA -> 8.5;
				case DOMANDA -> 18;
				case CANCELLO, VISITA -> 10;
				case INCIAMPO -> 22;
				default -> 20;
			};
		}

		double a() {
			return switch (this) {
				case PANCHINA, INCIAMPO -> 24;
				case CORSIA, PORTA -> 12.5;
				case CANCELLO, VISITA -> 18;
				default -> 23;
			};
		}
	}

	private static final long MAI = Long.MIN_VALUE / 2;
	static final Amico NIENTE = new Amico(Passo.NIENTE, MAI, "", "", 0, 0, false, 0);
	static final Codec<Amico> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).optionalFieldOf("passo", Passo.NIENTE).forGetter(Amico::passo), Codec.LONG.optionalFieldOf("giorno", MAI).forGetter(Amico::giorno),
			Codec.STRING.optionalFieldOf("chi", "").forGetter(Amico::chi), Codec.STRING.optionalFieldOf("nome", "").forGetter(Amico::nome), Codec.INT.optionalFieldOf("coperte", 0).forGetter(Amico::coperte), Codec.INT.optionalFieldOf("vicino", 0).forGetter(Amico::vicino),
			Codec.BOOL.optionalFieldOf("scritto", false).forGetter(Amico::scritto), Codec.INT.optionalFieldOf("mancate", 0).forGetter(Amico::mancate)).apply(i, Amico::new));
	/** How many days one has been about before it begins; what it takes to be at the head of the table; for how many days a scene waits for one. */
	static final int PRIMA = 8, A_CAPOTAVOLA = 5, ASPETTA = 2;
	/** What each of the three answers is, by scene: c for who covers, v for who stays, n for neither. */
	private static final String[] CHE = {"", "cvv", "cnv", "vcn", "vcn", "vvc", "vvv", "nvv", "vnv", "vvc", "vvv", ""};

	/** The first day one is seen. */
	Amico visto(long day) {
		return passo == Passo.NIENTE && giorno == MAI ? new Amico(passo, day, "", "", 0, 0, false, 0) : this;
	}

	boolean puoCominciare(long day) {
		return passo == Passo.NIENTE && giorno > MAI && day >= giorno + PRIMA;
	}

	Amico comincia(String who, String name, long day) {
		return new Amico(Passo.PRESTITO, day, who, name, 0, 0, false, 0);
	}

	boolean aperto() {
		return passo != Passo.NIENTE && passo != Passo.FINITO;
	}

	/** Whether it is now. */
	boolean ora(long day, double hour) {
		return aperto() && day >= giorno && hour >= passo.da() && hour < passo.a();
	}

	Amico detto() {
		return new Amico(passo, giorno, chi, nome, coperte, vicino, true, mancate);
	}

	/** The day of the scene that comes after one. */
	private static long quando(Passo after, long day) {
		return switch (after) {
			case BUCO, DOMANDA -> day + 3;
			case PANCHINA -> day + 2;
			case PORTA -> Procedimento.feriale(day + 1);
			case CANCELLO -> day + 6;
			case VISITA -> domenica(day + 3);
			case INCIAMPO -> day + 10;
			case TAVOLA -> sabato(day + 7);
			default -> day + 1;
		};
	}

	private static long domenica(long from) {
		return from + Math.floorMod(6 - CityCalendar.weekday(from), 7);
	}

	private static long sabato(long from) {
		return from + Math.floorMod(5 - CityCalendar.weekday(from), 7);
	}

	private Amico poi(long day, int covers, int near, int missed) {
		Passo next = Passo.values()[passo.ordinal() + 1];
		return new Amico(next, quando(next, day), chi, nome, covers, near, false, missed);
	}

	/** One has answered. «You are only tired» puts the question off for some days: it comes back. */
	Amico risponde(int answer, long day) {
		if (!aperto() || answer < 0 || answer > 2) {
			return this;
		}
		char what = CHE[passo.ordinal()].charAt(answer);
		int covers = coperte + (what == 'c' ? 1 : 0), near = vicino + (what == 'v' ? 1 : 0);
		return passo == Passo.DOMANDA && what == 'c' && mancate < 2 ? new Amico(passo, day + 3, chi, nome, covers, near, false, mancate + 1) : poi(day, covers, near, mancate);
	}

	/** Nobody was there: somebody else was. It goes on. */
	Amico passa(long day) {
		return aperto() && scritto && day > giorno + ASPETTA ? poi(day, coperte, vicino, mancate + 1) : this;
	}

	/** One has been to the afternoon of those at home: one stays better. */
	Amico consigliato() {
		return aperto() ? new Amico(passo, giorno, chi, nome, Math.max(0, coperte - 1), vicino + 1, scritto, mancate) : this;
	}

	boolean capotavola() {
		return vicino >= A_CAPOTAVOLA && vicino > coperte;
	}
}
