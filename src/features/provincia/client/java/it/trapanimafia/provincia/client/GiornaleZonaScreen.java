package it.trapanimafia.provincia.client;

import it.trapanimafia.client.Talianu;
import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.provincia.Racconto;
import it.trapanimafia.provincia.StatoProvincia;
import it.trapanimafia.provincia.Testate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The front page of one of the six local papers (phase 20 [PV-13]): its masthead, the news of the day with what the paper makes of it, the other news of the area on the
 * left, «Rispondono i cittadini» in its box on the right. A click or Esc folds it up.
 */
final class GiornaleZonaScreen extends Screen {
	private static final int W = 308, H = 238, MARGIN = 10;
	private static final int PAPER = 0xFFF1E9D6, FOLD = 0xFFE4DAC2, INK = 0xFF2B2725, GREY = 0xFF736A60, SHADOW = 0x60000000, BOX = 0xFFE9DFC8;
	private final Testate paper;
	private final Testate.Pagina<Component> page;
	private final long day;

	GiornaleZonaScreen(Testate paper, StatoProvincia s) {
		super(Component.literal(paper.nome));
		this.paper = paper;
		page = paper.prima(Racconto.SCHERMO, s);
		day = s.giorno;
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
		int x = (width - W) / 2, y = (height - H) / 2, right = x + W - MARGIN, bottom = y + H - 7;
		g.fill(x + 3, y + 3, x + W + 3, y + H + 3, SHADOW);
		g.fill(x, y, x + W, y + H, PAPER);
		g.fill(x + W / 2, y, x + W / 2 + 1, y + H, FOLD);
		x += MARGIN;
		g.blit(GuiPipeline.TEXTURED, TrapaniIds.id("textures/gui/testate/" + paper.id() + ".png"), x, y + 5, 0f, 0f, 288, 32, 576, 64, 576, 64, 0xFFFFFFFF);
		Component date = Component.translatable("trapani_mafia.testate.data", Component.translatable("trapani_mafia.provincia.giorno." + CityCalendar.weekday(day)), day + 1);
		g.fill(x, y + 39, right, y + 40, INK);
		g.text(font, date, (width - font.width(date)) / 2, y + 42, GREY, false);
		g.fill(x, y + 52, right, y + 53, INK);
		// the news of the day over the whole width, then what the paper makes of it
		int at = lines(g, page.titolo().copy().withStyle(ChatFormatting.BOLD), x, y + 58, right - x, bottom, INK) + 3;
		at = lines(g, page.commento().copy().withStyle(ChatFormatting.ITALIC), x, at, right - x, bottom, GREY) + 5;
		g.fill(x, at - 2, right, at - 1, GREY);
		at += 2;
		// the other news on the left, the citizens on the right
		int column = (right - x - 10) / 2, left = lines(g, Component.translatable("trapani_mafia.testate.altre").withStyle(ChatFormatting.BOLD), x, at, column, bottom, INK) + 2;
		for (Component news : page.altre()) {
			if (left + font.split(news, column).size() * 9 > bottom) {
				continue;
			}
			left = lines(g, news, x, left, column, bottom, INK) + 4;
		}
		int bx = x + column + 10, high = 6 + font.split(page.domanda().copy().withStyle(ChatFormatting.BOLD), column - 8).size() * 9;
		int answers = 0;
		for (Component a : page.risposte()) { // whole, or not at all
			int more = 3 + font.split(a, column - 8).size() * 9;
			if (at + high + more <= bottom + 2) {
				high += more;
				answers++;
			}
		}
		g.fill(bx, at - 1, bx + column, Math.min(bottom, at + high), BOX);
		int cy = lines(g, page.domanda().copy().withStyle(ChatFormatting.BOLD), bx + 4, at + 3, column - 8, bottom, INK) + 2;
		for (Component a : page.risposte().subList(0, answers)) {
			cy = lines(g, a, bx + 4, cy, column - 8, bottom, GREY) + 3;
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
