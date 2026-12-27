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
	INGRESSO_ABUSIVO("ingresso_abusivo", 1),
	/** Round what one has a licence for (phase 29 [AR-28]): not declared in time, left where anybody finds it. */
	OMESSA_DENUNCIA("omessa_denuncia", 1), OMESSA_CUSTODIA("omessa_custodia", 1),
	/** Carried without a licence, or lent to somebody else. */
	PORTO_ABUSIVO("porto_abusivo", 3), CESSIONE_ARMA("cessione_arma", 3),
	/** A shot where one may not: by houses, by a road, on New Year's Eve. */
	SPARO_VIETATO("sparo_vietato", 3),
	/** Poaching: with a call that is forbidden, out of the season, an animal that nobody may touch, in a reserve. */
	RICHIAMO_VIETATO("richiamo_vietato", 2), CACCIA_CHIUSA("caccia_chiusa", 3), SPECIE_PROTETTA("specie_protetta", 3), CACCIA_VIETATA("caccia_vietata", 3),
	/** More in a pocket than one finds by chance; at the wheel when one is not oneself (phase 30 [DD-16, DD-17]). */
	DETENZIONE("detenzione_sostanze", 3), GUIDA_ALTERATA("guida_alterata", 2);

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
