package it.trapanimafia.ombre;

import it.trapanimafia.ombre.Uscita.Bisogno;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads on an evening with «Passo Accanto», at the course, in the armchair of who listens (phase 30 [DD-31, DD-32, DD-33]). Pure. */
final class PaginaStrada {
	private PaginaStrada() {
	}

	/** Somebody one has stopped by: what one sees, what one could offer; {@code no} what they have just refused. */
	static Pagina incontro(int who, int n, Bisogno no, boolean done) {
		String s = Passo.T + "incontro." + who;
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(Passo.T + "titolo", n + 1, Uscita.SERA)).disegno(notte(who, done)).testo(Component.translatable(s));
		if (done) {
			return w.riga().buono(Component.translatable(s + ".ok")).pagina("passo/dopo");
		}
		if (no != null) {
			w.avviso(Component.translatable(Passo.T + "no." + no.id()));
		}
		for (Bisogno b : Bisogno.values()) {
			if (b != no) {
				w.tasto(Component.translatable(Passo.T + "borsa." + b.id()), "passo:" + b.id());
			}
		}
		return w.pagina("passo");
	}

	/** An evening of the course. {@code mixed} how the four steps are written on the board. */
	static Pagina corso(SeraCorso.Lezione l, int[] mixed) {
		String s = SeraCorso.T;
		Pagina.Penna w = new Pagina.Penna();
		if (l.finita()) {
			return w.titolo(Component.translatable(s + (l.sera() == 0 ? "fine.prima.titolo" : "fine.seconda.titolo"))).disegno(l.sera() == 0 ? cosa(2) : passi(Corso.PASSI)).testo(Component.translatable(s + (l.sera() == 0 ? "fine.prima" : "fine.seconda"))).riga().piccolo(Component.translatable(s + "nota")).pagina("corso_sera/fine");
		}
		if (l.sera() == 0) {
			String q = s + "cosa." + l.n();
			w.titolo(Component.translatable(s + "titolo.prima", l.n() + 1, Corso.COSE)).disegno(cosa(l.n())).testo(Component.translatable(q));
			if (l.detto() < 0) {
				for (int k = 0; k < 3; k++) {
					w.tasto(Component.translatable(q + "." + k), "corso_sera:" + k);
				}
				return w.pagina("corso_sera");
			}
			boolean right = l.detto() == Corso.GIUSTA[l.n()];
			w.piccolo(Component.translatable(q + "." + l.detto())).riga();
			if (right) {
				w.buono(Component.translatable(q + ".perche"));
			} else {
				w.testo(Component.translatable(s + "quasi")).testo(Component.translatable(q + ".perche"));
			}
			return w.tasto(Component.translatable(s + "avanti"), "corso_sera:avanti").pagina("corso_sera/dopo");
		}
		w.titolo(Component.translatable(s + "titolo.seconda")).disegno(passi(l.n())).testo(Component.translatable(s + (l.n() == 0 && l.detto() < 0 ? "ordine" : l.detto() >= 0 ? "ordine.no" : "ordine.ancora"), Component.translatable(s + "passo." + Math.max(0, l.detto()))));
		for (int k = 0; k < l.n(); k++) {
			w.buono(Component.translatable(s + "passo." + k));
		}
		for (int k : mixed) {
			if (k >= l.n()) {
				w.tasto(Component.translatable(s + "passo." + k), "corso_sera:" + k);
			}
		}
		return w.pagina("corso_sera/passi");
	}

	/** In the armchair: who has come in; how long; what comes after; how they go home. */
	static Pagina turno(Colloqui c) {
		String s = TurnoServizio.T, one = s + "caso." + c.caso();
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(s + "titolo", c.n() + 1, c.casi().size())).disegno(stanza(c.caso(), c.minuti(), c.aspettano(), c.scelto() >= 0 ? c.come() : -1));
		if (c.dati() == 0) {
			w.testo(Component.translatable(one)).riga().dato(Component.translatable(s + "resta"), Component.translatable(s + "resta.minuti", c.minuti())).dato(Component.translatable(s + "aspettano"), Component.literal(Integer.toString(c.aspettano())));
			boolean any = false;
			for (int k = 0; k < Colloqui.TEMPI.length; k++) {
				if (c.puo(Colloqui.TEMPI[k])) {
					w.tasto(Component.translatable(s + "tempo." + k), "turno:tempo/" + k);
					any = true;
				}
			}
			if (!any) {
				w.avviso(Component.translatable(s + "tardi")).tasto(Component.translatable(s + "tempo.poco"), "turno:tempo/0");
			}
			return w.pagina("turno");
		}
		if (c.scelto() < 0) {
			w.testo(Component.translatable(s + "adesso"));
			for (int k = 0; k < Colloqui.DOPO; k++) {
				w.tasto(Component.translatable(s + "dopo." + k), "turno:dopo/" + k);
			}
			return w.pagina("turno/dopo");
		}
		w.piccolo(Component.translatable(s + "dopo." + c.scelto()));
		if (c.come() == 2) {
			w.buono(Component.translatable(one + ".bene"));
		} else {
			w.testo(Component.translatable(s + "esito." + c.come() + "." + c.caso() % 3));
		}
		return w.tasto(Component.translatable(s + (c.aspettano() == 0 ? "ultimo" : "avanti")), "turno:avanti").pagina("turno/esito");
	}

	// ------------------------------------------------------------------ the drawings

	private static void tondo(Disegno d, int cx, int cy, int r, int rgb) {
		int[] p = new int[24];
		for (int k = 0; k < 12; k++) {
			p[2 * k] = (int) Math.round(cx + r * Math.cos(Math.PI * k / 6));
			p[2 * k + 1] = (int) Math.round(cy + r * Math.sin(Math.PI * k / 6));
		}
		d.poligono(rgb, p);
	}

	/** A street lamp, somebody under it, two waistcoats that have stopped; when it is done the light is a little wider. */
	private static Disegno notte(int who, boolean done) {
		int w = Disegno.LARGO;
		boolean sits = Uscita.siede(who), sea = who % 2 == 1;
		Disegno d = new Disegno(82).pieno(0, 0, w, 82, 0x1B2338);
		if (sea) {
			d.pieno(0, 36, w, 50, 0x22395A).pieno(152, 6, 163, 17, 0xF6F0D8).pieno(155, 38, 160, 39, 0xC9C2A0).pieno(149, 42, 166, 43, 0x8A9AB0).pieno(153, 46, 162, 47, 0xC9C2A0);
		} else {
			d.pieno(0, 8, 62, 50, 0x2E3448).pieno(62, 14, 116, 50, 0x363C52).pieno(116, 4, w, 50, 0x2A3044);
			for (int[] at : new int[][] {{10, 16}, {34, 16}, {10, 32}, {74, 22}, {96, 22}, {128, 12}, {152, 28}}) {
				d.pieno(at[0], at[1], at[0] + 9, at[1] + 10, at[0] == 34 || at[0] == 152 ? 0xE8B85A : 0x1E2436);
			}
		}
		d.pieno(0, 50, w, 82, 0x3A3E4C);
		int wide = done ? 46 : 34;
		d.poligono(0x6E6448, 112, 14, 118, 14, 115 + wide, 74, 115 - wide, 74).poligono(0xA8935C, 113, 14, 117, 14, 115 + wide / 2, 74, 115 - wide / 2, 74).pieno(114, 12, 116, 70, 0x14161E).pieno(108, 10, 122, 14, 0x14161E).pieno(111, 13, 119, 16, 0xFFE8A8);
		int[] cloth = {0x5E6A7A, 0x6E5A48, 0x4A6A5A, 0x8A5A3A, 0x3F5F86, 0x6A6A6E, 0x7A4A5A, 0xC8663A, 0x5A5A8A, 0x4E7A6A}, hair = {0x2A1C14, 0x9A948C, 0x4A2E20, 0x1E1614, 0x6E3A20, 0x2A1C14, 0x14100E, 0x8A6A44, 0x3A2418, 0x5A3320};
		int y = sits ? 40 : 32;
		if (sits) {
			d.pieno(118, 60, 166, 64, 0x9A9282).pieno(122, 64, 126, 74, 0x7A7264).pieno(158, 64, 162, 74, 0x7A7264);
		} else {
			d.pieno(130, 54, 150, 74, scuro(cloth[who]));
		}
		PaginaPercorso.busto(d, 140, y, cloth[who], who % 2 == 0 ? 0xD6A07A : 0xC08A62, hair[who], who == 2 || who == 4 || who == 7);
		int[] vest = {0xF4B93E, 0xF4B93E};
		for (int k = 0; k < 2; k++) { // the two who have stopped
			int x = 24 + 30 * k;
			d.pieno(x - 9, 56, x + 10, 78, k == 0 ? 0x3A4660 : 0x4A3A34);
			PaginaPercorso.busto(d, x, 34, vest[k], k == 0 ? 0xC98F6A : 0xE0B08C, k == 0 ? 0x1E1614 : 0x8A5A30, k == 1);
			d.pieno(x - 12, 52, x + 13, 55, 0x2FA79B);
		}
		if (done) {
			switch (Uscita.serve(who)) {
				case ACQUA -> d.pieno(122, 48, 127, 60, 0xBFE0EE).pieno(123, 45, 126, 48, 0x3A6FB4);
				case COPERTA -> d.poligono(0xC2543A, 126, 64, 128, 50, 136, 45, 145, 45, 153, 50, 155, 64).pieno(127, 56, 154, 58, 0xF4ECD8);
				case CASA -> d.pieno(149, 38, 154, 47, 0x14161E).pieno(150, 39, 153, 45, 0x9ADCEB);
				case SERVIZIO -> d.pieno(120, 50, 131, 57, 0xFBF4E2).pieno(122, 52, 128, 53, 0x2FA79B).pieno(122, 54, 126, 55, 0x8A8A8E);
				default -> d.pieno(98, 60, 112, 64, 0x9A9282).pieno(100, 64, 102, 74, 0x7A7264).pieno(108, 64, 110, 74, 0x7A7264); // somebody has brought a seat
			}
		}
		return d;
	}

	private static int scuro(int c) {
		return (c >> 17 & 127) << 16 | (c >> 9 & 127) << 8 | c >> 1 & 127;
	}

	/** One of the three things: room round somebody, a telephone, a hand. */
	private static Disegno cosa(int n) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xEFE6D2).pieno(0, 46, w, 74, 0xC8B48E).pieno(0, 45, w, 47, 0xA08C68);
		switch (n) {
			case 0 -> { // room: a ring on the ground, the others outside it
				d.poligono(0xE8D9B4, 44, 66, 54, 54, 126, 54, 136, 66, 126, 72, 54, 72).pieno(68, 60, 108, 66, 0x3A6FB4).pieno(60, 59, 68, 66, 0xC9A77E).pieno(108, 60, 126, 66, 0x3A3A44);
				for (int k = 0; k < 2; k++) {
					PaginaPercorso.busto(d, 20 + 140 * k, 34, k == 0 ? 0x5E8F5A : 0x7A5A8A, 0xD6A07A, k == 0 ? 0x2A1C14 : 0xE2DED6, k == 1);
				}
				d.poligono(0xE27A4A, 30, 56, 40, 52, 40, 55, 46, 55, 46, 58, 40, 58, 40, 61).poligono(0xE27A4A, 150, 56, 140, 52, 140, 55, 134, 55, 134, 58, 140, 58, 140, 61);
			}
			case 1 -> { // the telephone, and where one is
				d.pieno(66, 6, 106, 70, 0x1C2026).pieno(70, 12, 102, 60, 0xF6F2E6).scritta(86, 20, "118", 0xD8573C);
				tondo(d, 86, 50, 6, 0x3F9A5A);
				d.pieno(122, 16, 160, 28, 0x2F5C9A).pieno(124, 18, 158, 26, 0xF4F0E4).scritta(141, 22, "VIA", 0x2F5C9A).pieno(139, 28, 142, 70, 0x7A7E84).linea(0xE27A4A, 108, 20, 116, 17).linea(0xE27A4A, 108, 30, 117, 30).linea(0xE27A4A, 64, 20, 56, 17).linea(0xE27A4A, 64, 30, 55, 30).pieno(14, 30, 46, 58, 0xE8D3A2).poligono(0xC2543A, 10, 31, 30, 18, 50, 31).pieno(26, 42, 34, 58, 0x6B4A30);
			}
			default -> { // one stays
				PaginaPercorso.busto(d, 74, 30, 0x6A6A6E, 0xD6A07A, 0x2A1C14, false);
				PaginaPercorso.busto(d, 108, 28, 0xF4B93E, 0xC98F6A, 0x5A3320, true);
				d.pieno(56, 54, 128, 60, 0x9A9282).pieno(60, 60, 64, 72, 0x7A7264).pieno(120, 60, 124, 72, 0x7A7264).poligono(0xF4B93E, 98, 42, 84, 38, 82, 42, 97, 48).pieno(78, 38, 84, 43, 0xC98F6A);
				d.pieno(142, 8, 162, 28, 0xF7F4EA).cornice(141, 7, 162, 28, 0x4A4A4E).linea(0x2A2A2E, 152, 18, 152, 11).linea(0x2A2A2E, 152, 18, 157, 20);
			}
		}
		return d;
	}

	/** The board with four places, as many filled as there are steps in their order; the dummy under it. */
	private static Disegno passi(int done) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0xEFE6D2).pieno(0, 50, w, 74, 0xC8B48E).pieno(0, 49, w, 51, 0xA08C68).pieno(20, 4, 160, 42, 0x8A6A44).pieno(23, 7, 157, 39, 0x25362F);
		for (int k = 0; k < Corso.PASSI; k++) {
			int x = 29 + 32 * k;
			d.cornice(x, 12, x + 25, 33, k < done ? 0xF4B93E : 0x5A6E66).scritta(x + 13, 19, Integer.toString(k + 1), k < done ? 0xF4B93E : 0x5A6E66);
			if (k > 0) {
				d.linea(k < done ? 0xF4B93E : 0x5A6E66, x - 6, 22, x - 1, 22);
			}
		}
		return d.pieno(44, 66, 146, 69, 0x8A7A5C).pieno(48, 58, 58, 66, 0xC9A77E).pieno(58, 57, 92, 66, 0x3A6FB4).pieno(74, 57, 76, 66, 0xC9CED2).pieno(92, 59, 130, 66, 0x3A3A44).pieno(130, 56, 136, 66, 0x26262A).pieno(100, 64, 110, 68, 0x3A6FB4).pieno(110, 65, 114, 68, 0xC9A77E);
	}

	/** Who sits in the other armchair, with the thing they have brought; the time that is left, as a slice of a clock; through the door, whoever waits. */
	private static Disegno stanza(int who, int left, int waiting, int how) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(82).pieno(0, 0, w, 82, 0xEFE6D2).pieno(0, 58, w, 82, 0xB8966A).pieno(0, 56, w, 59, 0x8E7048);
		d.pieno(128, 8, 172, 58, 0xF8EFD8).cornice(127, 7, 172, 58, 0x8A6A44).poligono(0xB98A56, 172, 8, 180, 4, 180, 62, 172, 58); // the door is open
		for (int k = 0; k < Math.min(3, waiting); k++) {
			int x = 136 + 13 * k;
			d.pieno(x, 34, x + 10, 56, 0x8FA0A8 - 0x101010 * k).pieno(x + 2, 24, x + 8, 34, 0xC9A77E);
		}
		tondo(d, 24, 22, 15, 0x4A4A4E);
		tondo(d, 24, 22, 13, 0xF7F4EA);
		int slices = (int) Math.round(24.0 * left / Colloqui.TURNO);
		for (int k = 0; k < slices; k++) {
			double a = Math.toRadians(-90 + 15 * k), b = Math.toRadians(-90 + 15 * (k + 1));
			d.poligono(0x2FA79B, 24, 22, (int) Math.round(24 + 11 * Math.cos(a)), (int) Math.round(22 + 11 * Math.sin(a)), (int) Math.round(24 + 11 * Math.cos(b)), (int) Math.round(22 + 11 * Math.sin(b)));
		}
		int[] cloth = {0x5A6A7A, 0x7A5A8A, 0x4F8A8B, 0x4A6A8A, 0x8A4A5A, 0x6E6A5A, 0xD8573C, 0x5E8F5A, 0x3F5F86, 0xC08A3A}, skin = {0xC98F6A, 0xE0B08C, 0xD6A07A, 0xB87A54, 0xD6A07A, 0xC98F6A, 0xD6A07A, 0xE0B08C, 0xB87A54, 0xD6A07A}, hair = {0x2A1C14, 0x5A3320, 0x4A2E20, 0x14100E, 0x3A2418, 0x9A948C, 0x6E3A20, 0x8A6A44, 0x1E1614, 0x4A2E20};
		d.poligono(0xC9B08A, 58, 72, 56, 38, 62, 32, 98, 32, 104, 38, 102, 72).pieno(52, 50, 62, 74, 0xD9C2A0).pieno(98, 50, 108, 74, 0xD9C2A0);
		PaginaPercorso.busto(d, 80, 32, cloth[who], skin[who], hair[who], who == 1 || who == 2 || who == 4 || who == 7 || who == 9);
		d.pieno(67, 56, 93, 72, cloth[who]);
		switch (who) {
			case 0 -> d.poligono(0x3A3F4A, 62, 74, 64, 44, 70, 40, 76, 58, 76, 74).poligono(0x3A3F4A, 98, 74, 96, 44, 90, 40, 84, 58, 84, 74); // a coat one has kept on
			case 1 -> d.pieno(112, 56, 124, 62, 0x3C5A78).poligono(0xFFFFFF, 114, 56, 116, 50, 121, 52, 119, 56);
			case 2 -> d.pieno(134, 30, 146, 56, 0x6E5A8A).pieno(136, 20, 144, 30, 0xD6A07A).poligono(0xE2DED6, 134, 26, 135, 17, 145, 17, 146, 26, 143, 21, 137, 21);
			case 3 -> d.poligono(0xE8D9B4, 110, 74, 110, 58, 126, 58, 126, 74).poligono(0xC98F4A, 112, 59, 114, 48, 118, 47, 119, 59).poligono(0xB87A3A, 118, 59, 121, 46, 125, 48, 124, 59);
			case 4 -> {
				d.pieno(44, 8, 70, 30, 0xFDFBF4).pieno(44, 8, 70, 13, 0xC2392E);
				for (int k = 0; k < 8; k++) {
					d.pieno(47 + 6 * (k % 4), 16 + 6 * (k / 4), 51 + 6 * (k % 4), 20 + 6 * (k / 4), k < 7 ? 0xF4B93E : 0xCFC8B4);
				}
			}
			case 5 -> d.poligono(0xF6F3E8, 66, 62, 84, 59, 86, 67, 68, 70).poligono(0xE9E2CC, 74, 66, 94, 64, 95, 72, 76, 74).pieno(80, 61, 84, 64, 0xC8433A);
			case 6 -> d.pieno(94, 8, 122, 24, 0xFFFFFF).poligono(0xFFFFFF, 98, 23, 92, 30, 106, 23).scritta(108, 13, "BOH", 0x3A3A3E);
			case 7 -> d.pieno(110, 52, 124, 60, 0xC9A565).pieno(110, 60, 124, 62, 0x9A744A).pieno(111, 62, 113, 74, 0x9A744A).pieno(121, 62, 123, 74, 0x9A744A).pieno(110, 38, 112, 52, 0x9A744A).pieno(122, 38, 124, 52, 0x9A744A).pieno(110, 42, 124, 45, 0x9A744A);
			case 8 -> d.pieno(112, 50, 120, 66, 0x1E2024).pieno(113, 52, 119, 63, 0x7FB8C8).linea(0xF2C96A, 108, 50, 111, 53).linea(0xF2C96A, 124, 50, 121, 53);
			default -> d.poligono(0x3A4660, 108, 60, 114, 48, 122, 50, 128, 58, 118, 56).pieno(117, 54, 119, 76, 0x6B4A30).linea(0x3A4660, 108, 60, 104, 66);
		}
		if (how >= 0) { // how they go home: the door, a lamp that is a little stronger
			int glow = how == 2 ? 0xFFE08A : how == 1 ? 0xF4D69A : 0xE8D3B0;
			d.pieno(138, 58, 160, 62, glow).pieno(134, 62, 164, 68, glow).pieno(145, 4, 155, 9, how == 2 ? 0xF4B93E : 0xC9B88A);
		}
		return d;
	}
}
