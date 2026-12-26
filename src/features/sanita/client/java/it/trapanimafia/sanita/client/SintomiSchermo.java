package it.trapanimafia.sanita.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.client.Tela;
import it.trapanimafia.sanita.Condizione;
import it.trapanimafia.sanita.Condizione.Sintomo;
import it.trapanimafia.sanita.ModelloSalute;
import it.trapanimafia.sanita.SaluteServer.Sintomi;
import it.trapanimafia.sanita.SaluteServer.Stacco;
import it.trapanimafia.sanita.Svenimento;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * What the screen shows of how one is (phase 27 [OS-1, OS-28]): the edges that close in with a pain, the mist of who is dizzy, the cold of a fever, the breath; the dark of who has fainted; the black of the eyes that are shut on a long
 * road. Never a drop of blood. With the option of fewer effects all of it is half as strong, and still.
 */
final class SintomiSchermo {
	/** What is drawn: how much of each thing, 0 to 1; the beat it goes by. For the game and for the previews. */
	record Quadro(float dolore, float nebbia, float freddo, float respiro, float buio, float nero, double battito, Component titolo, Component sotto) {
	}

	private static Sintomi detto = new Sintomi("", false, 0, 0);
	private static final Map<Sintomo, Float> ORA = new EnumMap<>(Sintomo.class);
	private static Stacco stacco;
	private static int tick, svenuto, chiusi;
	/** The strip of paper: how long it is shown, since how many ticks. */
	private static int striscia, uscita;
	private static float buio, buioPrima;

