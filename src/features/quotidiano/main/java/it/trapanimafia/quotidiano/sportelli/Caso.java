package it.trapanimafia.quotidiano.sportelli;

import it.trapanimafia.realestate.compra.Disegno;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.world.gen.CityHash;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/**
 * Somebody on the other side of the glass, seen by who is behind it (phase 32 [AD-64]): a form, an identity card, today's date. One looks: is it signed, is the stamp there, do the names agree, is the card still good, is it the right
 * window? Pure.
 *
 * @param pratica what they want; those from the fourth on are done elsewhere
 * @param nome    the name on the form, {@code altro} that on the card
 * @param scade   the day and the month the card expires, {@code giorni} in how many days from today (below nought: it has)
 */
record Caso(int pratica, String nome, String altro, boolean firma, boolean bollo, int giorni, Errore errore) {
	enum Errore {
		NESSUNO, FIRMA, BOLLO, NOME, SCADUTO, SPORTELLO;

		String key() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	static final int PRATICHE = 4, ALTROVE = 3;
	private static final List<String> NOMI = List.of("Rosalia", "Vito", "Caterina", "Nino", "Pina", "Salvo", "Giusy", "Enzo", "Ninfa", "Peppe", "Lina", "Gaspare"), COGNOMI = List.of("Alestra", "Angileri", "Barbera", "Barraco", "Bica", "Burgarella", "Canino", "Ciaravino",
			"Fodale", "Garaffa", "Giurlanda", "Venza");

	/** The one of a morning: about two in five have nothing wrong. */
	static Caso di(long seed, int n) {
		long h = CityHash.mix(seed * 0x9E3779B97F4A7C15L + n * 6_151L);
		int roll = (int) Math.floorMod(h, 100L);
		Errore e = roll < 38 ? Errore.NESSUNO : roll < 52 ? Errore.FIRMA : roll < 66 ? Errore.BOLLO : roll < 78 ? Errore.NOME : roll < 90 ? Errore.SCADUTO : Errore.SPORTELLO;
		int a = (int) Math.floorMod(h >>> 9, (long) NOMI.size()), b = (int) Math.floorMod(h >>> 17, (long) COGNOMI.size());
		String name = NOMI.get(a) + " " + COGNOMI.get(b);
		String other = e == Errore.NOME ? NOMI.get(a) + " " + COGNOMI.get((b + 1 + (int) Math.floorMod(h >>> 25, COGNOMI.size() - 1L)) % COGNOMI.size()) : name;
		int kind = e == Errore.SPORTELLO ? PRATICHE + (int) Math.floorMod(h >>> 33, (long) ALTROVE) : (int) Math.floorMod(h >>> 33, (long) PRATICHE);
		int left = e == Errore.SCADUTO ? -1 - (int) Math.floorMod(h >>> 41, 5L) : 3 + (int) Math.floorMod(h >>> 41, 90L);
		return new Caso(kind, name, other, e != Errore.FIRMA, e != Errore.BOLLO, left, e);
	}

	/** What is on the desk, as {@code day} writes a date. Pure. */
	Pagina pagina(int n, int many, String today, String until, String said) {
		int w = Disegno.LARGO;
		String t = "trapani_mafia.vetro.";
		Disegno d = new Disegno(104).pieno(0, 0, w, 104, 0x9A7B55).pieno(4, 4, 104, 100, 0xFDFBF3).pieno(110, 24, 176, 68, 0xDCEBF1).cornice(110, 24, 176, 68, 0x2C6E8C).pieno(110, 24, 176, 32, 0x2C6E8C);
		d.pieno(110, 4, 176, 20, 0xF2D88A).parola(114, 9, today, 0x24262B); // the calendar
		d.pieno(9, 9, 60, 16, 0x24262B);
		d.parola(9, 24, nome, 0x24262B);
		for (int k = 0; k < 4; k++) {
			d.pieno(9, 40 + 8 * k, 96 - 11 * (k % 3), 42 + 8 * k, 0xB9B3A2);
		}
		d.linea(0x8A8F98, 9, 92, 58, 92);
		if (firma) {
			d.linea(0x1F3F8C, 12, 89, 18, 80, 22, 90, 28, 82, 34, 90, 40, 84, 52, 88);
		}
		d.cornice(72, 72, 98, 96, 0xB9B3A2);
		if (bollo) {
			d.pieno(74, 74, 96, 94, 0xC2697E).cornice(76, 76, 94, 92, 0xFFFFFF).parola(78, 81, "16€", 0xFFFFFF);
		}
		d.pieno(114, 36, 128, 54, 0xD6A07A).pieno(113, 34, 129, 40, 0x4A2E1E).parola(132, 37, altro.substring(0, altro.indexOf(' ')), 0x24262B).parola(132, 46, altro.substring(altro.indexOf(' ') + 1), 0x24262B);
		d.parola(114, 58, "→ " + until, 0x24262B);
		Pagina.Penna p = new Pagina.Penna().titolo(Component.translatable(t + "titolo", n + 1, many)).disegno(d).testo(Component.translatable(t + "pratica." + pratica));
		if (said != null) {
			p.piccolo(Component.translatable(said));
		}
		for (Errore e : Errore.values()) {
			p.tasto(Component.translatable(t + "tasto." + e.key()), DietroIlVetro.KIND + ":" + e.key());
		}
		return p.pagina("vetro");
	}
}
