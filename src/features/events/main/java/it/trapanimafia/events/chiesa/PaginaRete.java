package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.events.chiesa.Parrocchie.Chiesa;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The other side of the board: what the people of a parish do for one another, and where a hand is needed today (phase 23 [CC-50]). Pure. */
public final class PaginaRete {
	private static final String K = "trapani_mafia.rete.";

	private PaginaRete() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** @param clothes how many clothes one could leave; {@code out} who sleeps outside tonight; {@code busy} whether one is already doing something for a parish */
	public static Pagina di(Chiesa c, Rete r, int clothes, List<String> out, boolean busy, long day, double hour) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(t("titolo"));
		p.testo(t("viva." + r.viva(c.ref())));
		for (Rete.Filo f : Rete.Filo.values()) {
			int n = r.nodi(c.ref(), f);
			p.dato(t("filo." + f.key()), Component.literal("●".repeat(n) + "○".repeat(5 - n)));
		}
		p.piccolo(t("sola"));
		p.riga();
		p.titolo(t("oggi"));
		if (Oratorio.ha(c)) {
			double[] open = Oratorio.orario(day);
			p.testo(open == null ? t("oratorio.chiuso") : t(Oratorio.grest(day) ? "oratorio.grest" : "oratorio", it.trapanimafia.world.guide.Orari.clock(open[0]), it.trapanimafia.world.guide.Orari.clock(open[1])));
		}
		int until = Math.floorMod(Oratorio.TAVOLATA - CityCalendar.cycleDay(day), CityCalendar.CYCLE);
		if (until <= 5 && Oratorio.tavolata(c, day + until)) {
			p.testo(until == 0 ? t("tavolata.oggi") : t("tavolata", PaginaParrocchia.giorno(day + until)));
			if (until == 0 && hour >= Oratorio.PRANZO_DA - 0.3 && hour < Oratorio.PRANZO_A - 0.5 && !busy) {
				p.tasto(t("tasto.servi"), "rete:servi");
			}
		}
		if (ScuolaItaliano.ha(c)) {
			p.testo(t("scuola"));
			if (ScuolaItaliano.ora(day, hour)) {
				p.tasto(t("tasto.scuola"), "rete:scuola");
			}
		}
		p.testo(t("guardaroba"));
		if (clothes > 0) {
			p.tasto(t("tasto.vestito", clothes), "rete:vestito");
		}
		if (Notti.fredda(day)) {
			p.avviso(out.isEmpty() ? t("notte.nessuno") : t(out.size() == 1 ? "notte.uno" : "notte", out.size()));
			if (!out.isEmpty() && Notti.ora(day, hour) && !busy) {
				p.tasto(t("tasto.te"), "rete:te");
			}
		}
		p.riga();
		p.tasto(t("indietro"), "rete:bacheca");
		return p.pagina("rete");
	}
}
