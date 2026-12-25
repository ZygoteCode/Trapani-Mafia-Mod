package it.trapanimafia.provincia.corallo;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.world.gen.CityHash;

import java.util.List;

/**
 * What passes between who plays and the coral worker (phase 25 [IT-45]): a jewel one has had made for somebody, with a name behind it; and the work he gives to who has shown to have a good hand: a pendant
 * for a christening, for a wedding, by such a day. Saved as its fields; money in cents. Pure.
 */
public final class Ordine {
	/** What he makes. */
	public static final List<String> COSE = List.of("ciondolo_corallo", "orecchini_corallo", "spilla_corallo", "specchietto_corallo");
	/** What for: the last two want the best hand there is. */
	static final List<String> OCCASIONI = List.of("battesimo", "compleanno", "laurea", "pensione", "ringraziamento", "nozze", "nozze_oro");

	/** The jewel ordered: which, for whom (a citizen, or nobody), the name, what has been given, when it is ready. */
	public String cosa = "", per = "", nome = "";
	public long pagato, pronto = -1;
	/** The best that has come out of one's own hands; the works handed over. */
	public int mano, consegnati;
	/** The work taken: for whom, what for, how well it must come, until when; the round it belongs to. */
	public String cliente = "", occasione = "";
	public int grado;
	public long scade = -1, giro = -1;

	public static long prezzo(String thing) {
		return Tabella.cents("corallo." + thing);
	}

	/** One orders: half now. @return how much now */
	public long ordina(String thing, String whom, String name, long day) {
		cosa = thing;
		per = whom;
		nome = name;
		pagato = prezzo(thing) / 2;
		pronto = day + Tabella.intero("corallo.giorni");
		while (CityCalendar.weekday(pronto) == 6 || CityCalendar.holiday(pronto)) {
			pronto++;
		}
		return pagato;
	}

	public long saldo() {
		return cosa.isEmpty() ? 0 : prezzo(cosa) - pagato;
	}

	public void ritirato() {
		cosa = per = nome = "";
		pagato = 0;
		pronto = -1;
	}

	// ------------------------------------------------------------------ the work he gives

	static long giro(long day) {
		return Math.floorDiv(day, (long) Tabella.intero("corallo.ogni_giorni"));
	}

	/** Whether he has something to pass on: to who has made at least one good piece, one at a time, one a round. */
	public boolean offre(long day) {
		return mano >= 2 && cliente.isEmpty() && giro != giro(day);
	}

	/** What for, this time: only who has made one as the art wants is asked for the most beautiful. */
	public String occasione(long day, long who) {
		int n = mano >= 3 ? OCCASIONI.size() : OCCASIONI.size() - 2;
		return OCCASIONI.get((int) Math.floorMod(CityHash.mix(giro(day) * 7_919L ^ who), (long) n));
	}

	static int serve(String what) {
		return what.startsWith("nozze") ? 3 : 2;
	}

	public static long paga(int grade) {
		return Tabella.cents(grade >= 3 ? "corallo.paga_arte" : "corallo.paga_bene");
	}

	/** One takes it. */
	public void prende(String client, String what, long day) {
		cliente = client;
		occasione = what;
		grado = serve(what);
		scade = day + Tabella.intero("corallo.scade_giorni");
		giro = giro(day);
	}

	/** One says no: he asks again at the next round. */
	public void rifiuta(long day) {
		giro = giro(day);
	}

	/** One hands it over. @return the pay, or 0 when it is not good enough, or too late */
	public long consegna(int grade, long day) {
		if (cliente.isEmpty() || day > scade || grade < grado) {
			return 0;
		}
		long pay = paga(grado);
		cliente = occasione = "";
		scade = -1;
		consegnati++;
		return pay;
	}

	/** The day has passed: somebody else has made it. @return whether it has just happened */
	public boolean scaduto(long day) {
		if (cliente.isEmpty() || day <= scade) {
			return false;
		}
		cliente = occasione = "";
		scade = -1;
		return true;
	}
}
