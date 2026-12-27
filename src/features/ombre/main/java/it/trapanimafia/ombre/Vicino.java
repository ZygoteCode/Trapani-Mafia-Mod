package it.trapanimafia.ombre;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The afternoon of those at home (phase 30 [DD-25]): four small stories, and in each of them one may cover, stay, or lose one's temper. None of them is a mistake, most are tiredness; but one sees what comes of each. Pure.
 *
 * @param scena   which of the four, 4 when it is over; {@code risposta} what one has said to the last, -1 not yet
 * @param coperte how many times one has covered, {@code vicino} how many one has stayed
 * @param volte   how many times one has been through all four
 */
record Vicino(int scena, int risposta, int coperte, int vicino, int volte) {
	static final int SCENE = 4, COPRE = 0, RESTA = 1;
	static final Vicino MAI = new Vicino(0, -1, 0, 0, 0);
	static final Codec<Vicino> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.INT.optionalFieldOf("scena", 0).forGetter(Vicino::scena), Codec.INT.optionalFieldOf("risposta", -1).forGetter(Vicino::risposta), Codec.INT.optionalFieldOf("coperte", 0).forGetter(Vicino::coperte),
			Codec.INT.optionalFieldOf("vicino", 0).forGetter(Vicino::vicino), Codec.INT.optionalFieldOf("volte", 0).forGetter(Vicino::volte)).apply(i, Vicino::new));

	Vicino dice(int answer) {
		return scena >= SCENE || risposta >= 0 || answer < 0 || answer > 2 ? this : new Vicino(scena, answer, coperte + (answer == COPRE ? 1 : 0), vicino + (answer == RESTA ? 1 : 0), volte);
	}

	/** On to the next of them; after the last, that is all. */
	Vicino avanti() {
		return risposta < 0 ? this : new Vicino(scena + 1, -1, coperte, vicino, scena + 1 == SCENE ? volte + 1 : volte);
	}

	boolean finito() {
		return scena >= SCENE;
	}

	Vicino daCapo() {
		return new Vicino(0, -1, 0, 0, volte);
	}
}
