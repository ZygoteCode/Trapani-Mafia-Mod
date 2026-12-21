package it.trapanimafia.residents.gen;

import it.trapanimafia.residents.model.Profession;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

/**
 * The quarters of Trapani and what makes each of them itself (phase 9 [7]; docs/studi/TRAPANI.md, section 2): who lives there, how old they are, how many have a job
 * and which. The shares add up to the town as its figures have it: of those between fifteen and sixty-four forty-six in a hundred work, thirty-four of the women.
 * None of them is "the bad one": where work is scarce it says so, and where people do something about it, it says that too.
 */
public enum Quartiere {
	/** The old town between the Corso and the walls: palaces, offices, many old people, every third flat a bed and breakfast. */
	CENTRO(-480, 190, 760, 62, new int[] {38, 17, 14, 5, 5, 21}, 1.0, Map.of(Profession.IMPIEGATO, 34, Profession.COMMERCIANTE, 22, Profession.AVVOCATO, 14, Profession.GIORNALISTA, 6, Profession.PORTUALE, 12, Profession.PESCATORE, 12)),
	/** San Pietro, the Casalicchio of the fishermen, with the Giudecca beside it: quiet, of the people, off the way of the tourists. */
	SAN_PIETRO(60, 290, 260, 88, new int[] {24, 17, 24, 10, 13, 12}, 0.94, Map.of(Profession.PESCATORE, 34, Profession.PORTUALE, 22, Profession.OPERAIO, 18, Profession.COMMERCIANTE, 12, Profession.AUTISTA, 14)),
	/** The town of the nineteenth century and of the avenues: Villa Margherita, Via Fardella, the professions. */
	BORGO(900, -120, 760, 92, new int[] {21, 24, 33, 7, 7, 8}, 1.1, Map.of(Profession.IMPIEGATO, 46, Profession.AVVOCATO, 14, Profession.COMMERCIANTE, 22, Profession.GIORNALISTA, 5, Profession.AUTISTA, 13)),
	/** Along the Lungomare Dante Alighieri: blocks of flats that look at the sea, families, summer houses. */
	LUNGOMARE(1000, -620, 450, 84, new int[] {23, 27, 31, 6, 6, 7}, 1.08, Map.of(Profession.IMPIEGATO, 44, Profession.COMMERCIANTE, 24, Profession.AUTISTA, 12, Profession.AVVOCATO, 8, Profession.OPERAIO, 12)),
	/** The houses of the Fifties drawn by Michele Valori, with their courtyards: many children, little work, and works under way. */
	CAPPUCCINELLI(1720, -1130, 520, 100, new int[] {16, 14, 33, 16, 16, 5}, 0.74, Map.of(Profession.MURATORE, 34, Profession.OPERAIO, 28, Profession.PESCATORE, 16, Profession.AUTISTA, 14, Profession.COMMERCIANTE, 8)),
	/** Round the Sanctuary and the Pepoli museum. */
	ANNUNZIATA(2520, -130, 400, 92, new int[] {23, 23, 28, 7, 8, 11}, 1.03, Map.of(Profession.IMPIEGATO, 38, Profession.COMMERCIANTE, 24, Profession.OPERAIO, 16, Profession.AUTISTA, 14, Profession.AVVOCATO, 8)),
	/** Sant'Alberto, once the Rione Palma: the parish that takes the unsold bread to who needs it. */
	SANT_ALBERTO(2120, 230, 470, 96, new int[] {19, 21, 31, 11, 11, 7}, 0.92, Map.of(Profession.OPERAIO, 28, Profession.MURATORE, 20, Profession.AUTISTA, 18, Profession.IMPIEGATO, 20, Profession.COMMERCIANTE, 14)),
	/** The large estate of council houses, and the wood of a hundred trees, one for each child of the parish. */
	FONTANELLE_SUD(2960, 640, 470, 100, new int[] {15, 14, 34, 17, 15, 5}, 0.72, Map.of(Profession.MURATORE, 32, Profession.OPERAIO, 32, Profession.AUTISTA, 18, Profession.COMMERCIANTE, 10, Profession.PESCATORE, 8)),
	/** Towards Milo and the old base of the balloons. */
	FONTANELLE_MILO(4250, 560, 640, 94, new int[] {16, 24, 38, 7, 9, 6}, 1.02, Map.of(Profession.IMPIEGATO, 34, Profession.OPERAIO, 24, Profession.COMMERCIANTE, 18, Profession.AUTISTA, 14, Profession.MURATORE, 10)),
	/** Seven thousand people, houses built by oneself at the end of the Sixties, the streets still to be finished. */
	VILLA_ROSINA(3900, 1330, 620, 98, new int[] {13, 20, 41, 8, 13, 5}, 0.96, Map.of(Profession.MURATORE, 34, Profession.OPERAIO, 24, Profession.COMMERCIANTE, 16, Profession.IMPIEGATO, 14, Profession.AUTISTA, 12)),
	/** The village of the salt, with its narrow streets: San Lorenzo on the tenth of August. */
	XITTA(2960, 2330, 720, 94, new int[] {20, 20, 27, 6, 14, 13}, 0.95, Map.of(Profession.SALINARO, 36, Profession.OPERAIO, 24, Profession.MURATORE, 16, Profession.COMMERCIANTE, 10, Profession.AUTISTA, 14)),
	/** The rest: the hamlets, the farms, the houses along the roads. */
	CONTRADE(0, 0, 0, 80, new int[] {18, 23, 30, 5, 13, 11}, 0.95, Map.of(Profession.OPERAIO, 32, Profession.MURATORE, 22, Profession.SALINARO, 12, Profession.IMPIEGATO, 16, Profession.AUTISTA, 18));

