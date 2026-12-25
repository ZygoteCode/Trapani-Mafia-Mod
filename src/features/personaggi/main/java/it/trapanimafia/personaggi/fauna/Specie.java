package it.trapanimafia.personaggi.fauna;

/**
 * The birds that wade in the salt pans (E-70, phase 15): the flamingo, and four of those the check-list of the reserve has the most of. How big each is beside the flamingo, in what months it is there and
 * in how many it goes. The months are those of the birds of the west of Sicily; how many there are on a day is ours.
 */
public enum Specie {
	FENICOTTERO("fenicottero", 1f, 14, 60, 6, 6500, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100, 100),
	/** The little egret: all the year, alone or a few together, close to the embankments. */
	GARZETTA("garzetta", 0.5f, 1, 4, 2.4, 900, 80, 80, 90, 90, 70, 60, 70, 90, 100, 100, 90, 80),
	/** The spoonbill: from the end of the summer to the spring. */
	SPATOLA("spatola", 0.62f, 3, 9, 4, 3000, 90, 90, 80, 50, 15, 5, 5, 40, 80, 100, 100, 90),
	/** The avocet: it breeds there since the end of the last century; the most in the winter. */
	AVOCETTA("avocetta", 0.44f, 4, 16, 3.4, 1500, 100, 100, 90, 80, 70, 60, 50, 50, 60, 80, 90, 100),
	/** The black-winged stilt: it comes in March from Africa, and goes in September. */
	CAVALIERE("cavaliere_ditalia", 0.42f, 2, 8, 2.6, 900, 0, 0, 50, 100, 100, 100, 100, 80, 30, 0, 0, 0);

	public final String id;
	/** Its size beside a flamingo, whose bones it has. */
	public final float scala;
	/** From how many to how many go together; how far from the embankments they keep; the least basin they come to, in square metres. */
	public final int da, a;
	public final double riva, vasca;
	private final int[] mesi;

	Specie(String id, float scala, int da, int a, double riva, double vasca, int... mesi) {
		this.id = id;
		this.scala = scala;
		this.da = da;
		this.a = a;
		this.riva = riva;
		this.vasca = vasca;
		this.mesi = mesi;
	}

	/** How many of the groups there can be are there in a month, in hundredths. */
	public int presenza(int month) {
		return mesi[month - 1];
	}

	public static Specie di(String id) {
		for (Specie s : values()) {
			if (s.id.equals(id)) {
				return s;
			}
		}
		return FENICOTTERO;
	}
}
