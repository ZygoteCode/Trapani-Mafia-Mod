package it.trapanimafia.provincia.pompieri;

/**
 * What puts out what (phase 26 [VF-9]): what everybody should know, as the brigade teaches it in the schools. Water is good for what leaves embers and is a disaster on burning oil or on something that has the current on; the pan is
 * covered. How much each is worth, from 1 (what it takes) to -1 (it gets much worse). Pure.
 */
public enum Estinguente {
	/** The jet of the hose; the foam; the red extinguisher with its powder; the blanket that takes the air away. */
	ACQUA, SCHIUMA, POLVERE, COPERTA;

	/** What burns: wood, cloth and paper; the oil of a pan; something with the current on; petrol and the like; gas. */
	public enum Classe {
		LEGNO, OLIO, ELETTRICO, LIQUIDO, GAS
	}

	public double vale(Classe what) {
		return switch (this) {
			case ACQUA -> switch (what) {
				case LEGNO -> 1;
				case OLIO -> -1;
				case ELETTRICO -> -0.8;
				case LIQUIDO -> -0.5;
				case GAS -> -0.1; // the gas is shut at the meter: what is put out there comes out all the same
			};
			case SCHIUMA -> switch (what) {
				case LEGNO -> 0.9;
				case OLIO -> -0.3;
				case ELETTRICO -> -0.6;
				case LIQUIDO -> 1;
				case GAS -> -0.1;
			};
			case POLVERE -> switch (what) {
				case LEGNO -> 0.6;
				case OLIO -> 0.35;
				case ELETTRICO, LIQUIDO -> 0.9;
				case GAS -> 0.2;
			};
			case COPERTA -> switch (what) {
				case OLIO -> 1;
				case LEGNO -> 0.3;
				case ELETTRICO -> 0.1;
				case LIQUIDO, GAS -> 0;
			};
		};
	}

	/** The best there is for something. */
	public static Estinguente giusto(Classe what) {
		Estinguente best = ACQUA;
		for (Estinguente e : values()) {
			best = e.vale(what) > best.vale(what) ? e : best;
		}
		return best;
	}
}
