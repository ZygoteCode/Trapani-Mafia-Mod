package it.trapanimafia.provincia.pompieri;

import java.util.List;

/**
 * Down the training tower with a rope, and back with somebody (phase 26 [VF-42]): the harness and what is looked at before one trusts it, from the parapet to the roof, from the roof to who hangs half way, then the
 * two of them to the ground of the court. Who lets the rope go is held by the second one, and begins that part again. The one who teaches gives a mark. Pure: the server tells it where one is.
 */
public final class Calata {
	public enum Tappa {
		IMBRACO, TETTO, MANICHINO, TERRA, FATTO
	}

	public enum Fatto {
		NIENTE, SUL_TETTO, AGGANCIATO, SICURA, A_TERRA
	}

	/** The columns of the two ropes, the way the wall is on; the top of the tower, the roof below it, the court: where one stands. */
	static final int[] ALTA = {5694, 840}, BASSA = {5694, 842};
	static final int CIMA = 116, TETTO = 109, CORTE = 100;
	/** The harness on the top, the dummy half way down the second rope. */
	static final int[] IMBRACO = {5690, 837};
	static final int APPESO = 103;
	/** What is asked before one goes over: how many answers each, the right one. */
	static final List<Integer> GIUSTE = List.of(2, 0, 1);
	static final int RISPOSTE = 3;
	/** A second beyond these takes something off; after so many it is over. */
	static final int BUONO = 50, TROPPO = 300;

	private Tappa tappa = Tappa.IMBRACO;
	private int domanda, sbagliate, cadute, tick;
	/** The highest one has been since the last time one held the rope. */
	private double alto = CIMA;

	public Tappa tappa() {
		return tappa;
	}

	public int domanda() {
		return domanda;
	}

	public int cadute() {
		return cadute;
	}

	public double secondi() {
		return tick / 20.0;
	}

	public boolean tardi() {
		return tick > TROPPO * 20;
	}

	/** An answer about the harness. @return whether it was the right one: one goes on in any case, once it has been said why */
	boolean risponde(int answer) {
		if (tappa != Tappa.IMBRACO) {
			return false;
		}
		boolean right = GIUSTE.get(domanda) == answer;
		sbagliate += right ? 0 : 1;
		if (++domanda >= GIUSTE.size()) {
			tappa = Tappa.TETTO;
		}
		return right;
	}

	/** One takes hold of who hangs there: only from the rope beside them. */
	boolean aggancia(double x, double y, double z) {
		if (tappa != Tappa.MANICHINO || Math.hypot(x - BASSA[0] - 0.5, z - BASSA[1] - 0.5) > 2 || Math.abs(y - APPESO) > 2.6) {
			return false;
		}
		tappa = Tappa.TERRA;
		return true;
	}

	/** Whether the feet are in the column of a rope. */
	static boolean sullaCorda(double x, double y, double z) {
		int px = (int) Math.floor(x), pz = (int) Math.floor(z);
		return px == ALTA[0] && pz == ALTA[1] && y >= TETTO - 0.1 && y < CIMA + 2.4 || px == BASSA[0] && pz == BASSA[1] && y >= CORTE - 0.1 && y < TETTO + 1.4;
	}

	/** A tick, with where one is and whether one stands on something. */
	Fatto passo(double x, double y, double z, boolean ground) {
		if (tappa == Tappa.FATTO || tappa == Tappa.IMBRACO) {
			return Fatto.NIENTE;
		}
		tick++;
		boolean rope = sullaCorda(x, y, z);
		if (rope || ground) {
			boolean fell = alto - y > 3.4 && !rope; // one came down, and not by the rope
			alto = y;
			if (fell) {
				cadute++;
				return Fatto.SICURA;
			}
		}
		if (tappa == Tappa.TETTO && ground && y < TETTO + 0.6 && y > TETTO - 0.6) {
			tappa = Tappa.MANICHINO;
			return Fatto.SUL_TETTO;
		}
		if (tappa == Tappa.TERRA && ground && y < CORTE + 0.6 && Math.hypot(x - BASSA[0] - 0.5, z - BASSA[1] - 0.5) < 3.5) {
			tappa = Tappa.FATTO;
			return Fatto.A_TERRA;
		}
		return Fatto.NIENTE;
	}

	/** Where one begins again after a fall: {x, y, z}. */
	double[] daCapo() {
		alto = tappa == Tappa.TETTO ? CIMA : TETTO;
		return tappa == Tappa.TETTO ? new double[] {IMBRACO[0] + 1.5, CIMA, IMBRACO[1] + 0.5} : new double[] {BASSA[0] + 0.5, TETTO, BASSA[1] - 1.5};
	}

	/** The mark, out of ten: a wrong answer takes one and a half, a fall two, and then the time. */
	int voto() {
		return (int) Math.round(Math.clamp(10 - 1.5 * sbagliate - 2 * cadute - Math.max(0, secondi() - BUONO) / 20, 2, 10));
	}
}
