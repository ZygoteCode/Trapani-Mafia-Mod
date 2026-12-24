package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.pompieri.Carriera.Grado;
import it.trapanimafia.provincia.pompieri.Carriera.Lezione;
import it.trapanimafia.provincia.pompieri.Carriera.Passo;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** The sheets of the career (phase 26 [VF-38, VF-42]): at the board how far one has got and where to go now; before who examines, who holds the watch and who commands, the thing itself; the report, the inspector's papers. Pure. */
public final class PaginaCarriera {
	static final String K = Pompieri.K + "carriera.";

	/** Who one has before one: nobody but the board, who examines in the hall, who holds the watch in the court, who commands. */
	public enum Davanti {
		BACHECA, ESAMINATORE, ISTRUTTORE, COMANDANTE
	}

	/**
	 * Who reads, and when.
	 *
	 * @param pulita  whether they have never been convicted; {@code turno} whether they are on a shift, {@code no} why they cannot begin one, null when they can
	 * @param tempi   the best times on the course, in tenths of a second, the best first
	 */
	public record Quadro(String who, long day, double hour, boolean pulita, boolean turno, String no, List<Map.Entry<String, Integer>> tempi) {
	}

	private PaginaCarriera() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component secondi(int tenths) {
		return t("secondi", tenths / 10, tenths % 10);
	}

	private static Component fra(long days) {
		return days <= 0 ? t("oggi") : days == 1 ? t("domani") : t("fra", days);
	}

	/** Three answers under a question. */
	private static void domanda(Pagina.Penna w, String key, String action) {
		w.testo(t(key));
		for (int k = 1; k <= Concorso.RISPOSTE; k++) {
			w.tasto(t(key + "." + k), "vvf_carriera:" + action + k);
		}
	}

	public static Pagina di(Carriera c, Davanti who, Quadro q) {
		Pagina.Penna w = new Pagina.Penna();
		if (who == Davanti.BACHECA || !cosa(w, c, who, q)) {
			w.titolo(t("titolo"));
			punto(w, c, q);
			w.riga();
			w.testo(t("percorso.titolo"));
			w.piccolo(t("percorso.come"));
			int n = 1;
			for (Map.Entry<String, Integer> e : q.tempi()) {
				w.dato(Component.literal(n++ + ". " + e.getKey()), secondi(e.getValue()));
			}
		}
		return w.pagina("vvf_carriera");
	}

	/** How far one has got, and what comes next. */
	private static void punto(Pagina.Penna w, Carriera c, Quadro q) {
		Carriera.Regole r = Carriera.regole();
		switch (c.passo()) {
			case FUORI -> {
				w.testo(t("presenta"));
				if (c.risposte() >= r.domande()) {
					w.male(t("bocciato", c.giuste(), r.domande()));
				}
				if (!Carriera.aperto(q.day())) {
					w.avviso(t("bando.chiuso", fra(Carriera.prossimo(q.day()))));
				} else if (!q.pulita()) {
					w.male(t("bando.fedina"));
				} else {
					w.buono(t("bando.aperto", r.posti(), r.candidati()));
					w.piccolo(t("bando.prove", r.domande(), r.limite()));
					w.tasto(t("tasto.domanda"), "vvf_carriera:domanda");
				}
				w.piccolo(t("vero"));
			}
			case SCRITTO -> {
				w.dato(t("passo"), t("passo.scritto"));
				w.testo(t("scritto.dove", fra(c.dal() - q.day())));
				scadenza(w, c, q);
				w.tasto(t("tasto.dove"), "vvf_carriera:dove");
			}
			case PROVA -> {
				w.dato(t("passo"), t("passo.prova"));
				w.dato(t("scritto.fatto"), t("su", c.giuste(), r.domande()));
				w.testo(t("prova.dove", r.limite()));
				if (c.prova() > 0) {
					w.dato(t("prova.migliore"), secondi(c.prova()));
				}
				scadenza(w, c, q);
				w.tasto(t("tasto.dove"), "vvf_carriera:dove");
			}
			case COLLOQUIO -> {
				w.dato(t("passo"), t("passo.colloquio"));
				w.dato(t("prova.fatta"), secondi(c.prova()));
				w.testo(t("colloquio.dove"));
				scadenza(w, c, q);
				w.tasto(t("tasto.dove"), "vvf_carriera:dove");
			}
			case GRADUATORIA -> {
				w.dato(t("passo"), t("passo.graduatoria"));
				w.testo(t("graduatoria.attesa", fra(c.dal() - q.day())));
			}
			case IDONEO -> {
				w.dato(t("passo"), t("passo.idoneo"));
				w.dato(t("graduatoria.posto"), t("graduatoria.posto_di", c.posto(), r.candidati() + 1));
				w.testo(t("idoneo", fra(c.dal() + 7L * Carriera.settimane(c.posto()) - q.day())));
				w.tasto(t("tasto.graduatoria"), "vvf_carriera:graduatoria");
				w.tasto(t("tasto.rinuncio"), "vvf_carriera:congedo");
			}
			case CORSO -> {
				w.dato(t("passo"), t("passo.corso"));
				w.dato(t("corso.fatte"), t("su", c.lezioni(), Lezione.values().length));
				w.testo(t("corso." + c.lezione().name().toLowerCase(java.util.Locale.ROOT) + ".dove"));
				if (!c.pronto(q.day())) {
					w.piccolo(t("corso.domani"));
				}
				w.tasto(t("tasto.dove"), "vvf_carriera:dove");
				if (c.lezioni() == 0) {
					w.tasto(t("tasto.graduatoria"), "vvf_carriera:graduatoria");
				}
			}
			case SERVIZIO -> servizio(w, c, q);
		}
	}

