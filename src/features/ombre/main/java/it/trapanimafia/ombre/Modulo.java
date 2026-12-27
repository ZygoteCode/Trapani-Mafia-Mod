package it.trapanimafia.ombre;

/**
 * The second file of the mod, «Ombre» (phase 30 [DD-48]): the names of things that do not exist and the shots of a film. Whoever downloads the mod alone does not have them, and then nobody can say yes to anything: what is left are the people,
 * the services, the evenings on which one says no. Pure.
 */
final class Modulo {
	private Modulo() {
	}

	static boolean presente() {
		return Dati.cerca("modulo/catalogo") != null && Dati.cerca("modulo/riprese") != null;
	}
}
