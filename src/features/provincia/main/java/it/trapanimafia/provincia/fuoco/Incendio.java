package it.trapanimafia.provincia.fuoco;

import java.util.Arrays;
import java.util.SplittableRandom;

/**
 * A fire in the open country (phase 20 [PV-15], phase 26 [VF-6, VF-11, VF-12]): a square of ninety-six cells a side, four blocks each, every one with what there is to burn in
 * it, sound, burning, burnt or wetted. It goes with the wind and uphill, faster in the dry; it jumps a little ahead with the embers; it slows down at night and ends by itself,
 * always. Where there is nothing to burn (houses, streets, water, ploughed land) it never enters. No block of the world is touched by it: what one sees is laid over.
 * Pure: the same seed and the same help give the same fire.
 */
public final class Incendio {
	public static final int CELL = 4, SIDE = 96, EXTENT = CELL * SIDE;
	public static final byte SANA = 0, ACCESA = 1, BRUCIATA = 2, BAGNATA = 3;
	/** How many steps it can last at most; after how many it begins to tire. */
	static final int MOST = 260, TIRED = 46;
	/** The ticks of a step. */
	public static final int PASSO = 100;

	public final int id, x0, z0;
	public final String comune;
	/** What there is to burn, 0 to 100, and how high the ground is, by cell. */
	private final byte[] fuel;
	private final short[] high;
	public final byte[] state = new byte[SIDE * SIDE];
	/** For how many steps a burning cell still burns, a wet one stays wet. */
	private final byte[] left = new byte[SIDE * SIDE];
	private final double wx, wz, dry;
	/** How much longer it lasts than an ordinary one: 1, or more for a great fire in the woods. */
	private final double forte;
	private final SplittableRandom rng;
	public int passi;
	/** Where it has begun, in blocks: the first cell that was lit. */
	public int ox, oz;
	private int burning, burnt;

	/**
	 * @param dry how dry it is: 0.5 on a day after the rain, 1 in the summer, more with the scirocco
	 */
	public Incendio(int id, String comune, int x0, int z0, byte[] fuel, short[] high, double wx, double wz, double dry, long seed) {
		this(id, comune, x0, z0, fuel, high, wx, wz, dry, seed, 1);
	}

	public Incendio(int id, String comune, int x0, int z0, byte[] fuel, short[] high, double wx, double wz, double dry, long seed, double forte) {
		this.id = id;
		this.comune = comune;
		this.x0 = x0;
		this.z0 = z0;
		this.fuel = fuel;
		this.high = high;
		this.wx = wx;
		this.wz = wz;
		this.dry = dry;
		this.forte = forte;
		this.rng = new SplittableRandom(seed);
	}

	private static int at(int c, int r) {
		return r * SIDE + c;
	}

	/** The cell of a point, or -1 out of the square. */
	public int cell(double x, double z) {
		int c = (int) Math.floor((x - x0) / CELL), r = (int) Math.floor((z - z0) / CELL);
		return c < 0 || r < 0 || c >= SIDE || r >= SIDE ? -1 : at(c, r);
	}

	/** The middle of a cell, in blocks: {x, z}. */
	public double[] middle(int cell) {
		return new double[] {x0 + (cell % SIDE + 0.5) * CELL, z0 + (cell / SIDE + 0.5) * CELL};
	}

	/** Sets a cell on fire. @return false where there is nothing to burn, or no more */
	public boolean accendi(int cell) {
		if (cell < 0 || state[cell] != SANA || fuel[cell] <= 0) {
			return false;
		}
		if (passi == 0 && burning == 0) {
			ox = (int) middle(cell)[0];
			oz = (int) middle(cell)[1];
		}
		state[cell] = ACCESA;
		burning++;
		// grass is gone in a moment, a wood takes its time
		left[cell] = (byte) (fuel[cell] >= 88 ? rng.nextInt(5, 10) : fuel[cell] >= 76 ? rng.nextInt(9, 18) : rng.nextInt(3, 7));
		return true;
	}

