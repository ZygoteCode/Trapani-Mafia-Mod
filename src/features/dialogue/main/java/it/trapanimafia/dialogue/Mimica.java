package it.trapanimafia.dialogue;

import it.trapanimafia.residents.model.Gesto;

/** The gesture that goes with what is said: nobody in Trapani says no, or shows the way, with words alone. */
final class Mimica {
	private Mimica() {
	}

	/** The gesture for a topic, or null where the hands that talk are enough. */
	static Gesto of(String topic) {
		if (topic.startsWith("abbanniata")) {
			return Gesto.ABBANNIA;
		}
		return switch (topic) {
			case "greeting", "greeting_friend", "farewell" -> Gesto.SALUTA;
			case "sabbinirica" -> Gesto.SALUTA_COPPOLA;
			case "introduce", "thanks", "name_day", "antiracket_grazie", "bene_confiscato_grazie", "delivery_received", "maresciallo_bravo", "maresciallo_rapporto" -> Gesto.STRETTA_DI_MANO;
			case "unni_strata", "antiracket_andiamo", "bene_confiscato" -> Gesto.INDICA;
			case "greeting_cold", "unni_un_sacciu", "job_none", "maresciallo_stampa" -> Gesto.NZU;
			case "complaint", "react_hit" -> Gesto.MANO_A_CARCIOFO;
			case "police_chase" -> Gesto.ALT;
			case "mother_lunch", "mother_lunch_pastries" -> Gesto.PIZZICA_GUANCIA;
			case "adesivi", "job_offer", "maresciallo_caso" -> Gesto.PORGE;
			case "football", "youth" -> Gesto.RIDE;
			default -> null;
		};
	}
}
