package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;

/**
 * What the Prefecture does with who has been found with something (phase 30 [DD-15]): it is no crime and there is no judge. A letter comes after some days; one goes and answers three questions; the first time, if one has been straight, it ends
 * with a word; otherwise the licence is taken away for a while, or one goes to the service and gets it back. Whoever does not turn up loses it for longer. Every figure is of the game. Pure.
 *
 * @param giorno   when the letter comes, on which day one is expected, until when the measure lasts: by {@code fase}
 * @param domanda  how many of the three have been answered, {@code schiette} how many straight
 * @param franco   whether one had said so at once, when the dog sat down
 * @param volte    how many times it has happened, this one with the others
 * @param sospesa  the last day without a licence, or a day long ago
 * @param presenze how many times one has been to the service for it, {@code ultima} the last day
 */
record Procedimento(Fase fase, long giorno, int domanda, int schiette, boolean franco, int volte, long sospesa, int presenze, long ultima) {
	enum Fase {
		NIENTE, SPEDITA, CONVOCATO, SCELTA, SOSPESO, PROGRAMMA
	}

	private static final long MAI = Long.MIN_VALUE / 2;
	static final Procedimento NESSUNO = new Procedimento(Fase.NIENTE, MAI, 0, 0, false, 0, MAI, 0, MAI);
	static final Codec<Procedimento> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Fase::valueOf, Fase::name).optionalFieldOf("fase", Fase.NIENTE).forGetter(Procedimento::fase), Codec.LONG.optionalFieldOf("giorno", MAI).forGetter(Procedimento::giorno),
			Codec.INT.optionalFieldOf("domanda", 0).forGetter(Procedimento::domanda), Codec.INT.optionalFieldOf("schiette", 0).forGetter(Procedimento::schiette), Codec.BOOL.optionalFieldOf("franco", false).forGetter(Procedimento::franco),
			Codec.INT.optionalFieldOf("volte", 0).forGetter(Procedimento::volte), Codec.LONG.optionalFieldOf("sospesa", MAI).forGetter(Procedimento::sospesa), Codec.INT.optionalFieldOf("presenze", 0).forGetter(Procedimento::presenze),
			Codec.LONG.optionalFieldOf("ultima", MAI).forGetter(Procedimento::ultima)).apply(i, Procedimento::new));
	/** The questions; from the letter to the day one is expected, and how many days one may still come; without a licence, and when one has not turned up; the programme: how many times, in how many days, how far apart at the most. */
	static final int DOMANDE = 3, PREAVVISO = 3, TOLLERA = 2, SOSPENSIONE = 14, ASSENTE = 21, PRESENZE = 5, DURATA = 14, LONTANE = 5;

	boolean aperto() {
		return fase != Fase.NIENTE;
	}

	/** Something has been found on somebody. While one is open another is not begun: it is counted. */
	Procedimento apre(long day, long seed, boolean straight) {
		if (aperto()) {
			return new Procedimento(fase, giorno, domanda, schiette, franco && straight, volte + 1, sospesa, presenze, ultima);
		}
		return new Procedimento(Fase.SPEDITA, day + 3 + Math.floorMod(seed, 5L), 0, 0, straight, volte + 1, sospesa, 0, MAI);
	}

	/** The first morning of an office not earlier than a day. */
	static long feriale(long from) {
		long d = from;
		while (CityCalendar.weekday(d) >= 5 || CityCalendar.solemn(d) || CityCalendar.holiday(d) || CityCalendar.quiet(d)) {
			d++;
		}
		return d;
	}

	/** What the days do by themselves; the same when nothing. */
	Procedimento passa(long day) {
		return switch (fase) {
			case SPEDITA -> day >= giorno ? con(Fase.CONVOCATO, feriale(day + PREAVVISO)) : this;
			case CONVOCATO, SCELTA -> day > scade() ? new Procedimento(Fase.SOSPESO, day + ASSENTE, 0, 0, false, volte, day + ASSENTE, 0, MAI) : this;
			case SOSPESO -> day > giorno ? con(Fase.NIENTE, MAI) : this;
			case PROGRAMMA -> day > giorno || day - Math.max(ultima, giorno - DURATA) > LONTANE ? new Procedimento(Fase.SOSPESO, day + SOSPENSIONE, 0, 0, false, volte, day + SOSPENSIONE, presenze, ultima) : this;
			default -> this;
		};
	}

	private Procedimento con(Fase next, long when) {
		return new Procedimento(next, when, domanda, schiette, franco, volte, sospesa, presenze, ultima);
	}

	/** The last day on which one may still turn up. */
	long scade() {
		return feriale(giorno + TOLLERA);
	}

	/** Whether somebody expects them on a day. */
	boolean atteso(long day) {
		return (fase == Fase.CONVOCATO || fase == Fase.SCELTA) && day >= giorno && day <= scade();
	}

	/** One answers: 0 straight, 1 round about, 2 with nothing. After the last one it is decided. */
	Procedimento risponde(int answer, long day) {
		if (fase != Fase.CONVOCATO) {
			return this;
		}
		int n = domanda + 1, s = schiette + (answer == 0 ? 1 : 0);
		if (n < DOMANDE) {
			return new Procedimento(fase, giorno, n, s, franco, volte, sospesa, presenze, ultima);
		}
		return volte <= 1 && s + (franco ? 1 : 0) >= 2 ? new Procedimento(Fase.NIENTE, MAI, 0, s, franco, volte, sospesa, 0, MAI) : new Procedimento(Fase.SCELTA, giorno, n, s, franco, volte, sospesa, presenze, ultima);
	}

	/** The licence for a while, or the service. */
	Procedimento sceglie(boolean programme, long day) {
		if (fase != Fase.SCELTA) {
			return this;
		}
		return programme ? new Procedimento(Fase.PROGRAMMA, day + DURATA, 0, schiette, franco, volte, day + DURATA, 0, day) : new Procedimento(Fase.SOSPESO, day + SOSPENSIONE, 0, schiette, franco, volte, day + SOSPENSIONE, 0, MAI);
	}

	/** One has been to the service: once a day counts; after the last time everything is closed and the licence comes back. */
	Procedimento presente(long day) {
		if (fase != Fase.PROGRAMMA || day <= ultima && presenze > 0) {
			return this;
		}
		int n = presenze + 1;
		return n >= PRESENZE ? new Procedimento(Fase.NIENTE, MAI, 0, 0, franco, volte, MAI, n, day) : new Procedimento(fase, giorno, domanda, schiette, franco, volte, sospesa, n, day);
	}

	/** Without a licence for some days more, whatever else is going on. */
	Procedimento sospendi(long lastDay) {
		return new Procedimento(fase, giorno, domanda, schiette, franco, volte, Math.max(sospesa, lastDay), presenze, ultima);
	}

	boolean senzaPatente(long day) {
		return day <= sospesa;
	}
}
