package it.trapanimafia.phone.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.Locale;

/** The smartphone: status bar, home screen with apps, app views with scrolling. */
public final class PhoneScreen extends Screen {
	static final int W = 200, H = 340;
	private static final int BODY = 0xFF14171D, BEZEL = 0xFF2B3038, TEXT = 0xFFF1F3F6, MUTED = 0xFF9AA4B2;
	private int left, top;
	/** The apps on the first screen: icons of so many pixels, three in a row, five rows on a page. */
	private static final int COLS = 3, PAGE = 15, ICON = 36, ROW = 52;
	private int page;
	/** How high the search field of an app is, under its title. */
	private static final int SEARCH = 18;
	private PhoneApps.App current;
	private int scroll;
	private int contentHeight;
	private EditBox search;
	/** Whether the app took the click and is being dragged. */
	private boolean held;

	/** Which app the telephone shows, nothing for its first screen; null when it is in one's pocket (phase 30 [DD-43]). */
	public static String mostra(Screen s) {
		return s instanceof PhoneScreen phone ? phone.current == null ? "" : phone.current.id() : null;
	}

	public PhoneScreen() {
		super(Component.translatable("trapani_mafia.phone.title"));
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = Math.max(4, (height - H) / 2);
		field(search == null ? "" : search.getValue());
	}

