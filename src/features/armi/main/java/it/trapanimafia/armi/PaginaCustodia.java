package it.trapanimafia.armi;

import it.trapanimafia.armi.Custodia.Riposta;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What one sees at home (phase 29 [AR-18, AR-20]): inside the cabinet with its key; the photograph of the grandfather, and what was at the back of the wardrobe. Pure. */
final class PaginaCustodia {
	private static final String K = "trapani_mafia.armi.";

	private PaginaCustodia() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	static Pagina dentro(String piece, List<Riposta> in, int carried) {
		int[] room = Custodia.posti(piece);
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable("block.trapani_mafia." + piece)).testo(t("custodia.testo." + (piece.equals(Custodia.CASSAFORTE) ? "cassaforte" : "armadietto")));
		if (carried > 0) {
			w.tasto(t("custodia.riponi"), "custodia:riponi");
		}
		w.riga().avviso(t("custodia.armi", in.stream().filter(Riposta::arma).count(), room[0]));
		for (int k = 0; k < in.size(); k++) {
			Riposta r = in.get(k);
			if (r.arma()) {
				w.dato(Component.translatable("item.trapani_mafia." + r.cosa()), Component.literal(r.carica().scritta())).tasto(t("custodia.prendi"), "custodia:prendi/" + k);
			}
		}
		w.riga().avviso(t("custodia.scatole", in.stream().filter(r -> !r.arma()).count(), room[1]));
		Map<String, Integer> last = new LinkedHashMap<>(), many = new LinkedHashMap<>();
		for (int k = 0; k < in.size(); k++) {
			if (!in.get(k).arma()) {
				last.put(in.get(k).cosa(), k);
				many.merge(in.get(k).cosa(), 1, Integer::sum);
			}
		}
		last.forEach((what, k) -> w.dato(Component.translatable("item.trapani_mafia." + what), Component.literal("x" + many.get(what))).tasto(t("custodia.prendi_una"), "custodia:prendi/" + k));
		return w.piccolo(t("custodia.nota")).pagina("custodia");
	}

	/** The photograph in its frame, brown on cream: a cap, a case on the shoulder, a dog, an olive tree. */
	private static Disegno fotografia() {
		Disegno d = new Disegno(112);
		d.pieno(0, 0, 180, 112, 0x8C7B66).pieno(48, 4, 132, 108, 0x4A3222).pieno(53, 9, 127, 103, 0xEDE3CB).pieno(57, 13, 123, 99, 0xCDB78E);
		d.poligono(0xA98F66, 57, 60, 76, 48, 100, 56, 123, 44, 123, 78, 57, 78).pieno(57, 72, 123, 99, 0x8F774F);
		d.pieno(110, 46, 114, 74, 0x5C4427).poligono(0x6E5A38, 104, 30, 112, 22, 120, 30, 121, 42, 112, 50, 103, 42);
		d.poligono(0x5A4429, 80, 46, 96, 46, 99, 74, 77, 74).pieno(81, 74, 87, 93, 0x3F2E1B).pieno(90, 74, 96, 93, 0x3F2E1B).pieno(79, 92, 88, 95, 0x2A1E11).pieno(89, 92, 98, 95, 0x2A1E11);
		d.pieno(83, 32, 93, 45, 0xD9C196).pieno(82, 27, 94, 33, 0x3F2E1B).pieno(80, 32, 95, 34, 0x3F2E1B).pieno(85, 40, 91, 42, 0xF2E8D0);
		d.poligono(0x2A1E11, 74, 74, 98, 26, 101, 28, 77, 77);
		d.poligono(0xE4D6B6, 60, 90, 60, 76, 63, 72, 70, 74, 74, 84, 74, 92, 71, 92, 70, 87, 65, 87, 64, 92, 61, 92).pieno(60, 68, 63, 76, 0x3F2E1B).pieno(68, 68, 71, 75, 0x3F2E1B).pieno(62, 67, 69, 75, 0xE4D6B6).pieno(65, 72, 67, 74, 0x2A1E11);
		return d;
	}

	/** What the family has found, and what one may tell them. */
	static Pagina nonno(Nonno.Lascito l, boolean licence) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("nonno.titolo")).disegno(fotografia());
		switch (l.stato()) {
			case TROVATO -> w.testo(t(l.recente() ? "nonno.trovato.recente" : "nonno.trovato", l.nome())).riga().avviso(t("nonno.consiglio")).tasto(t("nonno.di.denuncia"), "nonno:denuncia").tasto(t("nonno.di.mio"), "nonno:mio").tasto(t("nonno.di.nascondi"), "nonno:nascondi");
			case DENUNCIATO -> {
				w.testo(t("nonno.denunciato", l.nome())).dato(t("nonno.numero"), Component.literal(Carica.scritta(l.numero()))).riga().avviso(t("nonno.scelta")).tasto(t("nonno.di.armeria"), "nonno:armeria").tasto(t("nonno.di.questura"), "nonno:questura");
				if (licence) {
					w.tasto(t("nonno.di.ceduto"), "nonno:ceduto");
				} else {
					w.piccolo(t("nonno.senza_licenza"));
				}
			}
			default -> w.testo(t("nonno.stato." + l.stato().name().toLowerCase(java.util.Locale.ROOT), l.nome()));
		}
		return w.piccolo(t("nonno.nota")).pagina("nonno");
	}
}
