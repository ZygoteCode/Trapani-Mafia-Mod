package it.trapanimafia.armi;

import it.trapanimafia.armi.Domande.Domanda;
import it.trapanimafia.armi.Domande.Materia;
import it.trapanimafia.armi.Pratiche.Pratica;
import it.trapanimafia.armi.Pratiche.Stato;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The sheets of the offices (phase 29 [AR-8…AR-11, AR-16]): the exam question by question and how it went, the manual, the window of the licences, the desk of the section, the course, the visit. Pure. */
final class PaginaUffici {
	private static final String K = "trapani_mafia.armi.";

	private PaginaUffici() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component nome(Documento d) {
		return Component.translatable(d.key());
	}

	// ------------------------------------------------------------------ the exam

	/** A question of the sheet; {@code book} is the name of the pages that listen. */
	static Pagina domanda(String book, Component title, Domanda q, int n, int of) {
		Pagina.Penna w = new Pagina.Penna().titolo(title).piccolo(t("esame.numero", n + 1, of, q.materia().nome())).testo(q.testo());
		if (q.tavola() != null) {
			w.disegno(Fauna.tavola(q.tavola(), false));
		}
		w.riga();
		for (int k = 0; k < 3; k++) {
			w.tasto(q.risposte().get(k), "risposta/" + n + "/" + k);
		}
		return w.pagina(book);
	}

	/** How it went: how many right, what to read again. */
	static Pagina esito(int right, int of, int least, Map<Materia, Integer> wrong) {
		boolean passed = right >= least;
		Pagina.Penna w = new Pagina.Penna().titolo(t("esame.titolo"));
		if (passed) {
			w.buono(t("esame.promosso")).dato(t("esame.giuste"), Component.literal(right + "/" + of)).testo(t("esame.promosso.dice"));
		} else {
			w.male(t("esame.bocciato")).dato(t("esame.giuste"), Component.literal(right + "/" + of)).testo(t("esame.bocciato.dice", least, (int) Dati.numero("esame.riprova")));
		}
		if (!wrong.isEmpty()) {
			w.riga().avviso(t("esame.ripassa"));
			for (Materia m : Materia.values()) {
				if (wrong.getOrDefault(m, 0) > 0) {
					w.dato(m.nome(), t(wrong.get(m) == 1 ? "esame.sbagliata" : "esame.sbagliate", wrong.get(m)));
				}
			}
		}
		return w.pagina("esame_caccia/esito");
	}

	/** How many paragraphs each chapter of the manual has. */
	static final Map<Materia, Integer> CAPITOLI = Map.of(Materia.NORME, 7, Materia.SICUREZZA, 7, Materia.SOCCORSO, 5, Materia.ETICA, 5);

	/** The manual: its chapters, and the animals one by one. */
	static Pagina manuale(String about) {
		if (about.startsWith("animale/")) {
			return animale(about.substring(8));
		}
		for (Materia m : Materia.values()) {
			if (about.equals(m.id()) && m != Materia.FAUNA) {
				Pagina.Penna w = new Pagina.Penna().titolo(m.nome());
				for (int k = 0; k < CAPITOLI.get(m); k++) {
					w.testo(t("manuale." + m.id() + "." + k));
				}
				return w.pagina("documenti/manuale");
			}
		}
		Pagina.Penna w = new Pagina.Penna().titolo(t("manuale.titolo")).testo(t("manuale.testo"));
		for (Materia m : Materia.values()) {
			w.tasto(m.nome(), "documenti:manuale/" + (m == Materia.FAUNA ? "animale/" + Fauna.tutte().getFirst().id() : m.id()));
		}
		return w.piccolo(t("manuale.nota")).pagina("documenti/manuale");
	}

	/** The card of an animal: its plate, whether it may be hunted, when, how many, where it lives. */
	private static Pagina animale(String id) {
		Fauna.Specie s = Fauna.di(id);
		List<Fauna.Specie> all = Fauna.tutte();
		if (s == null) {
			s = all.getFirst();
		}
		int at = all.indexOf(s);
		Pagina.Penna w = new Pagina.Penna().titolo(s.nome()).piccolo(Component.literal((at + 1) + "/" + all.size())).disegno(Fauna.tavola(s.id(), false)).testo(Component.translatable(s.key() + ".dice"));
		Component may = Component.translatable(s.stato().key());
		if (s.stato().siCaccia()) {
			w.buono(may);
		} else {
			w.male(may);
		}
		Calendario.Apertura open = Calendario.di(s.id());
		if (open != null) {
			w.dato(t("manuale.mesi"), Domande.mesi(Calendario.mese(open.dal()), Calendario.mese(open.al()))).dato(t("manuale.capi"), Component.literal(String.valueOf(open.giorno())));
		}
		w.dato(t("manuale.dove"), Domande.luogo(s.habitat().getFirst())).dato(t("manuale.ora"), Domande.momento(s.ore()));
		return w.tasto(t("manuale.prossimo"), "documenti:manuale/animale/" + all.get((at + 1) % all.size()).id()).tasto(t("manuale.indice"), "documenti:manuale").pagina("documenti/manuale");
	}