	private static void scadenza(Pagina.Penna w, Carriera c, Quadro q) {
		w.piccolo(t("scade", fra(c.dal() + Carriera.regole().perProva() - q.day())));
	}

	private static void servizio(Pagina.Penna w, Carriera c, Quadro q) {
		w.dato(t("grado"), t("grado." + c.grado().id()));
		w.dato(t("squadra"), Component.literal(String.valueOf(c.lettera())));
		long next = c.prossimoTurno(q.day());
		w.dato(t("turno"), next == q.day() ? t(c.turno(next) == 1 ? "turno.giorno" : "turno.notte") : t(c.turno(next) == 1 ? "turno.giorno_fra" : "turno.notte_fra", fra(next - q.day())));
		w.dato(t("turni"), Component.literal(String.valueOf(c.turni())));
		w.dato(t("interventi"), Component.literal(String.valueOf(c.interventi())));
		if (c.grado().capo()) {
			w.dato(t("rapporti"), Component.literal(String.valueOf(c.rapporti())));
		}
		if (c.grado() == Grado.ISPETTORE) {
			w.dato(t("pratiche"), Component.literal(String.valueOf(c.pratiche())));
		}
		w.dato(t("paga"), Component.literal(Money.format(c.paga())));
		if (q.turno()) {
			w.buono(t("in_turno"));
			w.tasto(Component.translatable(Pompieri.K + "turno.tasto.basta"), "vvf_carriera:basta");
		} else if (q.no() == null) {
			w.tasto(Component.translatable(Pompieri.K + "turno.tasto.inizia"), "vvf_carriera:inizia");
		} else {
			w.piccolo(t("no." + q.no()));
		}
		List<String> missing = c.manca();
		if (missing == null) {
			w.piccolo(t("grado.ultimo"));
		} else {
			Grado to = c.grado().dopo();
			Carriera.Requisiti r = Carriera.regole().gradi().get(to);
			w.riga();
			w.testo(t("prossimo", t("grado." + to.id())));
			w.dato(t("turni"), t("su", Math.min(c.turni(), r.turni()), r.turni()));
			w.dato(t("interventi"), t("su", Math.min(c.interventi(), r.interventi()), r.interventi()));
			if (r.rapporti() > 0) {
				w.dato(t("rapporti"), t("su", Math.min(c.rapporti(), r.rapporti()), r.rapporti()));
			}
			if (r.percorso() > 0) {
				w.dato(t("percorso.entro", r.percorso()), c.prova() == 0 ? t("percorso.mai") : secondi(c.prova()));
			}
			if (missing.isEmpty() && to.esame()) {
				w.buono(t("esame.dove"));
				w.tasto(t("tasto.dove"), "vvf_carriera:dove");
			} else if (to == Grado.ESPERTO) {
				w.piccolo(t("grado.anzianita"));
			}
		}
		w.tasto(t("tasto.congedo"), "vvf_carriera:congedo");
	}

