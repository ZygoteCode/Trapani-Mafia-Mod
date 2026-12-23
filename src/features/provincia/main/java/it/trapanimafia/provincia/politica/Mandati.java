package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.Sedute;
import it.trapanimafia.provincia.StatoProvincia;

/** What a day brings to who governs and to who asks (phase 24): the town of a player, the petitions the council looks at. Pure. */
public final class Mandati {
	private Mandati() {
	}

	public static void avanza(StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		if (Sedute.oggi(c, day) && p.seduta != null && p.seduta.giorno() == day && p.seduta.valida()) {
			Boolean passed = Governo.consiglio(c, p, day);
			if (passed != null) {
				s.nota(day, c.id(), passed ? "bilancio_passa" : "bilancio_bocciato");
			}
		}
		Governo.avanza(s, c, p, day);
	}

	/** A petition with enough signatures is looked at on the first day the council sits; one that nobody signs is forgotten. */
	public static void petizione(StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		Petizione q = p.petizione;
		if (q == null) {
			return;
		}
		if (q.pronta() && Sedute.oggi(c, day) && p.seduta != null && p.seduta.giorno() == day && p.seduta.valida()) {
			s.muovi(c.id(), q.per, 4);
			s.nota(day, c.id(), "petizione_accolta", q.nome, q.per.name().toLowerCase(java.util.Locale.ROOT));
			p.petizione = null;
		} else if (day - q.giorno > Petizione.DURA + (q.pronta() ? 28 : 0)) {
			p.petizione = null;
		}
	}
}
