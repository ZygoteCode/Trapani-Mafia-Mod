package it.trapanimafia.realestate.bottega;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.bottega.Gestione.Assortimento;
import it.trapanimafia.realestate.bottega.Gestione.Orario;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.guide.Orari;
import net.minecraft.network.chat.Component;

/** The register of one's shop on the phone (phase 22 [CO-48]). Pure. */
public final class PaginaBottega {
	static final String K = "trapani_mafia.gestione.";

	private PaginaBottega() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String ore(Orario o) {
		StringBuilder out = new StringBuilder();
		double[] h = o.ore();
		for (int k = 0; k + 1 < h.length; k += 2) {
			out.append(k == 0 ? "" : ", ").append(Orari.clock(h[k])).append("-").append(Orari.clock(h[k + 1]));
		}
		return out.toString();
	}

	public static Pagina di(Gestione g, String name, boolean employed) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(Component.literal(name));
		p.dato(t("fedelta"), t(g.fedelta() >= 72 ? "fedelta.alta" : g.fedelta() >= 45 ? "fedelta.media" : g.fedelta() >= 22 ? "fedelta.bassa" : "fedelta.nulla"));
		p.piccolo(t(employed ? "dipendente" : "da_solo"));
		if (g.registro().isEmpty()) {
			p.piccolo(t("registro.vuoto"));
		} else {
			long sum = 0;
			for (int k = 0; k < g.registro().size(); k++) {
				long left = g.registro().get(k);
				sum += left;
				p.dato(k == 0 ? t("registro.ieri") : t("registro.giorni_fa", k + 1), Component.literal(Money.format(left)));
			}
			p.dato(t("registro.media"), Component.literal(Money.format(sum / g.registro().size())));
		}
		p.riga();
		p.titolo(t("orario"));
		p.testo(t("orario." + g.orario().key(), ore(g.orario())));
		for (Orario o : Orario.values()) {
			if (o != g.orario()) {
				p.tasto(t("orario." + o.key(), ore(o)), "bottega:orario:" + o.name());
			}
		}
		p.tasto(t(g.domenica() ? "tasto.domenica_no" : "tasto.domenica_si"), "bottega:domenica");
		p.riga();
		p.titolo(t("prezzi"));
		p.testo(t("prezzi." + g.prezzi()));
		for (int pct : Gestione.PREZZI) {
			if (pct != g.prezzi()) {
				p.tasto(t("prezzi." + pct), "bottega:prezzi:" + pct);
			}
		}
		p.riga();
		p.titolo(t("assortimento"));
		p.testo(t("assortimento." + g.assortimento().key()));
		for (Assortimento a : Assortimento.values()) {
			if (a != g.assortimento()) {
				p.tasto(t("assortimento." + a.key()), "bottega:assortimento:" + a.name());
			}
		}
		p.riga();
		if (g.inRegola()) {
			p.buono(t("in_regola", Money.format(Gestione.REGOLA)));
			p.tasto(t("tasto.lascia_correre"), "bottega:regola");
		} else {
			p.male(t("non_in_regola"));
			p.tasto(t("tasto.in_regola", Money.format(Gestione.REGOLA)), "bottega:regola");
		}
		return p.pagina("bottega");
	}
}
