package it.trapanimafia.provincia.pompieri;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.economy.Money;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.provincia.pompieri.Ricostruzione.Danno;
import it.trapanimafia.provincia.pompieri.Ricostruzione.Fase;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** The board before the burnt shed (phase 26 [VF-47]): which papers are missing, the claim, the works. Pure. */
final class PaginaCapannone {
	private static final String K = Pompieri.K + "capannone.";

	private PaginaCapannone() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** @param shift whether who reads may do a shift today */
	static Pagina di(Ricostruzione r, String town, long day, boolean shift) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", Comuni.of(town).nome()));
		Fase f = r.fase(day);
		w.testo(t("fase." + (f == Fase.BRUCIATO && r.carte == Ricostruzione.TUTTE ? "carte" : f.name().toLowerCase(java.util.Locale.ROOT))));
		if (f == Fase.INTERO) {
			return w.pagina("vvf_capannone");
		}
		w.riga().dato(t("carta.rapporto"), t((r.carte & Ricostruzione.RAPPORTO) != 0 ? "fatta" : "alla_sede"), (r.carte & Ricostruzione.RAPPORTO) != 0 ? 0x5C8A4A : 0xB3402A);
		w.dato(t("carta.foto"), (r.carte & Ricostruzione.FOTO) != 0 ? t("fatta") : t("scatti", Integer.bitCount(r.scatti), Ricostruzione.SCATTI), (r.carte & Ricostruzione.FOTO) != 0 ? 0x5C8A4A : 0xB3402A);
		w.dato(t("carta.perizia"), t((r.carte & Ricostruzione.PERIZIA) != 0 ? "fatta" : "da_sommare"), (r.carte & Ricostruzione.PERIZIA) != 0 ? 0x5C8A4A : 0xB3402A);
		if (r.carte != Ricostruzione.TUTTE && f == Fase.BRUCIATO) {
			w.piccolo(t("dove"));
		}
		w.riga().titolo(t("danni"));
		for (Danno d : Ricostruzione.danni(r.anno)) {
			w.dato(t("danno." + d.cosa()), Component.literal(Money.format(d.cents())));
		}
		if ((r.carte & Ricostruzione.PERIZIA) == 0) {
			w.piccolo(t("somma"));
			for (long sum : Ricostruzione.totali(r.anno)) {
				w.tasto(Component.literal(Money.format(sum)), "vvf_capannone:somma:" + sum);
			}
		} else {
			long all = Ricostruzione.totale(r.anno);
			w.dato(t("totale"), Component.literal(Money.format(all))).dato(t("franchigia"), Component.literal("- " + Money.format(Ricostruzione.franchigia(r.anno)))).dato(t("acconto"), Component.literal(Money.format(Ricostruzione.acconto(r.anno))), 0xC07A2A)
					.dato(t("saldo"), Component.literal(Money.format(Ricostruzione.saldo(r.anno))), 0x5C8A4A);
			int first = (int) (180 * Ricostruzione.acconto(r.anno) / all), then = first + (int) (180 * Ricostruzione.saldo(r.anno) / all);
			w.disegno(new Disegno(14).pieno(0, 2, 180, 12, 0xD8CDB4).pieno(0, 2, first, 12, 0xC07A2A).pieno(first, 2, then, 12, 0x5C8A4A));
		}
		w.riga();
		if (f == Fase.BRUCIATO) {
			w.piccolo(t(r.carte == Ricostruzione.TUTTE ? "lavori_presto" : "lavori_tardi", PaginaTerre.giorni(r.comincia() - day)));
		} else if (f == Fase.CANTIERE) {
			w.piccolo(t("riapre", PaginaTerre.giorni(r.riapre() - day)));
			w.disegno(new Disegno(14).pieno(0, 3, 180, 11, 0xD8CDB4).pieno(0, 3, (int) Math.round(180 * r.avanti(day)), 11, 0x3E6A8A));
			if (shift && r.turni < Ricostruzione.TURNI) {
				w.testo(t("mattoni")).tasto(t("tasto.turno"), "vvf_capannone:turno");
			}
		}
		return w.pagina("vvf_capannone");
	}
}