	/** The thing itself, before who does it. @return whether there is anything to do with them now */
	private static boolean cosa(Pagina.Penna w, Carriera c, Davanti who, Quadro q) {
		Passo p = c.passo();
		boolean ready = c.pronto(q.day());
		switch (who) {
			case ESAMINATORE -> {
				if (p == Passo.SCRITTO && ready) {
					w.titolo(t("scritto.titolo", c.risposte() + 1, Carriera.regole().domande()));
					domanda(w, "quiz." + Concorso.quiz(q.who(), c.dal(), c.risposte()), "q");
					return true;
				}
				if (p == Passo.CORSO && c.lezione() == Lezione.TEORIA && ready) {
					w.titolo(t("classe.titolo", c.risposte() + 1));
					if (c.risposte() == 0) {
						w.testo(t("classe.lezione"));
					}
					domanda(w, "quiz." + Concorso.classe(q.who(), c.dal(), c.risposte()), "l");
					return true;
				}
				List<String> missing = c.manca();
				if (missing != null && missing.isEmpty() && c.grado().dopo().esame() && c.ultima() < q.day()) {
					w.titolo(t("interno.titolo", t("grado." + c.grado().dopo().id()), c.risposte() + 1, Carriera.INTERNO));
					domanda(w, "capo." + Concorso.capo(q.who(), q.day(), c.risposte()), "e");
					return true;
				}
			}
			case ISTRUTTORE -> {
				w.titolo(t("percorso.titolo"));
				w.testo(t("percorso.spiega"));
				if (p == Passo.PROVA) {
					w.avviso(t("percorso.concorso", Carriera.regole().limite()));
				} else if (p == Passo.CORSO && c.lezione() == Lezione.FUOCO && ready) {
					w.avviso(t("corso.fuoco.spiega"));
					w.tasto(t("tasto.fuochi"), "vvf_carriera:fuochi");
				} else if (p == Passo.CORSO && c.lezione() == Lezione.PERCORSO && ready) {
					w.avviso(t("corso.percorso.spiega", CORSO_LIMITE));
				}
				w.tasto(t("tasto.percorso"), "vvf_carriera:via");
				int n = 1;
				w.riga();
				for (Map.Entry<String, Integer> e : q.tempi()) {
					w.dato(Component.literal(n++ + ". " + e.getKey()), secondi(e.getValue()));
				}
				return true;
			}
			case COMANDANTE -> {
				if (p == Passo.COLLOQUIO && ready) {
					w.titolo(t("colloquio.titolo"));
					w.piccolo(t("colloquio.spiega", c.lezioni() + 1, Concorso.A_COLLOQUIO));
					domanda(w, "colloquio." + Concorso.colloquio(q.who(), c.dal(), c.lezioni()), "c");
					return true;
				}
				if (p == Passo.CORSO && c.lezione() == Lezione.GIURAMENTO && ready) {
					w.titolo(t("giuramento.titolo"));
					w.testo(t("giuramento.testo"));
					w.tasto(t("tasto.giuro"), "vvf_carriera:giuro");
					return true;
				}
			}
			default -> {
			}
		}
		return false;
	}

	/** The seconds the course asks for, with more patience than the competition. */
	static final int CORSO_LIMITE = 75;

