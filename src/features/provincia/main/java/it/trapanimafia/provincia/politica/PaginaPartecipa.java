package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Consorzio;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The life round a town hall, sheet by sheet (phase 24 [PE-31, PE-36 to PE-40]): the committees, the box in the square, the young, the papers one may ask for, the assembly of the mayors. Pure. */
public final class PaginaPartecipa {
	static final String K = "trapani_mafia.partecipa.";
	public static final List<String> FOGLI = List.of("indice", "comitati", "piazza", "giovani", "atti", "consorzio");

	private PaginaPartecipa() {
	}

	/**
	 * Who reads it.
	 *
	 * @param governa  whether they are the mayor; {@code siede} whether they sit in the council; {@code luoghi} the names of the streets of the committees
	 * @param allUrna  whether they are by the box in the square; {@code inComune} by the town hall
	 */
	public record Io(String chi, boolean residente, boolean governa, boolean siede, boolean allUrna, boolean inComune, List<String> luoghi) {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component punti(double v, double most) {
		int n = (int) Math.clamp(Math.round(v / most * 5), 0, 5);
		return Component.literal("●".repeat(n) + "○".repeat(5 - n));
	}

	public static Pagina di(StatoProvincia s, Comuni.Profilo c, String sheet, Io me, long day, double hour) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Pagina.Penna w = new Pagina.Penna();
		switch (sheet) {
			case "comitati" -> comitati(w, p, me, day);
			case "piazza" -> piazza(w, c, p, me, day, hour);
			case "giovani" -> giovani(w, c, p, me, day, hour);
			case "atti" -> atti(w, c, p, me, day);
			case "consorzio" -> consorzio(w, s, c, p, me, day);
			default -> {
				w.titolo(t("titolo", c.nome()));
				w.testo(t("che"));
				for (String f : FOGLI.subList(1, FOGLI.size())) {
					if (!f.equals("consorzio") || me.governa || me.siede) {
						w.tasto(t("foglio." + f), "partecipa:foglio:" + f);
						w.piccolo(t("foglio." + f + ".che"));
					}
				}
				long out = prossimoFuori(day);
				if (out - day <= 7) {
					w.riga();
					w.avviso(t(VotoEsterno.tipo(out) == VotoEsterno.Tipo.REGIONE ? "fuori.regione" : "fuori.referendum", PaginaPolitica.giorno(out)));
				}
				w.riga();
				w.tasto(t("elezioni"), "partecipa:elezioni");
				return w.pagina("partecipa");
			}
		}
		w.riga();
		w.tasto(t("indietro"), "partecipa:foglio:indice");
		return w.pagina("partecipa");
	}

	/** The next vote from outside. */
	static long prossimoFuori(long day) {
		long d = day;
		while (!VotoEsterno.oggi(d)) {
			d++;
		}
		return d;
	}

	private static void comitati(Pagina.Penna w, StatoProvincia.Paese p, Io me, long day) {
		w.titolo(t("foglio.comitati"));
		w.piccolo(t("comitati.quando"));
		for (Comitato k : p.comitati) {
			w.riga();
			boolean named = k.dove < me.luoghi.size() && !me.luoghi.get(k.dove).isEmpty();
			w.titolo(named ? t("comitato", me.luoghi.get(k.dove)) : t("comitato_senza", k.dove + 1));
			w.testo(t("comitato.vuole", Component.translatable(PaginaPolitica.K + "tema." + Temi.Tema.values()[k.tema].key())));
			w.dato(t("comitato.forza"), punti(k.forza, 100));
			if (!k.iscritti.contains(me.chi)) {
				w.tasto(t("tasto.iscrivi"), "partecipa:iscrivi:" + k.dove);
				continue;
			}
			if (k.gia(me.chi, "festa", day)) {
				w.buono(t("festa_fatta"));
			} else {
				w.tasto(t("tasto.festa", Money.format(Comitato.SPESA)), "partecipa:festa:" + k.dove);
			}
			if (k.forza >= Comitato.SCRIVE && !k.gia(me.chi, "lettera", day)) {
				w.tasto(t("tasto.lettera"), "partecipa:lettera:" + k.dove);
			}
		}
	}

	private static void piazza(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Io me, long day, double hour) {
		w.titolo(t("foglio.piazza"));
		w.testo(t("piazza.come"));
		long when = CityCalendar.cycleDay(day) <= Partecipato.GIORNO ? day - CityCalendar.cycleDay(day) + Partecipato.GIORNO : day - CityCalendar.cycleDay(day) + CityCalendar.CYCLE + Partecipato.GIORNO;
		boolean open = Partecipato.oggi(day) && hour >= Partecipato.DALLE && hour < Partecipato.ALLE;
		w.dato(t("piazza.quando"), when == day ? t("oggi") : t("tra", when - day));
		List<Partecipato.Cosa> all = Partecipato.proposte(c, when);
		boolean voted = p.partecipato.voti.stream().anyMatch(v -> v.startsWith(me.chi + "/"));
		for (int k = 0; k < all.size(); k++) {
			Component name = Component.literal(k + 1 + ". ").append(t("cosa." + all.get(k).key()));
			if (open && me.allUrna && me.residente && !voted) {
				w.tasto(name, "partecipa:vota:" + k);
			} else {
				w.testo(name);
			}
		}
		if (voted) {
			w.buono(t("piazza.votato"));
		} else if (open) {
			w.piccolo(t(!me.residente ? "piazza.non_qui" : me.allUrna ? "piazza.scegli" : "piazza.vai"));
		}
		if (p.partecipato.vinto >= 0) {
			w.riga();
			w.testo(t("piazza.ultimo", t("cosa." + Partecipato.Cosa.values()[p.partecipato.vinto].key())));
		}
	}

