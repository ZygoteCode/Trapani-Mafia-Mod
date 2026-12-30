package it.trapanimafia.usi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.usi.Bacheca;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A notice board: six sheets pinned on cork; the one under the mouse comes to the front, large enough to read all of it. */
public final class BachecaScreen extends Screen {
	private static final Identifier SHEET = TrapaniIds.id("textures/gui/avvisi/bacheca.png");
	private static final int SHEET_W = 528, SHEET_H = 212, W = 320, H = 212, PW = 98, PH = 92, INK = 0xFF2C2A30, TITLE = 0xFF8A2A22;
	private static final int[][] PAPERS = {{326, 0}, {428, 0}, {326, 96}, {428, 96}};

	private final Bacheca view;
	private int left, top;

	public BachecaScreen(Bacheca view) {
		super(Component.translatable("trapani_mafia.avviso.titolo"));
		this.view = view;
	}

	public Bacheca view() {
		return view;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(2, (height - H) / 2);
	}

	private int sheetX(int k) {
		return left + 12 + k % 3 * 100 + new int[] {0, -1, 1, 1, 0, -2}[k % 6];
	}

	private int sheetY(int k) {
		return top + 12 + k / 3 * 96 + new int[] {0, 2, -1, 1, -1, 1}[k % 6];
	}

	private int lines(Bacheca.Foglio f, int most) {
		int n = font.split(f.title().copy().withStyle(ChatFormatting.BOLD), most).size();
		for (Component text : f.lines()) {
			n += font.split(text, most).size();
		}
		return n;
	}

	/** A sheet where it hangs, or twice as large: then its words are twice as large too, when they still fit. */
	private void sheet(GuiGraphicsExtractor g, Bacheca.Foglio f, int x, int y, boolean whole) {
		int scale = whole ? 2 : 1, w = PW * scale, h = PH * scale, bottom = (f.paper() == 3 ? 17 : 5) * scale;
		g.fill(x + 2 * scale, y + 2 * scale, x + w + 2 * scale, y + h + 2 * scale, 0x38201000);
		g.blit(GuiPipeline.TEXTURED, SHEET, x, y, (float) PAPERS[f.paper() & 3][0], (float) PAPERS[f.paper() & 3][1], w, h, PW, PH, SHEET_W, SHEET_H, 0xFFFFFFFF);
		boolean large = whole && 9 + lines(f, PW - 11) * 9 + 2 + f.lines().size() < PH - bottom / 2;
		int letters = large ? 2 : 1;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		g.pose().scale(letters, letters);
		int tx = whole && !large ? 12 : 6, ty = whole && !large ? 16 : 9, most = w / letters - tx * 2 + 1, end = (h - bottom) / letters;
		for (var line : font.split(f.title().copy().withStyle(ChatFormatting.BOLD), most)) {
			g.text(font, line, tx, ty, TITLE, false);
			ty += 10;
		}
		ty++;
		out:
		for (int k = 0; k < f.lines().size(); k++) {
			var lines = font.split(f.lines().get(k), most);
			for (int n = 0; n < lines.size(); n++) {
				boolean more = n + 1 < lines.size() || k + 1 < f.lines().size();
				if (more && ty + 9 + 8 > end) { // the last that fits says that there is more
					StringBuilder words = new StringBuilder();
					lines.get(n).accept((at, style, point) -> words.appendCodePoint(point) != null);
					g.text(font, font.plainSubstrByWidth(words.toString(), most - font.width("…")).stripTrailing() + "…", tx, ty, INK, false);
					break out;
				}
				g.text(font, lines.get(n), tx, ty, INK, false);
				ty += 9;
			}
			ty += whole && !large ? 3 : 1;
		}
		g.pose().popMatrix();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		g.blit(GuiPipeline.TEXTURED, SHEET, left, top, 0f, 0f, W, H, W, H, SHEET_W, SHEET_H, 0xFFFFFFFF);
		int over = -1;
		for (int k = 0; k < Math.min(6, view.sheets().size()); k++) {
			int x = sheetX(k), y = sheetY(k);
			if (g.mouseX() >= x && g.mouseX() < x + PW && g.mouseY() >= y && g.mouseY() < y + PH) {
				over = k;
			}
			sheet(g, view.sheets().get(k), x, y, false);
		}
		if (over >= 0) {
			g.nextStratum();
			g.fill(left + 9, top + 9, left + W - 9, top + H - 9, 0x50100804);
			sheet(g, view.sheets().get(over), Math.clamp(sheetX(over) + PW / 2 - PW, left + 8, left + W - PW * 2 - 8), top + 14, true);
		}
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		if (event.x() < left || event.x() > left + W || event.y() < top || event.y() > top + H) {
			onClose();
			return true;
		}
		return super.mouseClicked(event, twice);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x66000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
