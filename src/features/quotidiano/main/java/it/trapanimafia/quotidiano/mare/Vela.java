package it.trapanimafia.quotidiano.mare;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A sail boat on a sheet of paper (phase 32 [AD-40]): a stretch of sea, a wind, two or three buoys, and at every move one says where the bow goes. Against the wind one stops; close to it one goes slowly, with it on the side fast, before it so so. So
 * that whoever has to go where the wind comes from learns by themselves that one goes there by zigzags. How few moves it can be done in is worked out, not guessed. Pure.
 */
public final class Vela {
	/** How large the sea is; how near a buoy one has to go, how near the start at the end. */
	public static final int LARGO = 180, ALTO = 104;
	static final double BOA = 10, ARRIVO = 12;
	/** By how many eighths of a turn the bow is off the wind: how far one goes in a move. */
	static final double[] PASSO = {0, 13, 19, 21, 15};
	private static final double[] DX = {0, Math.sqrt(0.5), 1, Math.sqrt(0.5), 0, -Math.sqrt(0.5), -1, -Math.sqrt(0.5)}, DZ = {-1, -Math.sqrt(0.5), 0, Math.sqrt(0.5), 1, Math.sqrt(0.5), 0, -Math.sqrt(0.5)};

	/**
	 * @param vento from where it blows, in eighths of a turn from the north; {@code gira} at which move it turns by one eighth, 0 never
	 * @param via   where one starts and comes back; {@code boe} the buoys in their order
	 */
	public record Campo(int vento, int gira, int[] via, int[][] boe) {
	}

	/** The three lessons: with the wind on the side, against it, and with a wind that changes its mind. */
	public static final List<Campo> LEZIONI = List.of(new Campo(0, 0, new int[] {24, 60}, new int[][] {{150, 60}}), new Campo(0, 0, new int[] {90, 88}, new int[][] {{90, 22}}),
			new Campo(7, 5, new int[] {30, 84}, new int[][] {{48, 26}, {150, 30}, {140, 82}}));

	public final Campo campo;
	/** Where one has been, the start first. */
	public final List<double[]> scia = new ArrayList<>();
	public int boa, mosse;
	public int prua = -1;

	public Vela(Campo c) {
		campo = c;
		scia.add(new double[] {c.via[0], c.via[1]});
	}

	/** From where the wind blows at a move. */
	static int vento(Campo c, int move) {
		return c.gira > 0 && move >= c.gira ? (c.vento + 1) % 8 : c.vento;
	}

	/** How many eighths off the wind a heading is, 0 to 4. */
	static int andatura(int heading, int wind) {
		int a = Math.floorMod(heading - wind, 8);
		return Math.min(a, 8 - a);
	}

	/** Where one is after a move from a point: against the wind one goes back a little. */
	static double[] va(Campo c, double x, double z, int heading, int move) {
		int wind = vento(c, move), a = andatura(heading, wind);
		double far = a == 0 ? -3 : PASSO[a];
		return new double[] {Math.clamp(x + DX[heading] * far, 4, LARGO - 4), Math.clamp(z + DZ[heading] * far, 4, ALTO - 4)};
	}

	/** The next thing to go round, or the start again. */
	private static int[] meta(Campo c, int buoy) {
		return buoy < c.boe.length ? c.boe[buoy] : c.via;
	}

	/** Which buoy is next after a leg from a point to another: one leg may do for more than one. */
	static int passa(Campo c, int buoy, double[] from, double[] to) {
		int n = buoy;
		while (n <= c.boe.length) {
			int[] m = meta(c, n);
			if (lontano(m[0], m[1], from, to) > (n < c.boe.length ? BOA : ARRIVO)) {
				break;
			}
			n++;
		}
		return n;
	}

	private static double lontano(double x, double z, double[] a, double[] b) {
		double dx = b[0] - a[0], dz = b[1] - a[1], n = dx * dx + dz * dz, t = n < 1e-9 ? 0 : Math.clamp(((x - a[0]) * dx + (z - a[1]) * dz) / n, 0, 1);
		return Math.hypot(a[0] + dx * t - x, a[1] + dz * t - z);
	}

	public double[] qui() {
		return scia.getLast();
	}

	public int vento() {
		return vento(campo, mosse);
	}

	public boolean finita() {
		return boa > campo.boe.length;
	}

	/** The bow goes there, and the boat with it. @return how many eighths off the wind it was */
	public int governa(int heading) {
		int a = andatura(heading, vento());
		double[] from = qui(), to = va(campo, from[0], from[1], heading, mosse);
		boa = passa(campo, boa, from, to);
		scia.add(to);
		mosse++;
		prua = heading;
		return a;
	}

	/** In how few moves it can be done: all the ways at once, move by move. */
	public static int minimo(Campo c) {
		record Dove(int x, int z, int boa) {
		}
		record Punto(double x, double z, int boa) {
		}
		List<Punto> now = List.of(new Punto(c.via[0], c.via[1], 0));
		Set<Dove> been = new HashSet<>();
		for (int move = 0; move < 60; move++) {
			List<Punto> next = new ArrayList<>();
			for (Punto p : now) {
				for (int h = 0; h < 8; h++) {
					double[] to = va(c, p.x, p.z, h, move);
					int buoy = passa(c, p.boa, new double[] {p.x, p.z}, to);
					if (buoy > c.boe.length) {
						return move + 1;
					}
					if (been.add(new Dove((int) Math.round(to[0] / 2.5), (int) Math.round(to[1] / 2.5), buoy * 100 + (c.gira > 0 && move + 1 >= c.gira ? 1 : 0)))) {
						next.add(new Punto(to[0], to[1], buoy));
					}
				}
			}
			now = next;
		}
		return 60;
	}
}
