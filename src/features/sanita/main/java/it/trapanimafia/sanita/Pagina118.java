package it.trapanimafia.sanita;

import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.sanita.CentraleOperativa.Assegnazione;
import it.trapanimafia.sanita.Condizione.Voce;
import net.minecraft.network.chat.Component;

/** The sheet of a call to the 118 (phase 27 [OS-2, OS-3]). Pure: from what is known of the call to what is written. */
final class Pagina118 {
	enum Passo {
		/** Where; what has happened; what has set off; nobody is unwell; every ambulance is out. */
		DOVE, COSA, RISPOSTA, VUOTA, NESSUNO
	}

	private static final String K = "trapani_mafia.s118.";
	/** The colours of the codes. */
	private static final int[] COLORI = {0xE8E8E4, 0x57B86A, 0xE8C23A, 0xD8392E};

	private Pagina118() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String azione(String what) {
		return Telefonata.LIBRO + ":" + what;
	}

	static Pagina di(Telefonata.Una t, boolean school) {
		Pagina.Penna p = new Pagina.Penna().titolo(t("titolo"));
		switch (t.passo) {
			case DOVE -> {
				p.testo(t("dove")).tasto(t("dove.via", t.via), azione("dove/via"));
				if (!t.presso.isEmpty()) {
					p.tasto(t("dove.presso", t.presso), azione("dove/presso"));
				}
				p.tasto(t("dove.boh"), azione("dove/boh")).piccolo(t("dove.nota"));
			}
			case COSA -> {
				p.testo(t(t.detto.endsWith("boh") ? "cosa.boh" : "cosa"));
				for (Voce v : Voce.values()) {
					if (v != Voce.TROPPO || !school) {
						p.tasto(t("cosa." + v.key()), azione("cosa/" + v.key()));
					}
				}
			}
			case RISPOSTA -> risposta(p, t);
			case VUOTA -> {
				p.testo(t(Chiamata118.vuota(t.vuote) == Chiamata118.Vuota.RICHIAMO ? "vuota" : "vuota.basta")).piccolo(t("vuota.nota", t.vuote, Chiamata118.PERDONATE));
			}
			case NESSUNO -> p.testo(t("nessuno")).piccolo(t("nessuno.nota"));
		}
		return p.pagina(Telefonata.LIBRO);
	}

	private static void risposta(Pagina.Penna p, Telefonata.Una t) {
		Assegnazione a = t.esito;
		p.testo(t(t.capito ? "parte" : "parte.confusa"));
		p.dato(t("codice"), Component.translatable(a.codice().key()), COLORI[a.codice().ordinal()]);
		p.dato(t("mezzo"), t(a.medico() ? "mezzo.medico" : "mezzo.base")).dato(t("da"), Component.literal(a.da().nome()));
		p.dato(t("arriva"), t.reale ? t("minuti", a.minuti()) : t("secondi", a.secondi())).dato(t("verso"), Component.literal(t.ospedale));
		if (a.declassata()) {
			p.avviso(t("declassata"));
		}
		if (a.automedica()) {
			p.buono(t("automedica"));
		}
		p.piccolo(t(a.codice().sirena() ? "sirena.si" : "sirena.no"));
		p.tasto(t(t.reale ? "tempo.gioco" : "tempo.reale"), azione("reale")).tasto(t("annulla"), azione("annulla")).piccolo(t("nota"));
	}
}
