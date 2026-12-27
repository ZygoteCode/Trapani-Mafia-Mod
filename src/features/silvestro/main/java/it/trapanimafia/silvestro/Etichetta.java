package it.trapanimafia.silvestro;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.silvestro.Catalogo.Categoria;
import it.trapanimafia.silvestro.Catalogo.Famiglia;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What is written on the wrapping (phase 31 [CB-2]): the name, the category, from which age, from how far, how one lights it, what one does not do, who has made it. A thing that has no label is never one of these. The drawing speaks to who
 * does not read: how far, how old, not in the hand, not indoors, mind the dog, and how loud. Pure.
 */
public final class Etichetta {
	static final String T = "trapani_mafia.silvestro.etichetta.";
	/** Made up, as everything here. */
	static final String DITTA = "Tre Mulini";
	private static final int CARTA = 0xF7F0DF, NERO = 0x2A2622, ROSSO = 0xC8362E, VERDE = 0x3F8F4F;

	private Etichetta() {
	}

	/** The family of a thing, by its name in the texts. */
	public static String famiglia(Prodotto p) {
		return p.famiglia().name().toLowerCase(Locale.ROOT);
	}

	/** The number of the lot: always the same for the same thing. */
	static String lotto(Prodotto p) {
		return "TM-31/" + String.format(Locale.ROOT, "%04d", Math.floorMod(p.id().hashCode() * 31, 10_000));
	}

	/** How one lights it. */
	static String accende(Prodotto p) {
		return p.famiglia() == Famiglia.CORIANDOLI ? "tira" : p.famiglia() == Famiglia.GRILLI ? "getta" : p.mano() ? "mano" : "terra";
	}

	/** What is written small, in its order. */
	static List<String> avvertenze(Prodotto p) {
		List<String> out = new ArrayList<>();
		if (!p.alChiuso()) {
			out.add("aperto");
		}
		if (p.mano()) {
			out.addAll(List.of("braccio", "caldo"));
		} else if (p.famiglia() == Famiglia.CORIANDOLI) {
			out.add("viso");
		} else if (p.famiglia() != Famiglia.GRILLI) {
			out.addAll(List.of("mai_in_mano", "piano"));
		}
		if (p.categoria() != Categoria.F1) {
			out.add("mancato");
		}
		if (p.animali() > 0) {
			out.add("animali");
		}
		out.add(p.categoria().eta < 18 ? "adulto" : "maggiorenni");
		return List.copyOf(out);
	}

	// ------------------------------------------------------------------ the drawing

	private static Disegno tondo(Disegno d, int x, int y, double r, int rgb) {
		int[] at = new int[24];
		for (int k = 0; k < 12; k++) {
			at[2 * k] = (int) Math.round(x + r * Math.cos(k * Math.PI / 6));
			at[2 * k + 1] = (int) Math.round(y + r * Math.sin(k * Math.PI / 6));
		}
		return d.poligono(rgb, at);
	}

	private static void omino(Disegno d, int x, int y, int rgb) {
		tondo(d, x, y, 3, rgb);
		d.pieno(x - 3, y + 4, x + 3, y + 12, rgb).pieno(x - 3, y + 12, x - 1, y + 20, rgb).pieno(x + 1, y + 12, x + 3, y + 20, rgb);
	}

	/** A round sign: red when it says no. */
	private static void segnale(Disegno d, int x, int y, boolean no) {
		tondo(d, x, y, 13, no ? ROSSO : VERDE);
		tondo(d, x, y, 10.5, CARTA);
	}

	private static void sbarra(Disegno d, int x, int y) {
		d.poligono(ROSSO, x - 9, y - 7, x - 7, y - 9, x + 9, y + 7, x + 7, y + 9);
	}

	/** The emblem of its wrapping, so many pixels a dot. */
	static Disegno stemma(Disegno d, Prodotto p, int x, int y, int dot) {
		JsonObject own = Dati.leggi("stemmi").getAsJsonObject("stemmi").getAsJsonObject(p.id());
		int ink = colore(own, 1);
		JsonArray rows = own.getAsJsonArray("segno");
		for (int j = 0; j < rows.size(); j++) {
			String row = rows.get(j).getAsString();
			for (int i = 0; i < row.length(); i++) {
				int to = i;
				while (to < row.length() && row.charAt(to) == '#') {
					to++;
				}
				if (to > i) {
					d.pieno(x + i * dot, y + j * dot, x + to * dot, y + (j + 1) * dot, ink);
					i = to;
				}
			}
		}
		return d;
	}

	private static int colore(JsonObject own, int which) {
		return Integer.parseInt(own.getAsJsonArray("incarto").get(which).getAsString().substring(1), 16);
	}

	static int incarto(Prodotto p, int which) {
		return colore(Dati.leggi("stemmi").getAsJsonObject("stemmi").getAsJsonObject(p.id()), which);
	}

