package it.trapanimafia.provincia.gozzo;

import it.trapanimafia.arredi.Gozzo;
import it.trapanimafia.economy.Money;
import it.trapanimafia.personaggi.vita.Scalo;
import it.trapanimafia.provincia.Tabella;
import it.trapanimafia.provincia.podere.PaginaTerre;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The order for a boat, the boat as it grows, the boats one has (phase 25 [IT-46]). Pure. */
final class PaginaGozzo {
	static final String K = "trapani_mafia.gozzo_mio.";
	/** The sides, the stripe, the bottom of each paint (tools/gen_arredi_textures.GOZZI). */
	private static final int[][] TINTE = {{0xF2F0E8, 0x2F77B5, 0xA63A2C}, {0xB23A2E, 0xF2F0E8, 0x2C3F55}, {0xF2F0E8, 0x2F7A55, 0x7A3426}, {0xE3B83A, 0x25598A, 0xA63A2C}};
	private static final int[] INCHIOSTRO = {0x2F77B5, 0xF2F0E8, 0x2F7A55, 0x25598A};

	private PaginaGozzo() {
	}

	static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** The boat from the side, its bow to the right. */
	static Disegno disegno(int paint, int sign, String name, boolean sea) {
		int[] c = TINTE[Math.floorMod(paint, TINTE.length)];
		Disegno d = new Disegno(66);
		if (sea) {
			d.pieno(0, 50, 180, 66, 0x2E6E96);
		} else {
			d.pieno(0, 60, 180, 66, 0xB9A98C);
			for (int x : new int[] {44, 90, 136}) {
				d.pieno(x - 9, 52, x + 9, 55, 0x6E4A28).pieno(x - 8, 55, x - 5, 60, 0x6E4A28).pieno(x + 5, 55, x + 8, 60, 0x6E4A28);
			}
		}
		int[] rail = {14, 15, 34, 21, 62, 25, 96, 26, 126, 23, 150, 17, 168, 8};
		d.poligono(c[0], 14, 15, 34, 21, 62, 25, 96, 26, 126, 23, 150, 17, 168, 8, 164, 26, 158, 40, 146, 50, 34, 50, 22, 40, 16, 27);
		d.poligono(c[2], 21, 39, 60, 42, 110, 42, 159, 38, 152, 46, 144, 52, 36, 52, 26, 46);
		for (int k = 0; k + 3 < rail.length; k += 2) { // the stripe under the rail
			d.poligono(c[1], rail[k], rail[k + 1], rail[k + 2], rail[k + 3], rail[k + 2], rail[k + 3] + 4, rail[k], rail[k + 1] + 4);
			d.linea(0x7E5432, rail[k], rail[k + 1], rail[k + 2], rail[k + 3]);
		}
		d.linea(0x5E3E20, 14, 10, 14, 30).linea(0x5E3E20, 168, 3, 165, 26);
		if (sea) {
			d.pieno(0, 50, 180, 66, 0x2E6E96);
			for (int k = 0; k < 6; k++) {
				d.linea(0x7FB4D8, 8 + 30 * k, 55 + k % 2 * 4, 22 + 30 * k, 55 + k % 2 * 4);
			}
		}
		switch (Math.floorMod(sign, Gozzo.SEGNI)) {
			case 1 -> d.poligono(0xFFFFFF, 144, 30, 149, 26, 155, 26, 158, 30, 153, 34, 148, 34).pieno(150, 28, 154, 33, 0x2F77B5).pieno(151, 29, 153, 32, 0x1B1D20).linea(0x1B1D20, 145, 25, 151, 23, 158, 25);
			case 2 -> d.poligono(0x1D4E80, 151, 22, 154, 27, 160, 30, 154, 33, 151, 39, 148, 33, 142, 30, 148, 27).poligono(0xF4D35E, 151, 25, 153, 28, 157, 30, 153, 32, 151, 36, 149, 32, 145, 30, 149, 28).pieno(150, 29, 152, 31, 0xB3402A);
			case 3 -> d.poligono(0x4C93C4, 144, 30, 148, 27, 153, 27, 158, 30, 153, 33, 148, 33).poligono(0x2F77B5, 145, 30, 141, 26, 141, 34).pieno(154, 29, 155, 30, 0x1B1D20);
			default -> {
			}
		}
		return name.isEmpty() ? d : d.scritta(106, 36, name, INCHIOSTRO[Math.floorMod(paint, INCHIOSTRO.length)]);
	}

