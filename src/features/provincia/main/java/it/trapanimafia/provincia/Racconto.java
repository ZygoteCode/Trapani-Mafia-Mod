package it.trapanimafia.provincia;

import it.trapanimafia.core.provincia.Comuni;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;
import java.util.Locale;

/** What happens in the province, in words (phase 20): the same facts for the app, the papers and the radio. */
public final class Racconto {
	private static final String KEY = "trapani_mafia.provincia.";

	private Racconto() {
	}

	/** «42,3%» from thousandths. */
	public static String quota(int thousandths) {
		return String.format(Locale.ITALY, "%.1f%%", thousandths / 10.0);
	}

	/** «un giorno», «12 giorni». */
	public static MutableComponent giorni(long n) {
		return n == 1 ? Component.translatable(KEY + "giorno_uno") : Component.translatable(KEY + "giorni", n);
	}

	/** «una volta», «3 volte». */
	public static MutableComponent volte(int n) {
		return n == 1 ? Component.translatable(KEY + "volta_una") : Component.translatable(KEY + "volte", n);
	}

	/** «SP21, tra Marausa e Birgi». */
	public static MutableComponent tratta(String strada, String da, String a) {
		return a.isEmpty() ? Component.translatable(KEY + "tratta_una", strada, da) : Component.translatable(KEY + "tratta", strada, da, a);
	}

	/** What the Consorzio does with a decision: a road done again, or one of the works for schools and environment. */
	public static MutableComponent opera(String voce, String oggetto, String comune) {
		if (voce.equals("strade")) {
			Tratte.Tratta t = Tratte.of(oggetto);
			return t == null ? Component.translatable(KEY + "opera.strade.nessuna") : Component.translatable(KEY + "opera.strade", tratta(t.strada(), t.da(), t.a()));
		}
		return Component.translatable(KEY + "opera." + voce + "." + oggetto, Comuni.of(comune).nome());
	}

	private static String soldi(String thousands) {
		return String.format(Locale.ITALY, "%,d.000 €", Integer.parseInt(thousands));
	}

	/** A fact in a sentence. */
	public static MutableComponent di(StatoProvincia.Fatto f) {
		String town = Comuni.of(f.comune()).nome(), key = KEY + "fatto." + f.tipo();
		List<String> d = f.dati();
		return switch (f.tipo()) {
			case "strada_riaperta" -> Component.translatable(key, tratta(d.get(0), d.get(1), d.get(2)), town);
			case "strada_rinvio" -> Component.translatable(key, tratta(d.get(0), d.get(1), d.get(2)), town, giorni(Long.parseLong(d.get(3))));
			case "strada_chiusa", "strada_alternata" -> Component.translatable(key, tratta(d.get(0), d.get(1), d.get(2)), town, Component.translatable(KEY + "causa." + d.get(3)), giorni(Long.parseLong(d.get(4))));
			case "delibera_si", "delibera_no" -> Component.translatable(key, opera(d.get(0), d.get(1), f.comune()), soldi(d.get(2)), d.get(3), d.get(4));
			case "delibera_senza_soldi" -> Component.translatable(key, opera(d.get(0), d.get(1), f.comune()), soldi(d.get(2)));
			case "consorzio_eletto" -> Component.translatable(key, town, quota(Integer.parseInt(d.get(0))));
			case "campagna" -> Component.translatable(key, town, d.get(0));
			case "ballottaggio" -> Component.translatable(key, town, d.get(0), quota(Integer.parseInt(d.get(1))), d.get(2), quota(Integer.parseInt(d.get(3))));
			case "eletto", "rieletto" -> Component.translatable(d.get(2).equals("1") ? key + "_ballottaggio" : key, town, d.get(0), quota(Integer.parseInt(d.get(1))), d.get(3));
			default -> Component.translatable(key, town);
		};
	}
}
