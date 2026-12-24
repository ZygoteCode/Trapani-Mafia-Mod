package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.provincia.pompieri.Rapporto.Natura;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The figures of the year of the fire brigade (phase 26 [VF-43]), as they are read in the hall and as they stay on the board. Pure. */
public final class PaginaFesta {
	private static final String K = Pompieri.K + "bilancio.";

	private PaginaFesta() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** Line by line, for who listens. */
	static List<Component> bilancio(SantaBarbara.Bilancio b) {
		return List.of(t("inizio"), t("totale", b.chiamate()), t("persone", b.di(Natura.PERSONA), b.bambini()), t("incendi", b.di(Natura.INCENDIO)), t("strada", b.di(Natura.STRADA), b.di(Natura.DISSESTO)), t("animali", b.animali()), t("tutti"), t("fine"));
	}

	static Pagina pagina(SantaBarbara.Bilancio b) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		w.piccolo(t("spiega"));
		w.dato(t("voce.totale"), Component.literal(String.valueOf(b.chiamate())));
		for (Natura n : Natura.values()) {
			w.dato(t("voce." + n.name().toLowerCase(java.util.Locale.ROOT)), Component.literal(String.valueOf(b.di(n))));
		}
		w.riga();
		w.testo(t("tutti"));
		return w.pagina("vvf_bilancio");
	}
}
