package it.trapanimafia.provincia.vendita;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The sheet of the rooms to let on a farm (phase 25 [IT-33]). Pure. */
public final class PaginaAgriturismo {
	static final String K = "trapani_mafia.agriturismo.";

	private PaginaAgriturismo() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static String euro(String what) {
		return Money.format(Tabella.cents("agriturismo." + what));
	}

	/** Before there is any: what it is and what is missing. @param why what keeps one from it: "", "affitto" when the farm is not one's own, "impresa" when there is no enterprise, "posto" when there is no room */
	static Pagina offerta(Component farm, String why) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", farm)).testo(t("come", Tabella.intero("agriturismo.lavori")));
		if (why.isEmpty()) {
			w.tasto(t("tasto.casa", euro("casa")), "agriturismo:casa");
		} else {
			w.avviso(t("manca." + why));
		}
		return w.tasto(t("tasto.podere"), "agriturismo:podere").pagina("agriturismo");
	}

	/** Something in the bag that can go on the table: how many pieces, how many of one's own, how many portions they make, whether for the breakfast. */
	record Cosa(String item, int pezzi, int propri, int porzioni, boolean colazione) {
	}

	/** @param near whether one is there: cleaning and filling the pantry are not done on the telephone; {@code bag} what one has in the bag for it */
	static Pagina di(Agriturismo a, Component farm, boolean near, java.util.List<Cosa> bag, boolean firm, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", farm));
		if (!a.finita(day)) {
			w.testo(t("lavori", PaginaTerre.giorni(a.lavori + Tabella.intero("agriturismo.lavori") - day)));
			if (a.codice < 0) {
				w.piccolo(t("codice_perche")).tasto(t("tasto.codice"), "agriturismo:codice");
			} else {
				w.piccolo(t(a.codice(day) ? "codice_c_e" : "codice_attesa"));
			}
			return w.tasto(t("tasto.podere"), "agriturismo:podere").pagina("agriturismo");
		}
		if (!firm) {
			w.avviso(t("manca.impresa"));
		}
		if (a.codice < 0) {
			w.avviso(t("codice_manca")).tasto(t("tasto.codice"), "agriturismo:codice");
		} else if (!a.codice(day)) {
			w.testo(t("codice_attesa"));
		}
		w.dato(t("voto"), t("stelle", Math.round(a.voto * 10) / 10, Math.round(a.voto * 10) % 10, a.recensioni));
		w.dato(t("incasso"), Component.literal(Money.format(a.incassoAnno)));
		w.riga().titolo(t("camere", a.camere));
		for (int room = 0; room < a.camere; room++) {
			int one = room;
			var who = a.ospiti.stream().filter(o -> o.camera == one).findFirst().orElse(null);
			if (who == null) {
				w.dato(t("camera", room + 1), t("libera"));
			} else {
				w.dato(t("camera", room + 1), t(who.persone == 1 ? "ospite" : "ospiti", who.nome, who.persone - 1));
				w.piccolo(t(who.salutati ? "resta_salutato" : "resta", PaginaTerre.giorni(Math.max(1, who.fino - day))));
			}
		}
		if (a.camere < Agriturismo.CAMERE) {
			w.tasto(t("tasto.camera", euro("camera")), "agriturismo:camera");
		}
		w.dato(t("notte"), Component.literal(Money.format(a.notte(day))));
		for (int k = 0; k < Agriturismo.TARIFFE.length; k++) {
			if (Agriturismo.TARIFFE[k] != a.tariffa) {
				w.tasto(t("tasto.tariffa." + k), "agriturismo:tariffa:" + k);
			}
		}
		w.riga().titolo(t("casa"));
		w.dato(t("pulizia"), Component.literal(Math.round(a.pulizia) + "%"));
		if (a.pulizia < 90) {
			if (near) {
				w.tasto(t("tasto.pulisci"), "agriturismo:pulisci");
			} else if (a.pulizia < 50) {
				w.avviso(t("sporco"));
			}
		}
		w.dato(t("colazione"), t("porzioni", a.colazione));
		w.dato(t("tavola"), t("porzioni", a.tavola));
		if (a.colazione + a.tavola > 0) {
			w.piccolo(t(a.proprio() >= Tabella.intero("agriturismo.proprio") ? "proprio_si" : "proprio_no", a.proprio(), Tabella.intero("agriturismo.proprio")));
		}
		if (!near) {
			w.piccolo(t("vieni"));
		} else if (bag.isEmpty()) {
			w.piccolo(t("cosa_serve"));
		}
		for (int k = 0; near && k < bag.size(); k++) {
			Cosa c = bag.get(k);
			w.piccolo(t(c.propri >= c.pezzi ? "in_borsa_tuo" : "in_borsa", c.pezzi, PaginaVendita.cosa(c.item), c.porzioni));
			w.tasto(t(c.colazione ? "tasto.colazione" : "tasto.tavola"), "agriturismo:mette:" + k);
		}
		int until = Math.floorMod(5 - CityCalendar.weekday(day), 7);
		w.piccolo(until == 0 ? t("cena_oggi", Tabella.intero("agriturismo.posti_cena")) : t("cena_tra", PaginaTerre.giorni(until), Tabella.intero("agriturismo.posti_cena")));
		if (!a.libro.isEmpty()) {
			w.riga().titolo(t("libro"));
			for (String one : a.libro) {
				String[] p = one.split("\\|");
				w.testo(t("pagina", "★".repeat(Integer.parseInt(p[0])), p[1])).piccolo(t("scrive." + p[2]));
			}
		}
		return w.riga().tasto(t("tasto.podere"), "agriturismo:podere").pagina("agriturismo");
	}
}
