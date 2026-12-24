package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.pompieri.Pompieri.Chiamata;
import it.trapanimafia.provincia.pompieri.Pompieri.Stato;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.vehicles.VehicleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/**
 * The form of a call to the 112 (phase 26 [VF-2]): where, what, which trucks set off and from which station; and the three questions of the operator. Who answers what is of use makes the crew gain some seconds, who does not loses
 * nothing: they come all the same. Pure, but for the call it reads.
 */
final class Scheda112 {
	/** The questions, with three answers each: the first of them, as it is written, is the one that is of use. */
	static final List<String> DOMANDE = List.of("dove", "persone", "aspetta");
	static final int RISPOSTE = 3;
	/** The seconds each useful answer is worth. */
	static final int VALE = 4;

	private Scheda112() {
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(Pompieri.K + "scheda." + key, args);
	}

	/** Which answer is in the k-th place of a question: not always in the same order. */
	static int posto(int call, int question, int k) {
		return Math.floorMod(k + call * 7 + question * 5, RISPOSTE);
	}

	static boolean utile(int call, int question, int k) {
		return posto(call, question, k) == 0;
	}

	static Pagina di(Chiamata c) {
		return di(c.id, c.posto, c.comune, c.sede, c.stato, c.risposte, c.buone);
	}

	static Pagina di(int id, Posto p, String town, Sedi.Sede from, Stato state, int asked, int good) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		String name = Comuni.of(town).nome();
		w.dato(t("luogo"), Component.literal(p.via().isEmpty() ? name : p.via() + ", " + name));
		w.dato(t("cosa"), Component.translatable(Pompieri.K + "caso." + p.caso().id()));
		w.dato(t("sede"), Presidi.presidio(from) ? Component.translatable(Pompieri.K + "sede.breve.presidio", Comuni.of(from.comune()).nome()) : Component.translatable(Pompieri.K + "sede.breve." + from.id()));
		boolean first = true;
		for (VehicleType kind : p.caso().mezzi) {
			w.dato(first ? t("mezzi") : Component.empty(), Component.translatable(kind.nameKey()));
			first = false;
		}
		w.dato(t("stato"), t("stato." + state.name().toLowerCase(java.util.Locale.ROOT)));
		w.riga();
		if (asked < DOMANDE.size() && state == Stato.CHIAMATI) {
			String q = DOMANDE.get(asked);
			w.testo(t(q));
			for (int k = 0; k < RISPOSTE; k++) {
				w.tasto(t(q + "." + posto(id, asked, k), p.via().isEmpty() ? name : p.via()), "vvf112:" + k);
			}
		} else {
			if (asked > 0) {
				(good > 0 ? w.buono(t("utili", good, DOMANDE.size(), good * VALE)) : w.piccolo(t("utili_nessuna"))).riga();
			}
			w.testo(t("intanto"));
			w.piccolo(t("consiglio." + p.caso().id()));
		}
		return w.pagina("vvf112");
	}
}
