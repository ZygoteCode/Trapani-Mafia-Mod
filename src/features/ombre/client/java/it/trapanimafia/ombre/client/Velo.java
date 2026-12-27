package it.trapanimafia.ombre.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.ombre.Messaggi.ComeStai;
import it.trapanimafia.ombre.OmbreSuoni;
import it.trapanimafia.provincia.client.Tela;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

/**
 * What the screen looks like for a while, and then for longer (phase 30 [DD-4]): a grey veil that breathes, edges that close in, patches of colour that drift; afterwards the dark at the edges, and the cold of who misses it. Nothing in it is
 * beautiful for long and nothing flashes: the quickest thing goes round in three seconds. Whoever wants fewer effects has a small sign in a corner instead.
 */
final class Velo {
	/** How much of each thing, 0 to 1; {@code t} seconds, for what moves. */
	record Quadro(int famiglia, double su, double giu, double freddo, double t) {
		static final Quadro NIENTE = new Quadro(0, 0, 0, 0, 0);
	}

	private static ComeStai detto = ComeStai.BENE;
	private static int gone;
	private static double freddo;

	private Velo() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(ComeStai.TYPE, (s, context) -> context.client().execute(() -> {
			detto = s;
			gone = s.da();
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			detto = ComeStai.BENE;
			freddo = 0;
		}));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (!mc.isPaused()) {
				gone++;
				freddo += (Math.clamp((detto.bisogno() - 55) / 45.0, 0, 1) - freddo) * 0.02;
				suona(mc);
			}
		});
		HudElementRegistry.addFirst(TrapaniIds.id("ombre_velo"), Velo::hud);
	}

	/** What it sounds like: a hum of its own for each, the wind of the fall, a telephone that nobody answers. The music of the game waits; whoever wants fewer effects hears nothing of it. */
	private static void suona(Minecraft mc) {
		Quadro q = adesso(detto, gone, freddo);
		if (mc.player == null || q.su < 0.05 && q.giu < 0.05) {
			return;
		}
		mc.getMusicManager().stopPlaying();
		if (TrapaniConfig.get().accessibility.reduceEffects) {
			return;
		}
		if (q.su > 0.12 && gone % 128 == 40) {
			mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(q.famiglia == 1 ? OmbreSuoni.CALMA : q.famiglia == 2 ? OmbreSuoni.SVEGLIA : OmbreSuoni.VISIONE, 1, (float) (0.55 * q.su)));
		}
		if (q.giu > 0.12 && gone % 128 == 104) {
			mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(OmbreSuoni.CROLLO, 1, (float) (0.6 * q.giu)));
		}
		if (q.giu > 0.5 && gone % 640 == 300) {
			mc.getSoundManager().play(SimpleSoundInstance.forLocalAmbience(OmbreSuoni.A_TERRA, 1, 0.4f));
		}
	}

	/** How it is now, for whoever else wants to know. */
	static Quadro ora() {
		return adesso(detto, gone, freddo);
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.gui.hud.isHidden()) {
			return;
		}
		Quadro q = adesso(detto, gone, freddo);
		if (q.su <= 0.01 && q.giu <= 0.01 && q.freddo <= 0.02) {
			return;
		}
		Tela t = Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		});
		if (TrapaniConfig.get().accessibility.reduceEffects) {
			segno(t, q);
		} else {
			disegna(t, g.guiWidth(), g.guiHeight(), q);
		}
	}

	/** How it is so many ticks after: the same curves as on the server. Pure. */
	static Quadro adesso(ComeStai s, int gone, double cold) {
		double t = gone / (double) s.dura(), d = (gone - s.dura() * 0.85) / s.cade();
		double up = s.famiglia() == 0 || t <= 0 || t >= 1 ? 0 : liscio(t / 0.16) * liscio((1 - t) / 0.3), down = s.famiglia() == 0 || d <= 0 || d >= 1 ? 0 : liscio(d / 0.18) * liscio((1 - d) / 0.35);
		return new Quadro(s.famiglia(), up, down, cold, gone / 20.0);
	}

	private static double liscio(double v) {
		double t = Math.clamp(v, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static int argb(double alpha, int rgb) {
		return (int) (Math.clamp(alpha, 0, 1) * 255) << 24 | rgb;
	}

	/** The small sign, for who does not want the rest: a round thing that empties, dark when one is down. */
	static void segno(Tela t, Quadro q) {
		int colour = q.su > q.giu ? new int[] {0xC0D0D8, 0x9FB4C0, 0xE0A048, 0x8E7CC8}[q.famiglia] : q.giu > 0.02 ? 0x5A6068 : 0x7FA8C8;
		t.fill(6, 6, 20, 20, 0x70000000);
		t.fill(8, 8, 18, 18, 0xFF20242A);
		int high = (int) Math.round(10 * Math.max(q.su, Math.max(q.giu, q.freddo)));
		t.fill(8, 18 - high, 18, 18, 0xFF000000 | colour);
	}

	/** Draws it on anything: the screen of the game, or a picture. */
	static void disegna(Tela t, int w, int h, Quadro q) {
		if (q.su > 0.01) {
			switch (q.famiglia) {
				case 1 -> calma(t, w, h, q);
				case 2 -> sveglia(t, w, h, q);
				default -> visione(t, w, h, q);
			}
		}
		if (q.giu > 0.01) { // the dark at the edges, that breathes slowly
			double breath = 0.9 + 0.1 * Math.sin(q.t * 1.3);
			t.fill(0, 0, w, h, argb(0.30 * q.giu, 0x0C0E12));
			bordo(t, w, h, 0x050608, 0.62 * q.giu * breath, 0.62, 13);
		}
		if (q.freddo > 0.02) {
			t.fill(0, 0, w, h, argb(0.06 * q.freddo, 0xA8C4D8));
			bordo(t, w, h, 0x9CB8CC, 0.30 * q.freddo * (0.85 + 0.15 * Math.sin(q.t * 2.1)), 0.3, 9);
		}
	}

	/** Edges that thicken outwards: one frame inside the other. {@code deep} how far in they come, out of half the height. */
	private static void bordo(Tela t, int w, int h, int rgb, double alpha, double deep, int steps) {
		for (int k = 0; k < steps; k++) {
			double a = alpha * (k + 1) / steps * 0.5;
			int in = (int) (h / 2.0 * deep * (steps - k) / steps), next = (int) (h / 2.0 * deep * (steps - k - 1) / steps), c = argb(alpha * Math.pow((k + 1.0) / steps, 1.7), rgb);
			if (in <= next || a <= 0) {
				continue;
			}
			t.fill(next, next, w - next, in, c);
			t.fill(next, h - in, w - next, h - next, c);
			t.fill(next, in, in, h - in, c);
			t.fill(w - in, in, w - next, h - in, c);
		}
	}

	/** The calm: the colours go grey, slow bands of mist drift down, everything is farther. */
	private static void calma(Tela t, int w, int h, Quadro q) {
		t.fill(0, 0, w, h, argb(0.26 * q.su, 0x7C8C96));
		for (int k = 0; k < 6; k++) {
			double at = (q.t * 0.021 + k / 6.0) % 1.2 - 0.1, thick = 0.07 + 0.03 * (k % 3);
			for (int j = 0; j < 7; j++) {
				double y = (at + thick * (j - 3) / 7) * h, a = 0.10 * q.su * (1 - Math.abs(j - 3) / 4.0);
				int y0 = Math.clamp((int) y, 0, h), y1 = Math.clamp((int) (y + thick * h / 7 + 1), 0, h);
				if (y1 > y0) {
					t.fill(0, y0, w, y1, argb(a, 0xC4D0D6));
				}
			}
		}
		bordo(t, w, h, 0x6E7E88, 0.46 * q.su * (0.88 + 0.12 * Math.sin(q.t * 0.9)), 0.5, 11);
	}

	/** Awake: one sees only what is ahead, the rest is burnt by the light. */
	private static void sveglia(Tela t, int w, int h, Quadro q) {
		t.fill(0, 0, w, h, argb(0.09 * q.su, 0xF0A840));
		int step = Math.max(2, h / 80);
		for (int ring = 0; ring < 9; ring++) {
			double open = 0.60 + 0.072 * ring - 0.03 * Math.sin(q.t * 1.9 + ring * 0.4), rx = w / 2.0 * open * 1.05, ry = h / 2.0 * open * 1.25;
			int c = argb(0.095 * q.su, ring < 4 ? 0x2A1206 : 0x140803);
			for (int y = 0; y < h; y += step) {
				double v = (y + step / 2.0 - h / 2.0) / ry, half = Math.abs(v) >= 1 ? 0 : Math.sqrt(1 - v * v) * rx;
				int left = Math.clamp((int) (w / 2.0 - half), 0, w), right = Math.clamp((int) (w / 2.0 + half), 0, w), y1 = Math.min(h, y + step);
				if (left > 0) {
					t.fill(0, y, left, y1, c);
				}
				if (right < w) {
					t.fill(right, y, w, y1, c);
				}
			}
		}
	}

	/** Seeing things: patches of colour that drift one over the other, a pale figure or two that are nobody. */
	private static void visione(Tela t, int w, int h, Quadro q) {
		int[] colours = {0x3FA79A, 0xB0579A, 0xD9A040, 0x5A72C4, 0x86B04A, 0xC86A4A};
		int step = Math.max(3, h / 60);
		for (int k = 0; k < 6; k++) {
			double x = w * (0.5 + 0.42 * Math.sin(q.t * (0.11 + 0.017 * k) + k * 2.1)), y = h * (0.5 + 0.38 * Math.sin(q.t * (0.09 + 0.021 * k) + k * 1.3)), r = h * (0.30 + 0.07 * Math.sin(q.t * 0.23 + k));
			for (int ring = 0; ring < 3; ring++) {
				macchia(t, w, h, x, y, r * (1 - 0.27 * ring), step, argb(0.085 * q.su, colours[k]));
			}
		}
		for (int k = 0; k < 2; k++) { // nobody
			double x = w * (0.22 + 0.56 * k + 0.05 * Math.sin(q.t * 0.17 + k * 3)), a = 0.10 * q.su * (0.5 + 0.5 * Math.sin(q.t * 0.31 + k * 2.4));
			macchia(t, w, h, x, h * 0.40, h * 0.045, step / 2 + 1, argb(a, 0xF4F0E0));
			macchia(t, w, h, x, h * 0.56, h * 0.10, step / 2 + 1, argb(a, 0xF4F0E0));
		}
		t.fill(0, 0, w, h, argb(0.05 * q.su, 0xE8D8F0));
	}

	private static void macchia(Tela t, int w, int h, double x, double y, double r, int step, int c) {
		for (int row = Math.max(0, (int) ((y - r) / step) * step); row < Math.min(h, y + r); row += step) {
			double v = (row + step / 2.0 - y) / r;
			if (Math.abs(v) >= 1) {
				continue;
			}
			double half = Math.sqrt(1 - v * v) * r * 1.25;
			int x0 = Math.clamp((int) (x - half), 0, w), x1 = Math.clamp((int) (x + half), 0, w);
			if (x1 > x0) {
				t.fill(x0, row, x1, Math.min(h, row + step), c);
			}
		}
	}
}
