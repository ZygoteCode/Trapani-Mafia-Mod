package it.trapanimafia.armi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.world.gen.CityHash;

/**
 * The story of the room of the young (phase 29 [AR-46]): somebody of nineteen leans on the gate of the shooting section; two days of rules, a year of patience, some boys who may not come in, a room that belonged to somebody else, straw targets
 * and arrows with a rubber cup. Nobody earns anything. Whoever is not of age never holds anything but a toy. Pure.
 *
 * @param passo   where the story is, {@code giorno} since when
 * @param chi     who he is: the id of a resident; {@code nome} his first name
 * @param domanda how many of his three questions have been answered
 * @param sbagli  how many times one has said the wrong thing: it can always be said again
 * @param punti   the best turn of three arrows of who plays
 * @param ascolto on the evening of the easy little job: 0 nobody was there, 1 the wrong words, 2 the right ones
 */
record Riscatto(Passo passo, long giorno, String chi, String nome, int domanda, int sbagli, int punti, int ascolto) {
	enum Passo {
		NIENTE, CANCELLO, REGOLE, STUDIA, STANZA, COMUNE, CHIAVI, SGOMBERO, LEZIONE, SERA, COPPA, FINITO;

		/** Whether somebody asks who plays something, and waits for an answer. */
		boolean chiede() {
			return this == CANCELLO || this == REGOLE || this == STANZA || this == COMUNE || this == SERA;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	static final Riscatto NIENTE = new Riscatto(Passo.NIENTE, Long.MIN_VALUE / 2, "", "", 0, 0, 0, 0);
	static final Codec<Riscatto> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.xmap(Passo::valueOf, Passo::name).optionalFieldOf("passo", Passo.NIENTE).forGetter(Riscatto::passo), Codec.LONG.optionalFieldOf("giorno", Long.MIN_VALUE / 2).forGetter(Riscatto::giorno),
			Codec.STRING.optionalFieldOf("chi", "").forGetter(Riscatto::chi), Codec.STRING.optionalFieldOf("nome", "").forGetter(Riscatto::nome), Codec.INT.optionalFieldOf("domanda", 0).forGetter(Riscatto::domanda), Codec.INT.optionalFieldOf("sbagli", 0).forGetter(Riscatto::sbagli),
			Codec.INT.optionalFieldOf("punti", 0).forGetter(Riscatto::punti), Codec.INT.optionalFieldOf("ascolto", 0).forGetter(Riscatto::ascolto)).apply(i, Riscatto::new));
	/** Between which years he is, and how old the boys who come with him are. */
	static final int DA = 19, A = 23, BIMBI_DA = 11, BIMBI_A = 14;
	/** How many questions he has; of the three answers to anything the last is the right one, wherever it is written on the page. */
	static final int DOMANDE = 3, GIUSTA = 2;
	/** Days: from one's own card to the message, of the rules, before the evening, before the cup. */
	private static final int PRIMA = 2, STUDIO = 3, ATTESA_SERA = 2, ATTESA_COPPA = 3;

	/** It goes on: another step, from today. */
	Riscatto va(Passo next, long day) {
		return new Riscatto(next, day, chi, nome, 0, sbagli, punti, ascolto);
	}

	Riscatto comincia(String who, String name, long day) {
		return new Riscatto(Passo.CANCELLO, day, who, name, 0, 0, 0, 0);
	}

	/** The end of the key of what is being asked. */
	String domande() {
		return passo == Passo.REGOLE ? "regole." + domanda : passo.id();
	}

	/** Something has been said. The wrong thing stops nothing: one may say something else, but on that evening. */
	Riscatto dice(int answer, long day) {
		if (!passo.chiede()) {
			return this;
		}
		if (passo == Passo.SERA) {
			return new Riscatto(Passo.COPPA, day, chi, nome, 0, sbagli + (answer == GIUSTA ? 0 : 1), punti, answer == GIUSTA ? 2 : 1);
		}
		if (answer != GIUSTA) {
			return new Riscatto(passo, giorno, chi, nome, domanda, sbagli + 1, punti, ascolto);
		}
		return switch (passo) {
			case CANCELLO -> va(Passo.REGOLE, day);
			case REGOLE -> domanda + 1 < DOMANDE ? new Riscatto(passo, giorno, chi, nome, domanda + 1, sbagli, punti, ascolto) : va(Passo.STUDIA, day);
			case STANZA -> va(Passo.COMUNE, day);
			default -> va(Passo.CHIAVI, day); // the desk of the town hall
		};
	}

	/** Three arrows have been shot, in the days when he is there to see. */
	Riscatto tira(int total, long day) {
		Riscatto r = new Riscatto(passo, giorno, chi, nome, domanda, sbagli, Math.max(punti, total), ascolto);
		return passo == Passo.LEZIONE ? r.va(Passo.SERA, day + ATTESA_SERA) : r;
	}

	/** Something has been written to who plays: so many of the messages of this step. */
	Riscatto detto(int many) {
		return new Riscatto(passo, giorno, chi, nome, many, sbagli, punti, ascolto);
	}

	/** Whether the evening is this one: he waits before the door of the room. */
	boolean sera(long day, double hour) {
		return passo == Passo.SERA && day == giorno && hour >= 18.9 && hour < 22;
	}

	/** Whether the first cup may be given, as far as the days are concerned. */
	boolean festa(long day) {
		return passo == Passo.COPPA && day >= giorno + ATTESA_COPPA;
	}

	/** What comes by itself as the days go by; the same story when nothing does. {@code open} whether the room is open by now. */
	Riscatto passa(long day, boolean open) {
		return switch (passo) {
			case STUDIA -> day >= giorno + STUDIO ? va(Passo.STANZA, day) : this;
			case CHIAVI -> open ? va(Passo.SGOMBERO, day) : this;
			// nobody was at the door that evening: he has made up his mind by himself
			case SERA -> day > giorno ? new Riscatto(Passo.COPPA, day, chi, nome, 0, sbagli, punti, 0) : this;
			default -> this;
		};
	}

	/** The first day one is seen with the card of the section. */
	Riscatto socio(long day) {
		return passo == Passo.NIENTE && giorno < 0 ? new Riscatto(passo, day, "", "", 0, 0, 0, 0) : this;
	}

	/** Whether the section writes for the first time: some days after one has become a member. */
	boolean inizia(long day) {
		return passo == Passo.NIENTE && giorno >= 0 && day >= giorno + PRIMA;
	}

	/** In which order the three answers are written on a page. */
	int[] ordine() {
		int[][] all = {{0, 1, 2}, {0, 2, 1}, {1, 0, 2}, {1, 2, 0}, {2, 0, 1}, {2, 1, 0}};
		return all[(int) Math.floorMod(CityHash.mix(chi.hashCode() * 31L + passo.ordinal() * 7L + domanda), 6L)];
	}

	/** Whether he is at the gate at an hour of a day: in the afternoon, not on Sundays. */
	static boolean alCancello(long day, double hour) {
		return CityCalendar.weekday(day) != 6 && !CityCalendar.solemn(day) && hour >= 15.5 && hour < 20.4;
	}
}
