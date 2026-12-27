package it.trapanimafia.quotidiano.studi;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * The booklet of a student (phase 32 [AD-29, AD-30]).
 *
 * @param iscritto since which day, −1 for never
 * @param lezioni  of each subject the lessons one has been to, a bit each
 * @param voti     the marks accepted
 * @param tesi     which thesis one has chosen, −1 for none
 * @param discute  on which day one defends it, −1 for no day yet
 * @param laurea   since which day one is a graduate, −1 for not yet; {@code finale} with which mark
 */
public record Studente(long iscritto, Map<String, Integer> lezioni, Map<String, Integer> voti, int tesi, long discute, long laurea, int finale) {
	static final Codec<Studente> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.optionalFieldOf("iscritto", -1L).forGetter(Studente::iscritto), Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("lezioni", Map.of()).forGetter(Studente::lezioni),
			Codec.unboundedMap(Codec.STRING, Codec.INT).optionalFieldOf("voti", Map.of()).forGetter(Studente::voti), Codec.INT.optionalFieldOf("tesi", -1).forGetter(Studente::tesi), Codec.LONG.optionalFieldOf("discute", -1L).forGetter(Studente::discute),
			Codec.LONG.optionalFieldOf("laurea", -1L).forGetter(Studente::laurea), Codec.INT.optionalFieldOf("finale", 0).forGetter(Studente::finale)).apply(i, Studente::new));
	static final Studente NESSUNO = new Studente(-1, Map.of(), Map.of(), -1, -1, -1, 0);

	public boolean studia() {
		return iscritto >= 0 && laurea < 0;
	}

	Studente iscrive(long day) {
		return new Studente(day, lezioni, voti, tesi, discute, laurea, finale);
	}

	boolean seguita(String subject, int lesson) {
		return (lezioni.getOrDefault(subject, 0) >> lesson & 1) == 1;
	}

	/** How many lessons of a subject one has been to. */
	int quante(String subject) {
		return Integer.bitCount(lezioni.getOrDefault(subject, 0));
	}

	/** The next lesson of a subject to go to, or −1. */
	int prossima(String subject) {
		for (int k = 0; k < Esame.LEZIONI; k++) {
			if (!seguita(subject, k)) {
				return k;
			}
		}
		return -1;
	}

	Studente segue(String subject, int lesson) {
		Map<String, Integer> next = new HashMap<>(lezioni);
		next.merge(subject, 1 << lesson, (a, b) -> a | b);
		return new Studente(iscritto, Map.copyOf(next), voti, tesi, discute, laurea, finale);
	}

	/** Whether one may sit down before the professor. */
	boolean pronto(String subject) {
		return studia() && !voti.containsKey(subject) && prossima(subject) < 0;
	}

	Studente accetta(String subject, int mark) {
		Map<String, Integer> next = new HashMap<>(voti);
		next.put(subject, mark);
		return new Studente(iscritto, lezioni, Map.copyOf(next), tesi, discute, laurea, finale);
	}

	boolean finiti() {
		return voti.size() >= Esame.MATERIE.size();
	}

	Studente sceglie(int thesis, long day) {
		return new Studente(iscritto, lezioni, voti, thesis, day, laurea, finale);
	}

	Studente proclamato(long day, int mark) {
		return new Studente(iscritto, lezioni, voti, tesi, discute, day, mark);
	}
}
