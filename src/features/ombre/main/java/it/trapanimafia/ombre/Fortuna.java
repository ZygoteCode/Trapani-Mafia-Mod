package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

/**
 * Somebody who «is about to win» (phase 30 [DD-44]): twenty euros that would come back double, a pocket full of receipts, a shutter that is down with a light behind it, a door, some papers on a table, two coffees paid to the cent. It is a
 * story and a way out of it: in the mod there is nothing one can bet on, no machine is ever shown, no sum that is won is ever said. One may cover, stay, or say the wrong thing; it goes on all the same. Pure.
 *
 * @param passo   which scene is next, {@code giorno} on which day
 * @param chi     who it is, {@code nome} their first name
 * @param coperte how many times one has covered for them, {@code vicino} how many one has stayed, {@code scritto} whether one has been told of this scene
 */
record Fortuna(Passo passo, long giorno, String chi, String nome, int coperte, int vicino, boolean scritto) {
	enum Passo {
		NIENTE, VENTI, SCONTRINI, VETRINA, SPORTELLO, CARTE, RESTO, FINITO;

		boolean telefono() {
			return this == VENTI || this == SCONTRINI || this == CARTE;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		double da() {
			return switch (this) {
				case VENTI -> 11;
				case VETRINA -> 20.5;
				case SPORTELLO -> 8.5;
				case RESTO -> 9;
				default -> 18;
			};
		}

		double a() {
			return switch (this) {
				case VETRINA -> 24;
				case SPORTELLO, RESTO -> 12.5;
				default -> 22;
			};
		}
	}

	private static final long MAI = Long.MIN_VALUE / 2;
	static final Fortuna NIENTE = new Fortuna(Passo.NIENTE, MAI, "", "", 0, 0, false);
	static final Codec<Fortuna> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).optionalFieldOf("passo", Passo.NIENTE).forGetter(Fortuna::passo), Codec.LONG.optionalFieldOf("giorno", MAI).forGetter(Fortuna::giorno),
			Codec.STRING.optionalFieldOf("chi", "").forGetter(Fortuna::chi), Codec.STRING.optionalFieldOf("nome", "").forGetter(Fortuna::nome), Codec.INT.optionalFieldOf("coperte", 0).forGetter(Fortuna::coperte), Codec.INT.optionalFieldOf("vicino", 0).forGetter(Fortuna::vicino),
			Codec.BOOL.optionalFieldOf("scritto", false).forGetter(Fortuna::scritto)).apply(i, Fortuna::new));
	/** How many days one has been about before it begins; for how many a scene waits; what it takes to have been a friend. */
	static final int PRIMA = 20, ASPETTA = 2, AMICO = 4;
	/** What each of the three answers is, by scene: c for who covers, v for who stays, n for neither. */
	private static final String[] CHE = {"", "cvn", "cvn", "vnc", "vvn", "cvn", "vcn", ""};

	Fortuna visto(long day) {
		return passo == Passo.NIENTE && giorno == MAI ? new Fortuna(passo, day, "", "", 0, 0, false) : this;
	}

	boolean puoCominciare(long day) {
		return passo == Passo.NIENTE && giorno > MAI && day >= giorno + PRIMA;
	}

	Fortuna comincia(String who, String name, long day) {
		return new Fortuna(Passo.VENTI, day, who, name, 0, 0, false);
	}

	boolean aperto() {
		return passo != Passo.NIENTE && passo != Passo.FINITO;
	}

	boolean ora(long day, double hour) {
		return aperto() && day >= giorno && hour >= passo.da() && hour < passo.a();
	}

	Fortuna detto() {
		return new Fortuna(passo, giorno, chi, nome, coperte, vicino, true);
	}

	static char che(Passo at, int answer) {
		return CHE[at.ordinal()].charAt(answer);
	}

	private static long quando(Passo after, long day) {
		return switch (after) {
			case SCONTRINI -> day + 3;
			case VETRINA -> day + 2;
			case SPORTELLO -> Procedimento.feriale(day + 1);
			case CARTE -> day + 4;
			case RESTO -> day + 7 + Math.floorMod(6 - CityCalendar.weekday(day + 7), 7); // a Sunday morning
			default -> day + 1;
		};
	}

	private Fortuna poi(long day, int covers, int near) {
		Passo next = Passo.values()[passo.ordinal() + 1];
		return new Fortuna(next, quando(next, day), chi, nome, covers, near, false);
	}

	Fortuna risponde(int answer, long day) {
		if (!aperto() || answer < 0 || answer > 2) {
			return this;
		}
		char what = che(passo, answer);
		return poi(day, coperte + (what == 'c' ? 1 : 0), vicino + (what == 'v' ? 1 : 0));
	}

	/** Nobody was there: somebody else was. */
	Fortuna passa(long day) {
		return aperto() && scritto && day > giorno + ASPETTA ? poi(day, coperte, vicino) : this;
	}

	boolean amico() {
		return vicino >= AMICO;
	}
}
