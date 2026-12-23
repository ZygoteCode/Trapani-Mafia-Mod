package it.trapanimafia.provincia.orto;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What the sign of a plot says (phase 25 [IT-1, IT-2]): whose it is, how the beds are, what is sown in this month. Pure. */
public final class PaginaOrto {
	static final String K = "trapani_mafia.orto.";

	private PaginaOrto() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component giorni(long n) {
		return n == 1 ? t("giorno_uno") : Component.translatable(K + "giorni", n);
	}

	public static Component nome(String id) {
		return t("ortaggio." + id);
	}

	/** @param mine whether who reads has it; {@code o} null for a plot that is free */
	public static Pagina di(Orto o, boolean mine, boolean already, long day) {
		Pagina.Penna w = new Pagina.Penna();
		int month = Tempo.mese(day);
		if (o == null) {
			w.titolo(t("titolo_libero"));
			w.testo(t("libero", Money.format(Orto.CANONE), Orto.AFFITTO));
			if (already) {
				w.piccolo(t("uno_solo"));
			} else {
				w.tasto(t("tasto.affitta", Money.format(Orto.CANONE)), "orto:affitta");
			}
			stagione(w, month);
			return w.pagina("orto");
		}
		w.titolo(t("titolo", o.nome));
		if (!mine) {
			w.testo(t("altrui"));
			stagione(w, month);
			return w.pagina("orto");
		}
		w.dato(t("scade"), giorni(o.fino - day));
		w.dato(t("cisterna"), Component.literal(o.cisterna * 100 / Orto.CISTERNA + "%"));
		if (o.cisterna < 25) {
			w.avviso(t("cisterna_bassa"));
		}
		Map<String, int[]> beds = new LinkedHashMap<>();
		int dry = 0, weeds = 0, insects = 0, free = 0;
		for (Orto.Cella c : o.celle) {
			weeds += c.erbacce ? 1 : 0;
			insects += c.insetti ? 1 : 0;
			if (c.libera()) {
				free++;
				continue;
			}
			dry += c.acqua < Ortaggio.di(c.che).acqua() ? 1 : 0;
			int[] n = beds.computeIfAbsent(c.che, k -> new int[3]);
			n[0]++;
			n[1] += c.stadio() == 4 ? 1 : 0;
			n[2] = Math.max(n[2], (int) Math.ceil(Ortaggio.di(c.che).giorni() - c.fatto));
		}
		beds.forEach((id, n) -> {
			if (n[1] > 0) {
				w.buono(t("maturi", nome(id), n[1], n[0]));
			} else {
				w.testo(t("crescono", nome(id), n[0], giorni(Math.max(1, n[2]))));
			}
		});
		if (dry > 0) {
			w.male(t("sete", dry));
		}
		if (insects > 0) {
			w.avviso(t("insetti", insects));
		}
		if (weeds > 0) {
			w.avviso(t("erbacce", weeds));
		}
		w.riga();
		if (free > 0) {
			w.testo(t("semina", free));
			for (Ortaggio one : Ortaggio.semine(month)) {
				if (one.id().equals(o.scelta)) {
					w.buono(t("in_mano", nome(one.id())));
				} else {
					w.tasto(t("tasto.semi", nome(one.id()), Money.format(one.seme())), "orto:semi:" + one.id());
				}
			}
		} else {
			stagione(w, month);
		}
		w.riga();
		w.dato(t("terriccio"), Component.literal(String.valueOf(o.terriccio)));
		if (o.terriccio > 0) {
			w.tasto(t("tasto.terriccio"), "orto:terriccio");
		}
		w.piccolo(o.scarti > 0 ? t("composto_si_fa", o.scarti, Orto.COMPOSTO) : t("composto"));
		w.tasto(t("tasto.dispensa"), "orto:dispensa");
		if (o.fino - day <= 7) {
			w.tasto(t("tasto.rinnova", Money.format(Orto.CANONE)), "orto:rinnova");
		}
		return w.pagina("orto");
	}

	private static void stagione(Pagina.Penna w, int month) {
		List<Ortaggio> now = Ortaggio.semine(month);
		if (now.isEmpty()) {
			w.piccolo(t("riposo"));
			return;
		}
		w.piccolo(t("questo_mese"));
		for (Ortaggio o : now) {
			w.testo(t("calendario", nome(o.id()), giorni(o.giorni()), t(o.acqua() >= 28 ? "beve.molto" : o.acqua() >= 14 ? "beve.giusto" : "beve.poco")));
		}
	}
}
