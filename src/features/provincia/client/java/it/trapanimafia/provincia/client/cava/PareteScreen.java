package it.trapanimafia.provincia.client.cava;

import it.trapanimafia.client.Picture;
import it.trapanimafia.provincia.cava.Cava;
import it.trapanimafia.provincia.cava.Parete;
import it.trapanimafia.provincia.cava.Parete.Taglio;
import it.trapanimafia.provincia.client.Tela;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/**
 * The face of the step before the wire goes in (phase 20 [PV-23], {@link Parete}): a click wets the stone, and where it is wet its cracks are seen for a while; dragging the mouse one draws a
 * block with the chalk. Drawn on a {@link Tela}, so that the preview without the game is the same.
 */
public final class PareteScreen extends Screen {
	static final int CELL = 3, W = Parete.LARGA * CELL + 16, H = Parete.ALTA * CELL + 54, X = 8, Y = 24;
	private static final int BACK = 0xF22A2620, INK = 0xFFF3EBDA, GREY = 0xFFB3A78F, CHALK = 0xFFFFD84A, RED = 0xFFE0533C, GREEN = 0xFF4E8F5A;
	/** How long the stone stays wet, in milliseconds. */
	static final long ASCIUGA = 9_000;
	private static final String K = "trapani_mafia.cava.parete.";
	private static Picture stone;
	private static long stoneOf;

	/** Where it has been wetted, in cells, and when. */
	record Spruzzo(double x, double y, long quando) {
	}

	private final long seed;
	private final Parete face;
	private final List<Spruzzo> wet = new ArrayList<>();
	private final List<Taglio> cuts = new ArrayList<>();
	private double fromX = -1, fromY, toX, toY;

	public PareteScreen(long seed) {
		super(Component.translatable(K + "titolo"));
		this.seed = seed;
		this.face = new Parete(seed);
	}

	/** The block between two corners, as the wire can cut it; its sides may still be too short. */
	static Taglio tra(double ax, double ay, double bx, double by) {
		int l = (int) Math.min(Parete.MAX_L, Math.round(Math.abs(bx - ax))), a = (int) Math.min(Parete.MAX_A, Math.round(Math.abs(by - ay)));
		int x = (int) Math.round(bx >= ax ? ax : ax - l), y = (int) Math.round(by >= ay ? ay : ay - a);
		return new Taglio(Math.clamp(x, 0, Parete.LARGA - l), Math.clamp(y, 0, Parete.ALTA - a), l, a);
	}

	/** The dry stone: ivory with its clouds, its shells, its veins, the grooves of the last cut. */
	static int[] pietra(long seed, Parete face) {
		int w = Parete.LARGA * CELL, h = Parete.ALTA * CELL;
		int[] px = new int[w * h];
		for (int y = 0; y < h; y++) {
			for (int x = 0; x < w; x++) {
				double v = 1 + 0.035 * Math.sin(x * 0.031 + 0.8 * Math.sin(y * 0.021 + seed % 7)) + 0.03 * Math.sin(x * 0.011 - y * 0.043 + seed % 11) + 0.012 * Math.sin(y * 0.9);
				long n = (x * 73_856_093L ^ y * 19_349_663L ^ seed * 83_492_791L) >>> 7;
				v *= n % 211 == 0 ? 1.07 : n % 173 == 0 ? 0.9 : 1 + (n % 7 - 3) * 0.004;
				px[y * w + x] = 0xFF000000 | c(0xE9, v) << 16 | c(0xDD, v) << 8 | c(0xC4, v);
			}
		}
		for (List<double[]> line : face.vene()) {
			for (int k = 1; k < line.size(); k++) {
				segno(px, w, h, line.get(k - 1), line.get(k), 0x70B98E5A, 1);
			}
		}
		return px;
	}

	private static int c(int base, double v) {
		return Math.clamp((int) (base * v), 0, 255);
	}

