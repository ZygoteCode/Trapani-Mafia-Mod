package it.trapanimafia.armi;

import it.trapanimafia.armi.Documenti.Carta;
import it.trapanimafia.armi.Documenti.Detenuta;
import it.trapanimafia.armi.Documenti.Stato;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * The app «Documenti» (phase 29 [AR-4, AR-5]): what one has in the wallet, when each runs out, what is written down as one's own, and in two lines who may have what with them and where. Pure.
 */
final class PaginaDocumenti {
	static final String K = "trapani_mafia.armi.pagina.";

	private PaginaDocumenti() {
	}

	/** Something of the others: the driving licence, the health card: its name, how it stands. */
	record Altro(Component nome, Component stato, boolean buono) {
	}

	/** One step of a way to a licence: its words, whether it is done. */
	record Passo(String id, boolean fatto) {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component resta(Documenti d, Documento what, long day) {
		Stato s = d.stato(what, day);
		if (s == Stato.SOSPESO) {
			return t("sospeso", d.carta(what).sospesa() - day);
		}
		if (s != Stato.VALIDO) {
			return Component.translatable(s.key());
		}
		long left = d.resta(what, day);
		return left == Long.MAX_VALUE ? t("sempre") : left == 1 ? t("oggi") : t("giorni", left);
	}

	/** The first page. */
	static Pagina prima(Documenti d, Pratiche q, long day, List<Altro> others, boolean module) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		for (Altro a : others) {
			w.dato(a.nome, a.stato);
		}
		if (!module) {
			return w.piccolo(t("nota")).pagina("documenti");
		}
		w.riga().avviso(t("caccia_tiro"));
		boolean any = false;
		for (Documento what : Documento.values()) {
			Carta c = d.carta(what);
			if (c != null) {
				any = true;
				w.dato(Component.translatable(what.key()), resta(d, what, day));
			}
		}
		if (any) {
			w.tasto(t("tasto.vedi"), "documenti:carta/" + dopo(d, null).id());
		} else {
			w.testo(t("niente"));
		}
		if (day < d.divieto()) {
			w.male(t("divieto", d.divieto() - day));
		}
		PaginaUffici.inCorso(w, q, day);
		registrate(w, d, day);
		w.riga().tasto(t("tasto.caccia"), "documenti:caccia").tasto(t("tasto.tiro"), "documenti:tiro").tasto(t("tasto.quaderno"), "documenti:quaderno").tasto(t("tasto.regole"), "documenti:regole").tasto(t("tasto.giurata"), "documenti:giurata");
		return w.piccolo(t("nota")).pagina("documenti");
	}

	/** The paper after one, round and round; the first when there is none. */
	private static Documento dopo(Documenti d, Documento one) {
		Documento[] all = Documento.values();
		for (int k = one == null ? 0 : one.ordinal() + 1; k < all.length * 2 + 1; k++) {
			if (d.carta(all[k % all.length]) != null) {
				return all[k % all.length];
			}
		}
		return one;
	}

	/** What is written down as theirs, and what they still have to declare. */
	private static void registrate(Pagina.Penna w, Documenti d, long day) {
		if (d.armi().isEmpty()) {
			return;
		}
		w.riga().avviso(t("registrate"));
		for (Detenuta a : d.armi()) {
			w.dato(Component.translatable("item.trapani_mafia." + a.arma()), Component.literal(it.trapanimafia.armi.Carica.scritta(a.matricola())));
			if (a.inRegola()) {
				w.piccolo(t("denunciata"));
			} else if (a.resta(day) >= 0) {
				w.avviso(t(a.resta(day) == 0 ? "denuncia_oggi" : a.resta(day) == 1 ? "denuncia_domani" : "denuncia_entro", a.resta(day)));
			} else {
				w.male(t("denuncia_tardi"));
			}
		}
	}

	/** One paper, as it is. */
	static Pagina carta(Documenti d, Documento what, String name, long day, boolean printed) {
		Carta c = d.carta(what);
		if (c == null) {
			return null;
		}
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(what.key())).disegno(Tessere.di(what, c, name, day)).dato(t("vale"), resta(d, what, day)).testo(t("dice." + what.id()));
		if (what.licenza() || what == Documento.TESSERINO || what == Documento.ABILITAZIONE || what == Documento.MANEGGIO || what == Documento.TESSERA) {
			w.tasto(t("tasto.stampa"), "documenti:stampa/" + what.id());
			if (printed) {
				w.piccolo(t("stampata"));
			}
		}
		Documento next = dopo(d, what);
		if (next != what) {
			w.tasto(t("tasto.prossimo"), "documenti:carta/" + next.id());
		}
		return w.pagina("documenti/carta");
	}

	/** The way to a licence, step by step, with what is already done; the first that is not is said in full, with what one can do about it from the phone. */
	static Pagina percorso(String which, List<Passo> steps, java.util.function.BiConsumer<String, Pagina.Penna> fromHere) {
		Pagina.Penna w = new Pagina.Penna().titolo(t(which + ".titolo")).testo(t(which + ".testo"));
		boolean next = true;
		int k = 1;
		for (Passo s : steps) {
			Component line = t("passo", k++, t(which + "." + s.id));
			if (s.fatto) {
				w.buono(line);
			} else if (next) {
				next = false;
				w.avviso(line).testo(t(which + "." + s.id + ".come"));
				fromHere.accept(s.id, w);
			} else {
				w.piccolo(line);
			}
		}
		if (which.equals("caccia")) {
			w.riga().tasto(t("tasto.manuale"), "documenti:manuale");
		}
		return (next ? w.buono(t(which + ".fatto")) : w).piccolo(t("nota.tempi")).pagina("documenti/" + which);
	}

	/** Who may have what, and where (phase 29 [AR-5]). */
	static Pagina regole() {
		Pagina.Penna w = new Pagina.Penna().titolo(t("regole.titolo"));
		for (int k = 0; k < 6; k++) {
			w.avviso(t("regole." + k)).testo(t("regole." + k + ".dice"));
		}
		return w.piccolo(t("regole.nota")).pagina("documenti/regole");
	}
}
