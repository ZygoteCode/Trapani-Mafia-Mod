package it.trapanimafia.forze;

import java.util.Locale;

/** What the projects of the civil service have one do (phase 28 [FA-28]): the forms at the town hall, the shopping with who walks slowly, a story to listen to, the books and who they are lent to, a path and its marks, the tourists, the homework, the dates on the food and the boxes, a tent. */
enum Incarico {
	MODULI, SPESA, RACCONTO, SCHEDE, PRESTITO, PULIZIA, PALETTI, TURISTI, COMPITI, SCADENZE, CONSEGNA, TENDA;

	String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
