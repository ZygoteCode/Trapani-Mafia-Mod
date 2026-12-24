package it.trapanimafia.provincia.pompieri;

/**
 * The course at the training tower of Milo (phase 26 [VF-42], and the physical test of the competition [VF-38]): up the inner court from the south, two bags of sand from here to there, over the wall, along the beam without a foot on the
 * ground, the dummy into the tower on one's shoulders, sixteen blocks of ladder and the bell on the top. One thing after the other: who goes round one of them is told, and goes back. Pure: it is told where the runner is, tick by tick.
 */
public final class Percorso {
	/** What is to be done now. */
	public enum Tappa {
		SACCHI, MURO, TRAVE, MANICHINO, TORRE, CAMPANA, FATTO
	}

	/** What has just happened, for the words and the sounds. */
	public enum Fatto {
		NIENTE, POSATO, SACCHI_FATTI, SCAVALCATO, GIRATO, SULLA_TRAVE, CADUTO, TRAVE_FATTA, IN_SALVO, IN_CIMA
	}

	/** The ground one stands on in the court, the floor of the top of the tower. */
	public static final int SUOLO = 100, CIMA = 116;
	/** Where one begins, where who holds the watch stands. */
	static final int[] VIA = {5692, 869}, ISTRUTTORE = {5694, 868};
	/** The bags: where they are, where they go; how many trips. */
	static final int[] SACCHI = {5693, 865}, POSA = {5690, 859};
	static final int QUANTI = 2;
	/** The wall: its row, from which column to which; the beam: its column, from which row to which, going north. */
	static final int MURO = 856, MURO_DA = 5690, MURO_A = 5693, TRAVE = 5692, TRAVE_DA = 853, TRAVE_A = 848;
	/** The dummy; where it is safe, inside the tower; the ladder; the bell. */
	static final int[] MANICHINO = {5690, 845}, SALVO = {5692, 836}, SCALA = {5689, 832}, CAMPANA = {5694, 832};
	/** After how many seconds it is over in any case. */
	static final int TROPPO = 240;

	private Tappa tappa = Tappa.SACCHI;
	private boolean mano;
	private int posati, trave, tick, avviso;

	public Tappa tappa() {
		return tappa;
	}

	/** Whether one has something on one's shoulders. */
	public boolean carico() {
		return mano;
	}

	/** How many bags have been put down. */
	public int posati() {
		return posati;
	}

	public double secondi() {
		return tick / 20.0;
	}

	public int decimi() {
		return tick / 2;
	}

	public boolean tardi() {
		return tick > TROPPO * 20;
	}

	/** A click on the bags or on the dummy. @return whether one takes it up */
	boolean prende(Tappa what) {
		if (mano || tappa != what || what != Tappa.SACCHI && what != Tappa.MANICHINO) {
			return false;
		}
		return mano = true;
	}

	/** The bell. @return whether the time stops */
	boolean suona() {
		if (tappa != Tappa.CAMPANA) {
			return false;
		}
		tappa = Tappa.FATTO;
		return true;
	}

	private static boolean vicino(double x, double z, int[] at, double within) {
		return Math.hypot(x - at[0] - 0.5, z - at[1] - 0.5) < within;
	}

	/** A tick more, with the runner there. */
	Fatto passo(double x, double y, double z) {
		if (tappa == Tappa.FATTO) {
			return Fatto.NIENTE;
		}
		tick++;
		avviso = Math.max(0, avviso - 1);
		switch (tappa) {
			case SACCHI -> {
				if (mano && vicino(x, z, POSA, 1.7)) {
					mano = false;
					if (++posati >= QUANTI) {
						tappa = Tappa.MURO;
						return Fatto.SACCHI_FATTI;
					}
					return Fatto.POSATO;
				}
				return oltre(z < MURO + 0.5);
			}
			case MURO -> {
				boolean here = Math.abs(z - MURO - 0.5) < 0.6;
				if (here && x > MURO_DA - 0.3 && x < MURO_A + 1.3 && y > SUOLO + 0.8) {
					tappa = Tappa.TRAVE;
					return Fatto.SCAVALCATO;
				}
				return oltre(z < MURO - 0.6);
			}
			case TRAVE -> {
				boolean up = Math.abs(x - TRAVE - 0.5) < 0.52 && y > SUOLO + 0.45 && z > TRAVE_A - 0.3 && z < TRAVE_DA + 1.3;
				int cell = TRAVE_DA - (int) Math.floor(z);
				if (up && cell == trave) { // one cell after the other: nobody jumps from one end to the other
					trave++;
					if (trave > TRAVE_DA - TRAVE_A) {
						tappa = Tappa.MANICHINO;
						return Fatto.TRAVE_FATTA;
					}
					return trave == 1 ? Fatto.SULLA_TRAVE : Fatto.NIENTE;
				}
				if (trave > 0 && y < SUOLO + 0.3) {
					trave = 0;
					return Fatto.CADUTO;
				}
				return oltre(trave == 0 && z < TRAVE_A - 0.6);
			}
			case MANICHINO -> {
				if (mano && vicino(x, z, SALVO, 1.8) && y < SUOLO + 1.5) {
					mano = false;
					tappa = Tappa.TORRE;
					return Fatto.IN_SALVO;
				}
				return oltre(!mano && z < 839.5);
			}
			case TORRE -> {
				if (y > CIMA - 0.3 && x > 5688 && x < 5697 && z > 831 && z < 840) {
					tappa = Tappa.CAMPANA;
					return Fatto.IN_CIMA;
				}
			}
			default -> {
			}
		}
		return Fatto.NIENTE;
	}

	/** Told once in a while: something has been left behind. */
	private Fatto oltre(boolean past) {
		if (!past || avviso > 0) {
			return Fatto.NIENTE;
		}
		avviso = 60;
		return Fatto.GIRATO;
	}

	/** Where to go now, for the arrow: {x, z}. */
	int[] meta() {
		return switch (tappa) {
			case SACCHI -> mano ? POSA : SACCHI;
			case MURO -> new int[] {5692, MURO};
			case TRAVE -> new int[] {TRAVE, trave == 0 ? TRAVE_DA : TRAVE_A};
			case MANICHINO -> mano ? SALVO : MANICHINO;
			case TORRE -> SCALA;
			default -> CAMPANA;
		};
	}
}
