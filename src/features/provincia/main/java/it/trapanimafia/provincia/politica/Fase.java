package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.StatoProvincia;

/** Where a comune is on the way to its vote (phase 24 [PE-5, PE-16]): the lists handed in, the campaign, the silence of the day before, the vote; the same again, shorter, before a runoff. Pure. */
public enum Fase {
	NIENTE, DEPOSITO, CAMPAGNA, SILENZIO, VOTO;

	public String key() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** The day of the vote that is nearest, a runoff included. */
	public static long voto(StatoProvincia.Paese p, Comuni.Profilo c, long day) {
		return p.attesa >= day ? p.attesa : Elezioni.prossima(c, day);
	}

	public static Fase di(StatoProvincia.Paese p, Comuni.Profilo c, long day) {
		Regole r = Regole.get();
		long left = voto(p, c, day) - day;
		return left == 0 ? VOTO : left <= r.silenzio() ? SILENZIO : left <= r.campagna() ? CAMPAGNA : left <= r.campagna() + r.deposito() && p.attesa < day ? DEPOSITO : NIENTE;
	}
}