	static Disegno disegno(Prodotto p) {
		int wide = Disegno.LARGO, high = 92, own = incarto(p, 0), third = incarto(p, 2);
		Disegno d = new Disegno(high).pieno(0, 0, wide, high, own).pieno(0, 0, wide, 4, third).pieno(0, high - 4, wide, high, third);
		stemma(d, p, 8, 20, 7);
		d.pieno(66, 8, wide - 5, high - 8, CARTA).cornice(66, 8, wide - 6, high - 9, NERO);
		// the category and the age
		d.pieno(71, 13, 95, 29, NERO).scritta(83, 17, p.categoria().name(), 0xFFFFFF);
		tondo(d, 110, 21, 10, ROSSO);
		tondo(d, 110, 21, 8, 0xFFFFFF);
		d.scritta(110, 17, Integer.toString(p.categoria().eta), NERO);
		// how far: somebody, and the thing
		omino(d, 130, 14, NERO);
		d.linea(NERO, 136, 30, 158, 30).linea(NERO, 136, 30, 139, 28).linea(NERO, 136, 30, 139, 32).linea(NERO, 158, 30, 155, 28).linea(NERO, 158, 30, 155, 32);
		d.scritta(147, 18, Integer.toString(p.distanza()), ROSSO).pieno(162, 22, 168, 34, own).pieno(162, 22, 168, 24, third).linea(NERO, 165, 21, 167, 17);
		// in the hand or not
		segnale(d, 85, 52, !p.mano() && p.famiglia() != Famiglia.CORIANDOLI);
		d.pieno(78, 54, 86, 58, 0xD6A07A).pieno(84, 50, 90, 58, 0xD6A07A).pieno(86, 43, 88, 54, own).pieno(86, 42, 88, 43, 0xFFD257);
		if (!p.mano() && p.famiglia() != Famiglia.CORIANDOLI) {
			sbarra(d, 85, 52);
		}
		// under a roof or not
		segnale(d, 117, 52, !p.alChiuso());
		d.poligono(NERO, 109, 52, 117, 44, 125, 52).pieno(111, 52, 123, 59, NERO).pieno(115, 54, 119, 59, CARTA);
		if (!p.alChiuso()) {
			sbarra(d, 117, 52);
		}
		// what a dog thinks of it
		segnale(d, 149, 52, p.animali() > 1);
		d.pieno(142, 50, 152, 54, 0x7A5A3A).pieno(142, 54, 144, 59, 0x7A5A3A).pieno(150, 54, 152, 59, 0x7A5A3A).pieno(151, 46, 157, 51, 0x7A5A3A).poligono(0x5A3F26, 151, 47, 149, 52, 152, 52).linea(0x7A5A3A, 142, 51, 139, p.animali() > 1 ? 55 : 47);
		// how loud
		for (int k = 0; k < 5; k++) {
			d.pieno(100 + 9 * k, 80 - 2 * k - 2, 106 + 9 * k, 80, k < p.botto() ? k > 2 ? ROSSO : 0xE8A23A : 0xDCD2BC);
		}
		d.poligono(NERO, 78, 73, 83, 73, 88, 69, 88, 81, 83, 77, 78, 77);
		return d;
	}

	/** The whole label. {@code vietato} whether the ordinance of the town one is in forbids it today. */
	static Pagina.Penna pagina(Prodotto p, boolean vietato) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(p.key())).disegno(disegno(p)).testo(Component.translatable("trapani_mafia.silvestro.motto." + famiglia(p)));
		w.dato(Component.translatable(T + "tipo"), Component.translatable("trapani_mafia.silvestro.famiglia." + famiglia(p)));
		w.dato(Component.translatable(T + "categoria"), Component.literal(p.categoria().name())).dato(Component.translatable(T + "eta"), Component.translatable(T + "anni", p.categoria().eta));
		w.dato(Component.translatable(T + "distanza"), Component.translatable(T + "blocchi", p.distanza())).dato(Component.translatable(T + "accende"), Component.translatable(T + "accende." + accende(p)));
		if (p.dura() >= 1) {
			w.dato(Component.translatable(T + "dura"), Component.translatable(T + "secondi", (int) Math.round(Regia.dura(p) / 20.0)));
		}
		w.dato(Component.translatable(T + "pezzi"), Component.literal(Integer.toString(p.pezzi()))).riga();
		avvertenze(p).forEach(a -> w.piccolo(Component.translatable(T + "avverte." + a)));
		if (vietato) {
			w.avviso(Component.translatable(T + "vietato"));
		} else if (p.vietato()) {
			w.avviso(Component.translatable(T + "scoppia"));
		}
		return w.riga().dato(Component.translatable(T + "ditta"), Component.literal(DITTA)).dato(Component.translatable(T + "lotto"), Component.literal(lotto(p))).piccolo(Component.translatable(T + "inventata"));
	}
}
