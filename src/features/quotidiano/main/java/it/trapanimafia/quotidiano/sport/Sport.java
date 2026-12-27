package it.trapanimafia.quotidiano.sport;

import java.util.Locale;

/** What one plays on a pitch of the town (phase 32 [NC3-101]): how large it has to be, how many play, how old they are, when. */
public enum Sport {
	/** One against one at one of the two hoops. */
	BASKET(9, 5.5, 2, 14, 42, 9, 21),
	/** Two against two on the sand, in summer and by day. */
	BEACH(4.5, 2.4, 4, 16, 48, 9.5, 19.3),
	/** The same on hard ground. */
	VOLLEY(6.5, 3.4, 4, 14, 45, 9, 21),
	TENNIS(9, 3.6, 2, 16, 68, 8, 21),
	/** Two against two between walls of glass. */
	PADEL(8, 4, 4, 20, 64, 9, 23),
	/** Five against five. */
	CALCIO(13, 7, 10, 14, 48, 9.5, 22),
	BOCCE(8, 1.4, 4, 58, 95, 9, 19),
	/** On the mat of a gym, in the evening. */
	JUDO(1, 1, 2, 18, 66, 17, 21),
	/** No sport: what one does in time with others, that has the same frame on the screen. */
	RITMO(1, 1, 2, 0, 200, 0, 24);

	/** The least half length and half width, in blocks; how many places there are. */
	public final double mezzo, largo;
	public final int posti;
	/** The ages of who plays; from which hour to which. */
	public final int giovane, vecchio;
	public final double apre, chiude;

	Sport(double mezzo, double largo, int posti, int giovane, int vecchio, double apre, double chiude) {
		this.mezzo = mezzo;
		this.largo = largo;
		this.posti = posti;
		this.giovane = giovane;
		this.vecchio = vecchio;
		this.apre = apre;
		this.chiude = chiude;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** By the name it has in the data, or null: athletics is there too, and nobody plays it. */
	public static Sport di(String id) {
		for (Sport s : values()) {
			if (s.id().equals(id)) {
				return s;
			}
		}
		return null;
	}
}
