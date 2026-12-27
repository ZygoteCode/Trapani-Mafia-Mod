package it.trapanimafia.armi;

import it.trapanimafia.armi.Riscatto.Passo;
import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.residents.gen.NameBank;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/** The pages of the story of the room (phase 29 [AR-46]): what he asks and what one may say, the form for the town, the first cup. Pure. */
final class PaginaRiscatto {
	private PaginaRiscatto() {
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(Elio.T + key, args);
	}

	/** Something he asks, three things one may say. {@code wrong} the one that has just been said, or -1: then what came of it is written over the others. */
	static Pagina domanda(Riscatto r, int wrong) {
		String key = r.domande();
		boolean form = r.passo() == Passo.COMUNE;
		Pagina.Penna w = new Pagina.Penna().titolo(t(r.passo().id() + ".titolo", r.nome())).disegno(form ? modulo() : r.passo() == Passo.SERA ? sera() : cancello(r.passo() == Passo.STANZA));
		if (r.passo() == Passo.REGOLE) {
			w.piccolo(t("regole.quante", r.domanda() + 1, Riscatto.DOMANDE));
		}
		w.testo(t(key + ".testo", r.nome()));
		if (wrong >= 0) {
			w.avviso(t(key + ".no." + wrong, r.nome()));
		}
		for (int k : r.ordine()) {
			if (k != wrong) {
				w.tasto(t(key + ".r." + k), "riscatto:r" + k);
			}
		}
		return w.pagina("riscatto");
	}

