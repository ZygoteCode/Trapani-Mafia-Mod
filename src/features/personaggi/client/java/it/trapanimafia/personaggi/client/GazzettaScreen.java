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

/**
 * The "Gazzetta della Falce": the front page with the masthead, the photograph beside the first news, the others below in two columns; and inside (phase 32 [NC3-129]) what has happened, the sport, the weather with what is on. A click on the
 * right, or the arrows, turns the page; on the last one, and with Esc, one folds it up.
 */
public final class GazzettaScreen extends Screen {
	private static final int W = 308, H = 224, MARGIN = 10, PHOTO = 162;
	private static final int PAPER = 0xFFF1E9D6, FOLD = 0xFFE4DAC2, INK = 0xFF2B2725, GREY = 0xFF736A60, SHADOW = 0x60000000;
	private static final int[] ALLERTA = {0xFF3E8F52, 0xFFE8C22E, 0xFFE07B2C, 0xFFC2352B};
	private final Gazzetta.Pagina page;
	/** Which pages there are: 0 the first, then those inside that have something to say. */
	private final List<Integer> pagine = new ArrayList<>(List.of(0));
	private int aperta;

	public GazzettaScreen(Gazzetta.Pagina page) {
		super(Component.literal("Gazzetta della Falce"));
		this.page = page;
		for (int k = 0; k < page.dentro().size(); k++) {
			if (!page.dentro().get(k).isEmpty()) {
				pagine.add(k + 1);
			}
		}
	}

	private void volta(int by) {
		int next = aperta + by;
		if (next >= pagine.size()) {
			onClose();
		} else if (next >= 0 && next != aperta) {
			aperta = next;
			minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1, 0.6f));
		}
	}

	/** Which page of how many, at the foot. */
	private void piede(GuiGraphicsExtractor g, int y) {
		if (pagine.size() > 1) {
			Component n = Component.literal((aperta > 0 ? "‹ " : "") + (aperta + 1) + "/" + pagine.size() + (aperta < pagine.size() - 1 ? " ›" : ""));
			g.text(font, n, (width + W) / 2 - MARGIN - font.width(n), y + H - 11, GREY, false);
		}
	}

	/** An inside page: its name, and what there is to tell in two columns; on that of the weather, the days that come above all the rest. */
	private void dentro(GuiGraphicsExtractor g, int which) {
		int x = (width - W) / 2, y = (height - H) / 2, right = x + W - MARGIN, bottom = y + H - 14;
		x += MARGIN;
		Component name = Component.translatable("trapani_mafia.gazzetta.foglio." + which).withStyle(ChatFormatting.BOLD);
		g.text(font, name, x, y + 9, INK, false);
		Component head = Component.literal("Gazzetta della Falce");
		g.text(font, head, right - font.width(head), y + 9, GREY, false);
		g.fill(x, y + 20, right, y + 21, INK);
		int top = y + 26, day = 0;
		List<Component> lines = new ArrayList<>();
		for (String l : page.dentro().get(which - 1)) {
			if (l.startsWith("@cielo|")) {
				cielo(g, x + day++ * 73, top, l.split("\\|"));
			} else {
				lines.add(PhoneClient.headline(l));
			}
		}
		top += day > 0 ? 58 : 0;
		int column = (right - x - 10) / 2, a = top, b = top;
		for (Component news : lines) {
			int high = font.split(news, column).size() * 9;
			boolean first = a <= b;
			int from = first ? a : b;
			if (from + high > bottom) {
				continue;
			}
			int left = first ? x : x + column + 10, end = lines(g, news, left, from, column, bottom, INK) + 3;
			g.fill(left, end, left + 24, end + 1, GREY);
			if (first) {
				a = end + 5;
			} else {
				b = end + 5;
			}
		}
	}

	/** A day of the forecast: «@cielo|weekday|millimetres|wind|degrees|alert». */
	private void cielo(GuiGraphicsExtractor g, int x, int y, String[] of) {
		int rain = Integer.parseInt(of[2]), wind = Integer.parseInt(of[3]);
		g.fill(x, y, x + 69, y + 52, rain >= 2 ? 0xFFC4D0DA : wind == 1 ? 0xFFEBCFA0 : 0xFFBFE0F0);
		g.fill(x, y + 49, x + 69, y + 52, ALLERTA[Integer.parseInt(of[5])]);
		if (rain < 28) {
			g.fill(x + 30, y + 13, x + 42, y + 25, 0xFFF4C542);
			g.fill(x + 28, y + 15, x + 44, y + 23, 0xFFF4C542);
		}
		if (rain >= 2 || wind == 2) {
			int cloud = rain >= 28 ? 0xFF5E6B7A : rain >= 2 ? 0xFF8C9BA8 : 0xFFF4F7FA;
			g.fill(x + 22, y + 21, x + 52, y + 28, cloud);
			g.fill(x + 28, y + 17, x + 46, y + 22, cloud);
		}
		for (int k = 0; rain >= 2 && k < (rain >= 28 ? 5 : 3); k++) {
			g.fill(x + 26 + k * 5, y + 30 + k % 2 * 2, x + 27 + k * 5, y + 35 + k % 2 * 2, 0xFF3A6FB4);
		}
		for (int k = 0; wind != 0 && k < 2; k++) {
			g.fill(x + 5, y + 30 + k * 4, x + 17 - k * 4, y + 31 + k * 4, 0xFF4A7FA8);
		}
		g.text(font, Component.translatable("trapani_mafia.gazzetta.day." + of[1]), x + 4, y + 3, INK, false);
		Component degrees = Component.literal(of[4] + "°");
		g.text(font, degrees, x + 65 - font.width(degrees), y + 38, INK, false);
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
		piede(g, y);
		if (pagine.get(aperta) > 0) {
			dentro(g, pagine.get(aperta));
			super.extractRenderState(g);
			return;
		}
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
		volta(event.x() < width / 2.0 && aperta > 0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_RIGHT || event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT) {
			volta(event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_LEFT ? -1 : aperta < pagine.size() - 1 ? 1 : 0);
			return true;
		}
		return Talianu.keyPressed(event) || super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
