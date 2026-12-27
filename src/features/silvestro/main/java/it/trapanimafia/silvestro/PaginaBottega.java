package it.trapanimafia.silvestro;

import it.trapanimafia.economy.Money;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.silvestro.Catalogo.Categoria;
import it.trapanimafia.silvestro.Catalogo.Prodotto;
import it.trapanimafia.silvestro.Vendita.Esito;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.ToIntFunction;

/** The counter of a party shop as one reads it (phase 31 [CB-2, CB-3, CB-6]). Pure. */
final class PaginaBottega {
	private static final String T = "trapani_mafia.silvestro.bottega.", BANCO = "bottega_festa";

	private PaginaBottega() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** Three shelves, and the case with its lock. */
	private static Disegno banco(List<Prodotto> goods, boolean lock) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0xE9DCC0).pieno(6, 4, w - 6, 60, lock ? 0x2E3440 : 0xB98C5C).pieno(9, 7, w - 9, 57, lock ? 0x3E4656 : 0xF2E6CC);
		for (int k = 0; k < Math.min(10, goods.size()); k++) {
			int x = 14 + 31 * (k % 5), y = 10 + 24 * (k / 5);
			Prodotto p = goods.get(k * goods.size() / Math.min(10, goods.size()));
			d.pieno(x, y, x + 26, y + 20, Etichetta.incarto(p, 0)).pieno(x, y + 16, x + 26, y + 20, Etichetta.incarto(p, 2));
			Etichetta.stemma(d, p, x + 6, y + 1, 2);
		}
		d.pieno(9, 32, w - 9, 34, lock ? 0x8E969B : 0x9A744A);
		if (lock) {
			d.pieno(86, 28, 94, 36, 0xF0C93A).linea(0xC5CACD, 87, 28, 87, 24, 93, 24, 93, 28);
		}
		return d;
	}

	/** What one sees on coming in. {@code notice} whether a town ordinance holds; {@code shown} whether the paper has been shown today; {@code no} whether they have nothing more to sell to this one. */
	static Pagina ingresso(String shop, String name, Esito open, boolean notice, boolean shown, boolean no) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(name)).disegno(banco(Vendita.scaffale(Vendita.FESTA).stream().filter(p -> !p.vietato()).toList(), false));
		if (no) {
			return w.testo(t("negato")).piccolo(t("negato.perche")).pagina("botti/bottega");
		}
		if (open != Esito.SI) {
			return w.testo(t("fuori_stagione")).piccolo(t("fuori_stagione.nota")).pagina("botti/bottega");
		}
		w.testo(t("ciao")).tasto(t("luci"), BANCO + ":luci");
		if (Vendita.scaffale(Vendita.FESTA).stream().anyMatch(Prodotto::vietato)) {
			w.testo(t(shown ? "vetro.visto" : "vetro.documento")).tasto(t(shown ? "vetro" : "mostra"), BANCO + (shown ? ":vetro" : ":documento"));
		} else {
			w.buono(t("solo_luci"));
		}
		if (notice) {
			w.riga().avviso(t("ordinanza")).tasto(Component.translatable("trapani_mafia.silvestro.ordinanza.leggi"), "bottega_festa:ordinanza");
		}
		return w.piccolo(t("consiglio")).pagina("botti/bottega");
	}

	/** One of the two shelves: name, price, how many are left. */
	static Pagina scaffale(String name, boolean glass, ToIntFunction<Prodotto> left) {
		List<Prodotto> goods = Vendita.scaffale(Vendita.FESTA).stream().filter(p -> glass == (p.categoria() != Categoria.F1)).toList();
		Pagina.Penna w = new Pagina.Penna().titolo(t(glass ? "vetro.titolo" : "luci.titolo")).piccolo(Component.literal(name)).disegno(banco(goods, glass));
		for (Prodotto p : goods) {
			int n = left.applyAsInt(p);
			w.dato(Component.translatable(p.key()), !p.inVendita() ? t("vetrina") : n > 0 ? Component.literal(Money.format(p.prezzo())) : t("finito"), Etichetta.incarto(p, 0)).tasto(t("guarda"), BANCO + ":una/" + p.id());
		}
		return w.tasto(t("indietro"), BANCO + ":indietro").pagina("botti/scaffale");
	}

	/** One of them out of its shelf: the label first, and then whether one takes it. */
	static Pagina una(Prodotto p, int left, boolean forbidden, boolean paid) {
		Pagina.Penna w = Etichetta.pagina(p, forbidden).riga();
		if (!p.inVendita()) {
			w.avviso(t("titolo"));
		} else if (left <= 0) {
			w.male(t("finito.oggi"));
		} else {
			if (paid) {
				w.buono(t("preso", p.pezzi()));
			}
			w.dato(t("restano"), Component.literal(Integer.toString(left))).tasto(t("compra", p.pezzi(), Money.format(p.prezzo())), BANCO + ":compra/" + p.id());
		}
		return w.tasto(t("indietro"), BANCO + (p.categoria() == Categoria.F1 ? ":luci" : ":vetro")).pagina("botti/una");
	}
}