	private SintomiSchermo() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Sintomi.TYPE, (s, context) -> context.client().execute(() -> {
			if ((s.stato() == 1 || s.stato() == 2) && detto.stato() != 1 && detto.stato() != 2) {
				svenuto = s.da();
			}
			detto = s;
		}));
		ClientPlayNetworking.registerGlobalReceiver(Stacco.TYPE, (s, context) -> context.client().execute(() -> {
			stacco = s;
			chiusi = 0;
		}));
		ClientPlayNetworking.registerGlobalReceiver(it.trapanimafia.sanita.SaluteServer.Striscia.TYPE, (s, context) -> context.client().execute(() -> {
			striscia = s.ticks();
			uscita = 0;
		}));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			detto = new Sintomi("", false, 0, 0);
			ORA.clear();
			stacco = null;
			striscia = 0;
			buio = buioPrima = 0;
		}));
		ClientTickEvents.END_CLIENT_TICK.register(SintomiSchermo::tick);
		HudElementRegistry.addFirst(TrapaniIds.id("sanita_sintomi"), g -> hud(g, false));
		HudElementRegistry.addLast(TrapaniIds.id("sanita_stacco"), g -> hud(g, true));
	}

	private static void tick(Minecraft mc) {
		if (mc.isPaused()) {
			return;
		}
		tick++;
		svenuto++;
		Condizione c = Condizione.di(detto.condizione());
		for (Sintomo s : Sintomo.values()) {
			float to = ModelloSalute.quanto(c, s, detto.curato()), now = ORA.getOrDefault(s, 0f);
			ORA.put(s, now + (to - now) * 0.04f);
		}
		buioPrima = buio;
		boolean down = detto.stato() == 1 || detto.stato() == 2;
		float to = down ? Svenimento.buio(svenuto, detto.stato() == 2) : 0;
		buio += Math.clamp(to - buio, -0.03f, 0.06f);
		if (striscia > 0 && ++uscita > striscia) {
			striscia = 0;
		}
		if (stacco != null && ++chiusi > stacco.ticks() + 20) {
			stacco = null;
		}
	}

	/** How black it is for who has the eyes shut: they close in a second, and open in one. */
	static float nero(int gone, int ticks) {
		return Math.clamp(Math.min(gone / 20f, (ticks + 20 - gone) / 20f), 0f, 1f);
	}

	private static void hud(GuiGraphicsExtractor g, boolean over) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || over && stacco == null) {
			return;
		}
		boolean few = TrapaniConfig.get().accessibility.reduceEffects;
		float k = few ? 0.5f : 1f;
		Tela t = Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		});
		if (over) {
			float black = nero(chiusi, stacco.ticks());
			disegna(t, g.guiWidth(), g.guiHeight(), new Quadro(0, 0, 0, 0, 0, black, 0, stacco.titolo(), stacco.sotto()));
			if (black > 0.6f) {
				int a = (int) ((black - 0.6f) / 0.4f * 255) << 24;
				g.centeredText(mc.font, stacco.titolo(), g.guiWidth() / 2, g.guiHeight() / 2 - 12, a | 0xFFFFFF);
				g.centeredText(mc.font, stacco.sotto(), g.guiWidth() / 2, g.guiHeight() / 2 + 4, a | 0xB8C4CC);
			}
			return;
		}
		if (mc.gui.hud.isHidden()) {
			return;
		}
		disegna(t, g.guiWidth(), g.guiHeight(), new Quadro(k * ORA.getOrDefault(Sintomo.DOLORE, 0f), k * ORA.getOrDefault(Sintomo.APPANNATO, 0f), k * ORA.getOrDefault(Sintomo.BRIVIDI, 0f), k * ORA.getOrDefault(Sintomo.RESPIRO, 0f), (buio + buioPrima) / 2, 0,
				few ? 0.25 : tick / 20.0, null, null));
		if (striscia > 0) {
			carta(t, g.guiWidth() / 2 - 110, g.guiHeight() - 92, 220, 34, Math.clamp(uscita / (striscia * 0.7), 0, 1));
		}
	}

	/** How high the line of a heart is at a point of its beat, from -1 to 1: the little hill, the peak, the round one after it. The one everybody can draw. */
	static double onda(double at) {
		double x = at - Math.floor(at);
		return 0.16 * campana(x, 0.18, 0.035) - 0.12 * campana(x, 0.33, 0.012) + 0.95 * campana(x, 0.36, 0.014) - 0.24 * campana(x, 0.395, 0.014) + 0.27 * campana(x, 0.6, 0.05);
	}

	private static double campana(double x, double at, double wide) {
		return Math.exp(-(x - at) * (x - at) / (2 * wide * wide));
	}

	/** The strip comes out from the right, squared paper with a line on it; {@code done} how much of it is out. */
	static void carta(Tela t, int x, int y, int w, int h, double done) {
		int out = (int) Math.round(w * done), left = x + w - out;
		t.fill(left + 2, y + 2, x + w + 2, y + h + 2, 0x50000000);
		t.fill(left, y, x + w, y + h, 0xFFF8F2E6);
		for (int k = 0; k <= w; k += 5) {
			if (x + w - k >= left) {
				t.fill(x + w - k, y, x + w - k + 1, y + h, k % 25 == 0 ? 0xFFE8B4AC : 0xFFF2D8D0);
			}
		}
		for (int k = 0; k <= h; k += 5) {
			t.fill(left, y + k, x + w, Math.min(y + h, y + k + 1), k % 25 == 0 ? 0xFFE8B4AC : 0xFFF2D8D0);
		}
		int mid = y + h * 2 / 3, before = mid;
		for (int px = left; px < x + w; px++) {
			int py = mid - (int) Math.round(onda((px - x - w + out) / 42.0) * h * 0.55);
			t.fill(px, Math.min(before, py), px + 1, Math.max(before, py) + 1, 0xFF23262C);
			before = py;
		}
		t.fill(x + w - 2, y - 3, x + w + 4, y + h + 3, 0xFF3A4048); // the edge of the machine
	}

	/** Draws it on anything: the screen of the game, or a picture. */
	static void disegna(Tela t, int w, int h, Quadro q) {
		if (q.nero > 0) {
			t.fill(0, 0, w, h, (int) (q.nero * 255) << 24);
			return;
		}
		if (q.nebbia > 0.02f) {
			// a mist that comes and goes, thicker away from the middle
			double wave = 0.75 + 0.25 * Math.sin(q.battito * 1.3);
			t.fill(0, 0, w, h, (int) (q.nebbia * wave * 46) << 24 | 0xDDE4E8);
			bordo(t, w, h, 0xDDE4E8, q.nebbia * (float) wave * 0.42f, 0.5);
		}
		if (q.freddo > 0.02f) {
			t.fill(0, 0, w, h, (int) (q.freddo * 40) << 24 | 0x6FA8D8);
			bordo(t, w, h, 0x9CC8EC, q.freddo * 0.5f, 0.3);
		}
		if (q.dolore > 0.02f) {
			// it closes in with the heart: a dark brown, not a red
			double beat = Math.max(0, Math.sin(q.battito * 2 * Math.PI * 1.15));
			bordo(t, w, h, 0x2A1210, q.dolore * (float) (0.6 + 0.4 * beat * beat), 0.42);
		}
		if (q.respiro > 0.02f) {
			bordo(t, w, h, 0x0A0C10, q.respiro * (float) (0.55 + 0.35 * Math.sin(q.battito * 1.9)), 0.34);
		}
		if (q.buio > 0.01f) {
			t.fill(0, 0, w, h, (int) (Math.min(1, q.buio) * 236) << 24 | 0x05070A);
			bordo(t, w, h, 0x000000, Math.min(1, q.buio * 1.3f), 0.5);
		}
	}

	/** The edges of the screen in a colour, thinner and thinner towards the middle; reach the part of the height it covers. */
	private static void bordo(Tela t, int w, int h, int rgb, float strong, double reach) {
		int steps = 16, deep = (int) (h * reach / 2);
		for (int k = 0; k < steps; k++) {
			int a = (int) (strong * 255 * 0.16 * (steps - k) / steps * 1.6), in = deep * k / steps, wide = Math.max(1, deep / steps);
			if (a <= 0) {
				continue;
			}
			int c = Math.min(255, a) << 24 | rgb;
			t.fill(0, 0, w, in + wide, c);
			t.fill(0, h - in - wide, w, h, c);
			t.fill(0, in + wide, in + wide, h - in - wide, c);
			t.fill(w - in - wide, in + wide, w, h - in - wide, c);
		}
	}
}
