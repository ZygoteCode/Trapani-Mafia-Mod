package it.trapanimafia.justice;

/**
 * Offences the justice system knows about. Severity goes from 1 (minor) to 5 (most serious) and drives the
 * wanted level and the sentence. The game never describes how to commit real crimes: these are labels.
 */
public enum CrimeKind {
	/** Hitting a citizen. */
	AGGRESSIONE("aggressione", 2),
	/** Hitting or resisting a police officer. */
	RESISTENZA("resistenza", 3),
	/** Running into a pedestrian with a vehicle at speed. */
	INVESTIMENTO("investimento", 2),
	/** Damaging property. */
	DANNEGGIAMENTO("danneggiamento", 1),
	/** Walking out of a shop without paying (phase 22 [CO-54]). */
	TACCHEGGIO("taccheggio", 1),
	/** Taking part in the organisations' racket (abstract "busta" missions). */
	ESTORSIONE("estorsione", 3),
	/** Offering an envelope to a public official (the "appalto" mission). */
	CORRUZIONE("corruzione", 3),
	/** A citizen died at the player's hands (only possible when citizens are not invulnerable). */
	OMICIDIO("omicidio", 5),
	/** Not complying with a court obligation (community service, reporting to the police). */
	INOTTEMPERANZA("inottemperanza", 2),
	/** Being found inside the fence of a military zone for the third time in a day (phase 28 [FA-5]). */
	INGRESSO_ABUSIVO("ingresso_abusivo", 1);

	private final String id;
	private final int severity;

	CrimeKind(String id, int severity) {
		this.id = id;
		this.severity = severity;
	}

	public String id() {
		return id;
	}

	public int severity() {
		return severity;
	}

	public String key() {
		return "trapani_mafia.crime." + id;
	}

	public static CrimeKind byId(String id) {
		for (CrimeKind k : values()) {
			if (k.id.equals(id)) {
				return k;
			}
		}
		return null;
	}

	public static String keyOf(String id) {
		CrimeKind k = byId(id);
		return k == null ? "trapani_mafia.crime.unknown" : k.key();
	}
}
