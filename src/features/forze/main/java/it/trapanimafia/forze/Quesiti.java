package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.residents.gen.NameBank;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The sheets one has to answer in the barracks (phase 28 [FA-18…FA-22]): the lesson of the course, which is of the Constitution, of first aid, of reading a map; the talk with who commands, where no answer is wrong but some are worth more;
 * the examinations for the ranks; who comes to the gate and whether they are on the list; the four things to look at on a vehicle; the blankets to count. The same for the same person and day. Pure.
 */
final class Quesiti {
	private static final String K = "trapani_mafia.forze.quesito.";

	enum Serie {
		LEZIONE(3), ESAME(4), COLLOQUIO(3), ACCOGLIENZA(4), MANUTENZIONE(4), MAGAZZINO(3),
		/** Of the civil service: the talk with who runs the project, the four lessons, what the projects do ({@link QuesitiCivili}). */
		MOTIVI(3), COSTITUZIONE(4), DOVERI(4), ALLERTE(4), PROGETTO(4), MODULI(3), SCHEDE(4), TURISTI(3), COMPITI(3), SCADENZE(4), RACCONTO(3),
		/** Of the volunteers of the Protezione civile. */
		RADIO(4), POMPA(4), APPELLO(3), VEDETTA(3),
		/** Of the sea: the echo sounder, the places one sees from the bridge, the fish on the ruler ({@link QuesitiMare}). */
		FONDALE(2), ORIZZONTE(2), PESCA(4),
		/** Before one takes a place at the range: what the board on the wall says ({@link Tiro}). */
		REGOLE(3),
		/** What one finds going round the fields ({@link QuesitiCampi}). */
		DANNI(4),
		/** Of the two courses, for the sky and for the sea ({@link QuesitiCorso}). */
		CIELO(4), STRUMENTI(4), VENTI(4), NODI(3), CARTA(3), GUARDIA(3);

		final int quante;

		Serie(int many) {
			quante = many;
		}

		String id() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** One question: what is asked, a drawing or null, what one can answer and what each answer is worth, from 0 to 2. */
	record Domanda(List<Component> testo, Disegno disegno, List<Component> risposte, int[] vale) {
	}

	/** Which answer is the right one to each question of the lessons ("lezione.N", answers ".1" to ".3"), and of the examinations. */
	static final int[] LEZIONE = {2, 1, 3, 1, 2, 3, 2, 1, 3, 2, 1, 3, 2, 1, 3, 2, 1, 3}, ESAME = {2, 3, 1, 2, 3, 1, 2, 1, 3, 2}, REGOLE = {1, 3, 2, 1, 2, 3};
	/** What the answers of the talk are worth. */
	static final int[][] COLLOQUIO = {{1, 2, 0}, {2, 0, 1}, {0, 2, 1}, {1, 2, 0}, {2, 1, 0}, {0, 1, 2}, {2, 0, 1}, {1, 0, 2}};

	private Quesiti() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** The n-th of a series for a seed: never the same twice in it. */
	static int pesca(int many, long seed, int n) {
		List<Integer> left = new ArrayList<>();
		for (int k = 0; k < many; k++) {
			left.add(k);
		}
		int out = 0;
		for (int k = 0; k <= n; k++) {
			out = left.remove((int) Math.floorMod(CityHash.mix(seed ^ k * 104_729L), (long) left.size()));
		}
		return out;
	}

	static Domanda scritta(String serie, int which, int[] worth) {
		List<Component> answers = new ArrayList<>();
		for (int k = 1; k <= 3; k++) {
			answers.add(t(serie + "." + which + "." + k));
		}
		return new Domanda(List.of(t(serie + "." + which)), null, answers, worth);
	}

	static int[] una(int right) {
		int[] worth = new int[3];
		worth[right] = 2;
		return worth;
	}

