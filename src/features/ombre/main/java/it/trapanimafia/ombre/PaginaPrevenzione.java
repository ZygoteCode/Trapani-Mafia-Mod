package it.trapanimafia.ombre;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.ombre.Prevenzione.Sosta;
import it.trapanimafia.phone.Agenda;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads at the van, at its wheel and in the yard of a school (phase 30 [DD-27, DD-28, DD-30]); and where all of them are, in the days to come. Pure. */
final class PaginaPrevenzione {
	static final String T = "trapani_mafia.ombre.camper.", R = "trapani_mafia.ombre.ruota.";
	private static final int[] SPICCHI = {0xD8573C, 0xF4B93E, 0x2FA79B, 0xF4ECD8, 0x7A5A8A, 0x5E8F5A, 0x3A6FB4, 0xE27A4A};

	private PaginaPrevenzione() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	private static Component ore(double from, double to) {
		return Component.literal(CityCalendar.clock(from) + "–" + CityCalendar.clock(to));
	}

	/** At the van. {@code s} where it is now, or null; {@code been} whether one has turned the wheel today. */
	static Pagina camper(Sosta s, boolean been) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo")).disegno(piazza(s != null && s.giornata())).testo(t(s != null && s.giornata() ? "testo.giornata" : "testo"));
		if (s != null) {
			w.dato(Component.translatable(s.nome()), ore(s.dalle(), s.alle())).tasto(t(been ? "ruota.ancora" : "ruota"), "camper:ruota");
		}
		return w.tasto(t("dove"), "camper:dove").riga().piccolo(t("nota")).pagina("camper");
	}

	/** The next four days on which it is somewhere. */
	static Pagina dove(long day) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("dove")).testo(t("dove.testo"));
		long d = day;
		for (int k = 0; k < 4; k++) {
			d = Prevenzione.prossimo(d);
			Sosta s = Prevenzione.camper(d);
			w.dato(Agenda.data(d), ore(s.dalle(), s.alle())).piccolo(Component.translatable(s.nome()));
			d++;
		}
		return w.riga().piccolo(t("nota")).pagina("camper/dove");
	}

	/** One turn of the wheel: the question, or what there is to think about once one has answered. */
	static Pagina ruota(Ruota r, int question) {
		Pagina.Penna w = new Pagina.Penna().titolo(Component.translatable(R + "titolo", r.turno() + 1, Ruota.GIRI)).disegno(ruota(question, r.turno()));
		String q = R + "domanda." + question;
		w.testo(Component.translatable(q));
		if (r.risposta() < 0) {
			for (int k = 0; k < Ruota.RISPOSTE; k++) {
				int line = Ruota.riga(question, k);
				w.tasto(Component.translatable(q + "." + line), "ruota:" + line);
			}
			return w.pagina("ruota");
		}
		w.piccolo(Component.translatable(q + "." + r.risposta())).riga();
		if (Ruota.buona(question, r.risposta())) {
			w.buono(Component.translatable(q + ".perche"));
		} else {
			w.testo(Component.translatable(R + "pensaci." + question % 3)).testo(Component.translatable(q + ".perche"));
		}
		return w.tasto(Component.translatable(R + (r.turno() + 1 == Ruota.GIRI ? "ultima" : "gira")), "ruota:gira").pagina("ruota/dopo");
	}

	static Pagina fine() {
		return new Pagina.Penna().titolo(Component.translatable(R + "fine.titolo")).disegno(piazza(false)).testo(Component.translatable(R + "fine.testo")).riga().buono(Component.translatable(R + "fine.volonta")).pagina("ruota/fine");
	}

	/** In the yard: what is played, the three ways, what the class makes of it. */
	static Pagina treNo(TreNo n) {
		String s = Laboratorio.T;
		Pagina.Penna w = new Pagina.Penna();
		if (n.finito()) {
			return w.titolo(Component.translatable(s + "fine.titolo")).disegno(cortile(-1, -1)).testo(Component.translatable(s + (n.tutti() ? "fine.tutti" : "fine.testo"))).riga().piccolo(Component.translatable(s + "fine.nota")).pagina("tre_no/fine");
		}
		int what = TreNo.situazione(n.giorno(), n.chi());
		w.titolo(Component.translatable(s + "titolo", n.chi() + 1, TreNo.RAGAZZI)).disegno(cortile(what, n.detto())).testo(Component.translatable(s + "situazione." + what));
		if (n.detto() < 0) {
			for (int k = 0; k < TreNo.MODI; k++) {
				w.tasto(Component.translatable(s + "situazione." + what + "." + k), "tre_no:" + k);
			}
			return w.pagina("tre_no");
		}
		return w.piccolo(Component.translatable(s + "situazione." + what + "." + n.detto())).riga().dato(Component.translatable(s + "modo"), Component.translatable(s + "modo." + n.detto())).testo(Component.translatable(s + "eco." + n.detto() + "." + (n.giorno() + n.chi()) % 2))
				.tasto(Component.translatable(s + (n.chi() + 1 == TreNo.RAGAZZI ? "ultimo" : "avanti")), "tre_no:avanti").pagina("tre_no/dopo");
	}

	/** Everything that goes on in the town about it, with its next day: in the app «Aiuto». */
	static Pagina inGiro(long day, boolean school) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("giro.titolo")).disegno(piazza(false)).testo(t("giro.testo"));
		long van = Prevenzione.prossimo(day), course = Prevenzione.quando(day, Prevenzione::corso), walk = Prevenzione.quando(day, d -> Prevenzione.giro(d) != null), yard = Prevenzione.quando(day, d -> Prevenzione.scuola(d) != null), all = Prevenzione.quando(day, Prevenzione::giornata);
		Sosta s = Prevenzione.camper(van);
		w.riga().dato(t("titolo"), Agenda.data(van)).piccolo(Component.translatable(s.nome())).tasto(t("giro.portami"), "aiuto:giro/camper");
		w.riga().dato(t("giro.corso"), Agenda.data(course)).piccolo(t("giro.corso.che", ore(Prevenzione.oreCorso()[0], Prevenzione.oreCorso()[1]))).tasto(t("giro.portami"), "aiuto:giro/corso");
		w.riga().dato(t("giro.passo"), Agenda.data(walk)).piccolo(t("giro.passo.che", Component.translatable(Prevenzione.giro(walk).nome()), ore(Prevenzione.oreStrada()[0], Prevenzione.oreStrada()[1]))).tasto(t("giro.portami"), "aiuto:giro/passo");
		w.riga().dato(t("giro.scuola"), Agenda.data(yard)).piccolo(Component.translatable(Prevenzione.scuola(yard).nome()));
		return w.riga().dato(t("giro.giornata"), Agenda.data(all)).piccolo(t("giro.giornata.che")).pagina("aiuto/giro");
	}

	// ------------------------------------------------------------------ the drawings

	private static int scuro(int c, double by) {
		return (int) ((c >> 16 & 255) * by) << 16 | (int) ((c >> 8 & 255) * by) << 8 | (int) ((c & 255) * by);
	}

	/** The wheel, turned so that a wedge is under the pointer. */
	private static void ruota(Disegno d, int cx, int cy, int r, int top) {
		int steps = 4;
		for (int k = 0; k < SPICCHI.length; k++) {
			int[] p = new int[2 * (steps + 2)];
			p[0] = cx;
			p[1] = cy;
			double from = Math.toRadians(-90 - 22.5 + 45.0 * (k - top));
			for (int s = 0; s <= steps; s++) {
				double a = from + Math.toRadians(45.0 * s / steps);
				p[2 + 2 * s] = (int) Math.round(cx + r * Math.cos(a));
				p[3 + 2 * s] = (int) Math.round(cy + r * Math.sin(a));
			}
			d.poligono(SPICCHI[k], p);
		}
	}

	private static void tondo(Disegno d, int cx, int cy, int r, int rgb) {
		int[] p = new int[24];
		for (int k = 0; k < 12; k++) {
			p[2 * k] = (int) Math.round(cx + r * Math.cos(Math.PI * k / 6));
			p[2 * k + 1] = (int) Math.round(cy + r * Math.sin(Math.PI * k / 6));
		}
		d.poligono(rgb, p);
	}

	/** The van from its side, in the square: the table, the wheel; and, on that Saturday, some flags and the band. */
	private static Disegno piazza(boolean band) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, band ? 0xE8A878 : 0xA9D3EA).pieno(0, 26, w, 54, 0xE3C794);
		for (int k = 0; k < 9; k++) {
			d.pieno(6 + 20 * k, 31, 14 + 20 * k, 41, band ? 0xF6D27A : 0x5F7F90).pieno(5 + 20 * k, 41, 15 + 20 * k, 42, 0xF1E3C2);
		}
		d.pieno(0, 24, w, 27, 0xC9A66E).pieno(0, 54, w, 78, 0xCFC4A8).pieno(0, 53, w, 55, 0xA99C80);
		d.pieno(12, 20, 98, 62, 0x2FA79B).pieno(12, 18, 98, 21, 0x257F78).poligono(0x2FA79B, 98, 34, 112, 34, 122, 48, 126, 50, 126, 62, 98, 62).poligono(0xCDE4EC, 101, 37, 111, 37, 118, 48, 101, 48).pieno(12, 54, 126, 62, 0xFBF4E2).pieno(12, 52, 126, 54, 0x1F7F7C);
		tondo(d, 86, 52, 9, 0xF4B93E);
		d.pieno(74, 54, 98, 62, 0xFBF4E2).pieno(74, 52, 98, 54, 0x1F7F7C).parola(18, 25, "UN NO STASERA", 0xFBF4E2).parola(18, 35, "CENTO SERE", 0xF4B93E);
		for (int k = 0; k < 18; k++) {
			d.pieno(17 + 3 * k, 47, 19 + 3 * k, 49, k == 7 ? 0x1E4A52 : 0xF4B93E);
		}
		tondo(d, 30, 63, 6, 0x26262A);
		tondo(d, 30, 63, 3, 0x9A9CA0);
		tondo(d, 108, 63, 6, 0x26262A);
		tondo(d, 108, 63, 3, 0x9A9CA0);
		d.pieno(44, 60, 78, 63, 0xF4F2EA).pieno(44, 63, 78, 74, 0x3A6FB4).pieno(44, 63, 78, 65, 0xF4B93E).pieno(48, 57, 54, 60, 0xFFFFFF).pieno(56, 58, 61, 60, 0xF4B93E).pieno(64, 56, 74, 60, 0xC9A565).pieno(65, 54, 68, 57, 0xE88A2C).pieno(69, 53, 73, 57, 0xE88A2C); // leaflets and oranges
		d.pieno(149, 56, 153, 76, 0x6B4A30);
		ruota(d, 151, 46, 15, 0);
		tondo(d, 151, 46, 3, 0x5A3E28);
		d.poligono(0xC2392E, 148, 27, 154, 27, 151, 33);
		if (band) {
			for (int k = 0; k < 12; k++) { // little flags on a string
				d.poligono(SPICCHI[k % 8], 4 + 15 * k, 6 + k % 2, 13 + 15 * k, 6 + k % 2, 8 + 15 * k, 13 + k % 2);
			}
			d.linea(0x5A4A3A, 0, 6, w, 6);
		}
		return d;
	}

	/** The wheel by itself, how many turns there have been, somebody who waits for the answer. */
	private static Disegno ruota(int question, int turn) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(82).pieno(0, 0, w, 82, 0xF4ECD8).pieno(0, 66, w, 82, 0xD9C8A4).pieno(0, 65, w, 67, 0xB8A47C);
		d.poligono(0x8A6A44, 48, 78, 54, 44, 60, 44, 66, 78, 62, 78, 57, 54, 52, 78);
		tondo(d, 57, 39, 35, 0x5A3E28);
		ruota(d, 57, 39, 32, question % SPICCHI.length);
		for (int k = 0; k < 8; k++) { // a mark in each
			double a = Math.toRadians(-90 + 45.0 * (k - question % 8));
			int x = (int) Math.round(57 + 21 * Math.cos(a)), y = (int) Math.round(39 + 21 * Math.sin(a)), c = k == 1 || k == 3 ? 0x2A2A2A : 0xFFFFFF;
			d.scritta(x, y - 3, "?", c);
		}
		tondo(d, 57, 39, 6, 0x5A3E28);
		tondo(d, 57, 39, 3, 0xC9CED2);
		d.poligono(0xC2392E, 52, 1, 62, 1, 57, 11);
		for (int k = 0; k < Ruota.GIRI; k++) {
			d.pieno(112 + 11 * k, 8, 119 + 11 * k, 15, k <= turn ? 0x2FA79B : 0xDDD0B4);
		}
		PaginaPercorso.busto(d, 122, 44, 0xF4B93E, 0xD6A07A, 0x5A3320, true);
		PaginaPercorso.busto(d, 156, 46, 0x4A6A8A, 0xB87A54, 0x1E1614, false);
		return d.pieno(118, 60, 127, 68, 0x2FA79B); // the band of the waistcoat
	}

	/** Two of them play it, before a blackboard: what is asked for, and how one has said no; -1 when the class is clapping. */
	private static Disegno cortile(int what, int way) {
		int w = Disegno.LARGO, ink = way == 0 ? 0xE9C46A : way == 1 ? 0x9AD0C2 : 0xF2A7A0;
		Disegno d = new Disegno(80).pieno(0, 0, w, 80, 0xBFE0EE).pieno(0, 12, w, 52, 0xE8D3A2).pieno(0, 10, w, 13, 0xC9A66E).pieno(0, 52, w, 80, 0xB9B2A2).pieno(0, 51, w, 53, 0x9A927E);
		for (int k = 0; k < 4; k++) {
			d.pieno(6 + 48 * k, 18, 20 + 48 * k, 34, 0x6E94A6).pieno(5 + 48 * k, 34, 21 + 48 * k, 36, 0xF4E8CC);
		}
		d.pieno(56, 6, 124, 42, 0x8A6A44).pieno(59, 9, 121, 39, 0x25362F);
		for (int k = 0; k < 3; k++) {
			int c = k == 0 ? 0xE9C46A : k == 1 ? 0x9AD0C2 : 0xF2A7A0;
			d.cornice(63, 12 + 9 * k, 117, 19 + 9 * k, way < 0 || way == k ? c : 0x4C6058).pieno(67, 15 + 9 * k, 79 + 14 * k, 17 + 9 * k, way < 0 || way == k ? c : 0x4C6058);
		}
		if (what < 0) { // they clap: four of them, and the hands
			int[] cloth = {0xD8573C, 0x3A6FB4, 0x5E8F5A, 0x7A5A8A};
			for (int k = 0; k < 4; k++) {
				int x = 27 + 42 * k;
				PaginaPercorso.busto(d, x, 54, cloth[k], k % 2 == 0 ? 0xD6A07A : 0xB87A54, k == 1 ? 0x8A6A44 : 0x2A1C14, k % 2 == 1);
				d.poligono(0xD6A07A, x + 9, 66, x + 12, 58, x + 15, 60, x + 13, 68).poligono(0xC98F6A, x + 15, 68, x + 14, 59, x + 17, 58, x + 19, 67);
			}
			return d;
		}
		PaginaPercorso.busto(d, 38, 54, 0xD8573C, 0xD6A07A, 0x3A2418, false);
		PaginaPercorso.busto(d, 142, 54, 0x3A6FB4, 0xC98F6A, 0x6E3A20, true);
		d.poligono(0xD6A07A, 50, 68, 60, 60, 63, 62, 54, 72).pieno(60, 57, 66, 62, 0xD6A07A); // a hand that insists
		d.pieno(74, 48, 106, 70, 0xFFFFFF).poligono(0xFFFFFF, 74, 60, 68, 62, 74, 65); // what they want, in a bubble
		switch (what) {
			case 0 -> d.pieno(80, 56, 100, 68, 0xE8D3A2).poligono(0xC2392E, 77, 57, 90, 50, 103, 57).pieno(88, 60, 92, 68, 0x6B4A30).linea(0xC2392E, 79, 50, 102, 69).linea(0xC2392E, 80, 50, 103, 69);
			case 1 -> d.pieno(78, 60, 102, 68, 0xB4A58A).linea(0x8A7C64, 78, 64, 102, 64).linea(0x8A7C64, 86, 60, 86, 64).linea(0x8A7C64, 94, 64, 94, 68).pieno(89, 54, 91, 60, 0x3A3A3E).pieno(88, 51, 92, 54, 0x3A3A3E);
			case 2 -> d.pieno(80, 57, 100, 66, 0x3A4A5A).scritta(90, 58, "***", 0xF4F2EA).cornice(86, 51, 94, 57, 0x3A4A5A);
			case 3 -> d.pieno(84, 50, 96, 69, 0x1E2024).pieno(85, 52, 95, 66, 0x7FB8C8).pieno(86, 54, 92, 56, 0xFFFFFF).pieno(88, 58, 94, 60, 0xF4B93E).pieno(86, 62, 91, 64, 0xFFFFFF);
			case 4 -> d.scritta(82, 50, "AH", 0xD8573C).scritta(97, 50, "AH", 0xD8573C).scritta(90, 60, "AH", 0xD8573C);
			default -> {
				tondo(d, 82, 65, 4, 0x26262A);
				tondo(d, 99, 65, 4, 0x26262A);
				d.poligono(0x3F7F86, 80, 60, 88, 60, 92, 63, 97, 54, 100, 54, 101, 61, 92, 65, 84, 64).pieno(83, 57, 92, 60, 0x3A3A3E);
			}
		}
		if (way >= 0) {
			d.pieno(112, 44, 132, 57, ink).poligono(ink, 126, 56, 132, 62, 131, 54).scritta(122, 50, "NO", 0x25362F);
		}
		return d;
	}
}
