package it.trapanimafia.provincia.politica;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.core.provincia.Comuni.Problema;
import it.trapanimafia.provincia.Opere;
import it.trapanimafia.provincia.Sedute;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.pompieri.Presidi;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** The desk of a mayor who is a player (phase 24): the promises, and then, sheet by sheet, the letter of the morning, the giunta, the budget, the ordinances, the tender, the notices. Pure. */
public final class PaginaMandato {
	private static final String K = "trapani_mafia.mandato.";
	public static final List<String> FOGLI = List.of("scrivania", "posta", "giunta", "bilancio", "ordinanze", "gara", "soccorso", "albo");

	private PaginaMandato() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	private static Component voce(int k) {
		return k < Problema.values().length ? Component.translatable("trapani_mafia.provincia.problema." + PaginaPolitica.key(Problema.values()[k])) : t("feste");
	}

	private static String euro(int thousands) {
		return "€ " + thousands + ".000";
	}

	/** @param sheet which one; {@code from} the part of the budget one has taken to move it elsewhere, or -1 */
	public static Pagina di(StatoProvincia s, Comuni.Profilo c, String sheet, int from, long day) {
		StatoProvincia.Paese p = s.paesi.get(c.id());
		Governo g = p.giocatore.governo;
		Pagina.Penna w = new Pagina.Penna();
		switch (sheet) {
			case "posta" -> posta(w, g);
			case "giunta" -> giunta(w, c, p, g);
			case "bilancio" -> bilancio(w, c, p, g, from, day);
			case "ordinanze" -> ordinanze(w, g, day);
			case "gara" -> gara(w, c, p, g);
			case "soccorso" -> soccorso(w, s, c, g, day);
			case "albo" -> albo(w, c, g, day);
			default -> {
				scrivania(w, c, p, g, day);
				return w.pagina("mandato");
			}
		}
		w.riga();
		w.tasto(t("indietro"), "mandato:foglio:scrivania");
		return w.pagina("mandato");
	}

	private static void scrivania(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Governo g, long day) {
		w.titolo(t(p.giocatore.sindaca ? "titolo_f" : "titolo", c.nome()));
		w.dato(t("consenso"), Component.literal(Math.round(p.consenso) + "/100"));
		w.dato(t("cassa"), Component.literal(euro(g.cassa)));
		w.dato(t("mandati"), Component.literal(p.giocatore.mandati + "/" + Regole.get().mandati()));
		if (g.ispettori) {
			w.male(t("ispettori"));
		}
		w.testo(t("promesse"));
		Map<Problema, Double> now = new EnumMap<>(Problema.class);
		for (Problema q : Problema.values()) {
			now.put(q, p.indice(q));
		}
		for (Problema q : p.giocatore.promesse) {
			long was = Math.round(p.giocatore.partenza.getOrDefault(q, 50.0)), is = Math.round(p.indice(q));
			Component line = t("promessa", Component.translatable(PaginaPolitica.K + "promessa." + PaginaPolitica.key(q)), was, is);
			if (p.giocatore.mantenuta(q, now)) {
				w.buono(line);
			} else if (is < was) {
				w.male(line);
			} else {
				w.avviso(line);
			}
		}
		w.riga();
		if (g.lettera >= 0) {
			w.tasto(t("tasto.posta"), "mandato:foglio:posta");
		}
		if (p.opera.fase == Opere.Fase.GARA && g.busta < 0) {
			w.tasto(t("tasto.gara"), "mandato:foglio:gara");
		}
		for (String sheet : c.isola() ? List.of("giunta", "bilancio", "ordinanze", "albo") : List.of("giunta", "bilancio", "ordinanze", "soccorso", "albo")) {
			w.tasto(t("tasto." + sheet), "mandato:foglio:" + sheet);
		}
		w.tasto(t("tasto.partecipa"), "mandato:partecipa");
		w.piccolo(t("consiglio", Sedute.prossima(c, day) - day));
		w.tasto(t("dimettersi"), "mandato:dimissioni");
	}

