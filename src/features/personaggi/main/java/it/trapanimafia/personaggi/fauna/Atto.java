package it.trapanimafia.personaggi.fauna;

/** What a bird is doing: each has its clip in the models (tools/gen_fauna.py). */
public enum Atto {
	/** Standing: a flamingo on one leg, its neck in an S. */
	RIPOSO,
	/** Asleep on one leg, the head laid back among the feathers. */
	DORME,
	/** Feeding: the head upside down in the water, sifting it. */
	PASCOLO,
	/** The neck straight up, looking about: somebody is near. */
	ALLERTA,
	/** Beating its wings. */
	VOLO,
	/** Gliding. */
	PLANA,
	/** A gull that cries with its head thrown back. */
	GRIDO,
	/** A gull afloat. */
	NUOTA;

	public boolean air() {
		return this == VOLO || this == PLANA;
	}

	public static Atto of(int ordinal) {
		Atto[] all = values();
		return all[Math.floorMod(ordinal, all.length)];
	}
}
