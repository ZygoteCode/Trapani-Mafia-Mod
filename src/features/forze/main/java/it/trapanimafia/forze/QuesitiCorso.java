package it.trapanimafia.forze;

import it.trapanimafia.forze.Quesiti.Domanda;
import it.trapanimafia.realestate.compra.Disegno;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static it.trapanimafia.forze.Quesiti.t;

/**
 * The sheets of the two courses (phase 28 [FA-49]): of the sky, which is common sense; of the instruments as the game draws them; of the winds, of the knots, of a made-up chart with a rock on it, of the lamps of a boat one meets at night. Things
 * one knows from a pier; nothing one could fly or sail by. Pure.
 */
final class QuesitiCorso {
	/** Which answer is right to each of those of the sky, and of the knots. */
	static final int[] CIELO = {2, 1, 3, 2, 1, 3, 2, 1}, NODI = {1, 3, 2, 1, 2, 3};
	private static final int INK = 0x1E2124, PAPER = 0xF3EFE2, SEA = 0x9CC4D8, LAND = 0xD8C79A;
	/** The eight winds, from the north round by the east. */
	static final String[] VENTI = {"tramontana", "grecale", "levante", "scirocco", "ostro", "libeccio", "ponente", "maestrale"};

	private QuesitiCorso() {
	}

	static Domanda di(Quesiti.Serie s, long seed, int n, SplittableRandom rng) {
		return switch (s) {
			case CIELO -> {
				int q = Quesiti.pesca(CIELO.length, seed, n);
				yield Quesiti.scritta("cielo", q, Quesiti.una(CIELO[q] - 1));
			}
			case NODI -> nodo(Quesiti.pesca(NODI.length, seed, n));
			case STRUMENTI -> strumento(n, rng);
			case VENTI -> vento(Quesiti.pesca(VENTI.length, seed, n), rng);
			case CARTA -> carta(Quesiti.pesca(3, seed, n));
			default -> lampada(Quesiti.pesca(4, seed, n));
		};
	}

	/** The right one among three, wherever it falls. */
	private static Domanda tre(List<Component> text, Disegno d, Component right, Component b, Component c, SplittableRandom rng) {
		List<Component> all = new ArrayList<>(List.of(b, c));
		int at = rng.nextInt(3);
		all.add(at, right);
		return new Domanda(text, d, all, Quesiti.una(at));
	}

	/** Four dials: how high, which way, how it lies, how much is left. */
	private static Domanda strumento(int n, SplittableRandom rng) {
		Disegno d = new Disegno(64);
		return switch (n) {
			case 0 -> { // a ladder of hundreds with a pointer
				int high = 2 + rng.nextInt(7);
				d.pieno(60, 2, 120, 62, 0x20262C);
				for (int k = 0; k <= 10; k++) {
					int y = 58 - k * 5;
					d.pieno(66, y, k % 5 == 0 ? 82 : 76, y + 1, 0xE8F2D8);
					if (k % 5 == 0) {
						d.parola(86, y + 1, String.valueOf(k * 100), 0xE8F2D8);
					}
				}
				int y = 58 - high * 5;
				d.poligono(0xE07B2C, 48, y - 4, 64, y, 48, y + 5);
				yield tre(List.of(t("strumenti.quota")), d, t("strumenti.metri", high * 100), t("strumenti.metri", (high + 2) * 100), t("strumenti.metri", Math.max(0, high - 1) * 100 + 50), rng);
			}
			case 1 -> { // the compass seen from above
				int way = rng.nextInt(4);
				d.poligono(0x20262C, ottagono(90, 32, 30));
				String[] names = {"N", "E", "S", "O"};
				for (int k = 0; k < 4; k++) {
					double a = Math.toRadians(90 * (k - way));
					d.scritta(90 + (int) Math.round(Math.sin(a) * 21), 28 - (int) Math.round(Math.cos(a) * 21), names[k], k == 0 ? 0xE07B2C : 0xE8F2D8);
				}
				d.poligono(0xF2C14E, 90, 22, 97, 44, 90, 39, 83, 44);
				yield tre(List.of(t("strumenti.bussola")), d, t("strumenti.verso." + way), t("strumenti.verso." + (way + 2) % 4), t("strumenti.verso." + (way + 1) % 4), rng);
			}
			case 2 -> { // the horizon, leaning
				int lean = rng.nextInt(3) - 1;
				int dy = lean * 13;
				d.pieno(50, 2, 130, 62, 0x6FA8D8).poligono(0x8A6A46, 50, 32 + dy, 130, 32 - dy, 130, 62, 50, 62).linea(0xF4F1E6, 50, 32 + dy, 130, 32 - dy).pieno(66, 31, 84, 34, 0xF2C14E).pieno(96, 31, 114, 34, 0xF2C14E).pieno(88, 30, 92, 34, 0xF2C14E).cornice(50, 2, 130, 62, INK);
				yield tre(List.of(t("strumenti.orizzonte")), d, t("strumenti.ala." + (lean + 1)), t("strumenti.ala." + (lean + 2) % 3), t("strumenti.ala." + (lean + 3) % 3), rng);
			}
			default -> { // the tank
				int left = 1 + rng.nextInt(3);
				d.pieno(40, 22, 140, 42, 0x20262C).pieno(43, 25, 43 + 94 * left / 4, 39, left == 1 ? 0xC2392E : 0x5E9A4A).cornice(40, 22, 140, 42, 0xB8BEC2);
				for (int k = 1; k < 4; k++) {
					d.pieno(43 + 94 * k / 4, 19, 44 + 94 * k / 4, 45, 0x6E767B);
				}
				yield new Domanda(List.of(t("strumenti.serbatoio")), d, List.of(t("strumenti.rientro"), t("strumenti.continuo"), t("strumenti.busso")), Quesiti.una(left == 1 ? 0 : 1));
			}
		};
	}

