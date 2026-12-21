package it.trapanimafia.residents.model;

import java.util.Locale;

/** What a resident is doing right now; decides where they are and whether they are visible outdoors. */
public enum Activity {
	SLEEP(false), HOME(false), LUNCH(false), WORK(true), SCHOOL(true), BAR(true), PASSEGGIATA(true), CHURCH(true),
	MARKET(true), VISIT(true), FISHING(true), RESTAURANT(true),
	/** Sitting before the door on a summer evening, "a pigghiari u friscu". */
	FRESCO(true),
	/** On the beach, on a sunbed or a towel, or with the feet in the water. */
	MARE(true),
	/** The morning of a move: from the van to the front door and back, a box in the arms (phase 16). */
	TRASLOCO(true),
	/** The water by turns: to the queue of the water tanker and home again with the jerrycan (phase 19 [UL-7]). */
	ACQUA(true),
	/** The round of the postman, from letterbox to letterbox (phase 19 [UL-11]). */
	POSTA(true),
	/** In the fields: the hoe, the vines, the harvest (phase 20 [PV-2]). */
	CAMPI(true);

	private final boolean outdoors;

	Activity(boolean outdoors) {
		this.outdoors = outdoors;
	}

	/** Visible activities can be materialized near players. */
	public boolean outdoors() {
		return outdoors;
	}

	public String key() {
		return "trapani_mafia.activity." + name().toLowerCase(Locale.ROOT);
	}
}
