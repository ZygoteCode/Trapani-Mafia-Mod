package it.trapanimafia.realestate.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.realestate.compra.Disegno;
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
					int wide = font.width(v.valore()), mark = v.azione().startsWith("#") ? 11 : 0;
					if (mark > 0) {
						g.fill(x, y, x + 8, y + 8, SOFT);
						g.fill(x + 1, y + 1, x + 7, y + 7, 0xFF000000 | Integer.parseInt(v.azione().substring(1), 16));
					}
					int room = w - wide - 6 - mark;
					if (room < w / 3 && font.width(v.testo()) > room) { // no room beside the name: the figure has a line of its own
						y = testo(g, font, v.testo(), x + mark, y, w - mark, GREY);
						if (wide > w) {
							y = testo(g, font, v.valore(), x + 8, y, w - 8, INK) + 1;
						} else {
							Talianu.text(g, font, v.valore(), x + w - wide, y, INK, false);
							y += 11;
						}
					} else {
						int next = testo(g, font, v.testo(), x + mark, y, room, GREY);
						Talianu.text(g, font, v.valore(), x + w - wide, y, INK, false);
						y = next + 1;
					}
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
				case DISEGNO -> y = figura(g, font, v.testo().getString(), x, y, w, left, origin);
			}
		}
		return y;
	}

	/** A drawing once it has been read and cut into rows, for a width: the page is drawn many times a second. */
	private record Figura(String testo, int largo, List<int[]> pezzi, List<Disegno.Forma> parole, List<Disegno.Forma> luoghi) {
	}

	private final java.util.Map<String, Figura> figure = new java.util.HashMap<>();

	private Figura tagliata(String text, int w) {
		Figura known = figure.get(text);
		if (known != null && known.largo == w) {
			return known;
		}
		double scale = w / (double) Disegno.LARGO;
		List<int[]> pieces = new ArrayList<>(); // x0, y0, x1, y1, colour
		List<Disegno.Forma> words = new ArrayList<>(), places = new ArrayList<>();
		for (Disegno.Forma f : Disegno.legge(text)) {
			int colour = 0xFF000000 | f.colore();
			switch (f.tipo()) {
				case 'F' -> pieces.add(new int[] {(int) Math.round(f.punti()[0] * scale), (int) Math.round(f.punti()[1] * scale), (int) Math.round(f.punti()[2] * scale), (int) Math.round(f.punti()[3] * scale), colour});
				case 'P' -> Disegno.righe(f.punti(), scale).forEach(r -> pieces.add(new int[] {r[1], r[0], r[2], r[0] + 1, colour}));
				case 'L' -> Disegno.tratti(f.punti(), scale).forEach(r -> pieces.add(new int[] {r[0], r[1], r[2], r[3], colour}));
				case 'T', 'S' -> words.add(f);
				default -> places.add(f);
			}
		}
		if (figure.size() > 6) {
			figure.clear();
		}
		Figura cut = new Figura(text, w, List.copyOf(pieces), List.copyOf(words), List.copyOf(places));
		figure.put(text, cut);
		return cut;
	}

	private int figura(GuiGraphicsExtractor g, Font font, String text, int x, int y, int w, int left, int origin) {
		Figura f = tagliata(text, w);
		double scale = w / (double) Disegno.LARGO;
		int high = (int) Math.round(Disegno.alto(text) * scale);
		for (int[] p : f.pezzi) {
			int x0 = Math.max(0, p[0]), y0 = Math.max(0, p[1]), x1 = Math.min(w, p[2]), y1 = Math.min(high, p[3]);
			if (x1 > x0 && y1 > y0) {
				g.fill(x + x0, y + y0, x + x1, y + y1, p[4]);
			}
		}
		for (Disegno.Forma t : f.parole) {
			int wide = font.width(t.parola()), at = Math.clamp((int) Math.round(t.punti()[0] * scale) - (t.tipo() == 'T' ? wide / 2 : 0), 0, Math.max(0, w - wide));
			Talianu.text(g, font, Component.literal(t.parola()), x + at, y + (int) Math.round(t.punti()[1] * scale) - 4, 0xFF000000 | t.colore(), false);
		}
		for (Disegno.Forma z : f.luoghi) {
			tasti.add(new Tasto(x - left + (int) Math.round(z.punti()[0] * scale), y - origin + (int) Math.round(z.punti()[1] * scale), x - left + (int) Math.round(z.punti()[2] * scale),
					y - origin + (int) Math.round(z.punti()[3] * scale), z.parola()));
		}
		return y + high + 4;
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