	private static void posta(Pagina.Penna w, Governo g) {
		w.titolo(t("posta"));
		if (g.lettera < 0) {
			w.testo(t("posta.vuota"));
			return;
		}
		w.testo(t("lettera." + g.lettera));
		w.dato(t("cassa"), Component.literal(euro(g.cassa)));
		Governo.Effetto[] all = Governo.LETTERE[g.lettera];
		for (int k = 0; k < all.length; k++) {
			Component label = t("lettera." + g.lettera + "." + k);
			if (all[k].spesa() > 0) {
				label = Component.empty().append(label).append(" (" + euro(all[k].spesa()) + ")");
			}
			if (all[k].spesa() > g.cassa) {
				w.piccolo(t("senza_soldi", label));
			} else {
				w.tasto(label, "mandato:lettera:" + k);
			}
		}
	}

	private static void giunta(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Governo g) {
		w.titolo(t("giunta"));
		w.piccolo(t("giunta.come"));
		for (Problema q : Problema.values()) {
			Governo.Assessore now = g.assessore(c, p.mandato, q);
			w.testo(voce(q.ordinal()));
			if (now != null) {
				w.buono(t("assessore", now.nome(), "●".repeat(now.bravura()) + "○".repeat(5 - now.bravura()), "●".repeat(now.fedelta()) + "○".repeat(5 - now.fedelta())));
				w.tasto(t("tasto.cambia"), "mandato:assessore:" + q.ordinal() + ":x");
			} else {
				for (Governo.Assessore a : Governo.candidati(c, p.mandato, q)) {
					w.tasto(t("assessore", a.nome(), "●".repeat(a.bravura()) + "○".repeat(5 - a.bravura()), "●".repeat(a.fedelta()) + "○".repeat(5 - a.fedelta())), "mandato:assessore:" + q.ordinal() + ":" + a.numero());
				}
			}
		}
		boolean all = java.util.Arrays.stream(g.giunta).allMatch(k -> k >= 0);
		if (all && !g.equilibrata(c, p.mandato)) {
			w.avviso(t("giunta.quote"));
		}
	}

	private static void bilancio(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Governo g, int from, long day) {
		w.titolo(t("bilancio"));
		w.piccolo(t(from < 0 ? "bilancio.togli" : "bilancio.metti", from < 0 ? "" : voce(from)));
		for (int k = 0; k < Governo.VOCI; k++) {
			Component line = Component.empty().append(voce(k)).append(" " + "■".repeat(g.proposta[k]) + "□".repeat(Governo.MASSIMO - g.proposta[k]));
			if (from < 0 && g.proposta[k] > 0 || from >= 0 && k != from && g.proposta[k] < Governo.MASSIMO) {
				w.tasto(line, "mandato:parte:" + k);
			} else {
				w.testo(line);
			}
		}
		if (g.daVotare) {
			w.avviso(t("bilancio.da_votare", Sedute.prossima(c, day) - day, g.maggioranza(c, p.mandato, p.consenso)));
			if (g.bocciato > 0) {
				w.male(t("bilancio.bocciato", g.bocciato));
			}
		} else {
			w.buono(t("bilancio.vigente"));
		}
	}

	private static void ordinanze(Pagina.Penna w, Governo g, long day) {
		w.titolo(t("ordinanze"));
		w.piccolo(t("ordinanze.come", Governo.INSIEME, Governo.ORDINANZA));
		for (Governo.Ordinanza o : Governo.Ordinanza.values()) {
			Long until = g.ordinanze.get(o.name());
			Component name = t("ordinanza." + o.key());
			if (until != null) {
				w.buono(t("ordinanza.vale", name, until - day));
			} else if (g.ordinanze.size() < Governo.INSIEME) {
				w.tasto(name, "mandato:ordinanza:" + o.key());
			}
		}
	}

