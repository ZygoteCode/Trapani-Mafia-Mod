package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Amministrazione;
import it.trapanimafia.provincia.Elezioni;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The sheet of the elections of a comune (phase 24): who runs, how far one is, and, for who stands, the list, the promises, the signatures, the campaign. Pure. */
public final class PaginaPolitica {
	static final String K = "trapani_mafia.politica.";
	private static final String[] PARTI = {"firme", "manifesti", "porte", "comizi", "confronto", "stima", "memoria", "cena"};
	private static final double[] MASSIMI = {Corsa.FIRME, Corsa.MANIFESTI, Corsa.PORTE, Corsa.COMIZI, Corsa.CONFRONTO, Corsa.STIMA, 18, Corsa.CENA};

	private PaginaPolitica() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** Who reads it: their name in the game, whether they live there, whether a sentence keeps them out. */
	public record Io(String chi, boolean residente, boolean condannato, boolean escluso, List<Temi.Peso> quartiere) {
		public Io(String chi, boolean residente, boolean condannato) {
			this(chi, residente, condannato, false, List.of());
		}

		public Io(String chi, boolean residente, boolean condannato, boolean escluso) {
			this(chi, residente, condannato, escluso, List.of());
		}
	}

	static Component giorno(long day) {
		return Component.translatable("trapani_mafia.compra.giorno." + CityCalendar.weekday(day));
	}

	static String key(Problema p) {
		return p.name().toLowerCase(Locale.ROOT);
	}

