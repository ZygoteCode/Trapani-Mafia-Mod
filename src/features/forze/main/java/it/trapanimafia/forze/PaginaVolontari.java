package it.trapanimafia.forze;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.forze.Volontariato.Associazione;
import it.trapanimafia.forze.Volontariato.Corso;
import it.trapanimafia.forze.Volontariato.Stazione;
import it.trapanimafia.forze.Volontariato.Turno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheets of the volunteers of the Protezione civile (phase 28 [FA-30, FA-31]): the four associations of the town, the courses, the turn of the day; the stations of the exercise. Pure. */
final class PaginaVolontari {
	static final String K = "trapani_mafia.forze.pc.";

	private PaginaVolontari() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component nome(String association) {
		return t("ass." + association);
	}

	/** At the desk of the yard. */
	static Pagina base(Volontariato v, long day, Turno today, boolean licence, boolean busy) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		if (busy) {
			return w.testo(PaginaCivile.t("foglio.finisci")).tasto(Component.translatable(PaginaConcorsi.K + "tasto.basta"), "basta").pagina("protezione");
		}
		if (!v.iscritto()) {
			w.testo(t("scegli"));
			for (Associazione a : Volontariato.regole().associazioni()) {
				if (a.comune().equals("trapani")) {
					w.tasto(nome(a.id()), "ass_" + a.id()).piccolo(t("ass." + a.id() + ".testo"));
				}
			}
			w.riga().piccolo(t("altre"));
			for (Associazione a : Volontariato.regole().associazioni()) {
				if (!a.comune().equals("trapani")) {
					w.dato(nome(a.id()), Component.literal(Comuni.of(a.comune()).nome()));
				}
			}
			return w.pagina("protezione");
		}
		w.avviso(nome(v.associazione())).dato(t("turni"), Component.literal(String.valueOf(v.turni())));
		if (!v.abilitato()) {
			w.testo(t("corsi"));
			for (Corso c : Corso.values()) {
				if (v.ha(c)) {
					w.dato(t("corso." + c.id()), Component.translatable(PaginaConcorsi.K + "fatto"));
				} else {
					w.tasto(t("corso." + c.id()), "corso_" + c.id());
				}
			}
		} else if (!v.puoUscire(day)) {
			w.testo(t("oggi.basta"));
		} else {
			w.testo(t("oggi." + today.id()));
			if (today == Turno.VIGILANZA && !licence) {
				w.male(t("patente")).tasto(t("tasto.magazzino"), "turno_magazzino");
			} else {
				w.tasto(t("tasto." + today.id()), "turno_" + today.id());
			}
		}
		if (Volontariato.esercitazione(day)) {
			w.riga().avviso(t("prova.oggi")).tasto(t("tasto.prova"), "dove_prova");
		} else if (!Volontariato.accoglienza(day).isEmpty()) {
			w.riga().avviso(t("campo." + Volontariato.accoglienza(day))).tasto(t("tasto.campo"), "dove_campo");
		}
		return w.riga().tasto(t("tasto.lascia"), "lascia").pagina("protezione");
	}

	/** At the gazebo of the camp of Calatafimi. */
	static Pagina campo(Volontariato v, long day, boolean busy) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("campo.titolo"));
		if (busy) {
			return w.testo(PaginaCivile.t("foglio.finisci")).tasto(Component.translatable(PaginaConcorsi.K + "tasto.basta"), "basta").pagina("protezione/campo");
		}
		w.testo(t("campo.testo." + (Volontariato.accoglienza(day).equals("pioggia") ? "pioggia" : "estate")));
		if (v.oggi() == day) {
			return w.testo(t("oggi.basta")).pagina("protezione/campo");
		}
		return w.tasto(t("campo.tenda"), "campo_tenda").tasto(t("campo.mensa"), "campo_mensa").tasto(t("campo.coperte"), "campo_coperte").pagina("protezione/campo");
	}

	/** At the gazebo of the exercise: what has been done and what has not. */
	static Pagina prova(Volontariato v, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("prova.titolo")).testo(t("prova.testo"));
		for (Stazione s : Stazione.values()) {
			w.dato(t("stazione." + s.id()), Component.translatable(PaginaConcorsi.K + (v.fatta(s, day) ? "fatto" : "da_fare")));
		}
		if (v.tutte(day)) {
			w.buono(t("prova.tutte"));
		}
		return w.pagina("protezione/prova");
	}
}
