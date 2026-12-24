package it.trapanimafia.provincia.prevenzione;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Map;

/** The papers of the prevention (phase 26 [VF-10, VF-34, VF-35, VF-36, VF-37, VF-46]): a shop against fire, and the desk of the office at Milo. Pure. */
public final class PaginaPrevenzione {
	static final String K = "trapani_mafia.prevenzione.";

	private PaginaPrevenzione() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String euro(String key) {
		return Money.format(Divieto.numero(key));
	}

	/** A shop: what there is, what is missing, what one may do. */
	public static Pagina bottega(Antincendio a, String name, long day) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo", name));
		if (a.inRegola(day)) {
			w.buono(t("in_regola"));
		} else if (a.diffida() >= 0) {
			w.male(t("diffida", Math.max(0, Antincendio.RIMEDIO - (day - a.diffida())), euro("multa_bottega")));
		} else {
			w.avviso(t("non_in_regola"));
		}
		w.dato(t("estintori"), t(a.estintori() < 0 ? "no" : a.scaduti(day) ? "scaduti" : "pronti"));
		if (a.estintori() < 0) {
			w.tasto(t("tasto.estintori", euro("estintore")), "vvf_bottega:estintori");
		} else if (day > a.estintori()) {
			w.tasto(t("tasto.revisione", euro("revisione")), "vvf_bottega:revisione");
		}
		w.dato(t("cartelli"), t(a.cartelli() ? "si" : "no"));
		if (!a.cartelli()) {
			w.tasto(t("tasto.cartelli", euro("cartelli")), "vvf_bottega:cartelli");
		}
		w.dato(t("pratica"), t(a.certificato() ? "accolta" : a.pratica() >= 0 ? "in_esame" : "da_presentare"));
		if (!a.certificato() && a.pratica() < 0) {
			w.tasto(t("tasto.pratica", euro("pratica")), "vvf_bottega:pratica");
		}
		w.riga();
		w.dato(t("polizza"), t(a.polizza() ? "si" : "no"));
		w.piccolo(t("polizza.come", euro("premio_al_giorno")));
		w.tasto(t(a.polizza() ? "tasto.disdici" : "tasto.assicura"), "vvf_bottega:polizza");
		if (a.danno() > 0) {
			w.riga();
			w.avviso(t("danno", Money.format(a.danno())));
			w.piccolo(t(a.rapporto() >= 0 ? "rapporto.chiesto" : "rapporto.dove"));
		}
		return w.pagina("vvf_bottega");
	}

	/** One of the player's shops, for the desk. */
	public record Mia(String key, String nome, Antincendio a) {
	}

	/** The desk at Milo: the shops, the fields, the ban, who stands by at the feasts. */
	public static Pagina ufficio(List<Mia> shops, Map<String, String> fields, long day, double hour, List<Vigilanza.Servizio> feasts) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("ufficio"));
		w.piccolo(t("ufficio.orari"));
		w.riga();
		w.testo(t("botteghe"));
		if (shops.isEmpty()) {
			w.piccolo(t("botteghe.nessuna"));
		}
		for (Mia m : shops) {
			w.tasto(Component.literal(m.nome()).append(" · ").append(t(m.a().inRegola(day) ? "breve.bene" : "breve.male")), "vvf_ufficio:bottega:" + m.key());
			if (m.a().danno() > 0 && m.a().rapporto() < 0) {
				w.tasto(t("tasto.rapporto", m.nome()), "vvf_ufficio:rapporto:" + m.key());
			}
		}
		w.riga();
		w.testo(t("divieto"));
		w.piccolo(Divieto.vale(day) ? t("divieto.vale", Divieto.al() - CityCalendar.cycleDay(day)) : Divieto.mancano(day) == 1 ? t("divieto.domani") : t("divieto.mancano", Divieto.mancano(day)));
		fields.forEach((name, how) -> w.dato(Component.literal(name), t("terreno." + how)));
		w.riga();
		w.testo(t("vigilanza"));
		if (feasts.isEmpty()) {
			w.piccolo(t("vigilanza.nessuna"));
		}
		for (Vigilanza.Servizio s : feasts) {
			w.dato(t("vigilanza." + s.che(), Comuni.of(s.comune()).nome()), t("vigilanza.ore", CityCalendar.clock(s.dalle()), CityCalendar.clock(s.alle())));
		}
		if (!feasts.isEmpty()) {
			w.piccolo(t("vigilanza.come"));
		}
		return w.pagina("vvf_ufficio");
	}
}
