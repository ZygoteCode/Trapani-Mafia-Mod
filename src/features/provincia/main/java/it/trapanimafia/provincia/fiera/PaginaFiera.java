package it.trapanimafia.provincia.fiera;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The sheet of the fair (phase 25 [IT-54]): when and where, one's own stand, the list of the jury. Pure. */
final class PaginaFiera {
	static final String K = "trapani_mafia.fiera_olio_vino.";

	private PaginaFiera() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** The banner, with the olive, the grapes and the jar. */
	private static Disegno striscione(String town) {
		Disegno d = new Disegno(40).pieno(0, 0, 180, 40, 0x7A2E3A).cornice(0, 0, 180, 40, 0xD6AA42).cornice(2, 2, 178, 38, 0xD6AA42);
		d.scritta(90, 14, town, 0xF6EED8).pieno(60, 24, 120, 25, 0xD6AA42);
		for (int k = 0; k < 6; k++) { // a bunch of grapes
			int x = 16 + k % 3 * 5 + (k > 2 ? 3 : 0), y = 14 + (k > 2 ? k > 4 ? 10 : 5 : 0);
			d.pieno(x, y, x + 4, y + 4, 0xA98BC4);
		}
		d.linea(0x7FA85A, 22, 13, 24, 8, 30, 8);
		d.linea(0x9A7B4A, 150, 30, 168, 12).poligono(0x6E8A3A, 154, 22, 158, 14, 160, 22).poligono(0x6E8A3A, 160, 26, 169, 24, 163, 20).pieno(151, 28, 155, 33, 0x3A4A24);
		return d;
	}

	/** @param mine how many pieces of one's own one could put on the table now; {@code sellers} the names of who shows, by stand */
	static Pagina di(Iscrizione i, String town, long fair, long day, double hour, int mine, List<Fiera.Espositore> all, java.util.function.IntFunction<String> sellers) {
		String name = Comuni.of(town).nome();
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(striscione(name));
		boolean mio = i.giorno == fair, now = fair == day && hour >= Fiera.APRE - 1.5 && hour < Fiera.CHIUDE;
		w.testo(fair == day ? t("oggi", name) : t("tra", name, PaginaTerre.giorni(fair - day)));
		if (!mio) {
			w.piccolo(t("come"));
			if (fair > day && fair - day <= Tabella.intero("fiera.prenota_giorni")) {
				w.tasto(t("tasto.genere", t("genere." + i.genere)), "fiera:genere").tasto(t("tasto.prenota", Money.format(Tabella.cents("fiera.posto"))), "fiera:prenota");
			} else if (fair > day) {
				w.piccolo(t("presto", Tabella.intero("fiera.prenota_giorni")));
			}
		} else {
			w.riga().titolo(t("mio", t("genere." + i.genere)));
			w.dato(t("tavolo"), Component.literal(String.valueOf(i.sulTavolo()))).dato(t("venduti"), Component.literal(String.valueOf(i.venduti))).dato(t("incasso"), Component.literal(Money.format(i.incasso)));
			if (fair > day) {
				w.testo(t("prepara", Tabella.intero("fiera.mostra")));
			} else if (now) {
				if (mine > 0) {
					w.tasto(t("tasto.mostra", mine), "fiera:mostra");
				} else if (i.mostrati == 0) {
					w.avviso(t("niente_tuo"));
				}
				if (i.mostrati < Tabella.intero("fiera.mostra")) {
					w.piccolo(t("prepara", Tabella.intero("fiera.mostra")));
				}
			}
		}
		if (fair == day && hour >= Fiera.GIURIA) {
			for (String kind : Fiera.GENERI) {
				int marks = mio && i.genere.equals(kind) && !i.premi.isEmpty() && i.premi.getFirst().anno == Math.floorDiv(day, (long) CityCalendar.CYCLE) ? i.premi.getFirst().punti : 0;
				w.riga().titolo(t("giuria", t("genere." + kind)));
				for (Fiera.Riga r : Fiera.classifica(all, kind, marks)) {
					if (r.posto() > 5 && r.chi() >= 0) {
						continue;
					}
					Component who = r.chi() < 0 ? t("tu") : Component.literal(sellers.apply(r.chi()));
					w.dato(Component.literal(r.posto() + ". ").append(who), Component.literal(String.valueOf(r.punti())), r.posto() == 1 ? 0xD6AA42 : r.posto() <= 3 ? 0xB9B9C2 : 0xD8CDB4);
				}
			}
		} else if (fair == day) {
			w.piccolo(t("giuria_alle", CityCalendar.clock(Fiera.GIURIA)));
		}
		premi(w, i);
		return w.pagina("fiera");
	}

	static void premi(Pagina.Penna w, Iscrizione i) {
		if (!i.premi.isEmpty()) {
			w.riga().titolo(t("premi"));
			for (Iscrizione.Premio p : i.premi) {
				w.testo(t("premio", t("posto." + Math.min(4, p.posto)), t("genere." + p.genere), Comuni.of(p.comune).nome(), p.anno + 1));
			}
		}
	}
}