	private static void segno(int[] px, int w, int h, double[] a, double[] b, int colour, int thick) {
		int alpha = colour >>> 24;
		for (int s = 0; s < 24; s++) {
			int x = (int) ((a[0] + (b[0] - a[0]) * s / 24) * CELL), y = (int) ((a[1] + (b[1] - a[1]) * s / 24) * CELL);
			for (int d = 0; d <= thick; d++) {
				if (x + d >= 0 && x + d < w && y >= 0 && y < h) {
					int was = px[y * w + x + d];
					int r = ((was >> 16 & 255) * (255 - alpha) + (colour >> 16 & 255) * alpha) / 255, g = ((was >> 8 & 255) * (255 - alpha) + (colour >> 8 & 255) * alpha) / 255, bl = ((was & 255) * (255 - alpha) + (colour & 255) * alpha) / 255;
					px[y * w + x + d] = 0xFF000000 | r << 16 | g << 8 | bl;
				}
			}
		}
	}

	private static Component t(String key, Object... args) {
		return Component.translatable(K + key, args);
	}

	/** What may be clicked besides the stone: {x0, y0, x1, y1}. */
	static int[] via() {
		return new int[] {W - 96, H - 20, W - 8, H - 6};
	}

	static int[] togli() {
		return new int[] {W - 190, H - 20, W - 102, H - 6};
	}

	/** Draws the face at a moment. */
	static void disegna(Tela g, Parete face, List<Spruzzo> wet, List<Taglio> cuts, Taglio now, long millis) {
		g.fill(0, 0, W, H, BACK);
		g.text(t("titolo"), X, 6, INK);
		Component water = t("acqua", Parete.SPRUZZI - wet.size());
		g.text(water, W - 8 - g.width(water), 6, wet.size() >= Parete.SPRUZZI ? RED : 0xFF8FC4DE);
		g.text(t("aiuto"), X, 15, GREY);
		g.fill(X - 1, Y - 1, X + Parete.LARGA * CELL + 1, Y + Parete.ALTA * CELL + 1, 0xFF14110D);
		g.figura("parete", X, Y, Parete.LARGA * CELL, Parete.ALTA * CELL);
		for (Spruzzo s : wet) {
			double left = 1 - (millis - s.quando) / (double) ASCIUGA;
			if (left <= 0) {
				continue;
			}
			int alpha = (int) (70 * Math.min(1, left * 2.4));
			for (int r = -Parete.RAGGIO; r <= Parete.RAGGIO; r++) {
				int half = (int) Math.sqrt(Parete.RAGGIO * Parete.RAGGIO - r * r), y = (int) s.y + r;
				if (y >= 0 && y < Parete.ALTA) {
					int x0 = Math.max(0, (int) s.x - half), x1 = Math.min(Parete.LARGA, (int) s.x + half + 1);
					if (x1 > x0) {
						g.fill(X + x0 * CELL, Y + y * CELL, X + x1 * CELL, Y + y * CELL + CELL, alpha << 24 | 0x4A3E2C);
					}
				}
			}
			for (List<double[]> line : face.peli()) {
				for (int k = 1; k < line.size(); k++) {
					double[] a = line.get(k - 1), b = line.get(k);
					for (int q = 0; q < 12; q++) {
						double x = a[0] + (b[0] - a[0]) * q / 12, y = a[1] + (b[1] - a[1]) * q / 12;
						if (Math.hypot(x - s.x, y - s.y) < Parete.RAGGIO - 0.5 && x >= 0 && x < Parete.LARGA && y >= 0 && y < Parete.ALTA) {
							int px = X + (int) (x * CELL), py = Y + (int) (y * CELL);
							g.fill(px, py, px + 2, py + 2, (int) (255 * Math.min(1, left * 2.4)) << 24 | 0x241A10);
						}
					}
				}
			}
		}
		for (Taglio q : cuts) {
			riquadro(g, q, CHALK);
		}
		if (now != null) {
			riquadro(g, now, now.buono() && cuts.stream().noneMatch(now::tocca) ? CHALK : RED);
		}
		g.text(t("blocchi", cuts.size(), Parete.BLOCCHI), X, H - 24, INK);
		g.text(t(cuts.isEmpty() ? "traccia" : cuts.size() < Parete.BLOCCHI ? "ancora" : "basta"), X, H - 14, GREY);
		int[] a = togli(), b = via();
		g.fill(a[0], a[1], a[2], a[3], cuts.isEmpty() ? 0xFF3A352C : 0xFF6B5B40);
		Component undo = t("togli"), go = t("via");
		g.text(undo, (a[0] + a[2] - g.width(undo)) / 2, a[1] + 3, cuts.isEmpty() ? 0xFF6E675A : INK);
		g.fill(b[0], b[1], b[2], b[3], cuts.isEmpty() ? 0xFF3A352C : GREEN);
		g.text(go, (b[0] + b[2] - g.width(go)) / 2, b[1] + 3, cuts.isEmpty() ? 0xFF6E675A : 0xFFFFFFFF);
	}

