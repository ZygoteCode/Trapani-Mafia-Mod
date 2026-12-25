package it.trapanimafia.provincia.podere;

import it.trapanimafia.core.provincia.Tempo;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** The sheet of a pantry (phase 25 [IT-24, IT-25]): what is on its shelves, what is still waiting, what one can make with what one has. Pure. */
final class PaginaDispensa {
	static final String K = "trapani_mafia.dispensa_casa.";

	private PaginaDispensa() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Component cosa(String item) {
		int k = item.indexOf(':');
		return Component.translatable("item." + item.substring(0, k) + "." + item.substring(k + 1));
	}

	/** What goes into a chain, and what comes out, in words: 6 of this, 1 of that. */
	private static Component elenco(Map<String, Integer> things) {
		var out = Component.empty();
		int n = 0;
		for (var e : things.entrySet()) {
			out.append(n++ > 0 ? ", " : "").append(e.getValue() + " ").append(cosa(e.getKey()));
		}
		return out;
	}

	/** @param has how many one has of a thing; {@code tool} whether one has what a chain needs; {@code carried} how many jars one has with them that could go on the shelves */
	static Pagina di(Scaffale s, ToIntFunction<String> has, Predicate<String> tool, int carried, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo"));
		w.dato(t("posti"), Component.literal(s.vasi.size() + " / " + Scaffale.posti()));
		Map<String, long[]> kinds = new LinkedHashMap<>(); // how many, how many days the oldest still keeps
		for (int k = 0; k < s.vasi.size(); k++) {
			Scaffale.Vaso v = s.vaso(k);
			long[] n = kinds.computeIfAbsent(v.oggetto(), x -> new long[] {0, Long.MAX_VALUE});
			n[0]++;
			n[1] = Math.min(n[1], v.restano(day));
		}
		if (kinds.isEmpty()) {
			w.testo(t("vuota"));
		}
		kinds.forEach((item, n) -> {
			w.dato(cosa(item), Component.literal("× " + n[0]));
			w.piccolo(n[1] <= 0 ? t("andato") : t("dura", PaginaTerre.giorni(n[1])));
			if (n[1] > 0) {
				w.tasto(t("tasto.prende"), "dispensa_casa:prende:" + item);
			}
		});
		if (carried > 0 && s.vasi.size() < Scaffale.posti()) {
			w.tasto(t("tasto.mette", Math.min(carried, Scaffale.posti() - s.vasi.size())), "dispensa_casa:mette");
		}
		if (!s.attesa.isEmpty()) {
			w.riga().titolo(t("attesa"));
			for (String one : s.attesa) {
				String[] q = one.split("\\|");
				w.testo(t("aspetta", t("catena." + q[0]), PaginaTerre.giorni(Math.max(1, Long.parseLong(q[2]) - day))));
			}
		}
		w.riga().titolo(t("si_fa"));
		List<Catena> now = Catena.tutte().stream().filter(c -> c.volte(has) > 0).toList();
		if (now.isEmpty()) {
			w.piccolo(t("niente"));
		}
		for (Catena c : now) {
			w.piccolo(t("ricetta", elenco(c.da()), elenco(c.a())));
			if (!c.tempo(Tempo.mese(day))) {
				w.piccolo(t("fuori", Component.translatable("trapani_mafia.mese." + c.mesi()[0]), Component.translatable("trapani_mafia.mese." + c.mesi()[1])));
			} else if (!c.serve().isEmpty() && !tool.test(c.serve())) {
				w.avviso(t("serve", cosa("trapani_mafia:" + c.serve())));
			} else {
				w.tasto(t("tasto.fa", t("catena." + c.id())), "dispensa_casa:fa:" + c.id());
			}
		}
		return w.pagina("dispensa_casa");
	}
}
