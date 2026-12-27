package it.trapanimafia.forze.client;

import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.Schizzo;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/** Paint on the goggles (phase 29 [AR-39]): a splash with its drops that run down and go, for a couple of seconds; small and pale for who wants fewer effects. */
public final class Schizzi {
	/** One of them: its colour, where on the screen in hundredths, since when, the seed of its shape. */
	record Uno(int rgb, int x, int y, long seme, int nato) {
	}

	/** A round of it as it is drawn: in hundredths of the height of the screen, from the middle of the splash. */
	record Goccia(double x, double y, double r, boolean cola) {
	}

	static final int DURA = 52;
	private static final List<Uno> TUTTI = new ArrayList<>();
	private static int ora;

	private Schizzi() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Schizzo.TYPE, (s, context) -> {
			long seed = System.nanoTime();
			TUTTI.add(new Uno(s.rgb(), 24 + (int) Math.floorMod(seed / 7, 52L), 22 + (int) Math.floorMod(seed / 1_000, 44L), seed, ora));
			if (TUTTI.size() > 4) {
				TUTTI.removeFirst();
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> TUTTI.clear());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (!mc.isPaused()) {
				ora++;
				TUTTI.removeIf(u -> ora - u.nato > DURA);
			}
		});
		HudElementRegistry.addFirst(TrapaniIds.id("forze_schizzi"), Schizzi::disegna);
	}

	/** The rounds of a splash: a heart, fingers all about it, drops farther out, two or three that run down. Pure. */
	static List<Goccia> forma(long seed) {
		java.util.Random r = new java.util.Random(seed);
		List<Goccia> out = new ArrayList<>();
		out.add(new Goccia(0, 0, 9, true));
		for (int k = 0; k < 9; k++) {
			double a = Math.PI * 2 * (k + r.nextDouble() * 0.6) / 9, far = 7 + r.nextDouble() * 4;
			out.add(new Goccia(Math.cos(a) * far, Math.sin(a) * far, 3 + r.nextDouble() * 2.6, k % 4 == 1));
			if (k % 2 == 0) {
				double out2 = 15 + r.nextDouble() * 9;
				out.add(new Goccia(Math.cos(a) * out2, Math.sin(a) * out2, 0.8 + r.nextDouble() * 1.4, false));
			}
		}
		return out;
	}

	private static void disegna(GuiGraphicsExtractor g) {
		if (TUTTI.isEmpty() || Minecraft.getInstance().gui.hud.isHidden()) {
			return;
		}
		boolean less = TrapaniConfig.get().accessibility.reduceEffects;
		int w = g.guiWidth(), h = g.guiHeight();
		for (Uno u : TUTTI) {
			double age = (ora - u.nato) / (double) DURA, unit = h / 100.0 * (less ? 0.5 : 1);
			int alpha = (int) ((less ? 90 : 205) * Math.min(1, (1 - age) * 1.8)), cx = w * u.x / 100, cy = h * u.y / 100, step = Math.max(1, (int) Math.round(unit * 0.45));
			List<Goccia> shape = forma(u.seme);
			for (int y = (int) (-30 * unit); y < 60 * unit; y += step) {
				for (int[] s : righe(shape, y + step / 2.0, unit, age)) {
					g.fill(cx + s[0], cy + y, cx + s[1], cy + y + step, alpha << 24 | u.rgb);
				}
			}
		}
	}

	/** What a splash covers on a row, from its middle: {from, to}, never one over the other, or the colour would be laid twice. Pure. */
	static List<int[]> righe(List<Goccia> shape, double y, double unit, double age) {
		List<int[]> all = new ArrayList<>();
		for (Goccia d : shape) {
			double r = d.r * unit, off = y - d.y * unit, x = d.x * unit;
			if (Math.abs(off) < r) {
				double half = Math.sqrt(r * r - off * off);
				all.add(new int[] {(int) Math.round(x - half), (int) Math.round(x + half)});
			}
			if (d.cola && off > 0 && off < r * (1 + 2.6 * Math.min(1, age * 1.6))) {
				double half = Math.max(1, r * 0.16);
				all.add(new int[] {(int) Math.round(x - half), (int) Math.round(x + half)});
			}
		}
		all.removeIf(s -> s[1] <= s[0]);
		all.sort(java.util.Comparator.comparingInt(s -> s[0]));
		List<int[]> out = new ArrayList<>();
		for (int[] s : all) {
			if (!out.isEmpty() && s[0] <= out.getLast()[1]) {
				out.getLast()[1] = Math.max(out.getLast()[1], s[1]);
			} else {
				out.add(s);
			}
		}
		return out;
	}
}