	/** A block in chalk: strokes with a gap between them, its measures in the middle. */
	private static void riquadro(Tela g, Taglio q, int colour) {
		int x0 = X + q.x() * CELL, y0 = Y + q.y() * CELL, x1 = x0 + q.l() * CELL, y1 = y0 + q.a() * CELL;
		for (int x = x0; x < x1; x += 7) {
			g.fill(x, y0, Math.min(x1, x + 5), y0 + 2, colour);
			g.fill(x, y1 - 2, Math.min(x1, x + 5), y1, colour);
		}
		for (int y = y0; y < y1; y += 7) {
			g.fill(x0, y, x0 + 2, Math.min(y1, y + 5), colour);
			g.fill(x1 - 2, y, x1, Math.min(y1, y + 5), colour);
		}
		Component size = Component.literal(Parete.metri(q.l()) + " × " + Parete.metri(q.a()) + " m");
		if (q.l() * CELL > g.width(size) + 6 && q.a() * CELL > 14) {
			g.text(size, (x0 + x1 - g.width(size)) / 2, (y0 + y1) / 2 - 4, 0xFF5A3E14);
		}
	}

	private int left() {
		return (width - W) / 2;
	}

	private int top() {
		return Math.max(2, (height - H) / 2);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		disegna(Tela.gioco(g, font, left(), top(), true, (name, x, y, w, h) -> {
			if (stone == null || stoneOf != seed) {
				if (stone == null) {
					stone = new Picture("parete_cava", Parete.LARGA * CELL, Parete.ALTA * CELL, false);
				}
				stone.upload(pietra(seed, face));
				stoneOf = seed;
			}
			stone.draw(g, x, y, w, h);
		}), face, wet, cuts, fromX >= 0 && Math.hypot(toX - fromX, toY - fromY) > 3 ? tra(fromX, fromY, toX, toY) : null, Util.getMillis());
	}

	private static boolean in(int[] r, double x, double y) {
		return x >= r[0] && y >= r[1] && x < r[2] && y < r[3];
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		double x = event.x() - left(), y = event.y() - top();
		if (in(via(), x, y)) {
			if (Parete.validi(cuts)) {
				List<Integer> numbers = new ArrayList<>();
				cuts.forEach(q -> numbers.addAll(List.of(q.x(), q.y(), q.l(), q.a())));
				ClientPlayNetworking.send(new Cava.Tagli(numbers));
				onClose();
			}
			return true;
		}
		if (in(togli(), x, y)) {
			if (!cuts.isEmpty()) {
				cuts.removeLast();
			}
			return true;
		}
		double cx = (x - X) / CELL, cy = (y - Y) / CELL;
		if (cx >= 0 && cy >= 0 && cx < Parete.LARGA && cy < Parete.ALTA) {
			fromX = toX = cx;
			fromY = toY = cy;
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (fromX >= 0) {
			toX = Math.clamp((event.x() - left() - X) / CELL, 0, Parete.LARGA);
			toY = Math.clamp((event.y() - top() - Y) / CELL, 0, Parete.ALTA);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (fromX >= 0) {
			if (Math.hypot(toX - fromX, toY - fromY) <= 3) { // a click: the water
				if (wet.size() < Parete.SPRUZZI) {
					wet.add(new Spruzzo(fromX, fromY, Util.getMillis()));
					Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(Cava.BAGNA)));
				}
			} else {
				Taglio q = tra(fromX, fromY, toX, toY);
				if (q.buono() && cuts.size() < Parete.BLOCCHI && cuts.stream().noneMatch(q::tocca)) {
					cuts.add(q);
					Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
				}
			}
			fromX = -1;
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