	// ------------------------------------------------------------------ the window of the licences

	/** What one may ask for at the window, in its order. */
	static final List<Documento> SERVIZI = List.of(Documento.PORTO_CACCIA, Documento.PORTO_SPORTIVO, Documento.NULLA_OSTA, Documento.TRASPORTO);

	static long prezzo(Documento d) {
		return Dati.prezzo(d.licenza() ? "licenza" : d == Documento.NULLA_OSTA ? "nulla_osta" : d == Documento.TRASPORTO ? "trasporto" : d.id());
	}

	/** Whether a paper is still good for so long that nobody gives another. */
	static boolean presto(Documento what, Documenti d, long day) {
		return d.ha(what, day) && d.resta(what, day) > what.giorni / 5;
	}

	/** Whether something that lies in the store may go back to who had it. */
	static boolean torna(Fascicolo.Deposito one, Documenti d, long day) {
		Vendita.Esito how = Vendita.arma(d, Catalogo.arma(one.arma()), day);
		return one.torna() && (how == Vendita.Esito.SI || how == Vendita.Esito.TROPPE);
	}

	/** {@code handOver} by which day what one has is to be left here, -1 when nothing is. */
	static Pagina licenze(Documenti d, Pratiche q, Fascicolo f, long handOver, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("licenze.titolo")).testo(t("licenze.testo"));
		if (!d.daDenunciare().isEmpty()) {
			w.riga().avviso(t("licenze.denuncia")).testo(t(d.inRitardo(day) ? "licenze.denuncia.tardi" : "licenze.denuncia.dice", d.daDenunciare().size())).tasto(t("licenze.denuncia.tasto"), "licenze:denuncia");
		}
		if (handOver >= 0 && !d.armi().isEmpty()) {
			w.riga().male(t("licenze.consegna")).testo(t("licenze.consegna.testo", d.armi().size(), Math.max(0, handOver - day))).tasto(t("licenze.consegna.tasto"), "licenze:consegna");
		}
		if (!f.deposito().isEmpty()) {
			w.riga().avviso(t("licenze.deposito"));
			for (Fascicolo.Deposito one : f.deposito()) {
				w.dato(Component.translatable("item.trapani_mafia." + one.arma()), Component.literal(Carica.scritta(one.matricola())));
				if (torna(one, d, day)) {
					w.tasto(t("licenze.deposito.ritira", Money.format(Fascicolo.CUSTODIA)), "licenze:deposito/" + one.matricola());
				} else {
					w.piccolo(t(one.torna() ? "licenze.deposito.resta" : "licenze.deposito.mai"));
				}
			}
		}
		for (Documento what : SERVIZI) {
			Pratica p = q.di(what);
			w.riga().avviso(nome(what));
			if (p != null) {
				stato(w, p, day);
				if (p.stato() == Stato.PRONTA) {
					w.tasto(t("licenze.ritira"), "licenze:ritira/" + what.id());
				}
				continue;
			}
			List<Documento> missing = Pratiche.manca(what, d, day);
			if (presto(what, d, day)) {
				w.buono(t("licenze.valido", d.resta(what, day)));
			} else if (!missing.isEmpty()) {
				missing.forEach(m -> w.piccolo(t("licenze.manca", nome(m))));
			} else {
				w.tasto(t(d.ha(what, day) ? "licenze.rinnova" : "licenze.chiedi", Money.format(prezzo(what))), "licenze:chiedi/" + what.id());
			}
		}
		return w.piccolo(t("licenze.nota")).pagina("licenze");
	}

	/** Where a paper is, in words. */
	static void stato(Pagina.Penna w, Pratica p, long day) {
		Component how = Component.translatable(p.stato().key());
		switch (p.stato()) {
			case PRONTA -> w.buono(how);
			case RESPINTA, CHIUSA -> w.male(how).testo(Component.translatable(p.motivo().key()));
			default -> {
				long left = Math.max(1, p.pronta() - day);
				w.testo(how).piccolo(t(left == 1 ? "pratica.domani" : "pratica.giorni", left));
			}
		}
	}

	/** What the phone says of what is going on at the offices: the seat booked, the papers asked for. */
	static void inCorso(Pagina.Penna w, Pratiche q, long day) {
		if (q.prenotato() < day && q.aperte().isEmpty()) {
			return;
		}
		w.riga().avviso(t("pratica.titolo"));
		if (q.prenotato() >= day) {
			w.dato(t("esame.titolo"), t(q.prenotato() == day ? "esame.oggi" : q.prenotato() == day + 1 ? "esame.domani" : "esame.tra", q.prenotato() - day));
		}
		for (Pratica p : q.aperte()) {
			w.dato(nome(p.cosa()), Component.empty());
			stato(w, p, day);
			if (p.stato() == Stato.RESPINTA) {
				w.tasto(t("pratica.ricorso"), "documenti:ricorso/" + p.cosa().id());
			}
		}
	}

	// ------------------------------------------------------------------ the desk of the section

	static Pagina segreteria(Documenti d, long day, boolean course) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("sezione.nome")).testo(t("sezione.testo"));
		w.dato(t("sezione.orari"), t("sezione.orari.dice"));
		w.riga().avviso(nome(Documento.TESSERA));
		if (presto(Documento.TESSERA, d, day)) {
			w.buono(t("licenze.valido", d.resta(Documento.TESSERA, day)));
		} else {
			w.testo(t("sezione.tessera")).tasto(t(d.carta(Documento.TESSERA) == null ? "sezione.iscrivi" : "sezione.rinnova", Money.format(Dati.prezzo("tessera"))), "sezione:tessera");
		}
		w.riga().avviso(nome(Documento.MANEGGIO));
		if (presto(Documento.MANEGGIO, d, day)) {
			w.buono(t("licenze.valido", d.resta(Documento.MANEGGIO, day)));
		} else {
			w.testo(t(course ? "sezione.corso.adesso" : "sezione.corso", Money.format(Dati.prezzo("corso"))));
		}
		return w.pagina("sezione");
	}

	// ------------------------------------------------------------------ the course

	/** A step of the lesson; {@code shown} the figure that has been touched, or -1. */
	static Pagina lezione(int step, long seed, int shown) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("corso.titolo")).piccolo(t("corso.numero", step + 1, Lezione.PASSI)).testo(Lezione.testo(step)).disegno(Lezione.disegno(step, seed, "corso_armi:figura/", shown));
		if (!Lezione.chiede(step)) {
			return w.tasto(t("corso.avanti"), "corso_armi:avanti/" + step).pagina("corso_armi");
		}
		if (shown < 0) {
			return w.piccolo(t("corso.tocca")).pagina("corso_armi");
		}
		boolean right = shown == Lezione.giusta(step, seed);
		return (right ? w.buono(t("corso.bene")) : w.male(t("corso.male"))).testo(t("corso.passo." + step + ".perche")).tasto(t("corso.avanti"), "corso_armi:avanti/" + step).pagina("corso_armi");
	}

	static Pagina corsoEsito(boolean passed, int right, int of) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("corso.titolo")).dato(t("esame.giuste"), Component.literal(right + "/" + of));
		return passed ? w.buono(t("corso.fatto")).testo(t("corso.fatto.dice")).pagina("corso_armi") : w.male(t("corso.rifai")).testo(t("corso.rifai.dice")).tasto(t("corso.ancora"), "corso_armi:ancora").pagina("corso_armi");
	}

	// ------------------------------------------------------------------ the visit

	/** The board of the sight, the sounds, the four questions; {@code said} the things somebody has said yes to. */
	static Pagina visita(int step, long seed) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("visita.titolo"));
		if (step == 0) {
			w.testo(t("visita.vista", Vista.CHIESTA + 1)).disegno(Vista.tabella(seed));
			String[] rows = Vista.letture(seed);
			for (int k = 0; k < 3; k++) {
				w.tasto(Component.literal(rows[k]), "visita:vista/" + k);
			}
			return w.pagina("visita");
		}
		if (step <= Vista.SUONI) {
			return w.piccolo(Component.literal(step + "/" + Vista.SUONI)).testo(t("visita.udito")).tasto(t("visita.sinistra"), "visita:udito/-1").tasto(t("visita.destra"), "visita:udito/1").tasto(t("visita.niente"), "visita:udito/0").tasto(t("visita.ancora"), "visita:ancora").pagina("visita");
		}
		int n = step - Vista.SUONI - 1;
		return w.piccolo(Component.literal((n + 1) + "/" + Vista.DOMANDE)).testo(t("visita.domanda." + n)).tasto(t("visita.si"), "visita:risposta/1").tasto(t("visita.no"), "visita:risposta/0").pagina("visita");
	}

	/** What the doctor says at the end: always fit, with what there is to be careful about. */
	static Pagina visitaEsito(boolean glasses, boolean hearing, Set<Integer> said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("visita.titolo")).buono(t("visita.idoneo"));
		if (glasses) {
			w.testo(t("visita.occhiali"));
		}
		if (hearing) {
			w.testo(t("visita.cuffie"));
		}
		for (int k = 0; k < Vista.DOMANDE; k++) {
			if (said.contains(k)) {
				w.testo(t("visita.domanda." + k + ".dice"));
			}
		}
		return w.piccolo(t("visita.nota", Documento.CERTIFICATO_MEDICO.giorni)).pagina("visita");
	}
}
