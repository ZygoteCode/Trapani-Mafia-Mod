package it.trapanimafia.quotidiano.motori;

/**
 * A filling up, one gesture after the other, each possible only when its turn has come (phase 32 [NC3-123]): the cap off, the nozzle from its hook, into the tank, the litres that run, the nozzle on its hook again, the cap on. What has
 * run one pays, to the cent, also when one goes off half way; and nobody is ever asked for more than they have said. Pure.
 */
public final class Rifornimento {
	/** What comes next; and whether it is done at the pump, or at the vehicle. */
	public enum Passo {
		TAPPO(false), EROGATORE(true), INFILA(false), EROGA(false), CHIUDI(false), FATTO(false);

		public final boolean pompa;

		Passo(boolean pompa) {
			this.pompa = pompa;
		}
	}

	/** Litres a tick: at full tilt, and in the last breath before the amount; and by hand, drop by drop, for who has to stop at the right moment. */
	public static final double FORTE = 0.2, PIANO = 0.03, A_MANO = 0.05;
	/** How much is left when it slows down. */
	private static final double FIATO = 0.6;

	private final double posto;
	private final long prezzo, importo;
	private final boolean mano;
	private Passo passo = Passo.TAPPO;
	private double litri;
	private boolean aperta;

	/**
	 * @param room   the litres that still go into the tank
	 * @param price  what a litre costs, in cents
	 * @param amount for how much money at the most, in cents; 0 for as much as goes in
	 * @param byHand it does not stop by itself at the amount: whoever holds it has to (the morning's work at the pump)
	 */
	public Rifornimento(double room, long price, long amount, boolean byHand) {
		posto = Math.max(0, room);
		prezzo = price;
		importo = amount;
		mano = byHand;
	}

	public Passo passo() {
		return passo;
	}

	public double litri() {
		return litri;
	}

	public long prezzo() {
		return prezzo;
	}

	public long importo() {
		return importo;
	}

	/** Whether it is running. */
	public boolean scorre() {
		return passo == Passo.EROGA && aperta;
	}

	/** Whether the nozzle is off its hook. */
	public boolean fuori() {
		return passo == Passo.INFILA || passo == Passo.EROGA;
	}

	/** Whether the cap is off. */
	public boolean senzaTappo() {
		return passo != Passo.TAPPO && passo != Passo.FATTO;
	}

	/** Somebody touches the pump, or the vehicle. @return null when that was what came next; or else why not, as the end of a key */
	public String tocca(boolean pump) {
		switch (passo) {
			case TAPPO -> {
				if (pump) {
					return "prima_tappo";
				}
				passo = Passo.EROGATORE;
			}
			case EROGATORE -> {
				if (!pump) {
					return "prima_erogatore";
				}
				passo = Passo.INFILA;
			}
			case INFILA -> {
				if (pump) { // on second thoughts
					passo = Passo.EROGATORE;
				} else {
					passo = Passo.EROGA;
					aperta = true;
				}
			}
			case EROGA -> {
				if (pump) {
					aperta = false;
					passo = Passo.CHIUDI;
				} else if (!aperta && resta() <= 1e-9) {
					return "pieno";
				} else {
					aperta = !aperta;
				}
			}
			case CHIUDI -> {
				if (pump) {
					return "prima_chiudi";
				}
				passo = Passo.FATTO;
			}
			default -> {
				return "fatto";
			}
		}
		return null;
	}

	/** How many litres are still to run before it stops by itself. */
	public double resta() {
		double room = posto - litri;
		return importo > 0 && !mano ? Math.min(room, importo / (double) prezzo - litri) : room;
	}

	/** A tick of it. @return whether it has just stopped by itself: the tank is full, or the money has run */
	public boolean tick() {
		if (!scorre()) {
			return false;
		}
		double left = resta();
		litri += Math.min(left, mano ? A_MANO : left > FIATO ? FORTE : PIANO);
		if (resta() <= 1e-9) {
			aperta = false;
			return true;
		}
		return false;
	}

	/** What there is to pay for what has run. */
	public long costo() {
		long cost = Math.round(litri * prezzo);
		return importo > 0 && !mano ? Math.min(importo, cost) : cost;
	}

	/** The nozzle is let go: it does not run until somebody presses it again. */
	public void ferma() {
		aperta = false;
	}

	/** It ends here, whatever was left to do: who goes off in the middle pays for what has run. */
	public void tronca() {
		aperta = false;
		passo = Passo.FATTO;
	}
}