	static Domanda di(Serie s, long seed, int n) {
		SplittableRandom rng = new SplittableRandom(CityHash.mix(seed * 31 + n * 7919L + s.ordinal()));
		return switch (s) {
			case LEZIONE -> {
				int q = pesca(LEZIONE.length, seed, n);
				yield scritta("lezione", q, una(LEZIONE[q] - 1));
			}
			case ESAME -> {
				int q = pesca(ESAME.length, seed, n);
				yield scritta("esame", q, una(ESAME[q] - 1));
			}
			case COLLOQUIO -> {
				int q = pesca(COLLOQUIO.length, seed, n);
				yield scritta("colloquio", q, COLLOQUIO[q]);
			}
			case REGOLE -> {
				int q = pesca(REGOLE.length, seed, n);
				yield scritta("regole", q, una(REGOLE[q] - 1));
			}
			case DANNI -> QuesitiCampi.di(seed, n);
			case CIELO, STRUMENTI, VENTI, NODI, CARTA, GUARDIA -> QuesitiCorso.di(s, seed, n, rng);
			case ACCOGLIENZA -> arrivo(rng);
			case MANUTENZIONE -> controllo(n, rng);
			case MAGAZZINO -> conta(rng);
			case FONDALE, ORIZZONTE, PESCA -> QuesitiMare.di(s, seed, n, rng);
			default -> QuesitiCivili.di(s, seed, n, rng);
		};
	}

	/** What somebody says to an answer, where no answer is simply wrong: its key, or null. */
	static String risposta(Serie s, long seed, int n, int which) {
		return s == Serie.COLLOQUIO ? K + "colloquio." + pesca(COLLOQUIO.length, seed, n) + ".dice." + (which + 1) : s == Serie.MOTIVI ? K + "motivi." + pesca(QuesitiCivili.MOTIVI.length, seed, n) + ".dice." + (which + 1) : null;
	}

	/** Somebody at the gate: on the list at that hour, on the list for later, or not on it at all. */
	private static Domanda arrivo(SplittableRandom rng) {
		int how = rng.nextInt(3), trade = rng.nextInt(5);
		String name = NameBank.surname(rng), other = NameBank.surname(rng);
		while (other.equals(name)) {
			other = NameBank.surname(rng);
		}
		double now = 9 + rng.nextInt(12) * 0.25, written = how == 1 ? now + 1.5 + rng.nextInt(3) * 0.5 : now;
		Component job = t("accoglienza.chi." + trade);
		return new Domanda(List.of(t("accoglienza.lista", how == 2 ? other : name, job, CityCalendar.clock(written)), t("accoglienza.davanti", name, job, CityCalendar.clock(now))), null, List.of(t("accoglienza.passa"), t("accoglienza.aspetta"), t("accoglienza.chiama")), una(how));
	}

