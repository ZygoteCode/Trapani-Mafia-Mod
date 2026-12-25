package it.trapanimafia.usi.quartiere;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Tempo;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The lists of the school books (phase 22 [CO-33]): in the first days of September the queue reaches the corner; each class wants its own things, and two of the three piles on the counter are for somebody else. Pure. */
public final class Scolastica {
	/** The things a list may have: a subject and the year, exercise books, what one draws with. */
	static final List<String> LIBRI = List.of("antologia", "storia", "geografia", "scienze", "inglese", "matematica");
	static final List<String> QUADERNI = List.of("righe", "quadretti", "pentagramma"), ALTRO = List.of("compasso", "squadra", "pennarelli", "flauto");
	public static final int CLIENTI = 5;

	/** A pile: the year of the class, two books, one kind of exercise book, one thing more; by their place in the lists. */
	public record Pila(int classe, int primo, int secondo, int quaderno, int altro) {
	}

	private Scolastica() {
	}

	/** The days of the queue: September, before the middle. */
	public static boolean rientro(long day) {
		return Tempo.mese(day) == 9 && CityCalendar.weekday(day) != 6;
	}

	/** What a pupil asks for, and two piles that are wrong in one thing: the first is the right one. */
	public static List<Pila> lista(Random r) {
		int a = r.nextInt(LIBRI.size()), b = (a + 1 + r.nextInt(LIBRI.size() - 1)) % LIBRI.size();
		Pila good = new Pila(1 + r.nextInt(3), a, b, r.nextInt(QUADERNI.size()), r.nextInt(ALTRO.size()));
		List<Pila> out = new ArrayList<>(List.of(good));
		int first = r.nextInt(4);
		for (int k = 0; k < 2; k++) {
			switch ((first + k) % 4) {
				case 0 -> out.add(new Pila(good.classe % 3 + 1, a, b, good.quaderno, good.altro));
				case 1 -> {
					int c = a;
					while (c == a || c == b) {
						c = r.nextInt(LIBRI.size());
					}
					out.add(new Pila(good.classe, a, c, good.quaderno, good.altro));
				}
				case 2 -> out.add(new Pila(good.classe, a, b, (good.quaderno + 1) % QUADERNI.size(), good.altro));
				default -> out.add(new Pila(good.classe, a, b, good.quaderno, (good.altro + 1) % ALTRO.size()));
			}
		}
		return out;
	}
}
