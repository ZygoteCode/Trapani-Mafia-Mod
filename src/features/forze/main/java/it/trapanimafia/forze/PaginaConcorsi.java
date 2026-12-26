package it.trapanimafia.forze;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.forze.Ferma.Compito;
import it.trapanimafia.forze.Ferma.Passo;
import it.trapanimafia.forze.Ferma.Prova;
import it.trapanimafia.forze.Ferma.Turno;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The pages of the app «Concorsi», where the call of the volunteers and that of the civil service stand side by side (phase 28 [FA-18, FA-21, FA-24, FA-26, FA-27]), and the sheet of who gives the orders in the yard. Pure. */
final class PaginaConcorsi {
	static final String K = "trapani_mafia.forze.concorsi.";

	private PaginaConcorsi() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component gradoNome(String id) {
		return t("grado." + id);
	}

	/** The first page: the two calls, neither before the other for more than its place. */
	static Pagina prima(Ferma f, long day, boolean career, java.util.function.Consumer<Pagina.Penna> civile) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("nota"));
		if (civile != null) {
			civile.accept(w);
			w.riga();
		}
		if (career) {
			w.avviso(t("forze"));
			w.testo(t("stato." + f.passo().name().toLowerCase(Locale.ROOT)));
			if (f.passo() == Passo.FUORI) {
				w.dato(t("domande"), Ferma.finestra(day) != null ? t("aperte") : t("fra_giorni", Ferma.prossima(day)));
			}
			w.tasto(t("tasto.bando"), "concorsi:bando");
		}
		return w.pagina("concorsi");
	}

	/** The call of the volunteers: what it takes, what it gives, and where one is with it. */
	static Pagina bando(Ferma f, long day, double hour, boolean clean) {
		Ferma.Regole r = Ferma.regole();
		Pagina.Penna w = new Pagina.Penna().titolo(t("forze"));
		switch (f.passo()) {
			case FUORI -> {
				w.testo(t("bando.testo", r.eta()[0], r.eta()[1], r.ferma()));
				Ferma.Finestra open = Ferma.finestra(day);
				w.dato(t("bando.posti"), Component.literal(String.valueOf(open != null ? open.posti() : Ferma.posti(day + Ferma.prossima(day))))).dato(t("bando.paga"), Component.literal(Money.format(r.gradi().getFirst().paga())));
				w.dato(t("domande"), open != null ? t("aperte") : t("fra_giorni", Ferma.prossima(day)));
				if (f.prove().posto() > 0 && f.prove().tutte()) {
					w.piccolo(t("bando.ultima", f.prove().posto(), f.prove().punti()));
				}
				if (!clean) {
					w.male(t("bando.condanne"));
				} else if (f.puoFareDomanda(day)) {
					w.tasto(t("tasto.domanda"), "concorsi:domanda");
				} else if (open != null && day < f.dal()) {
					w.avviso(t("bando.aspetta", f.dal() - day));
				}
				w.piccolo(t("bando.gioco"));
			}
			case PROVE -> {
				w.testo(t("prove.testo"));
				for (Prova p : Prova.values()) {
					w.dato(t("prova." + p.id()), f.prove().fatta(p) ? t("prova.fatta", p == Prova.CORSA ? f.prove().corsa() : p == Prova.FORZA ? f.prove().forza() : f.prove().colloquio()) : t("prova.manca"));
				}
				w.piccolo(t("prova.visita"));
				if (day < f.dal()) {
					w.avviso(t("prove.da_domani"));
				} else if (!Orario.feriale(day) || hour < 8 || hour >= 17) {
					w.avviso(t("prove.orario"));
				}
				if (!f.prove().fatta(Prova.CORSA)) {
					w.tasto(t("tasto.corsa"), "concorsi:dove_corsa");
				}
				if (!f.prove().fatta(Prova.FORZA) || !f.prove().fatta(Prova.COLLOQUIO)) {
					w.tasto(t("tasto.caserma"), "concorsi:dove_caserma");
				}
				w.tasto(t("tasto.ritira"), "concorsi:ritira");
			}
			case GRADUATORIA -> w.testo(t("graduatoria.testo", f.prove().punti())).dato(t("graduatoria.esce"), f.dal() <= day ? t("oggi") : Agenda.data(f.dal()));
			case CORSO -> {
				w.dato(t("corso.giorno"), Component.literal((Math.min(r.corso().size(), f.corso().giorni()) + 1) + "/" + (r.corso().size() + 1)));
				if (f.giuramento()) {
					w.buono(t("corso.giuramento"));
				} else if (f.compiti(day).isEmpty()) {
					w.testo(day < f.dal() ? t("corso.domani", Agenda.data(f.dal())) : t("corso.riposo"));
				} else {
					for (Compito c : f.compiti(day)) {
						w.dato(t("compito." + c.id()), t(f.fatto(c, day) ? "fatto" : "da_fare"));
					}
				}
				if (f.corso().assenze() > 0) {
					w.male(t("corso.assenze", f.corso().assenze(), r.assenze()));
				}
				w.tasto(t("tasto.caserma"), "concorsi:dove_caserma").tasto(t("tasto.ritira"), "concorsi:ritira");
			}
			case SERVIZIO -> servizio(w, f, day);
		}
		if (f.prove().posto() > 0) {
			w.tasto(t("tasto.graduatoria"), "concorsi:graduatoria");
		}
		return w.tasto(t("tasto.gradi"), "concorsi:gradi").pagina("concorsi/bando");
	}

	private static void servizio(Pagina.Penna w, Ferma f, long day) {
		w.disegno(Distintivi.di(f.servizio().grado())).dato(gradoNome(f.grado().id()), Component.literal(f.servizio().punti() + (f.dopo() == null ? "" : "/" + f.dopo().punti())));
		w.dato(t("servizio.sede"), t("sede.breve." + f.servizio().sede())).dato(t("servizio.turni"), Component.literal(String.valueOf(f.servizio().turni()))).dato(t("servizio.paga"), Component.literal(Money.format(f.grado().paga())));
		Disciplina d = Disciplina.di(f);
		if (d != Disciplina.NIENTE) {
			w.male(t("disciplina." + d.id()));
		}
		if (f.promuovibile() && f.dopo().esame()) {
			w.buono(t("servizio.esame", gradoNome(f.dopo().id())));
		}
		if (f.servizio().prenotato() >= day) {
			w.avviso(t("servizio.prenotato", Agenda.data(f.servizio().prenotato()), CityCalendar.clock(f.servizio().ora()))).tasto(t("tasto.disdici"), "concorsi:disdici");
		} else if (d != Disciplina.CONSEGNA) {
			w.testo(t("servizio.come")).tasto(t("tasto.domani", "8:30"), "concorsi:domani_mattina").tasto(t("tasto.domani", "14:00"), "concorsi:domani_pomeriggio");
		}
		w.dato(t("servizio.licenza"), Component.literal(String.valueOf(f.licenza(day))));
		if (f.licenza(day) > 0) {
			w.tasto(t("tasto.licenza"), "concorsi:licenza");
		}
		w.tasto(t("tasto.caserma"), "concorsi:dove_caserma").tasto(t("tasto.trasferimento"), "concorsi:sedi").tasto(t("tasto.congedo"), "concorsi:congedo");
	}

	/** Where one can ask to be moved to: the yards that have people in them. */
	static Pagina sedi(Ferma f, List<String> where) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tasto.trasferimento")).testo(t("trasferimento.testo"));
		for (String z : where) {
			if (!z.equals(f.servizio().sede())) {
				w.tasto(t("sede." + z), "concorsi:sede_" + z);
			}
		}
		return w.pagina("concorsi/sedi");
	}

	static Pagina congedo(Ferma f) {
		return new Pagina.Penna().titolo(t("tasto.congedo")).testo(t("congedo.testo", f.servizio().turni())).tasto(t("congedo.si"), "concorsi:congedo_si").tasto(t("congedo.no"), "concorsi:bando").pagina("concorsi/congedo");
	}

	/** The list: the first ones, those round one's own place, the line under the last who is in. */
	static Pagina graduatoria(Ferma f, String me) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tasto.graduatoria"));
		List<Ferma.Candidato> all = Ferma.altri(f.prove().lista());
		int places = Ferma.posti(f.prove().lista()), mine = f.prove().posto(), n = 1;
		for (int k = 0; n <= all.size() + 1 && n <= 16; n++) {
			boolean my = n == mine;
			Component who = my ? Component.literal(n + ". " + me) : Component.literal(n + ". " + all.get(k).nome());
			Component points = Component.literal(String.valueOf(my ? f.prove().punti() : all.get(k).punti()));
			if (my) {
				w.buono(Component.literal(n + ". " + me + "  " + f.prove().punti()));
			} else {
				w.dato(who, points);
				k++;
			}
			if (n == places) {
				w.riga();
			}
		}
		if (mine > 16) {
			w.testo(Component.literal("…")).buono(Component.literal(mine + ". " + me + "  " + f.prove().punti()));
		}
		return w.piccolo(t("graduatoria.nomi")).pagina("concorsi/graduatoria");
	}

	static Pagina gradi(Ferma f) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tasto.gradi")).disegno(Distintivi.di(-1));
		List<Ferma.Grado> all = Ferma.regole().gradi();
		for (int k = 0; k < all.size(); k++) {
			Ferma.Grado g = all.get(k);
			w.dato(Component.literal((k + 1) + ". ").append(gradoNome(g.id())), Component.literal(g.punti() + (g.esame() ? " *" : "")));
		}
		return w.piccolo(t("gradi.nota")).pagina("concorsi/gradi");
	}

	// ------------------------------------------------------------------ the sheet in the yard

	/** What who gives the orders has for somebody now. */
	static Pagina istruttore(Ferma f, long day, double hour, boolean busy) {
		return istruttore(f, day, hour, busy, Fuori.NIENTE);
	}

	/** What there is to do out of the yard: the lorry for the training ground, a place in the column (phase 28 [FA-41, FA-43]). */
	record Fuori(boolean campo, boolean colonna) {
		static final Fuori NIENTE = new Fuori(false, false);
	}

	static Pagina istruttore(Ferma f, long day, double hour, boolean busy, Fuori out) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("istruttore"));
		if (busy) {
			return w.testo(t("istruttore.finisci")).tasto(t("tasto.basta"), "caserma:basta").pagina("caserma");
		}
		switch (f.passo()) {
			case PROVE -> {
				if (f.provabile(Prova.FORZA, day, hour)) {
					w.testo(t("istruttore.forza")).tasto(t("tasto.comincia"), "caserma:prova_forza");
				} else {
					w.testo(t(f.prove().fatta(Prova.FORZA) ? "istruttore.forza_fatta" : "prove.orario"));
				}
				if (!f.prove().fatta(Prova.COLLOQUIO)) {
					w.piccolo(t("istruttore.colloquio"));
				}
			}
			case CORSO -> {
				if (f.giuramento()) {
					w.buono(t("istruttore.giuramento"));
				} else if (f.compiti(day).isEmpty()) {
					w.testo(t("corso.riposo"));
				} else if (hour < 7.4 || hour >= 18) {
					w.testo(t("istruttore.orario"));
				} else {
					w.testo(t("istruttore.oggi", f.corso().giorni() + 1));
					for (Compito c : f.compiti(day)) {
						if (f.fatto(c, day)) {
							w.dato(t("compito." + c.id()), t("fatto"));
						} else {
							w.tasto(t("compito." + c.id()), "caserma:compito_" + c.id());
						}
					}
				}
			}
			case SERVIZIO -> {
				Disciplina d = Disciplina.di(f);
				if (d == Disciplina.CONSEGNA) {
					w.male(t("disciplina.consegna")).tasto(t("turno.pulizia"), "caserma:turno_pulizia");
				} else if (f.restano(day) <= 0) {
					w.testo(t("istruttore.basta"));
				} else if (hour < 7.4 || hour >= 18) {
					w.testo(t("istruttore.orario"));
				} else {
					w.testo(t("istruttore.turni", f.restano(day)));
					for (Turno s : Turno.values()) {
						w.tasto(t("turno." + s.id()), "caserma:turno_" + s.id());
					}
					if (out.colonna) {
						w.tasto(t("tasto.colonna"), "caserma:colonna");
					}
				}
				if (out.campo) {
					w.riga().piccolo(t("campo.nota")).tasto(t("tasto.campo"), "caserma:campo");
				}
				if (f.promuovibile() && f.dopo().esame()) {
					w.riga().avviso(t("servizio.esame", gradoNome(f.dopo().id()))).tasto(t("tasto.esame"), "caserma:esame");
				}
			}
			default -> w.testo(t("istruttore.niente"));
		}
		return w.pagina("caserma");
	}

	/** A question on its sheet. */
	static Pagina quesito(Quesiti.Serie s, Quesiti.Domanda q, int n) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("serie." + s.id())).piccolo(Component.literal((n + 1) + "/" + s.quante));
		q.testo().forEach(w::testo);
		if (q.disegno() != null) {
			w.disegno(q.disegno());
		}
		w.riga();
		for (int k = 0; k < q.risposte().size(); k++) {
			w.tasto(q.risposte().get(k), "quesito:" + k);
		}
		return w.pagina("quesito");
	}

	/** The letter home: how it begins, how it ends. */
	static Pagina lettera(int half) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("lettera")).testo(t("lettera." + (half == 0 ? "inizio" : "fine"))).riga();
		for (int k = 0; k < 3; k++) {
			w.tasto(t("lettera." + half + "." + k), "lettera:" + k);
		}
		return w.pagina("lettera");
	}

	/** The formula, piece by piece: the text is that of the law. */
	static Pagina formula(int said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("giuramento"));
		for (int k = 0; k < said; k++) {
			w.buono(t("giuramento.formula." + k));
		}
		return said >= Giuramento.PEZZI ? w.pagina("giuramento") : w.tasto(t("giuramento.formula." + said), "giuramento:" + said).pagina("giuramento");
	}
}