	private static int[] ottagono(int cx, int cy, int r) {
		int[] out = new int[32];
		for (int k = 0; k < 16; k++) {
			double a = Math.PI * k / 8;
			out[2 * k] = cx + (int) Math.round(Math.cos(a) * r);
			out[2 * k + 1] = cy + (int) Math.round(Math.sin(a) * r);
		}
		return out;
	}

	/** The rose with an arrow that comes from one of its points. */
	private static Domanda vento(int from, SplittableRandom rng) {
		Disegno d = new Disegno(74);
		int cy = 37;
		d.pieno(0, 0, 180, 74, SEA).poligono(PAPER, ottagono(90, cy, 33));
		for (int k = 0; k < 8; k++) {
			double a = Math.toRadians(45 * k), b = a + 0.24, c = a - 0.24;
			int r = k % 2 == 0 ? 22 : 14;
			d.poligono(k % 2 == 0 ? 0x7C8A92 : 0xB9C2C6, 90, cy, 90 + (int) Math.round(Math.sin(b) * 9), cy - (int) Math.round(Math.cos(b) * 9), 90 + (int) Math.round(Math.sin(a) * r), cy - (int) Math.round(Math.cos(a) * r), 90 + (int) Math.round(Math.sin(c) * 9), cy - (int) Math.round(Math.cos(c) * 9));
		}
		d.scritta(90, 13, "N", INK);
		double a = Math.toRadians(45 * from), sx = Math.sin(a), sy = -Math.cos(a);
		int x0 = 90 + (int) Math.round(sx * 58), y0 = cy + (int) Math.round(sy * 36), x1 = 90 + (int) Math.round(sx * 30), y1 = cy + (int) Math.round(sy * 22);
		d.linea(0xC2392E, x0, y0, x1, y1).linea(0xC2392E, x0 + 1, y0, x1 + 1, y1).pieno(x1 - 3, y1 - 3, x1 + 4, y1 + 4, 0xC2392E);
		return tre(List.of(t("venti")), d, t("venti." + VENTI[from]), t("venti." + VENTI[(from + 4) % 8]), t("venti." + VENTI[(from + (rng.nextBoolean() ? 2 : 6)) % 8]), rng);
	}