	private static void giovani(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Io me, long day, double hour) {
		w.titolo(t("foglio.giovani"));
		w.testo(t("giovani.come", Partecipato.DA, Partecipato.A));
		int at = CityCalendar.cycleDay(day);
		long when = at <= Partecipato.CONSULTA ? day - at + Partecipato.CONSULTA : day - at + CityCalendar.CYCLE + Partecipato.CONSULTA;
		boolean open = when == day && hour >= 17 && hour < 19.5;
		w.dato(t("giovani.quando"), when == day ? t("oggi") : t("tra", when - day));
		boolean said = p.partecipato.sostegni.stream().anyMatch(v -> v.startsWith(me.chi + "/"));
		for (int i : Partecipato.idee(c, when)) {
			if (open && me.inComune && !said) {
				w.tasto(t("idea." + i), "partecipa:idea:" + i);
			} else {
				w.testo(t("idea." + i));
			}
		}
		if (said) {
			w.buono(t("giovani.detto"));
		} else if (open) {
			w.piccolo(t(me.inComune ? "giovani.scegli" : "giovani.vai"));
		}
		if (p.partecipato.idea >= 0) {
			w.riga();
			w.testo(t("giovani.ultima", t("idea." + p.partecipato.idea)));
		}
	}

	private static void atti(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Io me, long day) {
		w.titolo(t("foglio.atti"));
		w.testo(t("atti.come", Accesso.GIORNI));
		Accesso mine = p.accessi.stream().filter(a -> a.chi.equals(me.chi)).findFirst().orElse(null);
		if (mine == null) {
			for (int k = 0; k < Accesso.ATTI; k++) {
				w.tasto(t("atto." + k), "partecipa:atto:" + k);
			}
			return;
		}
		w.riga();
		w.titolo(t("atto." + mine.atto));
		switch (mine.stato) {
			case Accesso.CHIESTO -> w.testo(t("atti.aspetta", Math.max(1, mine.giorno + Accesso.GIORNI - day)));
			case Accesso.TARDI -> {
				w.male(t("atti.tardi"));
				w.tasto(t("tasto.riesame"), "partecipa:riesame");
			}
			case Accesso.RIPRESO -> w.testo(t("atti.ripreso", Math.max(1, mine.giorno + Accesso.RIESAME - day)));
			default -> {
				w.testo(t("atto." + mine.atto + ".carta"));
				if (mine.strano(c)) {
					w.avviso(t("atto." + mine.atto + ".strano"));
					w.tasto(t("tasto.anac"), "partecipa:strano:anac");
					w.tasto(t("tasto.gazzetta"), "partecipa:strano:gazzetta");
				} else {
					w.buono(t("atti.a_posto"));
				}
				w.tasto(t("tasto.archivia"), "partecipa:archivia");
			}
		}
	}

	private static void consorzio(Pagina.Penna w, StatoProvincia s, Comuni.Profilo c, StatoProvincia.Paese p, Io me, long day) {
		w.titolo(t("foglio.consorzio"));
		long vote = Consorzio.prossima(s, day);
		w.testo(t("consorzio.come", Consorzio.pesi().get(c.id())));
		if (vote - day <= 10) {
			String said = s.consorzio.preferenze.getOrDefault(me.chi, "");
			w.dato(t("consorzio.si_vota"), vote == day ? t("oggi") : t("tra", vote - day));
			for (String id : Consorzio.inCorsa(s)) {
				Comuni.Profilo o = Comuni.of(id);
				Component name = t("consorzio.candidato", Elezioni.sindaco(o, s.paesi.get(id)).persona().intero(), o.nome());
				if (id.equals(said)) {
					w.buono(name);
				} else if (vote > day) {
					w.tasto(name, "partecipa:presidente:" + id);
				}
			}
		} else {
			w.dato(t("consorzio.si_vota"), t("tra", vote - day));
			w.testo(t("consorzio.presiede", Comuni.of(s.consorzio.presidente).nome()));
		}
		if (me.governa) {
			w.riga();
			w.testo(t("assemblea.come"));
			for (int k = 0; k < 3; k++) {
				if (p.giocatore.governo.assemblea == k) {
					w.buono(t("assemblea." + k));
				} else {
					w.tasto(t("assemblea." + k), "partecipa:assemblea:" + k);
				}
			}
		}
		if (me.governa && s.consorzio.presidente.equals(c.id())) {
			w.riga();
			w.testo(t("presidente"));
			for (int k = 0; k < 3; k++) {
				if (s.consorzio.priorita == k) {
					w.buono(t("priorita." + k));
				} else {
					w.tasto(t("priorita." + k), "partecipa:priorita:" + k);
				}
			}
		}
	}
}
