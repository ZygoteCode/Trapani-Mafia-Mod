package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Manutenzione.Lettura;
import it.trapanimafia.provincia.pompieri.Manutenzione.Voce;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Set;

/** The sheet of the morning check (phase 26 [VF-41]): each gauge with its range beside its name, what has been marked, how it has gone. Pure. */
public final class PaginaOfficina {
	private static final String K = Pompieri.K + "controlli.";

	private PaginaOfficina() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** Tenths as they are read: whole numbers where they are whole. */
	private static Component numero(int tenths) {
		return tenths % 10 == 0 ? Component.literal(String.valueOf(tenths / 10)) : t("decimale", tenths / 10, tenths % 10);
	}

	static Pagina di(List<Lettura> sheet, Set<Voce> marks, String how, String pay) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		w.piccolo(t("spiega"));
		for (Lettura l : sheet) {
			Voce v = l.voce();
			w.dato(t("riga", t("voce." + v.id()), numero(v.da), numero(v.a)), t("valore", numero(l.decimi()), Component.literal(v.unita)));
		}
		w.riga();
		if (how != null) {
			boolean good = how.equals("bene") || how.equals("trovato");
			(good ? w.buono(t("esito." + how, pay)) : w.avviso(t("esito." + how))).piccolo(t("nota"));
			return w.pagina("vvf_controlli");
		}
		w.testo(t("segna"));
		for (Lettura l : sheet) {
			Voce v = l.voce();
			w.tasto(t(marks.contains(v) ? "segnato" : "non_segnato", t("voce." + v.id())), "vvf_controlli:" + v.ordinal());
		}
		w.tasto(t(marks.isEmpty() ? "firma_bene" : "firma_guasti"), "vvf_controlli:firma");
		return w.pagina("vvf_controlli");
	}
}