	/** What a knot is for, with a piece of rope. */
	private static Domanda nodo(int q) {
		Disegno d = new Disegno(40);
		int rope = 0xC9A46C, dark = 0x9A744A;
		d.pieno(0, 0, 180, 40, 0x3D5A66);
		for (int k = 0; k < 26; k++) {
			double a = k / 25.0, x = 20 + 140 * a, y = 20 + (q % 2 == 0 ? 9 : 6) * Math.sin(a * Math.PI * (2 + q % 3));
			d.pieno((int) x - 3, (int) y - 3, (int) x + 4, (int) y + 3, k % 2 == 0 ? rope : dark);
		}
		d.cornice(0, 0, 180, 40, INK);
		Domanda w = Quesiti.scritta("nodi", q, Quesiti.una(NODI[q] - 1));
		return new Domanda(w.testo(), d, w.risposte(), w.vale());
	}

	/** A made-up piece of coast: a harbour, a lighthouse, a rock under the water; three ways out, one of them clear of the rock. */
	private static Domanda carta(int good) {
		Disegno d = new Disegno(80);
		int n = 0;
		d.pieno(0, 0, 180, 80, 0xD4E7EE).poligono(LAND, 0, 0, 34, 0, 30, 18, 40, 30, 28, 42, 36, 60, 24, 80, 0, 80).poligono(LAND, 180, 80, 146, 80, 152, 66, 180, 58);
		d.pieno(26, 34, 40, 40, 0x8C8C88);
		int[] ends = {12, 40, 68};
		for (int k = 0; k < 3; k++) {
			int y = ends[k];
			d.linea(k == 0 ? 0xC2392E : k == 1 ? 0x2F5C9A : 0x2F6B3A, 42, 37, 90, (37 + y) / 2 + (k - 1) * 6, 168, y);
			d.scritta(172, y - 4, String.valueOf((char) ('A' + k)), INK);
			if (k != good) { // a rock on the way
				int x = 96 + n++ * 24, at = (int) Math.round(((37 + y) / 2.0 + (k - 1) * 6) + (y - ((37 + y) / 2.0 + (k - 1) * 6)) * (x - 90) / 78.0);
				d.poligono(0x6E767B, x - 7, at + 5, x - 3, at - 5, x + 2, at - 2, x + 7, at + 5).pieno(x - 9, at + 5, x + 9, at + 6, 0xFFFFFF);
			}
		}
		d.pieno(18, 20, 22, 32, 0xF4F1E6).pieno(17, 17, 23, 20, 0xC2392E).cornice(0, 0, 180, 80, INK);
		return new Domanda(List.of(t("carta")), d, List.of(t("carta.0"), t("carta.1"), t("carta.2")), Quesiti.una(good));
	}

	/** The lamps of a boat at night: both sides seen, one, the other, or the one behind. */
	private static Domanda lampada(int q) {
		Disegno d = new Disegno(56);
		int red = 0xE0403A, green = 0x3FC06A, white = 0xFFF6D8;
		d.pieno(0, 0, 180, 34, 0x101A2E).pieno(0, 34, 180, 56, 0x0B1422);
		for (int[] s : new int[][] {{12, 6}, {40, 14}, {150, 8}, {166, 20}, {118, 4}}) {
			d.pieno(s[0], s[1], s[0] + 1, s[1] + 1, 0xB8C4D8);
		}
		if (q != 3) {
			d.pieno(89, 10, 92, 13, white);
		}
		if (q == 0) {
			d.pieno(78, 26, 83, 31, green).pieno(98, 26, 103, 31, red).pieno(78, 36, 83, 38, 0x1F6B3A).pieno(98, 36, 103, 38, 0x7A2420);
		} else if (q == 1) {
			d.pieno(74, 26, 79, 31, red).pieno(74, 36, 79, 38, 0x7A2420);
		} else if (q == 2) {
			d.pieno(102, 26, 107, 31, green).pieno(102, 36, 107, 38, 0x1F6B3A);
		} else {
			d.pieno(88, 24, 93, 29, white).pieno(88, 36, 93, 38, 0x8C8470);
		}
		return new Domanda(List.of(t("guardia")), d.cornice(0, 0, 180, 56, INK), List.of(t("guardia.verso"), t("guardia.via"), t("guardia.traverso")), Quesiti.una(q == 0 ? 0 : q == 3 ? 1 : 2));
	}
}
