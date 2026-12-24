package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.pompieri.Ospiti.Ospite;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheet with the animals that have been saved, where each is now and which of them wait for a home (phase 26 [VF-19]). Pure. */
final class PaginaOspiti {
	private static final String K = Pompieri.K + "ospiti.";
	private static final int RIGHE = 9;

	private PaginaOspiti() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina di(List<Ospite> all, long day, String who, boolean home) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		if (all.isEmpty()) {
			w.piccolo(t("nessuno"));
		}
		long mine = all.stream().filter(o -> o.padrone().equals(who)).count();
		boolean waits = false;
		for (Ospite o : all.subList(0, Math.min(RIGHE, all.size()))) {
			String where = o.dove(day);
			w.dato(o.cercaCasa() ? t("nome." + o.nome()) : t("specie." + o.specie()), Component.literal(Comuni.of(o.comune()).nome()));
			w.piccolo(o.padrone().isEmpty() ? t("dove." + where) : o.padrone().equals(who) ? t("dove.tuo") : t("dove.casa", o.padroneNome()));
			if (!o.trovatore().isEmpty()) {
				w.piccolo(t("grazie_a", o.trovatore()));
			}
			if (where.equals("rifugio")) {
				waits = true;
				if (home && mine < Ospiti.DUE) {
					w.tasto(t("prendi", t("nome." + o.nome()), Money.format(Ospiti.VISITA)), "vvf_ospiti:prendi" + o.id());
				}
			}
		}
		if (waits && !home) {
			w.avviso(t("senza_casa"));
		} else if (waits && mine >= Ospiti.DUE) {
			w.avviso(t("gia_due"));
		}
		w.riga();
		w.tasto(t("indietro"), "vvf_ospiti:indietro");
		return w.pagina("vvf_ospiti");
	}
}
