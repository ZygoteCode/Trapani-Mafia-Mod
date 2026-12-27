package it.trapanimafia.ombre;

import it.trapanimafia.economy.Money;
import it.trapanimafia.ombre.Stato.Fase;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.sanita.Serd;
import net.minecraft.network.chat.Component;

/** The app «Aiuto» (phase 30 [DD-3, DD-19]): how one is, in four plain lines; what is owed to somebody. It never judges and there is nothing in it one can win. Pure. */
final class PaginaAiuto {
	static final String T = "trapani_mafia.ombre.aiuto.";

	private PaginaAiuto() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** The first page: whom one can talk to, where one can go, what one does for a friend; and how one is, but not at school. */
	static Pagina indice(boolean school, boolean bad) {
		return indice(school, bad, Procedimento.NESSUNO);
	}

	static Pagina indice(boolean school, boolean bad, Procedimento q) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("testo"));
		if (bad) {
			w.avviso(t("adesso")).tasto(t("parte.adesso"), "aiuto:adesso").riga();
		}
		w.tasto(t("parte.numeri"), "aiuto:numeri").tasto(t("parte.dove"), "aiuto:dove").tasto(t("parte.amico"), "aiuto:amico").tasto(t("parte.giro"), "aiuto:giro");
		if (!school) {
			w.tasto(t("parte.come"), "aiuto:come").tasto(t("parte.percorso"), "aiuto:percorso");
			if (q.fase() == Procedimento.Fase.CONVOCATO || q.fase() == Procedimento.Fase.SCELTA) {
				w.tasto(t("parte.lettera"), "aiuto:lettera");
			}
		}
		return w.riga().piccolo(t("nota")).pagina("aiuto");
	}

	/** The numbers that are real, each with who answers and when; and the one that is of the game. */
	static Pagina numeri(java.util.List<Elenco.Numero> all, boolean school) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.numeri"));
		boolean lines = false;
		for (Elenco.Numero n : all) {
			Component when = n.dalle().isEmpty() ? t("numero.sempre") : t("numero.quando", n.dalle(), n.alle());
			if (!n.linea()) {
				w.testo(t("numero." + n.id())).dato(t("numero"), Component.literal(n.numero())).piccolo(when).riga();
				continue;
			}
			if (!lines) {
				w.testo(t("numero.linee")); // the first of them: from the national number one gets to all of these
				lines = true;
			}
			w.dato(t("numero." + n.id()), Component.literal(n.numero())).piccolo(when);
		}
		if (lines) {
			w.riga();
		}
		if (!all.isEmpty()) {
			w.avviso(t("numeri.veri", all.stream().map(Elenco.Numero::visto).max(java.util.Comparator.naturalOrder()).orElse("")));
		}
		if (!school) {
			w.riga().testo(t("linea", Centralino.NOME)).tasto(t("linea.chiama"), "aiuto:linea");
		}
		return w.pagina("aiuto/numeri");
	}

	/** Where the public service is, town by town, and when it is open: as the health authority says, on the day on which somebody has read it. */
	static Pagina dove(java.util.List<Serd.Sede> all) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("parte.dove")).testo(t("dove.testo")).dato(t("dove.ore"), Component.literal(Serd.mattina())).dato(t("dove.ore_pomeriggio"), Component.literal(Serd.pomeriggi())).riga();
		for (Serd.Sede s : all) {
			w.testo(t("dove.nome", s.nome())).piccolo(Component.literal(s.indirizzo())).tasto(t("dove.portami", s.nome()), "aiuto:va/" + s.id());
		}
		return w.riga().piccolo(t("dove.nota", Serd.visto())).pagina("aiuto/dove");
	}

	/** Four bars, plain: how clear one's head is, how much one misses it, how much strength is left, and the days, one small mark each. */
	static Disegno barre(int clear, int need, int strength, long days) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(58).pieno(0, 0, w, 58, 0xF4F1E8);
		int[][] rows = {{clear, 0x5E8CA8}, {need, 0xB0705A}, {strength, 0x7A9A5E}};
		for (int k = 0; k < rows.length; k++) {
			int y = 7 + 13 * k, long_ = (w - 20) * Math.clamp(rows[k][0], 0, 100) / 100;
			d.pieno(10, y, w - 10, y + 7, 0xDDD8CA);
			if (long_ > 0) {
				d.pieno(10, y, 10 + long_, y + 7, rows[k][1]);
			}
			d.cornice(10, y, w - 11, y + 6, 0xB4AE9E);
		}
		for (int k = 0; k < 28; k++) { // four weeks: one lights up for every day of being well
			int x = 10 + k * 160 / 28;
			d.pieno(x, 47, x + 4, 51, k < days ? 0xE0A83A : 0xDDD8CA);
		}
		return d;
	}

	/** How somebody is now. */
	static Pagina comeStai(Stato s, Serata.Offerte o, Conti c, Tasca pocket, String owed, long now, long day) {
		return comeStai(s, o, c, pocket, owed, Procedimento.NESSUNO, now, day);
	}

	static Pagina comeStai(Stato s, Serata.Offerte o, Conti c, Tasca pocket, String owed, Procedimento q, long now, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("come.titolo"));
		Fase f = s.fase(now);
		Catalogo.Sostanza what = s.sostanza();
		double off = what == null ? 0 : Math.max(Effetto.sale(what, now - s.da()), Effetto.cade(what, now - s.da()));
		if (s.mai()) {
			w.testo(t(o.detti() > 0 ? "come.mai_no" : "come.mai", o.detti()));
		} else {
			int clear = (int) Math.round(100 - 70 * off - (f == Fase.ASTINENZA ? 25 : 0));
			long clean = Math.max(0, s.giorniPuliti(day));
			w.disegno(barre(clear, (int) Math.round(s.bisogno()), s.forze(), clean)).dato(t("come.lucido"), t("quanto." + quanto(clear))).dato(t("come.bisogno"), t("quanto_manca." + quanto((int) Math.round(s.bisogno()))))
					.dato(t("come.forze"), t("quanto." + quanto(s.forze()))).dato(t("come.giorni"), Component.literal(Long.toString(clean))).dato(t("come.strada"), Component.literal(s.recupero() + "%"));
			w.riga().testo(t("come.fase." + (f == Fase.NIENTE ? clean >= 14 ? "bene" : clean >= 1 ? "meglio" : "oggi" : f.name().toLowerCase(java.util.Locale.ROOT))));
			if (s.recupero() > 0) {
				w.piccolo(t("come.resta"));
			}
			if (o.detti() > 0) {
				w.piccolo(t(o.detti() == 1 ? "come.detto_no.uno" : "come.detto_no", o.detti()));
			}
		}
		if (pocket.quanti() > 0) {
			w.riga().avviso(t(pocket.troppi() ? "tasca.troppi" : pocket.quanti() == 1 ? "tasca.uno" : "tasca", pocket.quanti()));
		}
		if (c.debito() > 0) {
			w.riga().testo(t("conto", owed.isEmpty() ? t("qualcuno") : Component.literal(owed), Money.format(c.debito()))).dato(t("conto.entro"), Agenda.data(c.entro())).tasto(t("conto.paga", Money.format(c.debito())), "aiuto:paga");
		}
		if (q.senzaPatente(day)) {
			w.riga().dato(t("patente"), Agenda.data(q.sospesa() + 1));
			if (q.fase() == Procedimento.Fase.PROGRAMMA) {
				w.dato(t("patente.volte"), Component.literal(q.presenze() + "/" + Procedimento.PRESENZE)).piccolo(t("patente.programma"));
			}
		}
		return w.pagina("aiuto/come");
	}

	/** In words: 0 little, 1 so and so, 2 a lot. */
	private static int quanto(int hundredths) {
		return hundredths < 35 ? 0 : hundredths < 70 ? 1 : 2;
	}
}
