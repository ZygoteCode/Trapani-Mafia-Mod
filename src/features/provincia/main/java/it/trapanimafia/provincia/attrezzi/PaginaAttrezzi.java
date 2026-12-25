package it.trapanimafia.provincia.attrezzi;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheets of the tools (phase 25 [IT-5, IT-54]): the shed, who mends them, the counter of the farmers' consortium. Pure. */
public final class PaginaAttrezzi {
	static final String K = "trapani_mafia.attrezzi.";
	/** What the counter sells for a garden at home, in the order of the sheet: the piece of furniture. */
	public static final List<String> CORTILE = List.of("cassone_terra", "cisterna_orto", "compostiera", "capanno_orto", "dispensa_casa_0");

	private PaginaAttrezzi() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component nome(Attrezzo a) {
		return Component.translatable("item.trapani_mafia." + a.id);
	}

	private static Component stato(Attrezzo a, int worn) {
		return a.rotto(worn) ? t("rotto") : Component.literal(a.usi() - worn + " / " + a.usi());
	}

	public static long prezzo(String piece) {
		return Tabella.cents(piece.startsWith("dispensa_casa") ? "dispensa.prezzo" : "orto_casa." + (piece.equals("cassone_terra") ? "cassone" : piece));
	}

	/** The shed. @param carried how many tools who reads has with them */
	static Pagina capanno(Capanno c, int carried) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("capanno"));
		w.piccolo(t("capanno_nota"));
		if (c.dentro.isEmpty()) {
			w.testo(t("vuoto"));
		}
		for (int k = 0; k < c.dentro.size(); k++) {
			Capanno.Voce v = c.guarda(k);
			if (v != null) {
				w.dato(nome(v.attrezzo()), stato(v.attrezzo(), v.consumo()));
				w.tasto(t("tasto.prende"), "capanno:prende:" + k);
			}
		}
		w.riga();
		if (carried > 0 && c.dentro.size() < Capanno.POSTI) {
			w.tasto(t("tasto.posa", Math.min(carried, Capanno.POSTI - c.dentro.size())), "capanno:posa");
		}
		w.dato(t("posti"), Component.literal(c.dentro.size() + " / " + Capanno.POSTI));
		return w.pagina("capanno");
	}

	/** Who mends them: a line for each worn tool that who reads has with them. */
	static Pagina ripara(List<Capanno.Voce> worn) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("ripara"));
		w.testo(t(worn.isEmpty() ? "ripara_niente" : "ripara_come"));
		for (int k = 0; k < worn.size(); k++) {
			Capanno.Voce v = worn.get(k);
			w.dato(nome(v.attrezzo()), stato(v.attrezzo(), v.consumo()));
			w.tasto(t("tasto.ripara", Money.format(v.attrezzo().riparazione(v.consumo()))), "attrezzi:ripara:" + k);
		}
		return w.pagina("attrezzi");
	}

	/** The counter of the consortium in a town. @param worn how many tools to be mended who reads has; {@code open} whether there is somebody at the counter */
	static Pagina consorzio(String town, long day, int worn, boolean open) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("consorzio"));
		w.piccolo(t("consorzio_orari"));
		if (!open) {
			return w.testo(t("consorzio_chiuso")).tasto(t("tasto.cooperativa"), "consorzio:cooperativa").pagina("consorzio");
		}
		w.testo(t("consiglio." + Tempo.mese(day)));
		w.tasto(t("tasto.cooperativa"), "consorzio:cooperativa");
		w.riga().titolo(t("si_vende"));
		for (Attrezzo a : Attrezzo.values()) {
			w.tasto(t("tasto.compra", nome(a), Money.format(a.prezzo())), "consorzio:attrezzo:" + a.id);
		}
		w.riga().titolo(t("in_cortile")).piccolo(t("in_cortile_nota"));
		for (String piece : CORTILE) {
			w.tasto(t("tasto.compra", Component.translatable("block.trapani_mafia." + piece), Money.format(prezzo(piece))), "consorzio:pezzo:" + piece);
		}
		w.riga();
		if (worn > 0) {
			w.tasto(t("tasto.ripara_qui", worn), "consorzio:ripara");
		} else {
			w.piccolo(t("ripara_qui"));
		}
		return w.pagina("consorzio");
	}
}
