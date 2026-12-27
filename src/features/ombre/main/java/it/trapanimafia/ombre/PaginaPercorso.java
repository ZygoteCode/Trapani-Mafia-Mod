package it.trapanimafia.ombre;

import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads at the public service and in the ring of chairs (phase 30 [DD-18, DD-22, DD-23]). Pure. */
final class PaginaPercorso {
	static final String T = "trapani_mafia.ombre.percorso.", C = "trapani_mafia.ombre.cerchio.";
	/** Who is in the other armchair at each of the meetings: 0 the educator, 1 the psychologist, 2 the social worker. */
	private static final int[] CHI = {0, 1, 2, 0, 0, 1, 2, 0};

	private PaginaPercorso() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** The desk: who is it for? */
	static Pagina chi() {
		return new Pagina.Penna().titolo(t("chi.titolo")).disegno(sportello()).testo(t("chi.testo")).tasto(t("chi.io"), "percorso:io").tasto(t("chi.altro"), "percorso:altro").tasto(t("chi.sapere"), "percorso:sapere").riga().piccolo(t("chi.nota")).pagina("percorso");
	}

	/** One has nothing to be helped with: there is something one could do. */
	static Pagina bene() {
		return new Pagina.Penna().titolo(t("chi.titolo")).disegno(sportello()).testo(t("bene")).pagina("percorso/altro");
	}

	static Pagina sapere() {
		return new Pagina.Penna().titolo(t("sapere.titolo")).disegno(sportello()).testo(t("sapere.testo")).testo(t("sapere.anche")).riga().piccolo(t("sapere.nota")).pagina("percorso/altro");
	}

