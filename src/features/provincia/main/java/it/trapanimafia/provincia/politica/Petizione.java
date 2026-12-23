package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni.Problema;

/** Some signatures on one thing (phase 24 [PE-35]): with enough of them the council has to look at it the next time it sits, whoever governs. Saved with the province, as its fields. */
public final class Petizione {
	public static final int FIRME = 12, DURA = 28;
	public String chi = "", nome = "";
	public Problema per = Problema.STRADE;
	public int firme;
	public long giorno;

	public static Petizione nuova(String who, String name, Problema what, long day) {
		Petizione p = new Petizione();
		p.chi = who;
		p.nome = name;
		p.per = what;
		p.giorno = day;
		return p;
	}

	public boolean pronta() {
		return firme >= FIRME;
	}
}
