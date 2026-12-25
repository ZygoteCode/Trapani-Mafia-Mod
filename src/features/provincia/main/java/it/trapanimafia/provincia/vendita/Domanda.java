package it.trapanimafia.provincia.vendita;

import it.trapanimafia.provincia.Tabella;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What people feel like buying and how much the price counts (phase 25 [IT-28]): by kind of goods, month, rain and feast. The figures are in terra/regole.json. Pure. */
public final class Domanda {
	/** The kinds of goods, as far as who buys is concerned. */
	public enum Genere {
		VERDURA, FRUTTA, DISPENSA, OLIO_VINO, FRESCO, DOLCI, ALTRO;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Genere del(String id) {
			for (Genere g : values()) {
				if (g.id().equals(id)) {
					return g;
				}
			}
			return ALTRO;
		}
	}

	private static final Map<String, Genere> COSE = read();

	private Domanda() {
	}

	private static Map<String, Genere> read() {
		Map<String, Genere> out = new HashMap<>();
		for (Genere g : Genere.values()) {
			for (String item : Tabella.testo("domanda." + g.id() + ".cose").split(" ")) {
				if (!item.isEmpty()) {
					out.put(item.contains(":") ? item : "trapani_mafia:" + item, g);
				}
			}
		}
		return Map.copyOf(out);
	}

	/** What kind of goods something is. */
	public static Genere di(String item) {
		return COSE.getOrDefault(item, Genere.ALTRO);
	}

	/** The things of a kind that have a name in the table. */
	public static List<String> cose(Genere g) {
		return COSE.entrySet().stream().filter(e -> e.getValue() == g).map(Map.Entry::getKey).sorted().toList();
	}

	/** Whether it does not keep. */
	public static boolean fresca(String item) {
		return Tabella.intero("domanda." + di(item).id() + ".fresca") == 1;
	}

	/** How much people feel like a kind of goods, one being the usual. */
	public static double voglia(Genere g, int month, double rain, boolean feast) {
		return Tabella.interi("domanda." + g.id() + ".mesi")[month - 1] / 100.0 * (rain >= 8 ? 0.45 : rain > 0 ? 0.75 : 1) * (feast ? 1.25 : 1);
	}

	/** How many of those who would buy at the usual price still do at one so many hundredths of it: more than one when it is low. */
	public static double prezzo(Genere g, int pct) {
		return Math.pow(100.0 / Math.clamp(pct, 20, 300), Tabella.numero("domanda." + g.id() + ".elastica"));
	}

	/** The price one may ask: a step at a time, inside the band. */
	public static int passo(int pct, boolean up) {
		int band = Tabella.intero("vendita.banda"), step = Tabella.intero("vendita.passo");
		return Math.clamp(pct + (up ? step : -step), 100 - band, 100 + band);
	}
}
