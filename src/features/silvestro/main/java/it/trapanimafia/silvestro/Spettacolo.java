package it.trapanimafia.silvestro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The show from the sea (phase 31 [CB-17, CB-40, CB-41]): six pictures and a finale, a minute and a half of who plays, always the same for everybody who looks, worked out by each screen from the number of the year. Shapes, colours and noise as
 * one sees them from the shore; who makes them, and with what, is the business of people with a licence, on a barge nobody goes near. Pure.
 */
public final class Spettacolo {
	/** A shot: when it opens, in ticks from the beginning; where, from the barge; which shape, how wide, its colours, how loud. */
	public record Tiro(int tick, double x, double y, double z, Forma forma, double largo, int colore, int altro, int botto) {
		/** When it leaves the water. */
		public int parte() {
			return Math.max(0, tick - SALE);
		}
	}

	/** How long one climbs; how long it all is. */
	public static final int SALE = 26, DURA = 1_800;
	/** When it begins after midnight: first one kisses who is near. */
	public static final int DOPO = 160;
	/** How much wider apart, higher and larger all of it is than it was drawn: as those of a real show are, that open a hundred metres up. */
	private static final double APRE = 1.2, ALTO = 1.32, LARGO = 1.55;
	/** The names of the pictures, for who reads the programme. */
	static final List<String> QUADRI = List.of("tramontana", "saline", "corallo", "palme", "stelle", "oro", "finale");
	private static final int[] MARE = {0x3E7FE0, 0x7FC4FF, 0xFFFFFF}, SALE_ROSA = {0xFFC8D8, 0xFFFFFF, 0x9AD8F2}, CORALLO = {0xFF5A4A, 0xFF8A6A, 0xFFD98A}, VERDE = {0x5AD08A, 0xC8F28A, 0xFFF0B0}, NOTTE = {0xFFFFFF, 0xD8C8FF, 0xFFE2A0},
			ORO = {0xFFD98A, 0xFFB347, 0xFFF4D0};

	private Spettacolo() {
	}

	/** All of it, in the order in which one sees it. */
	public static List<Tiro> di(long seed) {
		List<Tiro> out = new ArrayList<>();
		SplittableRandom r = new SplittableRandom(seed * 7_919 + 31);
		// the north wind on the sea: blue and white, wide apart, from one side to the other
		for (int k = 0; k < 16; k++) {
			out.add(tiro(r, 40 + k * 15, -44 + 88 * k / 15.0, 52 + 10 * Math.sin(k * 0.8), k % 3 == 0 ? Forma.DOPPIA : Forma.SFERA, 14, MARE, k, 3));
		}
		// the salt pans at sunset: low, pink, one mirrored in the other
		for (int k = 0; k < 12; k++) {
			for (int side : new int[] {-1, 1}) {
				out.add(tiro(r, 310 + k * 18, side * (10 + 4 * k), 34 + k % 3 * 4, Forma.PIOGGIA, 11, SALE_ROSA, k, 1));
			}
		}
		// coral: red branches that climb
		for (int k = 0; k < 14; k++) {
			out.add(tiro(r, 560 + k * 17, -30 + 60 * r.nextDouble(), 40 + 26 * k / 14.0, k % 2 == 0 ? Forma.CRISANTEMO : Forma.PALMA, 15, CORALLO, k, 3));
		}
		// palms, five by five
		for (int k = 0; k < 6; k++) {
			for (int n = -2; n <= 2; n++) {
				out.add(tiro(r, 820 + k * 38 + Math.abs(n) * 5, n * 18, 58 - Math.abs(n) * 7, Forma.PALMA, 16, VERDE, k + n + 2, n == 0 ? 4 : 2));
			}
		}
		// the sky of the islands: small stars that crackle, everywhere
		for (int k = 0; k < 40; k++) {
			out.add(tiro(r, 1_070 + k * 6, -52 + 104 * r.nextDouble(), 40 + 34 * r.nextDouble(), k % 4 == 0 ? Forma.ANELLO : Forma.CREPITA, 9 + 4 * r.nextDouble(), NOTTE, k, 1));
		}
		// gold that takes its time to come down
		for (int k = 0; k < 9; k++) {
			out.add(tiro(r, 1_330 + k * 22, -36 + 9 * k, 66 + 4 * Math.sin(k), Forma.SALICE, 22, ORO, k, 3));
		}
		// and all of it together
		for (int k = 0; k < 44; k++) {
			int[] own = new int[][] {MARE, CORALLO, VERDE, NOTTE, ORO}[k % 5];
			out.add(tiro(r, 1_560 + (int) (k * 4.4), -56 + 112 * r.nextDouble(), 38 + 40 * r.nextDouble(), Forma.values()[k % Forma.values().length], 13 + 8 * r.nextDouble(), own, k, k % 4 == 3 ? 4 : 3));
		}
		for (int n = -3; n <= 3; n++) {
			out.add(tiro(r, 1_768, n * 17, 74 - Math.abs(n) * 5, Forma.SALICE, 24, ORO, n + 3, 5));
		}
		out.sort(Comparator.comparingInt(Tiro::tick));
		return List.copyOf(out);
	}

	private static Tiro tiro(SplittableRandom r, int tick, double x, double y, Forma shape, double wide, int[] colours, int k, int loud) {
		return new Tiro(tick + r.nextInt(4), (x + r.nextDouble(-1.5, 1.5)) * APRE, (y + r.nextDouble(-1.5, 1.5)) * ALTO, r.nextDouble(-9, 9), shape, wide * LARGO, colours[Math.floorMod(k, colours.length)], colours[Math.floorMod(k + 1, colours.length)], loud);
	}

	/** Which picture is on so many ticks from the beginning; less than nothing before and after. */
	static int quadro(int tick) {
		int[] from = {0, 300, 550, 810, 1_060, 1_320, 1_550, DURA + 80};
		for (int k = 0; k + 1 < from.length; k++) {
			if (tick >= from[k] && tick < from[k + 1]) {
				return k;
			}
		}
		return -1;
	}
}