	/** Puts the search field of the app under its title, when it has one. */
	private void field(String typed) {
		if (search != null) {
			removeWidget(search);
			search = null;
		}
		Component hint = current == null ? null : current.search();
		if (hint == null) {
			return;
		}
		search = new EditBox(font, sx() + 20, sy() + 18 + 5, sw() - 28, 10, hint);
		search.setBordered(false);
		search.setTextColor(0xFF20242B);
		search.setTextShadow(false);
		search.setMaxLength(current.searchLength());
		search.setHint(hint.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
		search.setValue(typed);
		search.setResponder(text -> {
			scroll = 0;
			if (current != null) {
				current.typed(text);
			}
		});
		addRenderableWidget(search);
		setFocused(search);
	}

	/** Where the content of the app begins, under its title and its search field. */
	private int bar() {
		return 18 + (search == null ? 0 : SEARCH);
	}

	private int sx() {
		return left + 10;
	}

	private int sy() {
		return top + 26;
	}

	private int sw() {
		return W - 20;
	}

	private int sh() {
		return H - 52;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g) {
		if (current != null && search != null && current.cleared()) {
			search.setValue("");
		}
		// body with rounded corners
		g.fill(left + 3, top, left + W - 3, top + H, BODY);
		g.fill(left, top + 3, left + W, top + H - 3, BODY);
		g.fill(left + 1, top + 1, left + W - 1, top + H - 1, BODY);
		g.fill(left + 4, top + 4, left + W - 4, top + H - 4, BEZEL);
		// screen
		int x = sx(), y = sy(), w = sw(), h = sh();
		if (current == null) {
			wallpaper(g, x, y - 16, w, h + 16);
		} else {
			g.fill(x, y - 16, x + w, y + h, 0xFFF4F1EA);
		}
		statusBar(g, x, y - 16, w);
		if (current == null) {
			home(g, x, y, w, h);
		} else {
			g.fill(x, y, x + w, y + 18, current.color());
			g.text(font, "‹", x + 6, y + 5, 0xFFFFFFFF, false);
			it.trapanimafia.client.Talianu.text(g, font, current.name(), x + 16, y + 5, 0xFFFFFFFF, true);
			int bar = bar();
			if (search != null) {
				g.fill(x, y + 18, x + w, y + bar, 0xFFE6E0D4);
				g.fill(x + 4, y + 20, x + w - 4, y + bar - 2, 0xFFFFFFFF);
				g.blit(net.minecraft.client.gui.GuiPipeline.TEXTURED, PlaceIcon.SHEET, x + 6, y + 21, PlaceIcon.SEARCH.u(), 0f, 12, 12, PlaceIcon.WIDTH, 12, 0xFF8A93A0);
			}
			g.enableScissor(x, y + bar, x + w, y + h);
			// the Italian on hover only for what is visible in the scrolled app
			it.trapanimafia.client.Talianu.clip(x, y + bar, x + w, y + h);
			contentHeight = current.render(g, font, x + 4, y + bar + 4 - scroll, w - 8, h - bar - 4, scroll);
			it.trapanimafia.client.Talianu.unclip();
			g.disableScissor();
		}
		// home bar
		g.fill(left + W / 2 - 24, top + H - 14, left + W / 2 + 24, top + H - 11, 0xFF6A7380);
		super.extractRenderState(g);
		Crepe.disegna(g, left + 4, top + 4, left + W - 4, top + H - 4);
	}

	private static void wallpaper(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		int[] bands = {0xFF0E3A5C, 0xFF14507A, 0xFF1E6A96, 0xFF3A86A8, 0xFF7FA9B5, 0xFFE0A36A, 0xFFE8875A, 0xFFB25A48};
		int bh = Math.max(1, h / bands.length);
		for (int i = 0; i < bands.length; i++) {
			g.fill(x, y + i * bh, x + w, i == bands.length - 1 ? y + h : y + (i + 1) * bh, bands[i]);
		}
		// sea horizon and Egadi silhouette
		g.fill(x, y + h - 40, x + w, y + h, 0xFF1C4E6E);
		g.fill(x + 20, y + h - 46, x + 70, y + h - 40, 0xFF2C3E50);
		g.fill(x + 120, y + h - 44, x + 150, y + h - 40, 0xFF2C3E50);
	}

	private void statusBar(GuiGraphicsExtractor g, int x, int y, int w) {
		Minecraft mc = Minecraft.getInstance();
		long t = mc.level == null ? 0 : mc.level.getOverworldClockTime();
		long dayTicks = Math.floorMod(t, 24000L);
		int hour = (int) ((dayTicks / 1000 + 6) % 24);
		int minute = (int) (dayTicks % 1000 * 60 / 1000);
		int color = current == null ? TEXT : 0xFF20242B;
		g.text(font, String.format(Locale.ROOT, "%02d:%02d", hour, minute), x + 6, y + 4, color, false);
		g.text(font, "Trinacria", x + w - font.width("Trinacria") - 26, y + 4, color, false);
		g.fill(x + w - 20, y + 5, x + w - 6, y + 11, color);
		g.fill(x + w - 6, y + 7, x + w - 4, y + 9, color);
		// with the Sicilian language: the IT chip that shows the Italian beside the Sicilian in the apps
		it.trapanimafia.client.Talianu.chip(g, font, chipX(), y + 3);
	}

	/** Where the IT chip sits in the status bar, left of the operator's name. */
	private int chipX() {
		return sx() + sw() - font.width("Trinacria") - 30 - it.trapanimafia.client.Talianu.chipWidth(font);
	}

	private void home(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		PhoneData data = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.getAttached(PhoneFeature.PHONE);
		if (data != null) {
			g.centeredText(font, Component.literal(data.number()), x + w / 2, y + 6, 0xCCFFFFFF);
		}
		List<PhoneApps.App> apps = PhoneApps.apps();
		int pages = pages();
		page = Math.min(page, pages - 1);
		for (int i = page * PAGE; i < Math.min(apps.size(), (page + 1) * PAGE); i++) {
			PhoneApps.App app = apps.get(i);
			int cx = x + (i % COLS) * (w / COLS) + (w / COLS - ICON) / 2, cy = y + 20 + (i % PAGE / COLS) * ROW;
			var icon = Icone.di(app.id());
			if (icon != null) {
				Icone.disegna(g, icon, cx, cy, ICON);
			} else {
				g.fill(cx + 2, cy, cx + ICON - 2, cy + ICON, app.color());
				g.fill(cx, cy + 2, cx + ICON, cy + ICON - 2, app.color());
				app.icon(g, font, cx + ICON / 2, cy + ICON / 2);
			}
			g.centeredText(font, app.name(), cx + ICON / 2, cy + ICON + 3, TEXT);
			it.trapanimafia.client.Talianu.hover(g, font, app.name(), cx, cy, ICON, ICON + 13);
			int badge = app.badge();
			if (badge > 0) {
				g.fill(cx + ICON - 10, cy - 4, cx + ICON + 4, cy + 8, 0xFFE53935);
				g.centeredText(font, Component.literal(Integer.toString(Math.min(99, badge))), cx + ICON - 3, cy - 2, 0xFFFFFFFF);
			}
		}
		// the pages, when the apps are more than one screen
		for (int p = 0; pages > 1 && p < pages; p++) {
			int dx = x + w / 2 - pages * 5 + p * 10;
			g.fill(dx + 2, y + h - 8, dx + 7, y + h - 3, p == page ? 0xFFFFFFFF : 0x80FFFFFF);
		}
	}

	private static int pages() {
		return Math.max(1, (PhoneApps.apps().size() + PAGE - 1) / PAGE);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x(), my = event.y();
		int x = sx(), y = sy(), w = sw();
		if (it.trapanimafia.client.Talianu.chipClicked(font, chipX(), y - 13, mx, my)) {
			return true;
		}
		if (current == null) {
			List<PhoneApps.App> apps = PhoneApps.apps();
			for (int i = page * PAGE; i < Math.min(apps.size(), (page + 1) * PAGE); i++) {
				int cx = x + (i % COLS) * (w / COLS) + (w / COLS - ICON) / 2, cy = y + 20 + (i % PAGE / COLS) * ROW;
				if (mx >= cx && mx < cx + ICON && my >= cy && my < cy + ICON + 12) {
					open(apps.get(i));
					return true;
				}
			}
			if (pages() > 1 && my >= y + sh() - 12 && my < y + sh()) {
				page = (page + 1) % pages();
				return true;
			}
		} else if (my >= y && my < y + 18 && mx < x + 40) {
			if (!current.back()) {
				open(null);
			}
			return true;
		} else if (my >= y + bar() + 4 && my < y + sh() && mx >= x && mx < x + w) {
			if (current.click(mx - (x + 4), my - (y + bar() + 4 - scroll))) {
				held = true;
				return true;
			}
		}
		if (mx >= left + W / 2 - 30 && mx <= left + W / 2 + 30 && my >= top + H - 18 && my <= top + H - 6) {
			open(null);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** Opens an app, or goes back to the apps with null. */
	public void open(PhoneApps.App app) {
		current = app;
		scroll = 0;
		held = false;
		if (app != null) {
			app.onOpen();
		}
		field("");
	}

	/** The middle of the sign of an app on the first screen, for the autotest. */
	int[] sign(String id) {
		List<PhoneApps.App> apps = PhoneApps.apps();
		for (int i = 0; i < apps.size(); i++) {
			if (apps.get(i).id().equals(id)) {
				page = i / PAGE;
				return new int[] {sx() + (i % COLS) * (sw() / COLS) + sw() / COLS / 2, sy() + 20 + (i % PAGE / COLS) * ROW + ICON / 2};
			}
		}
		return new int[] {0, 0};
	}

	/** Where a point of the content of the app is on the screen, for the autotest. */
	int[] content(int x, int y) {
		return new int[] {sx() + 4 + x, sy() + bar() + 4 - scroll + y};
	}

	/** Writes in the search field, for the autotest. */
	void type(String text) {
		if (search != null) {
			search.setValue(text);
		}
	}

	/** The content of the app has changed page: from the top again. */
	void top() {
		scroll = 0;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (held && current != null) {
			current.drag(event.x() - (sx() + 4), event.y() - (sy() + bar() + 4 - scroll), dx, dy);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (held && current != null) {
			held = false;
			current.release(event.x() - (sx() + 4), event.y() - (sy() + bar() + 4 - scroll));
			return true;
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (current != null) {
			if (current.wheel(mouseX - (sx() + 4), mouseY - (sy() + bar() + 4 - scroll), vertical)) {
				return true;
			}
			scroll = (int) Math.max(0, Math.min(Math.max(0, contentHeight - (sh() - bar() - 4)), scroll - vertical * 14));
			return true;
		}
		if (vertical != 0 && pages() > 1) {
			page = Math.clamp(page - (int) Math.signum(vertical), 0, pages() - 1);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		boolean typing = search != null && search.isFocused();
		if (!typing && it.trapanimafia.client.Talianu.keyPressed(event)) {
			return true;
		}
		// one step back: inside the app, then to the apps; Escape on the apps closes the phone
		if (current != null && (event.isEscape() || event.key() == InputConstants.KEY_BACKSPACE && (!typing || search.getValue().isEmpty()))) {
			if (!current.back()) {
				open(null);
			}
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor g) {
		g.fill(0, 0, width, height, 0x55000000);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	public PhoneApps.App current() {
		return current;
	}
}