	/** How far the one ordered is: four places, those done full. */
	private static Disegno passi(Commissione c, long day) {
		Disegno d = new Disegno(18);
		int now = (int) Math.clamp(day - Scalo.inizio(c.turno), -1, 15);
		int[] from = {0, 6, 12, 15}, to = {6, 12, 15, 16};
		for (int k = 0; k < 4; k++) {
			int x = 46 * k, wide = 41;
			double full = now < from[k] ? 0 : Math.min(1, (now + 1.0 - from[k]) / (to[k] - from[k]));
			d.pieno(x, 4, x + wide, 14, 0xD8CDB4).pieno(x, 4, x + (int) Math.round(wide * full), 14, k == 3 ? 0x2E6E96 : 0x8E6230).cornice(x, 4, x + wide, 14, 0x5E3E20);
		}
		return d;
	}

	/** One has none on order: the paint, the sign and the name to choose, the first one free. */
	static Pagina ordina(int paint, int sign, String name, long turn, long day, List<Commissione> mine) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).testo(t("come"));
		w.disegno(disegno(paint, sign, name, false));
		w.tasto(t("tasto.colore", t("colore." + Gozzo.COLORI[paint])), "gozzo:colore").tasto(t("tasto.segno", t("segno." + sign)), "gozzo:segno").tasto(t("tasto.nome", name), "gozzo:nome");
		w.riga().dato(t("prezzo"), Component.literal(Money.format(Tabella.cents("gozzo.prezzo")))).piccolo(t("sconto", Money.format(Tabella.cents("gozzo.mano"))));
		long wait = Scalo.inizio(turn) - day;
		w.piccolo(wait <= 0 ? t("chiglia_ora") : t("chiglia_tra", PaginaTerre.giorni(wait)));
		w.tasto(t("tasto.ordina", Money.format(Tabella.cents("gozzo.acconto"))), "gozzo:ordina");
		mie(w, mine, day);
		return w.pagina("gozzo");
	}

	/** The one that is being made. */
	static Pagina cresce(Commissione c, long day, List<Commissione> mine) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.literal(c.nome)).disegno(disegno(c.colore, c.segno, c.nome, false)).disegno(passi(c, day));
		long wait = Scalo.inizio(c.turno) - day;
		if (wait > 0) {
			w.testo(t("in_attesa", PaginaTerre.giorni(wait)));
		} else if (c.pronta(day)) {
			w.buono(t("pronta"));
		} else {
			w.testo(t("fase." + Scalo.fase(day).name().toLowerCase(java.util.Locale.ROOT)));
		}
		w.dato(t("mani"), t("mani_su", c.mani, Tabella.intero("gozzo.mani"))).dato(t("prezzo_oggi"), Component.literal(Money.format(c.prezzo()))).dato(t("pagato"), Component.literal(Money.format(c.pagato))).dato(t("saldo"), Component.literal(Money.format(c.saldo())));
		if (c.pronta(day)) {
			w.tasto(t("tasto.vara", Money.format(c.saldo())), "gozzo:vara");
		} else if (c.aiuta(day)) {
			w.testo(t("aiuta." + Scalo.fase(day).name().toLowerCase(java.util.Locale.ROOT))).tasto(t("tasto.lavora"), "gozzo:lavora");
		} else if (c.mano == day) {
			w.piccolo(t("domani"));
		}
		mie(w, mine, day);
		return w.pagina("gozzo");
	}

	/** Those one already has: when they want their pitch, and what to do when one cannot find them. */
	private static void mie(Pagina.Penna w, List<Commissione> mine, long day) {
		for (Commissione c : mine) {
			if (c.varata < 0) {
				continue;
			}
			long left = c.tiene(day);
			w.riga().titolo(t("mio", c.nome, c.anno()));
			if (left > 5) {
				w.piccolo(t("pece_tiene", PaginaTerre.giorni(left)));
			} else {
				w.avviso(left > 0 ? t("pece_poco", PaginaTerre.giorni(left)) : t("fa_acqua"));
				w.tasto(t("tasto.pece", Money.format(Tabella.cents("gozzo.pece"))), "gozzo:pece:" + c.numero);
			}
			w.tasto(t("tasto.perso", Money.format(Tabella.cents("gozzo.copia"))), "gozzo:perso:" + c.numero);
		}
	}
}
