package it.trapanimafia.silvestro;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * What is sold for the last night of the year (phase 31 [CB-1]): thirty-eight things with invented names, and of each only what somebody who passes by sees and hears: a light, a noise, some smoke, how long, from how far one looks at it.
 * How they are made is nobody's business, and the file refuses a field that is not one of these. What is for the professionals is not here.
 */
public final class Catalogo {
	/** As on the real labels: from which age it is sold. F3 stands in the window and is sold to nobody. */
	public enum Categoria {
		F1(14), F2(18), F3(18), P1(18);

		public final int eta;

		Categoria(int eta) {
			this.eta = eta;
		}
	}

	/** What it does, for who looks at it. */
	public enum Famiglia {
		STELLINA, BENGALA, PIOGGIA, FONTANA, TROTTOLA, GIRANDOLA, PALLINE, GRILLI, CORIANDOLI, FUMO, SALTARELLO, RAFFICA, PETARDO, MOSCONE, CANDELA, RAZZO, BATTERIA
	}

	/**
	 * One of them.
	 *
	 * @param botto    how loud, from 0 to 5
	 * @param scoppio  whether it bangs, crackles or whistles
	 * @param mano     whether one holds it: the others stand on the ground
	 * @param miccia   how long one has to walk away, in seconds; {@code dura} how long it goes on, {@code ogni} how long between one shot and the next
	 * @param alto     how high it goes, in blocks; {@code distanza} from how far one looks at it
	 * @param animali  how much it frightens a dog, from 0 to 3
	 * @param dove     in which shops
	 */
	public record Prodotto(String id, Famiglia famiglia, Categoria categoria, int botto, boolean scoppio, boolean mano, boolean alChiuso, double miccia, double dura, int colpi, double ogni, int alto, int luce, int fumo, int distanza,
			int animali, List<Integer> colori, int pezzi, long prezzo, Set<String> dove) {
		/** Among what the ordinance forbids: what bangs, crackles or whistles, but for the little snaps of the first category and the confetti. */
		public boolean vietato() {
			return scoppio && categoria != Categoria.F1;
		}

		/** Whether anybody can buy it. */
		public boolean inVendita() {
			return categoria != Categoria.F3;
		}

		/** The name of its item. */
		public String cosa() {
			return "botto_" + id;
		}

		public String key() {
			return "item.trapani_mafia." + cosa();
		}
	}

	private static final Set<String> CAMPI = Set.of("id", "famiglia", "categoria", "botto", "scoppio", "mano", "al_chiuso", "miccia", "dura", "colpi", "ogni", "alto", "luce", "fumo", "distanza", "animali", "colori", "pezzi", "prezzo", "dove");
	private static volatile Map<String, Prodotto> tutti;

	private Catalogo() {
	}

	/** All of them, in the order of the shelves: first what only sparkles. */
	public static List<Prodotto> tutti() {
		return List.copyOf(mappa().values());
	}

	public static Prodotto di(String id) {
		return mappa().get(id);
	}

	private static Map<String, Prodotto> mappa() {
		Map<String, Prodotto> known = tutti;
		return known != null ? known : (tutti = leggi(Dati.leggi("prodotti")));
	}

	/** Reads the file; a field that is not among those above is refused. */
	static Map<String, Prodotto> leggi(JsonObject file) {
		Map<String, Prodotto> out = new LinkedHashMap<>();
		for (JsonElement e : file.getAsJsonArray("prodotti")) {
			JsonObject o = e.getAsJsonObject();
			if (!CAMPI.equals(o.keySet())) {
				Set<String> odd = new TreeSet<>(o.keySet());
				odd.removeAll(CAMPI);
				throw new IllegalArgumentException(o.get("id") + ": " + (odd.isEmpty() ? "a field is missing" : "not for this file: " + odd));
			}
			List<Integer> colours = new ArrayList<>();
			o.getAsJsonArray("colori").forEach(c -> colours.add(Integer.parseInt(c.getAsString().substring(1), 16)));
			Set<String> shops = new TreeSet<>();
			o.getAsJsonArray("dove").forEach(d -> shops.add(d.getAsString()));
			Prodotto p = new Prodotto(o.get("id").getAsString(), Famiglia.valueOf(o.get("famiglia").getAsString().toUpperCase(Locale.ROOT)), Categoria.valueOf(o.get("categoria").getAsString()), o.get("botto").getAsInt(), o.get("scoppio").getAsBoolean(),
					o.get("mano").getAsBoolean(), o.get("al_chiuso").getAsBoolean(), o.get("miccia").getAsDouble(), o.get("dura").getAsDouble(), o.get("colpi").getAsInt(), o.get("ogni").getAsDouble(), o.get("alto").getAsInt(), o.get("luce").getAsInt(),
					o.get("fumo").getAsInt(), o.get("distanza").getAsInt(), o.get("animali").getAsInt(), List.copyOf(colours), o.get("pezzi").getAsInt(), o.get("prezzo").getAsLong(), Set.copyOf(shops));
			if (out.put(p.id, p) != null) {
				throw new IllegalArgumentException("twice: " + p.id);
			}
		}
		return Collections.unmodifiableMap(out);
	}
}
