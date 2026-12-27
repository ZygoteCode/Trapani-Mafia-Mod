package it.trapanimafia.ombre;

/**
 * A call to the Linea Ascolto Drepano (phase 30 [DD-20]), which does not exist: somebody with a calm voice, three questions, and after each of them three things one may say, or nothing. It is no test and there is no wrong answer; every way
 * through it ends with a hand held out. Pure.
 *
 * @param domanda  0 how one is, 1 who else is there, 2 one small step; 3 it is over
 * @param altro    whether one is calling for somebody else
 * @param passo    which step one has chosen: -1 not yet, 0 an appointment, 1 to go on talking, 2 enough for tonight
 * @param risposta the last thing one has said, or -1
 */
record Linea(int domanda, boolean altro, int passo, int risposta) {
	static final int RISPOSTE = 3, FINE = 3;
	static final Linea PRONTO = new Linea(0, false, -1, -1);

	Linea dice(int answer) {
		if (domanda >= FINE || answer < 0 || answer >= RISPOSTE) {
			return this;
		}
		return new Linea(domanda + 1, domanda == 0 ? answer == 2 : altro, domanda == 2 ? answer : passo, answer);
	}

	/** The end of the key of what they ask now. */
	String chiave() {
		return domanda == 1 ? altro ? "1.altro" : "1" : Integer.toString(domanda);
	}

	/** Whether somebody answers at this hour. */
	static boolean aperta(double hour) {
		var hours = Dati.leggi("servizi").getAsJsonObject("linea").getAsJsonArray("ore");
		return hour >= hours.get(0).getAsDouble() && hour < hours.get(1).getAsDouble();
	}
}
