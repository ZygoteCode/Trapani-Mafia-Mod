package it.trapanimafia.ombre;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import net.minecraft.network.chat.Component;

/** What one reads on such an evening (phase 30 [DD-7]): somebody speaks low, three ways of saying no, and at the levels where one may, one of saying yes. Then what comes of a no: something good, every time. Pure. */
final class PaginaSerata {
	static final String T = "trapani_mafia.ombre.serata.";
	/** How many ways there are of putting it. */
	static final int FRASI = 4;

	private PaginaSerata() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(T + key, args);
	}

	/**
	 * @param who    who speaks, {@code phrase} how; {@code again} whether they have come looking for one
	 * @param called the name of the thing where one may say yes to it, null where one may not: then nobody names it
	 */
	static Pagina offerta(String who, int phrase, boolean again, String called) {
		Pagina.Penna w = new Pagina.Penna().titolo(t("titolo", who)).disegno(lungomare(false)).testo(t((again ? "ancora." : "dice.") + Math.floorMod(phrase, again ? 2 : FRASI), who));
		if (called != null) {
			w.piccolo(t("nome", called));
		}
		for (Serata.No n : Serata.No.values()) {
			w.tasto(t((again ? "no_ancora." : "no.") + n.id()), "serata:no/" + n.id());
		}
		if (called != null) {
			w.riga().tasto(t(again ? "si_ancora" : "si"), "serata:si");
		}
		return w.pagina("serata");
	}

	/** What comes of a no. */
	static Pagina dopo(String who, Serata.No how, int said) {
		return new Pagina.Penna().titolo(t("dopo.titolo")).disegno(lungomare(true)).testo(t("dopo." + how.id(), who)).riga().buono(t("dopo.fiducia", who)).buono(t("dopo.fermo")).piccolo(t(said == 1 ? "dopo.quanti.uno" : "dopo.quanti", said)).pagina("serata");
	}

	/** The sea front at night: a lamp, a bench, some people who laugh farther on, two who speak apart; afterwards the two sit and look at the sea. Whoever offers keeps a hand in a pocket: one sees nothing. */
	static Disegno lungomare(boolean after) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(78).pieno(0, 0, w, 78, 0x101A30).pieno(0, 14, w, 30, 0x16223C).pieno(0, 26, w, 40, 0x1D2C4A);
		for (int k = 0; k < 13; k++) { // stars
			int x = (k * 53 + 9) % 176, y = 2 + k * 17 % 20;
			d.pieno(x, y, x + 1, y + 1, k % 3 == 0 ? 0xD8DEEC : 0x7D89A4);
		}
		d.poligono(0x0E1626, 0, 40, 8, 36, 20, 33, 31, 35, 44, 38, 56, 40).poligono(0x101A2C, 120, 40, 132, 36, 143, 32, 152, 35, 168, 38, w, 40); // the islands
		d.pieno(0, 40, w, 56, 0x14243E);
		for (int k = 0; k < 7; k++) { // the light of the moon on the water
			d.pieno(70 + k * 3 % 7 - k, 41 + 2 * k, 82 + k + k * 5 % 6, 42 + 2 * k, k % 2 == 0 ? 0x8FA0B8 : 0x5B6C88);
		}
		d.poligono(0xEDE8CF, 74, 8, 78, 7, 82, 9, 84, 13, 82, 17, 78, 19, 74, 18, 78, 15, 78, 11); // the moon
		d.pieno(0, 54, w, 58, 0x8D8674).pieno(0, 57, w, 58, 0x5E594D).pieno(0, 58, w, 78, 0x3C3E46);
		for (int k = 0; k < 8; k++) { // the slabs
			d.linea(0x33353C, 24 * k + 4, 58, 24 * k - 10, 78);
		}
		d.poligono(0x57503C, 150, 20, 118, 78, w, 78, 160, 20).pieno(154, 14, 157, 74, 0x1C2620).pieno(148, 12, 163, 14, 0x1C2620).pieno(151, 14, 160, 20, 0xFBE7A6).pieno(151, 73, 160, 76, 0x1C2620); // the lamp and its light
		gente(d, 22, 65, 24, 0x5E4A5E, 0x2C2E3A, 0x2A1C14); // all of them grown up
		gente(d, 34, 66, 24, 0x6A5638, 0x23303C, 0x5A3A20);
		gente(d, 45, 65, 25, 0x35506A, 0x2E2A32, 0x1C1410);
		if (after) {
			panchina(d, 88, 70);
			seduto(d, 100, 70, 0xA8503A, 0x2A1C14);
			seduto(d, 116, 70, 0x3F6A78, 0x4A2E1A);
			return d;
		}
		panchina(d, 70, 68);
		gente(d, 118, 76, 34, 0xA8503A, 0x23283A, 0x2A1C14);
		d.pieno(111, 56, 114, 63, 0x8C4230).pieno(112, 62, 115, 65, 0x23283A); // that hand is in a pocket
		gente(d, 134, 76, 33, 0x3F6A78, 0x2C3038, 0x4A2E1A);
		return d.pieno(125, 47, 128, 48, 0xE0B08C); // a word in one's ear
	}

	private static Disegno panchina(Disegno d, int x, int y) {
		return d.pieno(x, y - 6, x + 42, y - 4, 0x7A5432).pieno(x, y - 12, x + 42, y - 10, 0x6A4828).pieno(x + 3, y - 12, x + 5, y + 2, 0x22262A).pieno(x + 37, y - 12, x + 39, y + 2, 0x22262A);
	}

	/** Somebody standing, as one sees them at night. */
	private static Disegno gente(Disegno d, int x, int ground, int high, int shirt, int trousers, int hair) {
		int head = Math.max(3, high / 5), wide = Math.max(4, high / 4);
		return d.pieno(x - wide / 2 + 1, ground - high * 9 / 20, x + wide / 2, ground, trousers).pieno(x - wide / 2, ground - high + head, x + wide / 2 + 1, ground - high * 9 / 20 + 1, shirt).pieno(x - head / 2, ground - high, x + head / 2 + 1, ground - high + head, 0xC98F6A)
				.pieno(x - head / 2, ground - high, x + head / 2 + 1, ground - high + Math.max(1, head / 3), hair);
	}

	/** Somebody who sits on the bench and looks at the sea: from behind. */
	private static void seduto(Disegno d, int x, int y, int shirt, int hair) {
		d.pieno(x - 5, y - 19, x + 6, y - 5, shirt).pieno(x - 3, y - 27, x + 4, y - 19, hair).pieno(x - 7, y - 17, x - 5, y - 8, shirt).pieno(x + 6, y - 17, x + 8, y - 8, shirt);
	}
}
