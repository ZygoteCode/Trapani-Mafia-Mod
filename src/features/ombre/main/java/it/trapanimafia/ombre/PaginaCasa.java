package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What those at home do (phase 30 [DD-10]): a question, a door, a table with everybody round it. There is no wrong answer, and after each of them there is a hand. Pure. */
final class PaginaCasa {
	static final String T = "trapani_mafia.ombre.casa.";
	/** How many speak at the table, one after the other. */
	static final int VOCI = 4;

	private PaginaCasa() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/** She asks. {@code said} what one has answered: -1 nothing yet, 0 the truth, 1 that all is well. */
	static Pagina chiede(int said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("chiede.titolo")).disegno(cucina()).testo(t("chiede.testo"));
		if (said < 0) {
			w.tasto(t("chiede.vero"), "casa_ombre:vero").tasto(t("chiede.bene"), "casa_ombre:bene");
		} else {
			w.riga().testo(t("chiede.risposta." + said));
			aiuto(w);
		}
		return w.pagina("casa_ombre");
	}

	/** She is at the door. */
	static Pagina porta(int said) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("porta.titolo")).disegno(portone()).testo(t("porta.testo"));
		if (said < 0) {
			w.tasto(t("porta.sali"), "casa_ombre:vero").tasto(t("porta.no"), "casa_ombre:bene");
		} else {
			w.riga().testo(t("porta.risposta." + said));
			aiuto(w);
		}
		return w.pagina("casa_ombre/porta");
	}

	/** The table: {@code voice} who has spoken so far; when all have, one stays or goes. {@code said} 0 stayed, 1 gone, -1 not yet; without a father it is an uncle who speaks for him. */
	static Pagina tavola(int voice, int said, String friend, boolean father) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("tavola.titolo")).disegno(tavola(Math.min(voice, VOCI - 1), said == 1));
		if (said >= 0) {
			w.testo(t("tavola.risposta." + said));
			aiuto(w);
			return w.pagina("casa_ombre/tavola");
		}
		w.testo(voice == VOCI - 1 && !friend.isEmpty() ? t("tavola.voce.amico", friend) : t("tavola.voce." + (voice == 1 && !father ? "zio" : Integer.toString(Math.min(voice, VOCI - 1)))));
		if (voice < VOCI - 1) {
			w.tasto(t("tavola.ascolta"), "casa_ombre:avanti");
		} else {
			w.tasto(t("tavola.resto"), "casa_ombre:resto");
		}
		return w.tasto(t("tavola.via"), "casa_ombre:via").pagina("casa_ombre/tavola");
	}

	private static void aiuto(Pagina.Penna w) {
		w.riga().piccolo(t("aiuto"));
	}

	/** The kitchen by night: the lamp over the table, the telephone, a cup. */
	private static Disegno cucina() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0x3A4A4E).pieno(0, 40, w, 74, 0x33403F);
		for (int k = 0; k < 15; k++) { // tiles
			d.linea(0x445559, 12 * k, 14, 12 * k, 40);
		}
		d.linea(0x445559, 0, 14, w, 14).linea(0x445559, 0, 27, w, 27).pieno(8, 12, 46, 36, 0x18202E).cornice(8, 12, 45, 35, 0xE6DCC2).linea(0xE6DCC2, 27, 12, 27, 35).pieno(33, 17, 36, 20, 0xF0EAD0); // a window, the moon
		d.poligono(0x6E7A5A, 92, 14, 40, 74, 150, 74, 98, 14).pieno(94, 0, 96, 9, 0x22282A).poligono(0xD98B3A, 86, 9, 104, 9, 110, 16, 80, 16).pieno(88, 16, 102, 18, 0xFFF0B8); // the lamp
		d.poligono(0xA8713E, 30, 52, 160, 52, 172, 66, 18, 66).pieno(18, 66, 172, 70, 0x86582E); // the table
		d.poligono(0xE9DFC8, 44, 54, 78, 54, 76, 63, 38, 63).pieno(52, 50, 62, 57, 0xF6F2E6).pieno(54, 50, 60, 52, 0x4A2A14).pieno(62, 52, 65, 55, 0xF6F2E6); // a cloth, a cup
		d.poligono(0x14181C, 104, 57, 116, 56, 118, 63, 105, 64).poligono(0x9FD4E8, 106, 58, 115, 57, 116, 62, 107, 63); // the telephone, lit
		// her hands round it, her shawl
		d.poligono(0x7A2E3A, 118, 40, 150, 40, 158, 60, 124, 60).poligono(0x8E3A46, 122, 40, 134, 30, 146, 40).pieno(129, 22, 141, 34, 0xD0A07C).poligono(0x9A9690, 127, 27, 128, 20, 135, 17, 142, 20, 143, 28, 140, 23, 131, 23).poligono(0xD0A07C, 118, 56, 126, 55, 127, 60, 117, 61);
		return d.pieno(132, 27, 134, 28, 0x2A1A14).pieno(137, 27, 139, 28, 0x2A1A14).linea(0x9A5A4A, 133, 31, 137, 31);
	}

	/** The front door in the evening, she with a covered dish. */
	private static Disegno portone() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(76).pieno(0, 0, w, 76, 0x5C4A40).pieno(0, 0, w, 76, 0x6E5A4A);
		for (int k = 0; k < 5; k++) { // blocks of tufa
			d.linea(0x604E40, 0, 14 * k + 8, w, 14 * k + 8);
			for (int j = 0; j < 7; j++) {
				d.linea(0x604E40, 28 * j + k % 2 * 14, 14 * k - 6, 28 * j + k % 2 * 14, 14 * k + 8);
			}
		}
		d.pieno(52, 8, 112, 70, 0xD8C49A).pieno(57, 13, 107, 70, 0x3A2416).linea(0x22140C, 82, 13, 82, 70).cornice(61, 18, 78, 40, 0x52341E).cornice(86, 18, 103, 40, 0x52341E).cornice(61, 45, 78, 65, 0x52341E).cornice(86, 45, 103, 65, 0x52341E).pieno(79, 42, 81, 46, 0xD8A83C).pieno(84, 42, 86, 46, 0xD8A83C);
		d.pieno(120, 30, 128, 44, 0xB9A982);
		for (int k = 0; k < 4; k++) { // the bells, one of them lit
			d.pieno(122, 32 + 3 * k, 126, 34 + 3 * k, k == 1 ? 0xFBE28A : 0x6A6252);
		}
		d.pieno(0, 70, w, 76, 0x3E3C40).poligono(0xE8C98A, 30, 0, 38, 0, 44, 8, 24, 8).pieno(30, 8, 38, 12, 0xFFF2C4).poligono(0x86705A, 28, 12, 40, 12, 66, 70, 4, 70); // a lamp in the street
		int x = 38;
		d.pieno(x - 5, 50, x + 6, 72, 0x2E2A36).pieno(x - 8, 32, x + 9, 54, 0x7A2E3A).pieno(x - 5, 20, x + 6, 32, 0xD0A07C).poligono(0x9A9690, x - 6, 28, x - 6, 19, x, 16, x + 7, 19, x + 7, 28, x + 5, 22, x - 4, 22);
		d.poligono(0xF4F0E4, x - 7, 42, x + 14, 42, x + 12, 47, x - 5, 47).poligono(0x5A86A8, x - 5, 42, x - 1, 38, x + 8, 38, x + 12, 42).pieno(x + 3, 36, x + 5, 38, 0x3E6A8C); // the dish under a cloth
		return d;
	}

	/** The table from its head: the plates, those who are there, one's own chair; the one who speaks leans into the light. */
	private static Disegno tavola(int speaks, boolean gone) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(84).pieno(0, 0, w, 84, 0x3C332E).pieno(0, 0, w, 40, 0x4A3E36).pieno(16, 6, 40, 26, 0x6A4E32).pieno(18, 8, 38, 24, 0x8FA8A8).poligono(0x5E8A9A, 18, 24, 18, 18, 25, 14, 31, 19, 38, 15, 38, 24).pieno(142, 8, 162, 30, 0x5A422E).pieno(145, 11, 159, 27, 0xEDE4CE); // a picture of the sea, a calendar
		for (int k = 0; k < 3; k++) {
			d.pieno(147, 15 + 4 * k, 157, 16 + 4 * k, 0xB8AE98);
		}
		d.poligono(0x6A5A44, 88, 0, 92, 0, 142, 84, 38, 84).pieno(89, 0, 91, 6, 0x1E1A18).poligono(0xC8743A, 80, 6, 100, 6, 108, 14, 72, 14).pieno(82, 14, 98, 16, 0xFFEFB4);
		int[][] people = {{34, 44, 0x7A2E3A, 0x9A9690}, {146, 44, 0x3E4A5A, 0x6E6A66}, {60, 34, 0x4E7A5A, 0x2E1C12}, {120, 34, 0x9A6A32, 0x3A2416}};
		for (int k = 0; k < people.length; k++) {
			int[] q = people[k];
			boolean on = k == speaks && !gone;
			int up = on ? 2 : 0, skin = on ? 0xE2B08A : 0xB48664;
			d.poligono(q[2], q[0] - 12, q[1] + 26, q[0] - 10, q[1] + 6 - up, q[0] - 4, q[1] + 1 - up, q[0] + 4, q[1] + 1 - up, q[0] + 10, q[1] + 6 - up, q[0] + 12, q[1] + 26).pieno(q[0] - 5, q[1] - 11 - up, q[0] + 6, q[1] + 2 - up, skin)
					.poligono(q[3], q[0] - 6, q[1] - 4 - up, q[0] - 6, q[1] - 12 - up, q[0], q[1] - 15 - up, q[0] + 7, q[1] - 12 - up, q[0] + 7, q[1] - 4 - up, q[0] + 5, q[1] - 9 - up, q[0] - 4, q[1] - 9 - up);
			d.pieno(q[0] - 3, q[1] - 6 - up, q[0] - 1, q[1] - 5 - up, 0x241610).pieno(q[0] + 2, q[1] - 6 - up, q[0] + 4, q[1] - 5 - up, 0x241610);
			if (on) {
				d.pieno(q[0] - 1, q[1] - 2 - up, q[0] + 3, q[1] - 1 - up, 0x8A4A3E);
			}
		}
		d.poligono(0xEFE8D8, 44, 48, 136, 48, 164, 74, 16, 74).poligono(0xD9D0BC, 16, 74, 164, 74, 162, 78, 18, 78); // the cloth
		for (int[] q : new int[][] {{50, 60}, {130, 60}, {68, 53}, {112, 53}, {90, 69}}) {
			d.poligono(0xC4BAA4, q[0] - 9, q[1], q[0] - 6, q[1] - 3, q[0] + 6, q[1] - 3, q[0] + 9, q[1], q[0] + 6, q[1] + 3, q[0] - 6, q[1] + 3).poligono(0xD98A3A, q[0] - 5, q[1], q[0] - 3, q[1] - 2, q[0] + 3, q[1] - 2, q[0] + 5, q[1], q[0] + 3, q[1] + 1, q[0] - 3, q[1] + 1);
		}
		d.pieno(84, 50, 96, 60, 0xB8D4DC).pieno(86, 46, 94, 50, 0xB8D4DC).pieno(84, 56, 96, 60, 0x8FB4C4); // a jug of water
		d.pieno(76, 74, 104, 84, 0x5A3C22).pieno(78, 72, 102, 75, 0x7A5432); // one's own chair, pushed back when one has gone
		return gone ? d.poligono(0x5A3C22, 118, 70, 136, 66, 140, 84, 122, 84).pieno(76, 72, 104, 84, 0x3C332E) : d;
	}
}