	/** Between two chairs of a parish: somebody who knows that this is not a bill. */
	static Pagina caritas(boolean open) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("caritas.titolo")).testo(t("caritas.testo")).tasto(t("stato.portami"), "percorso:portami");
		if (!open) {
			w.tasto(t("stato.chiedi"), "percorso:appuntamento");
		}
		return w.riga().piccolo(t("caritas.nota")).pagina("percorso/altro");
	}

	/** For somebody one is fond of. {@code now} whether it is the afternoon on which they are received. */
	static Pagina altro(boolean now) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("altro.titolo")).disegno(sportello()).testo(t("altro.testo"));
		if (now) {
			w.tasto(t("altro.entra"), "percorso:entra");
		} else {
			w.riga().buono(t("altro.quando"));
		}
		return w.pagina("percorso/altro");
	}

	/** One of the eight meetings; {@code answer} -1 while it is one's turn to speak. {@code after} how it is once it has been. */
	static Pagina incontro(int n, int answer, Programma after) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("incontro.titolo", n + 1, Programma.INCONTRI)).disegno(poltrone(CHI[n], answer < 0 ? n : n + 1));
		if (answer < 0) {
			w.testo(t("incontro." + n));
			for (int k = 0; k < 3; k++) {
				w.tasto(t("incontro." + n + ".r" + k), "percorso:dice/" + k);
			}
			return w.pagina("percorso/incontro");
		}
		w.testo(t("incontro." + n + ".e" + answer)).riga();
		if (after.concluso()) {
			w.buono(t("concluso"));
		} else {
			w.dato(t("prossimo"), Agenda.data(after.prossimo()));
		}
		return w.pagina("percorso/dopo");
	}

	/** The page of the phone: where one is, what comes next. */
	static Pagina stato(Programma q, Gruppo g, Component more, long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("stato.titolo"));
		if (!q.mai()) {
			w.disegno(passi(q.incontri())).dato(t("stato.dove"), t("fase." + (q.concluso() ? "concluso" : q.aperto() ? q.fase().id() : "chiuso"))).dato(t("stato.incontri"), Component.literal(q.incontri() + "/" + Programma.INCONTRI));
			if (q.aperto()) {
				w.dato(t("prossimo"), Agenda.data(q.prossimo()));
			}
			if (q.patto() >= 0) {
				w.piccolo(t("patto." + q.patto()));
			}
		}
		if (g.volte() > 0) {
			w.dato(t("stato.sere"), Component.literal(Integer.toString(g.volte())));
		}
		if (more != null) {
			w.riga().testo(more);
		}
		if (!q.mai() || g.volte() > 0 || more != null) {
			w.riga();
		}
		if (!q.aperto()) {
			w.testo(t(q.mai() ? "stato.niente" : q.concluso() ? "stato.finito" : "stato.riapre")).tasto(t(q.mai() ? "stato.chiedi" : "stato.torna"), "percorso:appuntamento");
		}
		return w.tasto(t("stato.portami"), "percorso:portami").tasto(t("stato.cerchio"), "percorso:cerchio").pagina("percorso/stato");
	}

	/** The morning after somebody who was on the way out has fallen: what is lost, what is not, three small steps. */
	static Pagina ricaduta(int learnt) {
		return new Pagina.Penna().titolo(t("ricaduta.titolo")).disegno(passi(-1)).testo(t("ricaduta.testo")).dato(t("ricaduta.giorni"), Component.literal("0")).dato(t("ricaduta.strada"), Component.literal(learnt + "%")).riga().testo(t("ricaduta.passo"))
				.tasto(t("ricaduta.telefono"), "percorso:linea").tasto(t("ricaduta.appuntamento"), "percorso:appuntamento").tasto(t("ricaduta.sedie"), "percorso:cerchio").pagina("percorso/ricaduta");
	}

	/** An evening in the ring: who speaks, or what the others make of what one has said. */
	static Pagina cerchio(int story, int said, int evenings) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(C + "titolo")).disegno(anello(story));
		if (said < 0) {
			w.testo(Component.translatable(C + "storia." + story)).riga();
			for (int k = 0; k <= Gruppo.TACE; k++) {
				w.tasto(Component.translatable(C + "dice." + k), "cerchio:" + k);
			}
			return w.pagina("cerchio");
		}
		return w.testo(Component.translatable(C + "eco." + said)).riga().dato(Component.translatable(C + "sere"), Component.literal(Integer.toString(evenings))).piccolo(Component.translatable(C + "nota")).pagina("cerchio/dopo");
	}

	// ------------------------------------------------------------------ the drawings

	/** Somebody small from the shoulders up: the colour of what they wear, of their skin, of their hair, whether it is long. */
	static void busto(Disegno d, int x, int y, int cloth, int skin, int hair, boolean long_) {
		d.poligono(cloth, x - 13, y + 24, x - 11, y + 10, x - 5, y + 6, x + 5, y + 6, x + 11, y + 10, x + 13, y + 24).pieno(x - 2, y + 3, x + 3, y + 8, skin).pieno(x - 6, y - 9, x + 7, y + 5, skin);
		if (long_) {
			d.poligono(hair, x - 8, y + 7, x - 8, y - 9, x - 4, y - 13, x + 5, y - 13, x + 9, y - 9, x + 9, y + 7, x + 6, y + 7, x + 6, y - 5, x - 5, y - 5, x - 5, y + 7);
		} else {
			d.poligono(hair, x - 7, y - 2, x - 7, y - 10, x - 3, y - 13, x + 5, y - 13, x + 8, y - 10, x + 8, y - 2, x + 6, y - 6, x - 5, y - 6);
		}
		d.pieno(x - 3, y - 3, x - 1, y - 2, 0x2A1A14).pieno(x + 2, y - 3, x + 4, y - 2, 0x2A1A14).pieno(x - 1, y + 1, x + 3, y + 2, 0x9A5A4A);
	}

	/** The desk with no glass: somebody who looks up, a plant, the board. */
	private static Disegno sportello() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(72).pieno(0, 0, w, 72, 0xE9E3D2).pieno(0, 44, w, 72, 0xC9C3B4).pieno(0, 40, w, 45, 0x9DB59A);
		d.pieno(112, 6, 166, 38, 0xB98A56).cornice(111, 5, 166, 38, 0x6B4A30).pieno(116, 10, 136, 24, 0xFFF9E8).pieno(140, 9, 161, 21, 0xE4F0E6).pieno(118, 27, 134, 35, 0xF6F2FA).pieno(142, 25, 158, 35, 0xFFFFFF).poligono(0xD9663F, 146, 33, 146, 29, 150, 26, 154, 29, 154, 33);
		for (int k = 0; k < 3; k++) {
			d.pieno(118, 13 + 3 * k, 134 - 3 * k, 14 + 3 * k, 0x5A7A80).pieno(143, 12 + 3 * k, 158 - 4 * k, 13 + 3 * k, 0x4E8A60);
		}
		busto(d, 62, 27, 0x4F8A8B, 0xD6A07A, 0x4A2E20, true);
		d.pieno(26, 48, 104, 54, 0x8A6A44).pieno(30, 54, 100, 70, 0x6E5232).pieno(40, 42, 54, 48, 0xF6F2E6).pieno(76, 43, 82, 48, 0xF4F1E6).pieno(77, 42, 81, 44, 0x4A2A14).linea(0x2A3E66, 70, 47, 74, 40);
		d.poligono(0x4E7A44, 14, 50, 6, 34, 15, 41, 17, 28, 21, 41, 29, 35, 21, 50).pieno(12, 50, 24, 62, 0xA8653C);
		for (int k = 0; k < 3; k++) { // chairs for whoever waits
			int x = 112 + 20 * k;
			d.pieno(x, 46, x + 14, 58, 0x3A7CA5).pieno(x, 58, x + 14, 61, 0x2F6687).pieno(x + 1, 61, x + 3, 69, 0x9A9CA0).pieno(x + 11, 61, x + 13, 69, 0x9A9CA0);
		}
		return d;
	}

	/** Two armchairs, somebody who listens, a box of paper handkerchiefs; on the wall as many dots as one has been there. */
	private static Disegno poltrone(int who, int dots) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0xEFE6D2).pieno(0, 56, w, 76, 0xB8966A).pieno(0, 54, w, 57, 0x8E7048);
		d.pieno(12, 8, 46, 38, 0xBFD8E4).cornice(11, 7, 46, 38, 0x8A6A44).linea(0x8A6A44, 28, 8, 28, 38).poligono(0x7FA86E, 12, 38, 12, 30, 20, 24, 30, 29, 38, 25, 46, 31, 46, 38);
		d.pieno(116, 8, 168, 34, 0xFDFBF4).cornice(115, 7, 168, 34, 0x9A8C70);
		for (int k = 0; k < Programma.INCONTRI; k++) {
			int x = 121 + 11 * (k % 4), y = 13 + 10 * (k / 4);
			d.pieno(x, y, x + 6, y + 6, k < dots ? 0x3F9A7A : 0xDAD4C4);
		}
		int[][] look = {{0xC8663A, 0xD6A07A, 0x5A3320, 1}, {0x4A6A8A, 0xC98F6A, 0x8A8480, 0}, {0x6E5A8A, 0xB87A54, 0x1E1614, 1}};
		d.poligono(0x4E7A5A, 50, 66, 48, 34, 54, 28, 88, 28, 94, 34, 92, 66).pieno(46, 46, 54, 66, 0x5E8E6C).pieno(88, 46, 96, 66, 0x5E8E6C);
		busto(d, 71, 29, look[who][0], look[who][1], look[who][2], look[who][3] == 1);
		if (who == 1) {
			d.cornice(66, 24, 70, 28, 0x2A2A2E).cornice(72, 24, 76, 28, 0x2A2A2E);
		}
		d.pieno(58, 52, 84, 58, look[who][0]).pieno(64, 50, 78, 54, 0xF6F2E6).pieno(66, 52, 74, 53, 0x7A8494);
		d.poligono(0x9A7446, 98, 62, 126, 62, 130, 66, 94, 66).pieno(110, 66, 114, 74, 0x6E5030).pieno(102, 56, 112, 62, 0x3C5A78).poligono(0xFFFFFF, 105, 56, 107, 50, 111, 52, 109, 56).pieno(117, 57, 121, 62, 0xCFE4EC);
		return d.poligono(0xC9B08A, 134, 76, 136, 50, 142, 44, 176, 44, 180, 48, 180, 76).pieno(132, 58, 140, 76, 0xD9C2A0); // one's own
	}

	/** Eight stones across the water; {@code done} of them behind one, or -1 for a foot that has slipped. */
	private static Disegno passi(int done) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(44).pieno(0, 0, w, 44, 0x8FBFD0).pieno(0, 0, w, 14, 0xCFE4EC).poligono(0x6FA05E, 0, 14, 0, 44, 16, 44, 12, 26, 6, 14).poligono(0x6FA05E, w, 10, w, 44, w - 14, 44, w - 10, 24, w - 4, 10);
		for (int k = 0; k < 9; k++) {
			d.linea(0xA9D0DE, 20 + 17 * k, 20 + (k * 7) % 11, 28 + 17 * k, 20 + (k * 7) % 11);
		}
		for (int k = 0; k < Programma.INCONTRI; k++) {
			int x = 24 + 18 * k, y = 31 - (k * 5) % 7;
			boolean on = done < 0 ? k < 4 : k < done;
			d.poligono(0x5E6A70, x - 7, y + 3, x - 5, y - 1, x + 5, y - 1, x + 7, y + 3, x + 5, y + 5, x - 5, y + 5).poligono(on ? 0xF2C96A : 0xB4BABE, x - 5, y + 1, x - 4, y - 2, x + 4, y - 2, x + 5, y + 1, x + 3, y + 2, x - 3, y + 2);
		}
		if (done < 0) { // the drops, and the stones that are still there
			int x = 24 + 18 * 4;
			d.pieno(x - 9, 17, x - 7, 20, 0xE8F4F8).pieno(x - 3, 13, x - 1, 16, 0xE8F4F8).pieno(x + 4, 15, x + 6, 18, 0xE8F4F8).pieno(x + 9, 19, x + 11, 21, 0xE8F4F8);
		}
		return d;
	}

	/** Seven people on seven chairs, seen from the eighth; the one who speaks has the light. */
	private static Disegno anello(int who) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(82).pieno(0, 0, w, 82, 0x5A4A3E).pieno(0, 34, w, 82, 0x8A7458).pieno(0, 32, w, 35, 0x46382E);
		d.pieno(70, 4, 110, 24, 0x1C2438).cornice(69, 3, 110, 24, 0xB89A6A).linea(0xB89A6A, 90, 4, 90, 24).pieno(76, 8, 78, 10, 0xF6F0D8).pieno(100, 14, 101, 15, 0xF6F0D8).pieno(84, 17, 85, 18, 0xF6F0D8);
		int[][] seat = {{16, 50}, {38, 38}, {64, 33}, {90, 31}, {116, 33}, {142, 38}, {164, 50}};
		int[] cloth = {0x4A6A8A, 0xA8543E, 0x5E7F4A, 0x7A5A8A, 0xC08A3A, 0x3F7F86, 0x8A4A5A, 0x8E8A4C}, skin = {0xD6A07A, 0xE0B08C, 0xB87A54, 0xD6A07A, 0xC98F6A, 0xE0B08C, 0xB87A54, 0xD6A07A}, hair = {0x2A1C14, 0xE2DED6, 0x4A4A4A, 0x6E3A20, 0x14100E, 0x8A6A44, 0x3A2418, 0xA09C96}; // Tano, Rita, Saro, Lucia, Enzo, Nadia, Pino, Mimma
		int one = who % seat.length;
		d.poligono(0xA48C6A, 40, 76, 60, 54, 120, 54, 140, 76); // the floor in the middle, where the light falls
		for (int k = 0; k < seat.length; k++) {
			int x = seat[k][0], y = seat[k][1], p = Math.floorMod(who + k - one, cloth.length); // whoever speaks is who the words say
			if (k == one) {
				d.poligono(0xC9AE84, x - 18, y + 30, x - 12, y - 16, x + 12, y - 16, x + 18, y + 30);
			}
			d.pieno(x - 10, y + 2, x + 11, y + 26, 0x5A3E28);
			busto(d, x, y, cloth[p], skin[p], hair[p], p % 2 == 1);
			d.pieno(x - 10, y + 24, x + 11, y + 28, 0xC9A565);
			if (k == one) { // a hand that helps the words
				int out = x > 150 ? -1 : 1;
				d.poligono(cloth[p], x + 9 * out, y + 18, x + 17 * out, y + 8, x + 20 * out, y + 11, x + 13 * out, y + 22).pieno(x + (out > 0 ? 16 : -21), y + 5, x + (out > 0 ? 21 : -16), y + 10, skin[p]);
			}
		}
		return d.pieno(80, 66, 100, 69, 0x9A744A).pieno(83, 62, 97, 66, 0xE8E3D2).pieno(85, 60, 88, 63, 0xC98F4A).pieno(90, 60, 94, 63, 0xB87A3A).pieno(88, 69, 92, 78, 0x6B4A30); // a plate of biscuits on a stool
	}
}