	/** A step: what burns catches what is beside it, and burns out. */
	public void passo(boolean night) {
		passi++;
		double tired = passi < TIRED * forte ? 1 : Math.pow(0.972, passi - TIRED * forte), hour = night ? 0.5 : 1;
		int[] now = new int[burning];
		int n = 0;
		for (int i = 0; i < state.length && n < now.length; i++) {
			if (state[i] == ACCESA) {
				now[n++] = i;
			}
		}
		for (int k = 0; k < n; k++) {
			int i = now[k], c = i % SIDE, r = i / SIDE;
			for (int dr = -1; dr <= 1; dr++) {
				for (int dc = -1; dc <= 1; dc++) {
					int nc = c + dc, nr = r + dr;
					if (dc == 0 && dr == 0 || nc < 0 || nr < 0 || nc >= SIDE || nr >= SIDE) {
						continue;
					}
					int o = at(nc, nr);
					if (state[o] != SANA || fuel[o] <= 0) {
						continue;
					}
					double len = dc != 0 && dr != 0 ? 1.414 : 1, with = (dc * wx + dr * wz) / len, climb = Math.clamp((high[o] - high[i]) / (CELL * len), -1.2, 1.5);
					double p = 0.115 * fuel[o] / 100 * dry * hour * tired * Math.exp(1.35 * with) * Math.exp(0.75 * climb) / len;
					if (rng.nextDouble() < Math.min(0.85, p)) {
						accendi(o);
					}
				}
			}
			// an ember, with the wind
			double strength = Math.hypot(wx, wz);
			if (strength > 0.5 && rng.nextDouble() < 0.004 * dry * hour * tired) {
				int far = rng.nextInt(3, 8);
				accendi(cell(x0 + (c + 0.5 + wx / strength * far + rng.nextDouble(-1.5, 1.5)) * CELL, z0 + (r + 0.5 + wz / strength * far + rng.nextDouble(-1.5, 1.5)) * CELL));
			}
			if (--left[i] <= 0 || passi >= MOST * Math.min(1.6, forte)) {
				state[i] = BRUCIATA;
				burning--;
				burnt++;
			}
		}
		for (int i = 0; i < state.length; i++) {
			if (state[i] == BAGNATA && --left[i] <= 0) {
				state[i] = SANA;
			}
		}
	}

	/** Water, or a beater, round a point: puts out what burns there and wets what does not, for some steps. @return how many cells it put out */
	public int bagna(double x, double z, double radius, int steps) {
		int out = 0, c0 = (int) Math.floor((x - radius - x0) / CELL), r0 = (int) Math.floor((z - radius - z0) / CELL), c1 = (int) Math.floor((x + radius - x0) / CELL), r1 = (int) Math.floor((z + radius - z0) / CELL);
		for (int r = Math.max(0, r0); r <= Math.min(SIDE - 1, r1); r++) {
			for (int c = Math.max(0, c0); c <= Math.min(SIDE - 1, c1); c++) {
				int i = at(c, r);
				double[] m = middle(i);
				if (Math.hypot(m[0] - x, m[1] - z) > radius + CELL * 0.3) {
					continue;
				}
				if (state[i] == ACCESA) {
					state[i] = BRUCIATA;
					burning--;
					burnt++;
					out++;
				} else if (state[i] == SANA && fuel[i] > 0) {
					state[i] = BAGNATA;
					left[i] = (byte) Math.min(120, steps);
				}
			}
		}
		return out;
	}

	/** The burning cell nearest to a point, or -1. */
	public int vicina(double x, double z) {
		int best = -1;
		double least = Double.MAX_VALUE;
		for (int i = 0; i < state.length; i++) {
			if (state[i] == ACCESA) {
				double[] m = middle(i);
				double d = Math.hypot(m[0] - x, m[1] - z);
				if (d < least) {
					least = d;
					best = i;
				}
			}
		}
		return best;
	}

	/** The middle of what burns, or of what has burnt when nothing does any more: {x, z}. */
	public double[] cuore() {
		byte what = burning > 0 ? ACCESA : BRUCIATA;
		double x = 0, z = 0;
		int n = 0;
		for (int i = 0; i < state.length; i++) {
			if (state[i] == what) {
				double[] m = middle(i);
				x += m[0];
				z += m[1];
				n++;
			}
		}
		return n == 0 ? new double[] {x0 + EXTENT / 2.0, z0 + EXTENT / 2.0} : new double[] {x / n, z / n};
	}

	/** The head of the fire: the burning cell farthest with the wind. */
	public double[] testa() {
		int best = -1;
		double most = -Double.MAX_VALUE;
		for (int i = 0; i < state.length; i++) {
			if (state[i] == ACCESA) {
				double v = (i % SIDE) * wx + (i / SIDE) * wz + high[i] * 0.05;
				if (v > most) {
					most = v;
					best = i;
				}
			}
		}
		return best < 0 ? cuore() : middle(best);
	}

	public int accese() {
		return burning;
	}

	public int bruciate() {
		return burnt;
	}

	/** What has burnt, in hectares: a block is a metre. */
	public double ettari() {
		return (burnt + burning) * CELL * CELL / 10_000.0;
	}

	public boolean finito() {
		return burning == 0;
	}

	/** Whether a cell has something to burn. */
	public boolean arde(int cell) {
		return cell >= 0 && fuel[cell] > 0;
	}

	public double wx() {
		return wx;
	}

	public double wz() {
		return wz;
	}

	/** The cells as they are, four to a byte: for who draws them and to be written down. */
	public byte[] scrivi() {
		byte[] out = new byte[state.length / 4];
		for (int i = 0; i < state.length; i++) {
			out[i / 4] |= (byte) (state[i] << 2 * (i % 4));
		}
		return out;
	}

	public static byte[] leggi(byte[] packed) {
		byte[] out = new byte[SIDE * SIDE];
		for (int i = 0; i < Math.min(out.length, packed.length * 4); i++) {
			out[i] = (byte) (packed[i / 4] >> 2 * (i % 4) & 3);
		}
		return out;
	}

	/** Whether nothing of it is left to see. */
	boolean vuoto() {
		byte[] none = new byte[state.length];
		return Arrays.equals(none, state);
	}
}
