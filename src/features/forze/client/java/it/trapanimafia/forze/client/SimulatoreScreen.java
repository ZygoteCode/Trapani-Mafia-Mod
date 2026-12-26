package it.trapanimafia.forze.client;

import it.trapanimafia.forze.Mira;
import it.trapanimafia.forze.Pilotaggio;
import it.trapanimafia.forze.Pilotaggio.Assetto;
import it.trapanimafia.forze.Porte;
import it.trapanimafia.forze.Porte.Percorso;
import it.trapanimafia.forze.Porte.Porta;
import it.trapanimafia.provincia.client.Tela;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

/**
 * The simulator (phase 28 [FA-49]): a green screen as they made them once, the sea in squares, the rings of the first flight; the mouse is the stick, the keys to walk ahead and back are the engine. The law is the one of the jet
 * ({@link Pilotaggio}), so that what one learns here is good there. What it draws goes through a {@link Tela}, the same for the previews without the game.
 */
final class SimulatoreScreen extends Screen {
	static final int W = 400, H = 224;
	private static final int VX = 10, VY = 14, VW = W - 20, VH = H - 24;
	private static final double FOV = Math.toRadians(62);
	private static final int NIGHT = 0xFF0E2233, SEA = 0xFF0A1A24, GRID = 0xFF1B5A50, LINE = 0xFF7FE0B8, PALE = 0xFF5E8F86, HOT = 0xFFF2A03C, CASE = 0xFF3A4048, EDGE = 0xFFE8762C;
	private static final String T = Cruscotto.T;

	/** What there is on it: how the jet lies, the next ring, how many have been taken, since how many ticks, where the stick is (-1 to 1), whether it is over. */
	record Stato(Assetto assetto, int porta, int prese, int tick, double sx, double sy, boolean finito) {
	}

	private final Percorso corso = Porte.di("primo");
	private Stato stato;
	private boolean avanti, indietro;
	private double mx, my;
	private int fine;

	private SimulatoreScreen() {
		super(Component.translatable("block.trapani_mafia.simulatore_volo"));
		stato = inizio(corso);
	}

