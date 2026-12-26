package it.trapanimafia.forze.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.forze.BattelloEntity;
import it.trapanimafia.forze.CacciaEntity;
import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.Pilotaggio;
import it.trapanimafia.forze.Pilotaggio.Assetto;
import it.trapanimafia.forze.Porte;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.provincia.client.Tela;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/**
 * What the glass before who flies shows (phase 28 [FA-45]): which way, how high, how much engine on a scale of ten, where the nose points while the eyes are already elsewhere, the way to the next ring, how many and for how long still. The same
 * lines at the simulator. Nothing of a real one: three figures and an arrow.
 */
public final class Cruscotto {
	/** What is drawn: the attitude; where the nose points on the screen, or null; where what one looks for is, or null when it is out of sight; its bearing from the nose in degrees; how far it is; what is written below. */
	record Quadro(Assetto assetto, double[] muso, double[] meta, double verso, int lontano, Component sotto, double barra, boolean bordo) {
	}

	private static final int INK = 0xFFBFF0D2, DIM = 0xFF6FA88C, HOT = 0xFFF2A03C, DARK = 0x80081410;
	private static final String[] ROSA = {"S", "SO", "O", "NO", "N", "NE", "E", "SE"};
	static final String T = "trapani_mafia.forze.volo.";

	private Cruscotto() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Mira.Rotta.TYPE, (r, context) -> Anelli.rotta = r);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Anelli.rotta = Mira.Rotta.NIENTE);
		HudElementRegistry.addFirst(TrapaniIds.id("forze_cruscotto"), Cruscotto::hud);
	}

	/** The degrees from where one points to where a thing is, more than nothing to the right. */
	static double verso(double x, double z, double yaw, double tx, double tz) {
		double b = Math.toDegrees(Math.atan2(-(tx - x), tz - z)) - yaw;
		return b - 360 * Math.round(b / 360);
	}

	private static void hud(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Mira.Rotta r = Anelli.rotta;
		if (mc.player == null || mc.level == null || mc.gui.hud.isHidden() || r.niente()) {
			return;
		}
		Tela t = Tela.gioco(g, mc.font, 0, 0, false, (name, x, y, w, h) -> {
		});
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		var camera = mc.gameRenderer.mainCamera();
		double fov = Math.toRadians(camera.getFov()), time = mc.level.getGameTime() + partial - r.da();
		Vec3 eye = camera.position();
		var all = Porte.di(r.percorso()).porte();
		boolean follows = r.tenuti() >= 0;
		double[] goal = follows ? Porte.bersaglio(time) : r.porta() < all.size() ? new double[] {all.get(r.porta()).x(), all.get(r.porta()).y(), all.get(r.porta()).z()} : null;
		Component under = follows ? Component.translatable(T + "tieni", r.tenuti() / 20, r.resta() / 20) : Component.translatable(T + (all.getFirst().acqua() ? "boe" : "anelli"), Math.min(all.size(), r.porta() + 1), all.size(), r.prese(), r.resta() / 20);
		if (mc.player.getVehicle() instanceof CacciaEntity jet) {
			Assetto a = jet.assetto();
			double[] w = a.verso();
			disegna(t, g.guiWidth(), g.guiHeight(), new Quadro(a, Mira.schermo(new double[] {a.x() + w[0] * 200, a.y() + w[1] * 200, a.z() + w[2] * 200}, eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, g.guiWidth(), g.guiHeight()),
					goal == null ? null : Mira.schermo(goal, eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, g.guiWidth(), g.guiHeight()), goal == null ? 0 : verso(a.x(), a.z(), camera.yRot(), goal[0], goal[2]),
					goal == null ? 0 : (int) Math.round(Math.sqrt(Math.pow(goal[0] - a.x(), 2) + Math.pow(goal[1] - a.y(), 2) + Math.pow(goal[2] - a.z(), 2))), under, follows ? Math.min(1, r.tenuti() / (double) Porte.SEGUE) : -1, Pilotaggio.bordo(a)));
		} else if (mc.player.getVehicle() instanceof BattelloEntity boat && goal != null) {
			mare(t, g.guiWidth(), g.guiHeight(), Mira.schermo(goal, eye.x, eye.y, eye.z, camera.yRot(), camera.xRot(), fov, g.guiWidth(), g.guiHeight()), verso(boat.getX(), boat.getZ(), camera.yRot(), goal[0], goal[2]), under);
		}
	}

	/** An arrow at the edge towards what is out of sight. */
	private static void freccia(Tela t, int w, int h, double bearing) {
		int s = bearing > 0 ? 1 : -1, x = w / 2 + s * 74, y = h / 2;
		for (int k = 0; k < 6; k++) {
			t.fill(Math.min(x + s * k, x + s * k + s), y - 6 + k, Math.max(x + s * k, x + s * k + s) + 1, y + 7 - k, HOT);
		}
	}

	static void mare(Tela t, int w, int h, double[] goal, double bearing, Component under) {
		if (goal == null) {
			freccia(t, w, h, bearing);
		}
		sotto(t, w, h, under, -1);
	}

	private static void sotto(Tela t, int w, int h, Component under, double bar) {
		int wide = t.width(under), y = h - 74;
		t.fill(w / 2 - wide / 2 - 5, y - 3, w / 2 + wide / 2 + 5, y + (bar >= 0 ? 18 : 11), DARK);
		t.text(under, w / 2 - wide / 2, y, INK);
		if (bar >= 0) {
			t.fill(w / 2 - 50, y + 11, w / 2 + 50, y + 15, 0xFF20302A);
			t.fill(w / 2 - 50, y + 11, w / 2 - 50 + (int) Math.round(100 * bar), y + 15, bar >= 1 ? 0xFF7FC48A : HOT);
		}
	}

	static void disegna(Tela t, int w, int h, Quadro q) {
		Assetto a = q.assetto;
		// which way: a strip with the points of the compass, and a mark where one has to go
		int cx = w / 2, top = 12, half = 92;
		t.fill(cx - half, top, cx + half, top + 14, DARK);
		for (int d = -180; d < 180; d += 15) {
			double off = d - a.yaw();
			off -= 360 * Math.round(off / 360);
			if (Math.abs(off) > 58) {
				continue;
			}
			int x = cx + (int) Math.round(off * half / 60);
			boolean point = Math.floorMod(d, 45) == 0;
			t.fill(x, top + (point ? 10 : 12), x + 1, top + 14, point ? INK : DIM);
			if (point) {
				Component name = Component.literal(ROSA[Math.floorMod(d / 45, 8)]);
				t.text(name, x - t.width(name) / 2, top + 1, INK);
			}
		}
		t.fill(cx, top + 14, cx + 1, top + 18, INK);
		if (q.lontano > 0) {
			double off = Math.clamp(q.verso, -57, 57);
			int x = cx + (int) Math.round(off * half / 60);
			t.fill(x - 2, top + 15, x + 3, top + 17, HOT);
			t.fill(x - 1, top + 17, x + 2, top + 18, HOT);
		}
		// how much engine, how high
		scala(t, 26, h / 2 - 44, Component.translatable(T + "motore", a.motore()), a.motore() / 10.0, true);
		scala(t, w - 34, h / 2 - 44, Component.translatable(T + "quota", Math.round(a.y() - 63)), (a.y() - Pilotaggio.BASSO) / (Pilotaggio.ALTO - Pilotaggio.BASSO), false);
		// where the nose is: two short wings that lean as the jet does
		if (q.muso != null) {
			int x = (int) Math.round(q.muso[0]), y = (int) Math.round(q.muso[1]);
			double r = Math.toRadians(a.roll());
			t.fill(x - 1, y - 1, x + 2, y + 2, INK);
			for (int s = -1; s <= 1; s += 2) {
				for (int k = 5; k <= 15; k++) {
					int px = x + (int) Math.round(s * k * Math.cos(r)), py = y + (int) Math.round(s * k * Math.sin(r));
					t.fill(px, py, px + 1, py + 1, INK);
				}
			}
		}
		if (q.lontano > 0) {
			if (q.meta == null) {
				freccia(t, w, h, q.verso);
			} else {
				Component far = Component.translatable("trapani_mafia.forze.tiro.distanza", q.lontano);
				t.text(far, (int) Math.round(q.meta[0]) - t.width(far) / 2, (int) Math.round(q.meta[1]) + 14, HOT);
			}
		}
		if (q.bordo) {
			Component back = Component.translatable(T + "bordo");
			t.text(back, cx - t.width(back) / 2, top + 24, HOT);
		}
		sotto(t, w, h, q.sotto, q.barra);
	}

	private static void scala(Tela t, int x, int y, Component text, double part, boolean left) {
		t.fill(x - 1, y - 1, x + 7, y + 71, DARK);
		for (int k = 0; k <= 10; k++) {
			t.fill(x, y + 70 - 7 * k, x + (k % 5 == 0 ? 6 : 3), y + 71 - 7 * k, DIM);
		}
		int at = y + 70 - (int) Math.round(70 * Math.clamp(part, 0, 1));
		t.fill(left ? x + 7 : x - 5, at - 1, left ? x + 11 : x - 1, at + 2, INK);
		t.text(text, left ? x - 4 : x + 10 - t.width(text), y + 76, INK);
	}
}