	/** About where its middle is, and how far it goes, in blocks. */
	public final int x, z, reach;
	/** Of a hundred flats, how many somebody of the town lives in: the others are let to visitors, or shut. */
	public final int lived;
	/** Of a hundred households: one person, a couple, a couple with children, one parent, three generations, an old couple. */
	final int[] households;
	/** How much easier than in the town it is to have a job. */
	public final double work;
	/** What they do who have no shop or office of the map to work in, with their weights. */
	final Map<Profession, Integer> trades;
	/** The same for the census. */
	final Luogo.Vita life;

	Quartiere(int x, int z, int reach, int lived, int[] households, double work, Map<Profession, Integer> trades) {
		this.x = x;
		this.z = z;
		this.reach = reach;
		this.lived = lived;
		this.households = households;
		this.work = work;
		this.trades = new EnumMap<>(trades);
		this.life = new Luogo.Vita(lived, households, work, this.trades, name().equals("CENTRO") || name().equals("XITTA"));
	}

	/** The quarter of a place: the one it is most inside of, or the country. */
	public static Quartiere at(double x, double z) {
		Quartiere best = CONTRADE;
		double least = 1.12;
		for (Quartiere q : values()) {
			if (q.reach > 0) {
				double d = Math.hypot(q.x - x, q.z - z) / q.reach;
				if (d < least) {
					least = d;
					best = q;
				}
			}
		}
		// the point of the peninsula is the old town too, all of it
		return best == CONTRADE && x < -100 && x > -2000 && z > -400 && z < 560 ? CENTRO : best;
	}

	/** Its name in the lang files. */
	public String key() {
		return "trapani_mafia.quartiere." + name().toLowerCase(Locale.ROOT);
	}

	/** The topic of what its people say about it. */
	public String topic() {
		return "quartiere_" + name().toLowerCase(Locale.ROOT);
	}

	/**
	 * Of a hundred people of an age, how many have a job in the town: with the ages of its people it comes to the figures of the province (ISTAT, Camera di Commercio 2024):
	 * 46 of a hundred between fifteen and sixty-four, 34 of the women.
	 */
	static int employed(boolean female, int age) {
		return age < 19 || age > 66 ? 0 : age < 25 ? female ? 13 : 22 : age < 35 ? female ? 38 : 58 : age < 55 ? female ? 45 : 75 : age < 65 ? female ? 33 : 58 : female ? 7 : 18;
	}
}
