package it.trapanimafia.forze;

import it.trapanimafia.forze.ParcoMezzi.Esito;
import it.trapanimafia.forze.ParcoMezzi.Mezzo;
import it.trapanimafia.forze.ParcoMezzi.Patentino;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.Set;

/** The sheet of who looks after the shed of the training ground (phase 28 [FA-41]): what one may try for, what one may take, what there is to do in the workshop, the lorry back. Pure. */
final class PaginaCampo {
	static final String K = "trapani_mafia.forze.campo.";

	/**
	 * What the sheet is made from.
	 *
	 * @param grado    the rank of who asks
	 * @param imparato what they have learned to drive, a bit each
	 * @param turni    how many shifts they can still do today
	 * @param fuori    the ones that are out, by name
	 * @param mio      the one they have out, or null; {@code resta} the ticks they may still keep it
	 * @param cielo    whether the model aeroplane is up and the seat of the station free
	 * @param poligono whether the range is in use now; {@code prossimo} the next day it is, or -1
	 * @param buca     whether one may throw at the pit now; {@code vernice} whether the exercise with paint is on, {@code prossima} the next day it is, or -1
	 */
	record Stato(long giorno, double ora, int grado, int imparato, int turni, boolean occupato, Set<String> fuori, String mio, long resta, boolean poligono, long prossimo, boolean cielo, boolean buca, boolean vernice, long prossima) {
		Stato(long giorno, double ora, int grado, int imparato, int turni, boolean occupato, Set<String> fuori, String mio, long resta, boolean poligono, long prossimo, boolean cielo) {
			this(giorno, ora, grado, imparato, turni, occupato, fuori, mio, resta, poligono, prossimo, cielo, false, false, -1);
		}
	}

	private PaginaCampo() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** The two sheets of paper, and how it went. */
	static Pagina tiro(java.util.List<Tiro.Colpo> all) {
		int points = Tiro.punti(all);
		Pagina.Penna w = new Pagina.Penna().titolo(t("tiro")).disegno(Tiro.fogli(all)).dato(t("tiro.vicino"), Component.literal(String.valueOf(Tiro.punti(all.subList(0, Math.min(all.size(), Tiro.VICINI))))))
				.dato(t("tiro.lontano"), Component.literal(String.valueOf(Tiro.punti(all.subList(Math.min(all.size(), Tiro.VICINI), all.size())))));
		if (points >= 85) {
			w.buono(t("tiro.scelto", points));
		} else {
			w.avviso(t("tiro.totale", points));
		}
		return w.piccolo(t("tiro.nota")).tasto(t("tiro.piega"), "tiro:piega").pagina("tiro");
	}

	/** How the morning with paint went: the field from above with the way one took, the sums. */
	static Pagina vernice(Vernice.Esito e) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("vernice.foglio")).disegno(Vernice.campo(e)).dato(t("vernice.tavole", e.tavole(), Vernice.TAVOLE.length), Component.literal("+" + e.tavole() * 5))
				.dato(t("vernice.compagni", e.compagni(), Vernice.ALTRI.length), Component.literal("+" + e.compagni() * 10)).dato(t("vernice.coperto", e.coperto()), Component.literal("+" + e.coperto() * 3 / 10));
		if (e.arrivato()) {
			w.dato(t("vernice.bandiera"), Component.literal("+10"));
		}
		if (e.macchie() > 0) {
			w.dato(t("vernice.macchie", e.macchie(), e.protezione()), Component.literal("-" + e.macchie() * Vernice.costo(e.protezione())));
		} else {
			w.buono(t("vernice.pulito"));
		}
		(e.voto() == 2 ? w.buono(t("vernice.totale", e.punti())) : w.avviso(t("vernice.totale", e.punti()))).piccolo(t("vernice.nota"));
		return w.tasto(t("vernice.lava"), "vernice:lava").pagina("vernice");
	}

	static Pagina prima(Stato s) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).piccolo(t("nota"));
		if (s.occupato) {
			return w.testo(t("finisci")).tasto(t("tasto.basta"), "campo:basta").pagina("campo");
		}
		if (s.mio != null) {
			return w.testo(t("fuori", t("mezzo." + s.mio))).dato(t("resta"), Component.literal(s.resta < 0 ? "-" : String.format(java.util.Locale.ROOT, "%d:%02d", s.resta / 1200, s.resta / 20 % 60))).tasto(t("tasto.rendi"), "campo:rendi").pagina("campo");
		}
		if (!Terrequiete.lavora(s.giorno, s.ora)) {
			return w.testo(t("chiuso")).tasto(t("tasto.torna"), "campo:torna").pagina("campo");
		}
		// -- what one may learn
		for (Patentino p : Patentino.values()) {
			Esito e = ParcoMezzi.prova(p, s.grado, s.imparato);
			if (e == Esito.SCUOLA) {
				w.buono(t("patentino." + p.id()));
			} else if (e == Esito.SI && s.turni > 0 && !s.fuori.contains(ParcoMezzi.scuola(p).id())) {
				w.tasto(t("tasto.prova." + p.id()), "campo:prova_" + p.id());
			} else {
				w.dato(t("prova." + p.id()), e == Esito.GRADO ? t("da_grado", PaginaConcorsi.gradoNome(Ferma.regole().gradi().get(ParcoMezzi.gradoPer(p)).id())) : e == Esito.PATENTINO ? t("prima_ruote") : t("domani"));
			}
		}
		w.riga();
		// -- what one may take
		for (Mezzo m : ParcoMezzi.parco()) {
			Esito e = ParcoMezzi.puo(m, s.grado, s.imparato);
			if (e == Esito.SCUOLA) {
				continue;
			}
			if (e == Esito.SI && !s.fuori.contains(m.id())) {
				w.tasto(t("tasto.prendi", t("mezzo." + m.id())), "campo:prendi_" + m.id());
			} else {
				w.dato(t("mezzo." + m.id()), e == Esito.SI ? t("in_uso") : e == Esito.GRADO ? t("da_grado", PaginaConcorsi.gradoNome(Ferma.regole().gradi().get(m.grado()).id())) : t("senza_patentino"));
			}
		}
		w.riga();
		// -- the range
		if (s.poligono && s.turni > 0) {
			w.tasto(t("tasto.tiro"), "campo:tiro");
			if ((s.imparato & Patentino.CINGOLI.bit()) != 0 && !s.fuori.contains("cingoli")) {
				w.tasto(t("tasto.tiro_mezzo"), "campo:tiro_mezzo");
			}
		} else if (s.prossimo >= 0) {
			w.dato(t("poligono"), s.prossimo == s.giorno ? t("poligono.oggi") : it.trapanimafia.phone.Agenda.data(s.prossimo));
		}
		if (s.vernice && s.turni > 0) {
			w.tasto(t("tasto.vernice"), "campo:vernice");
		} else if (s.prossima >= 0) {
			w.dato(t("vernice"), s.prossima == s.giorno ? t("vernice.oggi") : it.trapanimafia.phone.Agenda.data(s.prossima));
		}
		if (s.buca && s.turni > 0) {
			w.tasto(t("tasto.buca"), "campo:buca");
		}
		if (s.cielo && s.turni > 0 && s.grado > 0) {
			w.tasto(t("tasto.stazione"), "campo:stazione");
		}
		if (s.turni > 0) {
			w.tasto(t("tasto.officina"), "campo:officina");
		} else {
			w.piccolo(t("niente_turni"));
		}
		return w.tasto(t("tasto.torna"), "campo:torna").pagina("campo");
	}
}