	/** Who comes when somebody calls the fire brigade, after how long, and the post one may ask for (phase 26 [VF-33]). */
	private static void soccorso(Pagina.Penna w, StatoProvincia s, Comuni.Profilo c, Governo g, long day) {
		w.titolo(t("soccorso"));
		var posts = Presidi.attivi(s, day);
		w.dato(t("soccorso.viene"), Component.literal(Comuni.of(Presidi.viene(c, posts).comune()).nome()));
		w.dato(t("soccorso.minuti"), Component.literal(String.valueOf(Presidi.minuti(c, posts))));
		w.dato(t("soccorso.presidio"), t("soccorso.stato." + Presidi.stato(s, c.id()).id()));
		w.dato(t("soccorso.chiamate"), Component.literal(String.valueOf(Presidi.chiamate(c.id(), day))));
		w.riga();
		Presidi.Stato next = Presidi.chiede(s, c.id());
		String why = Presidi.perche(s, c.id(), g.cassa, day);
		if (next != null) {
			w.testo(t("soccorso.spiega." + next.id(), euro(Presidi.costo(next))));
		}
		if (why == null) {
			w.dato(t("cassa"), Component.literal(euro(g.cassa)));
			w.tasto(t("soccorso.chiedo." + next.id()), "mandato:presidio");
		} else if (why.equals("chiesto")) {
			w.avviso(t("soccorso.no.chiesto", Presidi.RISPOSTA - (day - s.paesi.get(c.id()).presidio.chiesto)));
		} else {
			w.piccolo(t("soccorso.no." + why, Presidi.LONTANO));
		}
	}

	private static void gara(Pagina.Penna w, Comuni.Profilo c, StatoProvincia.Paese p, Governo g) {
		w.titolo(t("gara"));
		if (p.opera.fase != Opere.Fase.GARA || g.busta >= 0) {
			w.testo(t("gara.nessuna"));
			return;
		}
		w.testo(t("gara.per", Component.translatable("trapani_mafia.opera." + p.opera.tipo.name().toLowerCase(java.util.Locale.ROOT))));
		List<Governo.Busta> all = Governo.buste(c, p.opera);
		for (int k = 0; k < all.size(); k++) {
			Governo.Busta b = all.get(k);
			w.testo(t("busta", k + 1, euro(b.prezzo()), "●".repeat(b.qualita()) + "○".repeat(5 - b.qualita()), b.giorni()));
			w.tasto(t("tasto.busta", k + 1), "mandato:busta:" + k);
		}
		w.avviso(t("gara.consiglio", Governo.consigliata(all) + 1));
		w.piccolo(t("gara.regola"));
	}

	/** The notices of a comune: anybody may read them. */
	static void albo(Pagina.Penna w, Comuni.Profilo c, Governo g, long day) {
		w.titolo(t("albo", c.nome()));
		w.piccolo(t("albo.quanto", Governo.AFFISSO));
		for (Governo.Atto a : g.albo.subList(0, Math.min(24, g.albo.size()))) {
			Component word = a.tipo().startsWith("presidio") ? t("soccorso.stato." + a.dato()) : a.tipo().startsWith("ordinanza") ? t("ordinanza." + a.dato()) : a.tipo().equals("lettera") ? t("lettera.oggetto." + a.dato()) : Component.literal(a.dato());
			w.testo(t("atto", a.numero(), day - a.giorno(), t("atto." + a.tipo(), word)));
		}
		if (g.albo.isEmpty()) {
			w.testo(t("albo.vuoto"));
		}
	}

	/** The same, on its own, for who does not govern. */
	public static Pagina albo(StatoProvincia s, Comuni.Profilo c, long day) {
		Pagina.Penna w = new Pagina.Penna();
		albo(w, c, s.paesi.get(c.id()).giocatore.governo, day);
		w.riga();
		w.tasto(t("indietro"), "albo:indietro");
		return w.pagina("albo");
	}
}
