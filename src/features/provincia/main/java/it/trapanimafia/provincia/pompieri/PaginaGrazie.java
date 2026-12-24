package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.pompieri.Grazie.Dono;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** What has come for somebody (phase 26 [VF-45]): the list at the board, the card and the letter as they are read. Pure. */
public final class PaginaGrazie {
	static final String K = Pompieri.K + "grazie.";

	private PaginaGrazie() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina di(Grazie g, long day) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		w.dato(t("aiuti"), Component.literal(String.valueOf(g.aiuti())));
		List<Dono> there = g.pronti(day);
		if (there.isEmpty()) {
			w.piccolo(t("niente"));
		}
		for (int k = 0; k < Math.min(9, there.size()); k++) {
			Dono d = there.get(k);
			w.testo(t("arrivato." + d.tipo().id(), Comuni.of(d.comune()).nome()));
			w.tasto(t("prendo." + d.tipo().id()), "vvf_grazie:" + k);
		}
		return w.pagina("vvf_grazie");
	}

	static Pagina letto(Dono d) {
		Pagina.Penna w = new Pagina.Penna();
		String kind = d.natura().name().toLowerCase(Locale.ROOT);
		w.titolo(t(d.tipo().id() + ".titolo"));
		w.testo(t(d.tipo().id() + "." + kind, Comuni.of(d.comune()).nome()));
		w.piccolo(t(d.tipo().id() + ".firma." + kind));
		w.riga();
		w.tasto(t("chiudi"), "vvf_grazie:chiudi");
		return w.pagina("vvf_grazie");
	}
}