	/** Whether one is sure. */
	static Pagina congedo(Carriera c) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("congedo.titolo"));
		w.testo(t(c.inServizio() ? "congedo.servizio" : "congedo.idoneo"));
		w.tasto(t("tasto.congedo_si"), "vvf_carriera:congedo_si");
		w.tasto(t("tasto.torna"), "vvf_carriera:torna");
		return w.pagina("vvf_carriera");
	}

	/** One of the fires of the course: what it is, with what it is put out. */
	static Pagina fuoco(int which, boolean out) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("fuoco." + which));
		if (out) {
			w.buono(t("fuoco.spento"));
			return w.pagina("vvf_fuoco");
		}
		w.testo(t("fuoco.con_che"));
		for (Estinguente e : List.of(Estinguente.ACQUA, Estinguente.POLVERE, Estinguente.COPERTA)) {
			w.tasto(t("fuoco.con." + e.name().toLowerCase(java.util.Locale.ROOT)), "vvf_fuoco:" + e.ordinal());
		}
		return w.pagina("vvf_fuoco");
	}

	/** The report of a call: the question one has got to; when it is over, how it has gone. */
	static Pagina rapporto(Caso c, long seed, int n, int good) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("rapporto.titolo"));
		w.dato(t("rapporto.caso"), Component.translatable(Pompieri.K + "caso." + c.id()));
		if (n >= Rapporto.Domanda.values().length) {
			boolean fine = good >= Rapporto.BASTA;
			(fine ? w.buono(t("rapporto.bene")) : w.avviso(t("rapporto.male", good, Rapporto.Domanda.values().length))).piccolo(t(fine ? "rapporto.bene.poi" : "rapporto.male.poi"));
			return w.pagina("vvf_rapporto");
		}
		Rapporto.Domanda d = Rapporto.Domanda.values()[n];
		w.testo(t("rapporto." + d.id()));
		List<String> answers = Rapporto.risposte(c, seed, d);
		for (int k = 0; k < answers.size(); k++) {
			w.tasto(t("rapporto." + d.id() + "." + answers.get(k)), "vvf_rapporto:" + k);
		}
		return w.pagina("vvf_rapporto");
	}

	/** A paper on the inspector's desk: what is declared, the rules beside it, what has been marked. */
	static Pagina pratica(Istruttoria p, Set<Istruttoria.Punto> marked, Boolean verdict) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("pratica.titolo", t("pratica.luogo." + p.luogo().id())));
		w.dato(t("pratica.metri"), t("pratica.metri_quanti", p.metri()));
		w.dato(t("pratica.persone"), Component.literal(String.valueOf(p.persone())));
		w.dato(t("pratica.uscite"), Component.literal(String.valueOf(p.uscite())));
		w.dato(t("pratica.estintori"), Component.literal(String.valueOf(p.estintori())));
		w.dato(t("pratica.revisione"), p.mesi() == 1 ? t("pratica.un_mese") : t("pratica.mesi", p.mesi()));
		w.piccolo(t(p.cartelli() ? "pratica.foto.cartelli" : "pratica.foto.niente_cartelli"));
		w.piccolo(t(p.uscitaLibera() ? "pratica.foto.libera" : "pratica.foto.ingombra"));
		w.riga();
		w.testo(t("pratica.regole"));
		w.piccolo(t("pratica.regole.uscite", Istruttoria.DUE_USCITE, Istruttoria.TRE_USCITE));
		w.piccolo(t("pratica.regole.estintori", Istruttoria.METRI, Istruttoria.MESI));
		w.piccolo(t("pratica.regole.nota"));
		w.riga();
		if (verdict != null) {
			(verdict ? w.buono(t("pratica.bene")) : w.male(t("pratica.male"))).pagina("vvf_pratica");
			if (!verdict) {
				for (Istruttoria.Punto one : p.irregolari()) {
					w.avviso(t("pratica.punto." + one.id()));
				}
			}
			return w.pagina("vvf_pratica");
		}
		w.testo(t("pratica.segna"));
		for (Istruttoria.Punto one : Istruttoria.Punto.values()) {
			w.tasto(t(marked.contains(one) ? "pratica.segnato" : "pratica.non_segnato", t("pratica.punto." + one.id())), "vvf_pratica:" + one.ordinal());
		}
		w.tasto(t(marked.isEmpty() ? "tasto.favorevole" : "tasto.prescrizioni"), "vvf_pratica:firma");
		return w.pagina("vvf_pratica");
	}

	private static Component punti(double points) {
		int tenths = (int) Math.round(points * 10);
		return t("graduatoria.punti", tenths / 10, tenths % 10);
	}

	/** The list on the wall: the first ones, and one's own line. */
	static Pagina graduatoria(long call, int place, String name, double points) {
		Pagina.Penna w = new Pagina.Penna();
		Carriera.Regole r = Carriera.regole();
		w.titolo(t("graduatoria.titolo"));
		List<Concorso.Candidato> all = Concorso.altri(call, r.candidati());
		int n = 1, k = 0;
		while (n <= r.posti() + 2) {
			boolean me = n == place;
			Concorso.Candidato o = me ? null : all.get(k++);
			w.dato(Component.literal(n + ". " + (me ? name : o.nome())), punti(me ? points : o.punti()));
			if (n == r.posti()) {
				w.riga();
			}
			n++;
		}
		if (place >= n) {
			w.dato(Component.literal(place + ". " + name), punti(points));
		}
		w.piccolo(t(place <= r.posti() ? "graduatoria.dentro" : "graduatoria.fuori"));
		w.tasto(t("tasto.torna"), "vvf_carriera:torna");
		return w.pagina("vvf_carriera");
	}

	/** The hour of who examines, who holds the watch, who commands. */
	static boolean riceve(Davanti who, double hour) {
		return switch (who) {
			case BACHECA -> true;
			case ESAMINATORE -> hour >= 9 && hour < 13;
			case ISTRUTTORE -> hour >= 8 && hour < 19;
			case COMANDANTE -> hour >= 8.5 && hour < 13 || hour >= 15 && hour < 18;
		};
	}

	/** Which of them one has to go to now, null for nobody. */
	static Davanti chi(Carriera c, long day) {
		return switch (c.passo()) {
			case SCRITTO -> Davanti.ESAMINATORE;
			case PROVA -> Davanti.ISTRUTTORE;
			case COLLOQUIO -> Davanti.COMANDANTE;
			case CORSO -> switch (c.lezione()) {
				case TEORIA -> Davanti.ESAMINATORE;
				case FUOCO, PERCORSO -> Davanti.ISTRUTTORE;
				case GIURAMENTO -> Davanti.COMANDANTE;
			};
			case SERVIZIO -> c.manca() != null && c.manca().isEmpty() && c.grado().dopo().esame() ? Davanti.ESAMINATORE : null;
			default -> null;
		};
	}

	/** A day of the calendar, for the messages. */
	static Component giorno(long days) {
		return fra(days);
	}

	static String ore(double hour) {
		return CityCalendar.clock(hour);
	}
}
