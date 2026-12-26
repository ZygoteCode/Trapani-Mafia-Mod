package it.trapanimafia.forze;

import it.trapanimafia.economy.Money;
import it.trapanimafia.forze.Enti.Bando;
import it.trapanimafia.forze.Enti.Ente;
import it.trapanimafia.forze.Operatore.Passo;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The pages of the civil service: its half of the app «Concorsi» and the sheet of who runs a project (phase 28 [FA-27, FA-28, FA-29]). Pure. */
final class PaginaCivile {
	static final String K = "trapani_mafia.forze.civile.";
	private static final String QUI = "concorsi/civile";

	private PaginaCivile() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component nome(Ente e) {
		return t("ente." + e.id());
	}

	private static Component numero(Object n) {
		return Component.literal(String.valueOf(n));
	}

	private static Component domande(long day) {
		return Operatore.prorogato(day) ? t("prorogate") : Operatore.aperto(day) ? t("aperte") : t("fra_giorni", Operatore.prossimo(day));
	}

	/** What the first page of the app says of it. */
	static void voce(Pagina.Penna w, Operatore o, long day) {
		w.avviso(t("titolo")).testo(t("stato." + o.passo().name().toLowerCase(Locale.ROOT), nome(o.suo())));
		boolean out = o.passo() == Passo.FUORI || o.passo() == Passo.FINITO;
		if (out) {
			w.dato(t("domande"), domande(day));
		}
		w.tasto(t(out ? "tasto.progetti" : "tasto.mio"), "civile");
	}

	/** The eight projects. */
	static Pagina progetti(Operatore o, long day) {
		Bando b = Enti.bando();
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("bando", b.eta()[0], b.eta()[1], b.ore(), Money.format(b.assegno()))).dato(t("domande"), domande(day));
		if (o.posto() > 0) {
			w.piccolo(t("ultima", nome(o.suo()), o.posto(), o.punti()));
		}
		for (Ente e : Enti.tutti()) {
			w.tasto(nome(e), "civile_ente" + e.numero());
		}
		if (o.posto() > 0) {
			w.tasto(t("tasto.lista"), "civile_lista");
		}
		return w.piccolo(t("nota")).pagina(QUI);
	}

	/** One of them. */
	static Pagina ente(Operatore o, Ente e, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(nome(e)).testo(t("ente." + e.id() + ".testo")).dato(t("posti"), numero(e.posti())).dato(t("durata"), t("mesi", e.mesi(), e.settimane())).dato(t("domande"), domande(day)).tasto(t("tasto.dove"), "civile_dove" + e.numero());
		if (o.puoFareDomanda(day)) {
			w.tasto(t("tasto.domanda"), "civile_domanda" + e.numero()).piccolo(t("una_sola"));
		}
		return w.pagina(QUI + "/ente");
	}

	/** Where one is with one's own. */
	static Pagina mio(Operatore o, long day) {
		Ente e = o.suo();
		Bando b = Enti.bando();
		Pagina.Penna w = new Pagina.Penna().titolo(nome(e));
		switch (o.passo()) {
			case COLLOQUIO -> w.testo(t("mio.colloquio")).dato(t("mio.dal"), Agenda.data(o.primoColloquio())).dato(t("mio.al"), Agenda.data(o.ultimoColloquio()));
			case LISTA -> w.testo(t("mio.lista", o.punti())).dato(t("mio.esce"), Agenda.data(o.giornoLista()));
			case ATTESA -> {
				w.buono(t(o.subentra() ? "mio.subentro" : "mio.preso", o.posto()));
				w.dato(t("mio.inizio"), Agenda.data(o.dal()));
			}
			case SERVIZIO -> {
				w.dato(t("mio.settimana"), Component.literal(Math.min(e.settimane(), o.settimane() + 1) + "/" + e.settimane())).dato(t("mio.ore"), Component.literal(o.ore() + "/" + b.ore())).dato(t("mio.lezioni"), Component.literal(o.lezioni() + "/" + Operatore.LEZIONI));
				w.dato(t("mio.turni"), numero(o.turni())).dato(t("mio.assegno"), Component.literal(Money.format(b.assegno())));
				if (o.sospeso(day)) {
					w.male(t("mio.sospeso", Money.format(o.fermo())));
				} else if (o.vuote() > 0) {
					w.male(t("mio.vuota"));
				}
				w.piccolo(t("mio.come", Operatore.INTERO));
			}
			default -> w.testo(t("stato.fuori"));
		}
		w.tasto(t("tasto.dove"), "civile_dove" + e.numero());
		if (o.posto() > 0) {
			w.tasto(t("tasto.lista"), "civile_lista");
		}
		return w.tasto(t("tasto.lascia"), "civile_lascia").pagina(QUI);
	}

	static Pagina lascia(Operatore o) {
		return new Pagina.Penna().titolo(t("tasto.lascia")).testo(t(o.inServizio() ? "lascia.servizio" : "lascia.domanda", nome(o.suo()))).tasto(t("lascia.si"), "civile_lascia_si").tasto(t("lascia.no"), "civile").pagina(QUI + "/lascia");
	}

	static Pagina lista(Operatore o, String me) {
		Ente e = o.suo();
		Pagina.Penna w = new Pagina.Penna().titolo(t("tasto.lista")).piccolo(nome(e));
		List<Ferma.Candidato> all = Operatore.altri(o.ente(), o.lista());
		for (int n = 1, k = 0; n <= all.size() + 1; n++) {
			if (n == o.posto()) {
				w.buono(Component.literal(n + ". " + me + "  " + o.punti()));
			} else {
				w.dato(Component.literal(n + ". " + all.get(k).nome()), numero(all.get(k++).punti()));
			}
			if (n == e.posti()) {
				w.riga();
			}
		}
		int gone = Operatore.rinunce(o.ente(), o.lista());
		if (gone > 0) {
			w.piccolo(t("lista.rinunce", gone));
		}
		return w.piccolo(Component.translatable(PaginaConcorsi.K + "graduatoria.nomi")).pagina(QUI + "/lista");
	}

	/** The sheet of who runs a project, for who serves there. */
	static Pagina incarichi(Operatore o, long day, double hour, boolean busy) {
		Pagina.Penna w = new Pagina.Penna().titolo(nome(o.suo()));
		if (busy) {
			return w.testo(t("foglio.finisci")).tasto(Component.translatable(PaginaConcorsi.K + "tasto.basta"), "basta").pagina("incarichi");
		}
		if (!o.inServizio()) {
			return w.testo(t("foglio.niente")).pagina("incarichi");
		}
		w.dato(t("mio.ore"), Component.literal(o.ore() + "/" + Enti.bando().ore()));
		if (!Operatore.aperta(day, hour)) {
			return w.testo(t("foglio.chiuso")).pagina("incarichi");
		}
		if (o.restano(day) <= 0) {
			return w.testo(t(o.ore() >= Enti.bando().ore() ? "foglio.settimana" : "foglio.basta")).pagina("incarichi");
		}
		w.testo(t("foglio.oggi"));
		for (Incarico i : o.suo().incarichi()) {
			w.tasto(t("incarico." + i.id()), "incarico_" + i.id());
		}
		int next = o.prossimaLezione();
		if (next >= 0) {
			w.riga();
			if (o.puoStudiare(day)) {
				w.tasto(t("lezione", next + 1, t("modulo." + next)), "lezione");
			} else {
				w.piccolo(t("lezione.domani"));
			}
		}
		return w.pagina("incarichi");
	}
}