	/** The gate of the section from outside, late in the afternoon: somebody leans on it; with {@code boys} two smaller ones beside him. */
	private static Disegno cancello(boolean boys) {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 44, 0xF2C893).pieno(0, 0, w, 16, 0xE7A973).poligono(0x7F8B62, 0, 44, 0, 30, 38, 24, 84, 32, 130, 22, w, 31, w, 44).pieno(0, 44, w, 74, 0xC9B48A);
		d.pieno(52, 24, 128, 46, 0xF0E4CC).pieno(50, 21, 130, 25, 0xA9553A).pieno(82, 32, 98, 46, 0x7A4E30).pieno(60, 30, 72, 40, 0x86B0C4).pieno(108, 30, 120, 40, 0x86B0C4); // the house of the section
		d.poligono(0xD9C79C, 84, 46, 96, 46, 116, 74, 60, 74);
		for (int k = 0; k <= 22; k++) { // its bars
			int x = 4 + 8 * k;
			d.linea(0x3E5A4A, x, 27, x, 66).pieno(x - 1, 25, x + 1, 27, 0x3E5A4A);
		}
		d.pieno(0, 33, w, 35, 0x3E5A4A).pieno(0, 59, w, 61, 0x3E5A4A).pieno(28, 20, 33, 74, 0xE8DCC2).pieno(150, 20, 155, 74, 0xE8DCC2);
		ragazzo(d, 134, 74, 34, 0x35527A, 0x2A2F3A);
		if (boys) {
			ragazzo(d, 112, 74, 25, 0xC2503C, 0x39465A);
			ragazzo(d, 98, 74, 23, 0x5E8E4E, 0x4A3C30);
		}
		return d;
	}

	/** Somebody seen from behind. */
	private static void ragazzo(Disegno d, int x, int ground, int high, int shirt, int trousers) {
		int head = high / 4, wide = high / 3;
		d.pieno(x - wide / 2 + 1, ground - high / 2, x + wide / 2 - 1, ground, trousers).pieno(x - wide / 2, ground - high + head, x + wide / 2, ground - high / 2 + 1, shirt).pieno(x - head / 2, ground - high, x + head / 2 + 1, ground - high + head, 0x3A2618)
				.pieno(x - wide / 2 - 2, ground - high + head + 1, x - wide / 2, ground - high / 2 - 1, shirt).pieno(x + wide / 2, ground - high + head + 1, x + wide / 2 + 2, ground - high / 2 - 1, shirt).linea(0x1E222A, x, ground - high / 2 + 2, x, ground);
	}

	/** The form of the town: lines, boxes, a place for the stamp. */
	private static Disegno modulo() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(66).pieno(0, 0, w, 66, 0x6E5236).pieno(18, 4, w - 18, 66, 0xFBF8EE).pieno(22, 6, w - 14, 66, 0xFFFDF6).pieno(26, 9, 36, 18, 0x9A2F2A).pieno(28, 11, 34, 16, 0xE9C15A);
		d.pieno(40, 10, 120, 12, 0x3A3F46).pieno(40, 15, 96, 16, 0x9AA0A6);
		for (int k = 0; k < 5; k++) {
			d.pieno(26, 24 + 8 * k, 58, 26 + 8 * k, 0x6A7078).pieno(64, 26 + 8 * k, 138, 27 + 8 * k, 0xC4C8CC);
		}
		d.cornice(118, 36, 156, 58, 0xB8BCC0).linea(0x8AA2C8, 122, 52, 130, 42, 136, 50, 144, 40, 152, 48);
		return d.pieno(150, 0, 156, 14, 0x2C5AA0).poligono(0x1E2228, 150, 14, 156, 14, 153, 20); // the pen
	}

	/** The door of the room on an evening: a lamp, light under the door, somebody with his telephone. */
	private static Disegno sera() {
		int w = Disegno.LARGO;
		Disegno d = new Disegno(74).pieno(0, 0, w, 74, 0x1B2338).pieno(20, 6, w - 20, 62, 0x6B5A4C).pieno(0, 62, w, 74, 0x2C303A).pieno(66, 22, 100, 62, 0x3F4C40).cornice(66, 22, 99, 61, 0x232B24).linea(0x232B24, 83, 22, 83, 61).pieno(66, 60, 100, 62, 0xF6D98A).pieno(68, 24, 98, 30, 0xF0D08A);
		d.poligono(0x8C7650, 128, 14, 104, 62, 156, 62).pieno(124, 9, 134, 14, 0xF8E4A8).linea(0x20242C, 129, 9, 129, 4, 146, 4).pieno(30, 26, 48, 44, 0x20283A).cornice(30, 26, 47, 43, 0x9A8468);
		ragazzo(d, 116, 70, 36, 0x35527A, 0x242934);
		return d.pieno(121, 47, 125, 52, 0xBFE4F4).pieno(120, 46, 126, 47, 0x7FB4CC);
	}

	/** One of the young with what they have done at the first tournament. */
	record Ragazzo(String nome, int punti, int frecce) {
	}

	/** Who was there, by their points; the cup goes to somebody else: to who has picked up most arrows. Pure. */
	static List<Ragazzo> torneo(long seed) {
		SplittableRandom rng = new SplittableRandom(seed);
		List<Ragazzo> out = new ArrayList<>();
		for (int k = 0; k < 6; k++) {
			String name;
			do {
				name = NameBank.firstName(k % 2 == 0, 12, rng);
			} while (contiene(out, name));
			out.add(new Ragazzo(name, 26 - 3 * k - rng.nextInt(3), 6 + rng.nextInt(9)));
		}
		Ragazzo last = out.get(3);
		out.set(3, new Ragazzo(last.nome, last.punti, 31 + rng.nextInt(12)));
		out.sort(Comparator.comparingInt(Ragazzo::punti).reversed());
		return out;
	}

	private static boolean contiene(List<Ragazzo> all, String name) {
		return all.stream().anyMatch(r -> r.nome.equals(name));
	}

	static Ragazzo vince(List<Ragazzo> all) {
		return all.stream().max(Comparator.comparingInt(Ragazzo::frecce)).orElseThrow();
	}

	/** The sheet on the wall on the day of the first cup. */
	static Pagina coppa(Riscatto r, long seed) {
		List<Ragazzo> all = torneo(seed);
		int w = Disegno.LARGO, x = w / 2;
		Disegno d = new Disegno(64).pieno(0, 0, w, 64, 0xF3E7CC);
		for (int k = 0; k < 15; k++) { // little flags on a string
			int a = k * 13 - 2;
			d.poligono(new int[] {0xD2402F, 0xF0B93A, 0x3F78B8, 0x5E8E4E}[k % 4], a, 4 + Math.abs(7 - k) / 2, a + 9, 4 + Math.abs(7 - k) / 2, a + 4, 15 + Math.abs(7 - k) / 2);
		}
		d.pieno(x - 19, 54, x + 19, 64, 0xE8E2D4).pieno(x - 22, 52, x + 22, 55, 0xCFC6B4).pieno(x - 9, 47, x + 9, 52, 0x6A4326).pieno(x - 3, 39, x + 3, 47, 0xE0AA2E).pieno(x - 6, 42, x + 6, 44, 0xF2C94E)
				.poligono(0xF2C94E, x - 16, 18, x + 16, 18, x + 11, 36, x + 5, 40, x - 5, 40, x - 11, 36).pieno(x - 17, 16, x + 17, 19, 0xFBE08A).poligono(0xFFF0B8, x - 11, 20, x - 6, 20, x - 5, 34, x - 8, 34)
				.linea(0xE0AA2E, x - 16, 21, x - 23, 23, x - 22, 31, x - 12, 33).linea(0xE0AA2E, x + 16, 21, x + 23, 23, x + 22, 31, x + 12, 33).poligono(0xC8433A, x - 4, 40, x + 5, 40, x + 8, 51, x + 3, 48, x, 51, x - 3, 48, x - 7, 51);
		Pagina.Penna page = new Pagina.Penna().titolo(t("coppa.titolo")).disegno(d);
		for (Ragazzo one : all) {
			page.dato(Component.literal(one.nome), t("coppa.punti", one.punti));
		}
		Ragazzo first = vince(all);
		return page.riga().buono(t("coppa.vince", first.nome, first.frecce)).testo(t("coppa.testo." + (r.ascolto() == 2 ? 1 : 0), r.nome())).piccolo(t("coppa.nota")).pagina("riscatto/coppa");
	}
}