	static Stato inizio(Percorso course) {
		double[] at = course.inizio();
		return new Stato(new Assetto(at[0], at[1], at[2], (float) at[3], 0, 0, 1.7), 0, 0, 0, 0, 0, false);
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Mira.Simula.TYPE, (s, context) -> context.client().gui.setScreen(new SimulatoreScreen()));
	}

	/** After a tick, with the stick there and that much engine. Pure. */
	static Stato dopo(Stato s, Percorso course, double sx, double sy, int gas) {
		if (s.finito) {
			return s;
		}
		Assetto a = s.assetto, b = Pilotaggio.dopo(a, a.yaw() + (float) (sx * 62), (float) (-a.pitch() * 0.55 + sy * 34), gas);
		int gate = s.porta, taken = s.prese;
		Porta p = course.porte().get(gate);
		if (Porte.passa(p, new double[] {a.x(), a.y(), a.z()}, new double[] {b.x(), b.y(), b.z()})) {
			gate++;
			taken++;
		} else if (Porte.persa(p, b.x(), b.z())) {
			gate++;
		}
		return new Stato(b, gate, taken, s.tick + 1, sx, sy, gate >= course.porte().size() || s.tick + 1 >= course.tempo());
	}

	@Override
	public void tick() {
		if (fine > 0) {
			if (++fine > 60) {
				onClose();
			}
			return;
		}
		int before = stato.prese, gate = stato.porta;
		double x = Math.clamp((mx - W / 2.0) / (VW / 2.0), -1, 1), y = Math.clamp((my - H / 2.0) / (VH / 2.0), -1, 1);
		stato = dopo(stato, corso, x * Math.abs(x), y * Math.abs(y), (avanti ? 1 : 0) - (indietro ? 1 : 0));
		if (stato.prese > before) {
			suono(SoundEvents.NOTE_BLOCK_BELL, 1f + stato.prese * 0.05f);
		} else if (stato.porta > gate) {
			suono(SoundEvents.NOTE_BLOCK_BASS, 0.7f);
		}
		if (stato.finito) {
			fine = 1;
			ClientPlayNetworking.send(new Mira.Simulato(stato.prese, stato.tick));
		}
	}

	private static void suono(Holder<SoundEvent> what, float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(what, pitch, 0.4f));
	}

	// ------------------------------------------------------------------ what is drawn

	/** The eyes in it: a point of the world seen from there, {to the right, up, ahead}. */
	private static double[] occhio(Assetto a, double x, double y, double z) {
		double yaw = Math.toRadians(a.yaw()), p = Math.toRadians(a.pitch()), r = Math.toRadians(a.roll()), dx = x - a.x(), dy = y - a.y(), dz = z - a.z();
		double right = -dx * Math.cos(yaw) - dz * Math.sin(yaw), flat = -dx * Math.sin(yaw) + dz * Math.cos(yaw);
		double ahead = flat * Math.cos(p) + dy * Math.sin(p), up = dy * Math.cos(p) - flat * Math.sin(p);
		return new double[] {right * Math.cos(r) - up * Math.sin(r), up * Math.cos(r) + right * Math.sin(r), ahead};
	}

	/** A line in the world, as far as it is before the eyes and on the screen. */
	private static void tratto(Tela t, Assetto a, double[] p, double[] q, int colour, int thick) {
		double[] u = occhio(a, p[0], p[1], p[2]), v = occhio(a, q[0], q[1], q[2]);
		double near = 1.5;
		if (u[2] < near && v[2] < near) {
			return;
		}
		if (u[2] < near || v[2] < near) {
			double f = (near - u[2]) / (v[2] - u[2]);
			double[] cut = {u[0] + (v[0] - u[0]) * f, u[1] + (v[1] - u[1]) * f, near};
			if (u[2] < near) {
				u = cut;
			} else {
				v = cut;
			}
		}
		double k = VH / 2.0 / Math.tan(FOV / 2), cx = VX + VW / 2.0, cy = VY + VH / 2.0;
		linea(t, cx + u[0] / u[2] * k, cy - u[1] / u[2] * k, cx + v[0] / v[2] * k, cy - v[1] / v[2] * k, colour, thick);
	}

	/** A line on the screen, cut at its frame: in runs along the way it goes most. */
	static void linea(Tela t, double x0, double y0, double x1, double y1, int colour, int thick) {
		double[] cut = {0, 1};
		double dx = x1 - x0, dy = y1 - y0;
		if (!taglia(-dx, x0 - VX, cut) || !taglia(dx, VX + VW - 1 - x0, cut) || !taglia(-dy, y0 - VY, cut) || !taglia(dy, VY + VH - 1 - y0, cut)) {
			return;
		}
		double ax = x0 + dx * cut[0], ay = y0 + dy * cut[0], bx = x0 + dx * cut[1], by = y0 + dy * cut[1];
		boolean wide = Math.abs(bx - ax) >= Math.abs(by - ay);
		int from = (int) Math.round(wide ? Math.min(ax, bx) : Math.min(ay, by)), to = (int) Math.round(wide ? Math.max(ax, bx) : Math.max(ay, by));
		double slope = wide ? Math.abs(bx - ax) < 1e-9 ? 0 : (by - ay) / (bx - ax) : Math.abs(by - ay) < 1e-9 ? 0 : (bx - ax) / (by - ay), base = wide ? ay - slope * ax : ax - slope * ay;
		int start = from, last = (int) Math.round(base + slope * from);
		for (int k = from; k <= to + 1; k++) {
			int now = k > to ? Integer.MIN_VALUE : (int) Math.round(base + slope * k);
			if (now != last) {
				if (wide) {
					t.fill(start, last, k, last + thick, colour);
				} else {
					t.fill(last, start, last + thick, k, colour);
				}
				start = k;
				last = now;
			}
		}
	}

	private static boolean taglia(double p, double q, double[] cut) {
		if (Math.abs(p) < 1e-12) {
			return q >= 0;
		}
		double r = q / p;
		if (p < 0) {
			cut[0] = Math.max(cut[0], r);
		} else {
			cut[1] = Math.min(cut[1], r);
		}
		return cut[0] <= cut[1];
	}

	static void disegna(Tela t, Percorso course, Stato s, int shown) {
		Assetto a = s.assetto;
		t.fill(0, 0, W, H, CASE);
		t.fill(3, 3, W - 3, 5, EDGE);
		t.fill(VX - 2, VY - 2, VX + VW + 2, VY + VH + 2, 0xFF14181C);
		t.fill(VX, VY, VX + VW, VY + VH, NIGHT);
		// the sea under a horizon that leans: strips from below, as many as there are columns of eight
		double k = VH / 2.0 / Math.tan(FOV / 2), cx = VX + VW / 2.0, cy = VY + VH / 2.0, r = Math.toRadians(a.roll()), low = Math.tan(Math.toRadians(a.pitch())) * k;
		for (int x = VX; x < VX + VW; x += 4) {
			double y = cy + low / Math.max(0.2, Math.cos(r)) - (x + 2 - cx) * Math.tan(r);
			int from = (int) Math.round(Math.clamp(y, VY, VY + VH));
			if (from < VY + VH) {
				t.fill(x, from, Math.min(x + 4, VX + VW), VY + VH, SEA);
			}
		}
		linea(t, VX - 40, cy + low / Math.max(0.2, Math.cos(r)) - (VX - 40 - cx) * Math.tan(r), VX + VW + 40, cy + low / Math.max(0.2, Math.cos(r)) - (VX + VW + 40 - cx) * Math.tan(r), LINE, 1);
		double step = 90, x0 = Math.floor(a.x() / step) * step, z0 = Math.floor(a.z() / step) * step;
		for (int n = -8; n <= 8; n++) {
			tratto(t, a, new double[] {x0 + n * step, 63, z0 - 8 * step}, new double[] {x0 + n * step, 63, z0 + 8 * step}, GRID, 1);
			tratto(t, a, new double[] {x0 - 8 * step, 63, z0 + n * step}, new double[] {x0 + 8 * step, 63, z0 + n * step}, GRID, 1);
		}
		for (int g = Math.min(course.porte().size(), s.porta + 3) - 1; g >= s.porta; g--) {
			Porta p = course.porte().get(g);
			double w = Math.toRadians(p.yaw()), rx = -Math.cos(w), rz = -Math.sin(w);
			int c = g == s.porta ? HOT : PALE;
			for (int q = 0; q < 20; q++) {
				double t0 = Math.PI * q / 10, t1 = Math.PI * (q + 1) / 10;
				tratto(t, a, new double[] {p.x() + rx * p.raggio() * Math.cos(t0), p.y() + p.raggio() * Math.sin(t0), p.z() + rz * p.raggio() * Math.cos(t0)}, new double[] {p.x() + rx * p.raggio() * Math.cos(t1), p.y() + p.raggio() * Math.sin(t1), p.z() + rz * p.raggio() * Math.cos(t1)}, c, g == s.porta ? 2 : 1);
			}
		}
		// the same glass as in the jet
		double[] goal = null;
		int far = 0;
		double bearing = 0;
		if (s.porta < course.porte().size()) {
			Porta p = course.porte().get(s.porta);
			double[] e = occhio(a, p.x(), p.y(), p.z());
			bearing = Cruscotto.verso(a.x(), a.z(), a.yaw(), p.x(), p.z());
			far = (int) Math.round(Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]));
			if (e[2] > 1 && Math.abs(e[0] / e[2] * k) < VW / 2.0 - 8 && Math.abs(e[1] / e[2] * k) < VH / 2.0 - 30) {
				goal = new double[] {cx + e[0] / e[2] * k, cy - e[1] / e[2] * k};
			}
		}
		Component under = s.finito ? Component.translatable(T + "simulatore.fine", s.prese, course.porte().size()) : s.tick < 70 ? Component.translatable(T + "simulatore.come") : Component.translatable(T + "anelli", Math.min(course.porte().size(), s.porta + 1), course.porte().size(), s.prese, Math.max(0, course.tempo() - s.tick) / 20);
		Cruscotto.disegna(t, W, H + 34, new Cruscotto.Quadro(a, new double[] {cx, cy}, goal, bearing, far, under, -1, Pilotaggio.bordo(a)));
		// where the stick is
		int px = (int) Math.round(cx + s.sx * VW * 0.32), py = (int) Math.round(cy + s.sy * VH * 0.32);
		t.fill(px - 3, py, px + 4, py + 1, 0xFFF4F1E6);
		t.fill(px, py - 3, px + 1, py + 4, 0xFFF4F1E6);
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return (height - H) / 2;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		disegna(Tela.gioco(g, font, left(), top(), false, (name, x, y, w, h) -> {
		}), corso, stato, fine);
		super.extractRenderState(g);
	}

	// ------------------------------------------------------------------ keys and mouse

	@Override
	public void mouseMoved(double x, double y) {
		mx = x - left();
		my = y - top();
	}

	@Override
	protected void init() {
		super.init();
		mx = W / 2.0;
		my = H / 2.0;
	}

	private boolean tasto(KeyEvent event, boolean down) {
		var o = Minecraft.getInstance().options;
		if (o.keyUp.matches(event)) {
			avanti = down;
			return true;
		}
		if (o.keyDown.matches(event)) {
			indietro = down;
			return true;
		}
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return tasto(event, true) || super.keyPressed(event);
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		return tasto(event, false) || super.keyReleased(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
