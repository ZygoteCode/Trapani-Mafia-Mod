package it.trapanimafia.armi;

import it.trapanimafia.armi.Documenti.Carta;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.compra.Disegno;

/** The papers as one sees them on the phone and on the counter (phase 29 [AR-4]): a card with who it belongs to, its number, until when, the stamp. Drawings of ours: they say what they are and look like no real one. Pure. */
final class Tessere {
	private static final int CARTA = 0xF4EFDE, INCHIOSTRO = 0x3A3A34, RIGA = 0xB9B29A, TIMBRO = 0xB23A30, ORO = 0xC9A24A;

	private Tessere() {
	}

	private static int colore(Documento d) {
		return switch (d) {
			case PORTO_CACCIA, ABILITAZIONE, TESSERINO -> 0x4E7A3E;
			case PORTO_SPORTIVO, TESSERA, MANEGGIO, NULLA_OSTA -> 0x34588A;
			case CERTIFICATO_MEDICO -> 0x3E8FB0;
			case ASSICURAZIONE -> 0x2C8A4B;
			case TRASPORTO -> 0xB0607E;
			case DECRETO_GUARDIA -> 0x68767F;
		};
	}

	/** What is written across the top, as an office writes it. */
	private static String testata(Documento d) {
		return switch (d) {
			case ABILITAZIONE -> "ABILITAZIONE VENATORIA";
			case CERTIFICATO_MEDICO -> "CERTIFICATO MEDICO";
			case PORTO_CACCIA -> "PORTO DI FUCILE - CACCIA";
			case PORTO_SPORTIVO -> "PORTO DI FUCILE - TIRO";
			case NULLA_OSTA -> "NULLA OSTA ALL'ACQUISTO";
			case MANEGGIO -> "IDONEITA' AL MANEGGIO";
			case TESSERA -> "TIRO A SEGNO - SOCIO";
			case TESSERINO -> "TESSERINO VENATORIO";
			case ASSICURAZIONE -> "POLIZZA";
			case TRASPORTO -> "CARTA DI TRASPORTO";
			case DECRETO_GUARDIA -> "GUARDIA GIURATA - DECRETO";
		};
	}

	/**
	 * A card.
	 *
	 * @param name whose it is; its letters also say what the photograph looks like
	 */
	static Disegno di(Documento what, Carta c, String name, long day) {
		int ink = colore(what);
		Disegno d = new Disegno(96);
		d.pieno(4, 4, 178, 94, 0x9A937C).pieno(2, 2, 176, 92, CARTA).cornice(2, 2, 176, 92, ink).pieno(2, 2, 176, 18, ink).parola(8, 10, testata(what), 0xF8F4E6);
		foto(d, 10, 26, name);
		d.parola(52, 30, breve(name), INCHIOSTRO).linea(RIGA, 52, 36, 168, 36);
		d.parola(52, 45, "N. " + c.numero(), INCHIOSTRO).linea(RIGA, 52, 51, 168, 51);
		d.parola(52, 60, "dal " + data(c.dal()), INCHIOSTRO).linea(RIGA, 52, 66, 168, 66);
		d.parola(52, 75, c.perSempre() ? "senza scadenza" : "al " + data(c.al() - 1), !c.perSempre() && day >= c.al() ? TIMBRO : INCHIOSTRO);
		if (what == Documento.TESSERINO) { // the boxes of the days
			for (int k = 0; k < 12; k++) {
				d.cornice(119 + k % 6 * 9, 70 + k / 6 * 9, 126 + k % 6 * 9, 77 + k / 6 * 9, ink);
			}
		} else {
			cerchio(d, 150, 70, 15, TIMBRO);
			cerchio(d, 150, 70, 11, TIMBRO);
			d.scritta(150, 70, "TP", TIMBRO);
		}
		if (day < c.sospesa()) {
			d.linea(TIMBRO, 20, 84, 160, 24).linea(TIMBRO, 20, 85, 160, 25).scritta(90, 50, "SOSPESO", TIMBRO);
		}
		return d;
	}

	/** Day and year of the city, as a card has them. */
	private static String data(long day) {
		return "g. " + (CityCalendar.cycleDay(day) + 1) + " anno " + (Math.floorDiv(day, CityCalendar.CYCLE) + 1);
	}

	private static String breve(String name) {
		return name.length() <= 20 ? name : name.substring(0, 19) + ".";
	}

	private static void foto(Disegno d, int x, int y, String name) {
		int seed = Math.floorMod(name.hashCode(), 9973);
		int[] hair = {0x2E211A, 0x4A3222, 0x6E5036, 0x8C8A84}, skin = {0xE4BB96, 0xD6A67E, 0xC08E66}, shirt = {0x3E5A7A, 0x6A7A4A, 0x7A4A3E, 0x4A4E56};
		d.pieno(x, y, x + 34, y + 44, 0xC9D8DE).cornice(x, y, x + 34, y + 44, 0x8C9AA2);
		d.pieno(x + 6, y + 34, x + 28, y + 43, shirt[seed % 4]).pieno(x + 13, y + 28, x + 21, y + 35, skin[seed / 4 % 3]).pieno(x + 9, y + 12, x + 25, y + 30, skin[seed / 4 % 3]).pieno(x + 8, y + 8, x + 26, y + 15, hair[seed / 12 % 4]);
		d.pieno(x + 12, y + 19, x + 15, y + 21, 0x2A2A2A).pieno(x + 19, y + 19, x + 22, y + 21, 0x2A2A2A).pieno(x + 14, y + 25, x + 20, y + 26, 0x9A5A4A);
	}

	private static void cerchio(Disegno d, int cx, int cy, int r, int ink) {
		int n = 16;
		int[] p = new int[n * 2 + 2];
		for (int k = 0; k <= n; k++) {
			p[2 * k] = cx + (int) Math.round(Math.cos(2 * Math.PI * k / n) * r);
			p[2 * k + 1] = cy + (int) Math.round(Math.sin(2 * Math.PI * k / n) * r);
		}
		d.linea(ink, p);
	}
}
