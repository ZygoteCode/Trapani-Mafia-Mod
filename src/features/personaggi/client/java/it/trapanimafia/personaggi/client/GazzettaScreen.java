package it.trapanimafia.personaggi.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.personaggi.giornale.Gazzetta;
import it.trapanimafia.phone.client.PhoneClient;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/** The front page of the "Gazzetta della Falce": the masthead, the photograph beside the first news, the others below in two columns. A click or Esc folds it up. */
public final class GazzettaScreen extends Screen {
	private static final int W = 308, H = 224, MARGIN = 10, PHOTO = 162;
	private static final int PAPER = 0xFFF1E9D6, FOLD = 0xFFE4DAC2, INK = 0xFF2B2725, GREY = 0xFF736A60, SHADOW = 0x60000000;
	private final Gazzetta.Pagina page;

	public GazzettaScreen(Gazzetta.Pagina page) {
		super(Component.literal("Gazzetta della Falce"));
		this.page = page;
	}

	private int lines(GuiGraphicsExtractor g, Component text, int x, int y, int w, int bottom, int colour) {
		int top = y;
		for (FormattedCharSequence l : font.split(text, w)) {
			if (y + 9 > bottom) {
				break;
			}
			g.text(font, l, x, y, colour, false);
			y += 9;
		}
		Talianu.hover(g, font, text, x, top, w, y - top);
		return y;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		int x = (width - W) / 2, y = (height - H) / 2, right = x + W - MARGIN, bottom = y + H - 8;
		g.fill(x + 3, y + 3, x + W + 3, y + H + 3, SHADOW);
		g.fill(x, y, x + W, y + H, PAPER);
		g.fill(x + W / 2, y, x + W / 2 + 1, y + H, FOLD);
		x += MARGIN;
		// the masthead, twice as large as the rest
		Component masthead = Component.literal("Gazzetta della Falce").withStyle(ChatFormatting.BOLD);
		g.pose().pushMatrix();
		g.pose().translate(width / 2f - font.width(masthead), y + 7f);
		g.pose().scale(2f, 2f);
		g.text(font, masthead, 0, 0, INK, false);
		g.pose().popMatrix();
		Component date = Component.translatable("trapani_mafia.gazzetta.date", Component.translatable("trapani_mafia.gazzetta.day." + CityCalendar.weekday(page.day())), page.day() + 1);
		g.fill(x, y + 26, right, y + 27, INK);
		g.text(font, date, (width - font.width(date)) / 2, y + 29, GREY, false);
		g.fill(x, y + 39, right, y + 40, INK);
		int top = y + 45, below = top;
		int left = x;
		if (!page.photo().isEmpty()) {
			below += PhoneClient.photograph(g, page.photo(), x, top, PHOTO);
			left = x + PHOTO + 8;
		}
		Component title = PhoneClient.headline(page.title()).copy().withStyle(ChatFormatting.BOLD);
		int after = page.title().isEmpty() ? top : lines(g, title, left, top, right - left, bottom, INK);
		List<Component> others = new ArrayList<>(page.others().stream().map(PhoneClient::headline).toList());
		if (!page.text().isEmpty()) {
			// beside the photograph, what there is room for; below, the whole width for the article
			int side = after + 5;
			for (Component news : List.copyOf(others)) {
				int high = font.split(news, right - left).size() * 9;
				if (side + 5 + high <= below - 4) {
					g.fill(left, side, right, side + 1, GREY);
					side = lines(g, news, left, side + 5, right - left, bottom, GREY) + 4;
					others.remove(news);
				}
			}
			below = Math.max(below, after + 4);
			below = lines(g, PhoneClient.headline(page.text()), x, below, right - x, bottom, INK) + 4;
		}
		below = Math.max(below, after + 4);
		// the rest of the day, in two columns
		int column = (right - x - 10) / 2, a = below + 5, b = below + 5;
		boolean line = false;
		for (Component news : others) {
			int high = font.split(news, column).size() * 9;
			boolean first = a <= b;
			int from = first ? a : b;
			if (from + high > bottom) {
				continue;
			}
			if (!line) {
				g.fill(x, below, right, below + 1, GREY);
				line = true;
			}
			int end = lines(g, news, first ? x : x + column + 10, from, column, bottom, INK) + 5;
			if (first) {
				a = end;
			} else {
				b = end;
			}
		}
		super.extractRenderState(g);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		onClose();
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
