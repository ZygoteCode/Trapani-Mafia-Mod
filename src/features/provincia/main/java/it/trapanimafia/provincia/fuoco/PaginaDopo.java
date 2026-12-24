package it.trapanimafia.provincia.fuoco;

import it.trapanimafia.core.provincia.Comuni;
import it.trapanimafia.provincia.fuoco.Catasto.Area;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

/** The two sheets of who comes after a fire (phase 26 [VF-16, VF-17]): the board of the burnt ground with what the law says of it, and what the five cards say with the three hypotheses. Pure. */
final class PaginaDopo {
	private static final String K = "trapani_mafia.dopo.";

	private PaginaDopo() {
	}

	private static MutableComponent t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static String ettari(double n) {
		return String.format(Locale.ITALY, "%.1f", n);
	}

	private static Component anni(int left) {
		return left == 0 ? t("scaduto") : t(left == 1 ? "un_anno" : "anni", left);
	}

	/** The board by the road. */
	/** @param cards whether who inquires is there now */
	static Pagina cartello(Area a, long day, int planted, int all, boolean cards) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("titolo"));
		w.testo(t("dove", a.contrada(), Comuni.of(a.comune()).nome()));
		w.dato(t("superficie"), t("ettari", ettari(a.ettari())));
		w.dato(t("bruciata"), day == a.giorno() ? t("oggi") : t(day - a.giorno() == 1 ? "ieri" : "giorni", day - a.giorno()));
		w.riga();
		w.testo(t("legge"));
		w.dato(t("uso"), anni(a.restano(Catasto.USO, day)));
		w.dato(t("costruire"), anni(a.restano(Catasto.COSTRUIRE, day)));
		w.dato(t("pascolo"), anni(a.restano(Catasto.PASCOLO, day)));
		w.dato(t("fondi"), anni(a.restano(Catasto.FONDI, day)));
		w.riga();
		if (!a.bosco() && a.ettari() <= 2.5) {
			w.piccolo(t("erba"));
		} else if (planted >= all) {
			w.buono(t("piantate_tutte", all));
		} else if (day - a.giorno() < DopoIncendio.PIANTARE_DA) {
			w.piccolo(t("si_pianta_fra", a.giorno() + DopoIncendio.PIANTARE_DA - day));
		} else {
			w.dato(t("piantate"), t("su", planted, all));
			w.piccolo(t("come_si_pianta"));
			if (day - a.giorno() <= DopoIncendio.PIANTARE_FINO) {
				w.tasto(t("tasto.paletti"), "catasto:paletti");
			}
		}
		if (cards) {
			w.tasto(t("tasto.indagine"), "catasto:indagine");
		}
		return w.pagina("catasto");
	}

	/** @param said 1 when who reads has found it, 0 when not, null when they have not said yet */
	static Pagina causa(Area a, Long said) {
		Pagina.Penna w = new Pagina.Penna();
		w.titolo(t("indagine"));
		List<String> cards = Causa.cartellini(a.seme());
		for (int k = 0; k < cards.size(); k++) {
			w.piccolo(t("cartellino", k + 1, t("reperto." + cards.get(k))));
		}
		w.riga();
		Causa right = Causa.di(a.seme());
		String name = right.name().toLowerCase(Locale.ROOT);
		if (said == null) {
			w.testo(t("domanda"));
			for (Causa c : Causa.ipotesi(a.seme())) {
				String one = c.name().toLowerCase(Locale.ROOT);
				w.tasto(t("causa." + one), "causa:" + one);
			}
			return w.pagina("causa");
		}
		if (said == 1) {
			w.buono(t("giusto", t("causa." + name)));
		} else {
			w.avviso(t("sbagliato", t("causa." + name)));
		}
		w.testo(t("conclusione." + name));
		w.piccolo(t(right == Causa.QUALCUNO ? "procura" : "archivio"));
		return w.pagina("causa");
	}
}