	public static Pagina di(StatoProvincia s, Comuni.Profilo c, Io me, long day, double hour) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Fase f = Fase.di(p, c, day);
		long vote = Fase.voto(p, c, day);
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo", c.nome()));
		Elezioni.Candidato mayor = Elezioni.sindaco(c, p);
		w.dato(t(mayor.persona().donna() ? "sindaca" : "sindaco"), Component.literal(mayor.persona().intero()));
		w.dato(t("si_vota"), vote == day ? t("oggi") : vote - day < 7 ? giorno(vote) : t("tra", vote - day));
		w.piccolo(t("fase." + f.key()));
		if (p.attesa >= day) {
			w.avviso(t("ballottaggio"));
		}
		Corsa mine = p.corse.stream().filter(k -> k.chi.equals(me.chi)).findFirst().orElse(null);
		if (f == Fase.CAMPAGNA || f == Fase.SILENZIO || f == Fase.VOTO) {
			for (Elezioni.Candidato k : inCorsa(c, p, day)) {
				w.testo(t(k.uscente() ? "candidato_uscente" : "candidato", k.persona().intero(), Elezioni.lista(c, p, k).nome()));
			}
		} else if (!p.corse.isEmpty()) {
			for (Corsa k : p.corse) {
				w.testo(t("raccoglie", k.nome, k.lista().nome()));
			}
		}
		if (!me.quartiere.isEmpty()) {
			w.riga();
			w.testo(t("quartiere"));
			for (Temi.Peso q : me.quartiere) {
				w.dato(t("tema." + q.tema().key()), Component.literal("●".repeat(q.peso()) + "○".repeat(5 - q.peso())));
			}
		}
		w.riga();
		Aspirante council = p.aspiranti.stream().filter(k -> k.chi.equals(me.chi)).findFirst().orElse(null);
		if (council != null) {
			aspirante(w, council, c, p, f, day);
		} else if (mine == null) {
			fuori(w, p, c, me, f);
			consiglio(w, c, me, f);
		} else if (!mine.ammessa) {
			lista(w, mine, c);
		} else if (mine.decaduta) {
			w.male(t("decaduta"));
		} else {
			campagna(w, mine, c, p, f, day, hour);
		}
		w.riga();
		if (p.giocatore != null && p.giocatore.chi.equals(me.chi)) {
			w.tasto(t("tasto.mandato"), "politica:mandato");
		} else if (p.giocatore != null) {
			w.tasto(t("tasto.albo"), "politica:albo");
		}
		if (Scrivania.consigliere(p, me.chi)) {
			w.testo(t("consigliere"));
			if (day >= p.interrogazione + 7) {
				w.tasto(t("tasto.interrogazione"), "politica:interrogazione");
			} else {
				w.piccolo(t("interrogazione_fatta"));
			}
		}
		w.tasto(t("tasto.partecipa"), "politica:partecipa");
		if (p.petizione != null) {
			w.testo(t("petizione", p.petizione.nome, t("promessa." + key(p.petizione.per)), p.petizione.firme, Petizione.FIRME));
			if (p.petizione.pronta()) {
				w.buono(t("petizione_pronta", it.trapanimafia.provincia.Sedute.prossima(c, day) - day));
			}
		} else if (mine == null && f == Fase.NIENTE) {
			w.piccolo(t("petizione_come", Petizione.FIRME));
			for (Problema q : Problema.values()) {
				if (p.indice(q) < 60) {
					w.tasto(t("tasto.petizione", t("promessa." + key(q))), "politica:petizione:" + key(q));
				}
			}
		}
		return w.pagina("politica");
	}

	/** Who can still be chosen: all, or the two of the runoff. */
	public static List<Elezioni.Candidato> inCorsa(Comuni.Profilo c, StatoProvincia.Paese p, long day) {
		List<Elezioni.Candidato> all = Elezioni.candidati(c, p);
		if (p.attesa < day) {
			return all;
		}
		int[] two = Elezioni.ballottano(c, p, p.quote);
		return all.stream().filter(k -> k.indice() == two[0] || k.indice() == two[1]).toList();
	}

	/** For which evening the platform can be booked now: tonight, or tomorrow when it is late; -1 when that is already a day of silence [NC3-311]. */
	static long serata(StatoProvincia.Paese p, Comuni.Profilo c, long day, double hour) {
		long when = hour < Allestimenti.PALCO_DA + 1 ? day : day + 1;
		return Fase.di(p, c, when) == Fase.CAMPAGNA ? when : -1;
	}

	private static void fuori(Pagina.Penna w, StatoProvincia.Paese p, Comuni.Profilo c, Io me, Fase f) {
		boolean twice = p.giocatore != null && p.giocatore.chi.equals(me.chi) && p.giocatore.mandati >= Regole.get().mandati();
		if (f != Fase.NIENTE && f != Fase.DEPOSITO) {
			w.piccolo(t("liste_chiuse"));
		} else if (me.escluso) {
			w.male(t("escluso"));
		} else if (me.condannato) {
			w.male(t("condannato"));
		} else if (twice) {
			w.avviso(t("due_mandati", Regole.get().mandati()));
		} else if (!me.residente) {
			w.avviso(t("non_residente", c.nome()));
		} else {
			w.testo(t("candidarsi", Regole.get().firme(c)));
			w.tasto(t("tasto.candidati"), "politica:candidati");
		}
	}

	/** To stand for the council, on one of the lists of the town [PE-9]. */
	private static void consiglio(Pagina.Penna w, Comuni.Profilo c, Io me, Fase f) {
		if (f != Fase.NIENTE && f != Fase.DEPOSITO || !me.residente || me.condannato || me.escluso) {
			return;
		}
		w.riga();
		w.testo(t("consiglio_come", c.consiglieri()));
		List<Amministrazione.Lista> lists = Amministrazione.liste(c);
		for (int k = 0; k < lists.size(); k++) {
			w.tasto(t("tasto.aspira", lists.get(k).nome()), "politica:aspira:" + k);
		}
	}

	private static void aspirante(Pagina.Penna w, Aspirante k, Comuni.Profilo c, StatoProvincia.Paese p, Fase f, long day) {
		w.titolo(t("aspirante", Amministrazione.liste(c).get(k.lista).nome()));
		w.dato(t("preferenze"), Component.literal(String.valueOf(k.preferenze)));
		w.dato(t("posto"), Component.literal(k.posto(c, p.mandato + 1) + 1 + "º"));
		w.piccolo(t(Aspirante.dueNomi(c) ? "preferenze_due" : "preferenze_una"));
		if (f == Fase.NIENTE || f == Fase.DEPOSITO) {
			w.testo(t("aspirante_aspetta"));
			w.tasto(t(k.donna ? "tasto.candidato" : "tasto.candidata"), "politica:aspira_genere");
			w.tasto(t("tasto.ritira"), "politica:aspira_ritira");
		} else if (f == Fase.CAMPAGNA && p.attesa < day) {
			w.testo(t("aspirante_chiede", k.giorno == day ? k.oggi : 0, Aspirante.AL_GIORNO));
		} else {
			w.piccolo(t("silenzio"));
		}
	}

	private static void lista(Pagina.Penna w, Corsa k, Comuni.Profilo c) {
		w.titolo(t("tua_lista", k.lista().nome()));
		w.tasto(t("tasto.nome"), "politica:nome");
		w.tasto(t(k.sindaca ? "tasto.sindaco" : "tasto.sindaca"), "politica:genere");
		int most = Regole.get().promesse();
		w.testo(t("promesse", k.promesse.size(), most));
		for (Problema q : Problema.values()) {
			boolean on = k.promesse.contains(q);
			if (on) {
				w.buono(t("promessa." + key(q)));
				w.tasto(t("tasto.togli"), "politica:promessa:" + key(q));
			} else if (k.promesse.size() < most) {
				w.tasto(t("promessa." + key(q)), "politica:promessa:" + key(q));
			}
		}
		int need = Regole.get().firme(c);
		w.dato(t("firme"), Component.literal(k.firme + " / " + need));
		w.piccolo(t(k.firme >= need ? "firme.bastano" : "firme.come"));
		w.tasto(t("tasto.ritira"), "politica:ritira");
	}

	private static void campagna(Pagina.Penna w, Corsa k, Comuni.Profilo c, StatoProvincia.Paese p, Fase f, long day, double hour) {
		int need = Regole.get().firme(c);
		w.titolo(t("tua_lista", k.lista().nome()));
		if (k.offerto && k.offerta == 0) { // as long as one has not answered, there is a way to report it
			w.avviso(t("offerta_aperta"));
			w.tasto(t("tasto.offerta"), "politica:offerta");
		}
		double[] parts = k.parti(need);
		for (int i = 0; i < parts.length; i++) {
			if (i == 6 && parts[i] == 0) {
				continue;
			}
			int n = Math.clamp(Math.round((float) (parts[i] / MASSIMI[i] * 5)), 0, 5);
			w.dato(t("parte." + PARTI[i]), Component.literal(parts[i] < 0 ? "−" : "●".repeat(n) + "○".repeat(5 - n)));
		}
		if (k.multe > 0) {
			w.male(t("multe", k.multe));
		}
		w.dato(t("spesa"), Component.literal(Money.format(k.spesa) + " / " + Money.format(Regole.get().tetto(c))));
		k.spese.forEach((what, cents) -> w.piccolo(Component.empty().append(t("rendiconto." + what)).append(": " + Money.format(cents)))); // whoever asks where the money goes reads it here
		if (k.abusivi == 2 || k.abusivi == 4) {
			w.male(t("abusivi_scoperti"));
		}
		if (f == Fase.SILENZIO) {
			w.avviso(t("silenzio"));
			return;
		}
		if (f != Fase.CAMPAGNA) {
			return;
		}
		w.piccolo(t("manifesti_come", k.tabelloni.size(), Corsa.TABELLONI));
		w.piccolo(t("porte_come", k.giornoPorte == day ? k.porteOggi : 0, Regole.get().visite()));
		if (k.comizio == day) {
			w.buono(t("palco_oggi"));
		} else if (k.comizio > day) {
			w.buono(t("palco_domani"));
		} else if (k.comiziFatti < Regole.get().comizi() && serata(p, c, day, hour) >= 0) {
			w.tasto(t("tasto.palco", Money.format(Politica.PALCO)), "politica:palco");
		}
		if (k.cena == day) {
			w.buono(t("cena_oggi"));
		} else if (k.cena > day) {
			w.buono(t("cena_domani"));
		} else if (k.cenaPunti == 0 && serata(p, c, day, hour) >= 0) {
			w.tasto(t("tasto.cena", Money.format(Politica.CENA)), "politica:cena");
		}
		if (k.abusivi == 0) {
			w.piccolo(t("abusivi_come", Money.format(Regole.get().affissione())));
			w.tasto(t("tasto.abusivi"), "politica:abusivi");
		}
		if (k.confronto == 0 && Fase.voto(p, c, day) - day <= 3 && hour >= 18 && hour < 21.5) {
			w.tasto(t("tasto.radio"), "politica:radio");
		} else if (k.confronto == 0) {
			w.piccolo(t("radio_quando"));
		}
		if (p.attesa >= day) {
			for (Elezioni.Candidato other : Elezioni.candidati(c, p)) {
				boolean out = inCorsa(c, p, day).stream().noneMatch(q -> q.indice() == other.indice());
				if (out && k.alleati.contains(other.indice())) {
					w.buono(t("alleato", other.persona().intero()));
				} else if (out) {
					w.tasto(t("tasto.alleanza", other.persona().intero(), Elezioni.lista(c, p, other).nome()), "politica:alleanza:" + other.indice());
				}
			}
		}
	}
}
