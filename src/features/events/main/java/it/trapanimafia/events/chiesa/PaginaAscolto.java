package it.trapanimafia.events.chiesa;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.events.chiesa.Ascolto.Via;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

/** The sheet between the two chairs of the listening centre (phase 23 [CC-14]). Pure. */
public final class PaginaAscolto {
	static final String K = "trapani_mafia.ascolto.";

	private PaginaAscolto() {
	}

	static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** @param now the way one is on, or null; {@code hard} whether they are in difficulty; {@code bills} whether they have any to pay */
	public static Pagina di(Ascolto now, boolean hard, boolean bills, long day) {
		return di(now, hard, bills, day, List.of());
	}

	/** @param more what else one can come for: it is there for whoever has a home and work, too */
	static Pagina di(Ascolto now, boolean hard, boolean bills, long day, List<Component> more) {
		Pagina.Penna p = new Pagina.Penna();
		p.titolo(t("titolo"));
		p.piccolo(t("luogo"));
		p.testo(t("riservato"));
		for (int k = 0; k < more.size(); k++) {
			p.tasto(more.get(k), "ascolto:anche/" + k);
		}
		p.riga();
		if (now == null && !hard) {
			p.testo(t("aperto"));
			return p.pagina("ascolto");
		}
		if (now == null) {
			p.testo(t("domanda"));
			for (Via v : Via.values()) {
				if (v == Via.BOLLETTE && !bills) {
					continue;
				}
				p.tasto(t("via." + v.key()), "ascolto:via:" + v.key());
				p.piccolo(t("via." + v.key() + ".che", v.dura(), Money.format(Ascolto.TETTO)));
			}
			return p.pagina("ascolto");
		}
		p.titolo(t("via." + now.via().key()));
		p.dato(t("passi"), Component.literal(now.fatti() + " / " + now.via().passi));
		if (now.pronto(day) && now.via().presente) {
			p.buono(t("pronto." + now.via().key()));
			p.tasto(t("tasto." + now.via().key()), "ascolto:passo");
		} else {
			p.dato(t("prossimo"), PaginaParrocchia.giorno(Math.max(day + 1, now.giorno(now.fatti()))));
		}
		p.riga();
		p.tasto(t("tasto.lascia"), "ascolto:lascia");
		return p.pagina("ascolto");
	}

	/** Where hands are looked for depends on the season: the vines, the olives, the salt, the port. */
	static int stagione(long day) {
		int m = Tempo.mese(day);
		return m >= 6 && m <= 8 ? 0 : m == 9 ? 1 : m >= 10 && m <= 11 ? 2 : 3;
	}
}
