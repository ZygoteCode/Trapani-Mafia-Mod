package it.trapanimafia.realestate.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.realestate.compra.Pagina;
import it.trapanimafia.realestate.compra.Pagina.Voce;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Draws a page the server has written ({@link Pagina}) and knows where its buttons are. */
public final class PaginaVista {
	private record Tasto(int x0, int y0, int x1, int y1, String action) {
	}

	private static final int INK = 0xFF20242B, SOFT = 0xFF4A5260, GREY = 0xFF6B7380, GOOD = 0xFF2E7D4F, BAD = 0xFFA33A2B, GOLD = 0xFF8C5A2B, BLUE = 0xFF3D6B8C, LINE = 0xFFDDD6C8;
	private final List<Tasto> tasti = new ArrayList<>();

	/** @return the next y; the places of the buttons are counted from the origin, as the clicks are */
	public int disegna(GuiGraphicsExtractor g, Font font, Pagina page, int x, int y, int w, int left, int origin) {
		tasti.clear();
		for (Voce v : page.voci()) {
			switch (v.tipo()) {
				case TITOLO -> y = testo(g, font, v.testo().copy().withStyle(ChatFormatting.BOLD), x, y + 1, w, INK) + 1;
				case TESTO -> y = testo(g, font, v.testo(), x, y, w, SOFT) + 1;
				case PICCOLO -> y = testo(g, font, v.testo(), x, y, w, GREY) + 1;
				case BUONO -> y = segno(g, font, v.testo(), x, y, w, GOOD);
				case MALE -> y = segno(g, font, v.testo(), x, y, w, BAD);
				case AVVISO -> y = segno(g, font, v.testo(), x, y, w, GOLD);
				case DATO -> {
					int wide = font.width(v.valore());
					int next = testo(g, font, v.testo(), x, y, w - wide - 6, GREY);
					Talianu.text(g, font, v.valore(), x + w - wide, y, INK, false);
					y = next + 1;
				}
				case TASTO -> {
					List<net.minecraft.util.FormattedCharSequence> lines = font.split(v.testo(), w - 8);
					int tall = lines.size() * 10 + 3;
					g.fill(x, y, x + w, y + tall, BLUE);
					for (int k = 0; k < lines.size(); k++) {
						g.centeredText(font, lines.get(k), x + w / 2, y + 2 + k * 10, 0xFFFFFFFF);
					}
					Talianu.hover(g, font, v.testo(), x, y, w, tall);
					tasti.add(new Tasto(x - left, y - origin, x - left + w, y - origin + tall, v.azione()));
					y += tall + 3;
				}
				case RIGA -> {
					g.fill(x, y + 2, x + w, y + 3, LINE);
					y += 7;
				}
			}
		}
		return y;
	}

	private static int testo(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int colour) {
		return y + Talianu.wrap(g, font, text, x, y, w, colour, GREY);
	}

	/** A line with a coloured mark at its left. */
	private static int segno(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int colour) {
		int next = testo(g, font, text, x + 7, y, w - 7, colour);
		g.fill(x + 1, y, x + 3, next - 2, colour);
		return next + 2;
	}

	public boolean clicca(double x, double y, Consumer<String> ask) {
		for (Tasto t : List.copyOf(tasti)) {
			if (x >= t.x0 && x < t.x1 && y >= t.y0 && y < t.y1) {
				ask.accept(t.action);
				return true;
			}
		}
		return false;
	}
}
