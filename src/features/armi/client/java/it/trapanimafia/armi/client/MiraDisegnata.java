package it.trapanimafia.armi.client;

import it.trapanimafia.armi.Messaggi;
import it.trapanimafia.provincia.client.Tela;
import net.minecraft.network.chat.Component;

/** What is drawn over the view of who takes aim (phase 29 [AR-2, AR-3]): apart from the rest, so that it can be drawn without the game. */
final class MiraDisegnata {
	/** What is on the screen: for the game and for the previews. {@code sicura} as in {@link Messaggi.Sicura}; {@code fermo} how steady one is, less than nothing when one is not aiming; {@code vetro} whether one looks through the glass. */
	record Quadro(int colpi, int capienza, boolean custodia, boolean aperta, int sicura, double fermo, boolean vetro) {
	}

	private MiraDisegnata() {
	}

	static void disegna(Tela t, int w, int h, Quadro q) {
		int dark = 0x90101410, ink = 0xFFE8F2D8;
		if (!q.custodia) { // one small upright mark for each, full or empty
			int n = q.capienza, x = w / 2 + 100, y = h - 20;
			t.fill(x - 3, y - 3, x + n * 6 + 1, y + 13, dark);
			for (int k = 0; k < n; k++) {
				boolean full = k < q.colpi;
				t.fill(x + k * 6, y + (full ? 0 : 7), x + k * 6 + 4, y + 7 + (full ? 0 : 0), full ? 0xFFB8392E : 0);
				t.fill(x + k * 6, y + 7, x + k * 6 + 4, y + 10, full ? 0xFFD8B04E : 0xFF4A4A44);
			}
			if (q.aperta) {
				t.fill(x - 3, y - 6, x + n * 6 + 1, y - 4, 0xFFF2C14E);
			}
		}
		if (q.fermo < 0) {
			return;
		}
		int half = 8 + (int) Math.round(26 * q.fermo), y = h / 2 + 62;
		t.fill(w / 2 - 36, y - 1, w / 2 + 36, y + 3, 0x66101418);
		t.fill(w / 2 - half, y, w / 2 + half, y + 2, q.fermo > 0.75 ? 0xFF7FC48A : q.fermo > 0.4 ? 0xFFE0C56A : 0xFFD98A6A);
		if (q.vetro) { // thin lines that stop short of the middle, and a dot
			int c = q.sicura == 1 ? 0xFFD8432F : 0xE0101410;
			t.fill(w / 2 - 60, h / 2, w / 2 - 6, h / 2 + 1, c);
			t.fill(w / 2 + 7, h / 2, w / 2 + 61, h / 2 + 1, c);
			t.fill(w / 2, h / 2 + 7, w / 2 + 1, h / 2 + 61, c);
			t.fill(w / 2, h / 2, w / 2 + 1, h / 2 + 1, 0xFFD8432F);
		}
		if (q.sicura > 0) { // a hand's breadth over the middle: why nothing would leave
			int red = q.sicura == 1 ? 0xFFD8432F : 0xFFF2C14E;
			Component why = Component.translatable("trapani_mafia.armi.sicura." + q.sicura);
			int wide = t.width(why), top = h / 2 - 54;
			t.fill(w / 2 - wide / 2 - 14, top - 4, w / 2 + wide / 2 + 6, top + 12, dark);
			for (int k = 0; k < 7; k++) { // a small barred circle
				int a = new int[] {2, 1, 0, 0, 0, 1, 2}[k];
				t.fill(w / 2 - wide / 2 - 11 + a, top + k, w / 2 - wide / 2 - 4 - a, top + k + 1, red);
			}
			t.fill(w / 2 - wide / 2 - 10, top + 3, w / 2 - wide / 2 - 5, top + 4, ink);
			t.text(why, w / 2 - wide / 2, top, red);
		}
	}
}