	/** What there is to look at on a vehicle that has come back: the oil, a tyre, the lamps, the water; well or not. */
	private static Domanda controllo(int n, SplittableRandom rng) {
		boolean good = rng.nextBoolean();
		Disegno d = new Disegno(64);
		switch (n) {
			case 0 -> { // the dipstick, the two marks, the wet part
				int wet = good ? 92 + rng.nextInt(22) : 60 + rng.nextInt(16);
				d.pieno(20, 28, 160, 36, 0xB8BEC2).pieno(20, 28, 20 + wet, 36, 0x7A5A1E).pieno(104, 22, 106, 42, 0x2C3033).pieno(140, 22, 142, 42, 0x2C3033).scritta(105, 12, "MIN", 0x2C3033).scritta(141, 12, "MAX", 0x2C3033).pieno(8, 24, 20, 40, 0xD9A13A);
			}
			case 1 -> { // the gauge: the green arc, the needle
				double a = Math.toRadians(good ? 60 + rng.nextInt(60) : rng.nextBoolean() ? 8 + rng.nextInt(30) : 142 + rng.nextInt(30));
				d.pieno(50, 6, 130, 62, 0xF2F0E8).cornice(50, 6, 130, 62, 0x2C3033);
				for (int k = 0; k <= 18; k++) {
					double b = Math.toRadians(k * 10);
					int x = 90 - (int) Math.round(Math.cos(b) * 32), y = 54 - (int) Math.round(Math.sin(b) * 38);
					d.pieno(x - 2, y - 2, x + 2, y + 2, k >= 5 && k <= 13 ? 0x3F8A4B : 0xC0392B);
				}
				d.linea(0x1B1B1B, 90, 54, 90 - (int) Math.round(Math.cos(a) * 26), 54 - (int) Math.round(Math.sin(a) * 31)).pieno(88, 52, 93, 57, 0x1B1B1B);
			}
			case 2 -> { // six lamps, one of them perhaps out
				int out = good ? -1 : rng.nextInt(6);
				for (int k = 0; k < 6; k++) {
					int x = 24 + 26 * k;
					d.pieno(x - 9, 20, x + 9, 44, 0x3A3F42).pieno(x - 6, 24, x + 6, 40, k == out ? 0x5C6063 : k % 5 == 0 ? 0xF0A83A : k < 3 ? 0xFFF3B8 : 0xD8432F);
				}
			}
			default -> { // the water in its glass
				int high = good ? 26 + rng.nextInt(10) : 44 + rng.nextInt(8);
				d.pieno(66, 8, 114, 60, 0xDDE6EA).pieno(68, high, 112, 58, 0x5AA9C8).linea(0x2C3033, 60, 24, 72, 24).linea(0x2C3033, 60, 42, 72, 42).parola(118, 20, "MAX", 0x2C3033).parola(118, 38, "MIN", 0x2C3033).cornice(66, 8, 114, 60, 0x2C3033);
			}
		}
		return new Domanda(List.of(t("manutenzione." + n)), d, List.of(t("manutenzione.bene"), t("manutenzione.male")), good ? new int[] {2, 0} : new int[] {0, 2});
	}

	/** Shelves of crates, some of them empty: how many blankets. */
	static Domanda conta(SplittableRandom rng) {
		int each = new int[] {6, 8, 10, 12}[rng.nextInt(4)], wide = 5 + rng.nextInt(3), gone = 1 + rng.nextInt(4), all = wide * 2;
		Disegno d = new Disegno(64);
		List<Integer> empty = new ArrayList<>();
		while (empty.size() < gone) {
			int k = rng.nextInt(all);
			if (!empty.contains(k)) {
				empty.add(k);
			}
		}
		for (int k = 0; k < all; k++) {
			int x = 90 - wide * 11 + k % wide * 22, y = 6 + k / wide * 28;
			if (empty.contains(k)) {
				d.cornice(x, y, x + 18, y + 22, 0x8A8F92);
			} else {
				d.pieno(x, y, x + 18, y + 22, 0x66704A).pieno(x, y + 6, x + 18, y + 8, 0x4C5437).scritta(x + 9, y + 11, String.valueOf(each), 0xF4F1E6);
			}
		}
		int right = (all - gone) * each, a = all * each, b = right + (rng.nextBoolean() ? each : -each);
		if (a == b) {
			b = right - each;
		}
		int[] three = {right, a, b};
		int turn = rng.nextInt(3);
		List<Component> answers = new ArrayList<>();
		int[] worth = new int[3];
		for (int k = 0; k < 3; k++) {
			int v = three[(k + turn) % 3];
			answers.add(t("magazzino.quante", v));
			worth[k] = v == right ? 2 : 0;
		}
		return new Domanda(List.of(t("magazzino", each)), d, answers, worth);
	}

	/** From the points of a series to how it went: 2 well, 1 so and so, 0 badly. */
	static int voto(Serie s, int points) {
		return points >= s.quante * 2 - 1 ? 2 : points >= s.quante ? 1 : 0;
	}
}
