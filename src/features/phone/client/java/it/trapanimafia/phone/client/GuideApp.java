package it.trapanimafia.phone.client;

import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.client.Talianu;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.client.Navigator;
import it.trapanimafia.world.guide.Guida;
import it.trapanimafia.world.guide.Oggi;
import it.trapanimafia.world.guide.Orari;
import it.trapanimafia.world.guide.Scene;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * "Guida" (NC-96): the places of the Atlante with their two lines and their source, the shops open now, where to eat, the offices,
 * the stops, what one keeps as a favourite, and a search that finds a street with its number as well as the nearest chemist. From
 * every page one is led there along the streets, or sees it on the map.
 */
final class GuideApp implements PhoneApps.App {
	private enum Tab {
		METE(PlaceIcon.STAR, 0xC79A3B), APERTI(PlaceIcon.CLOCK, 0x2E9E5B), PREFERITI(PlaceIcon.HEART, 0xC4435A), MANGIARE(PlaceIcon.CUP, 0xC4632E), BOTTEGHE(PlaceIcon.BAG, 0x8A5FA8),
		SALUTE(PlaceIcon.CROSS, 0x3FA35B), UFFICI(PlaceIcon.COLUMNS, 0x4A6FA5), FERMATE(PlaceIcon.BUS, 0x3D6FB5), DORMIRE(PlaceIcon.BED, 0x9A7B52);

		final PlaceIcon icon;
		final int colour;

		Tab(PlaceIcon icon, int colour) {
			this.icon = icon;
			this.colour = colour;
		}

		Component title() {
			return Component.translatable("trapani_mafia.guida." + name().toLowerCase(java.util.Locale.ROOT));
		}
	}

	private record Button(int x0, int y0, int x1, int y1, Runnable what) {
	}

	private final List<Button> buttons = new ArrayList<>();
	private Tab tab = Tab.METE;
	private String query = "";
	private List<Guida.Found> shown = List.of();
	private Guida.Found page;
	private int asked;
	private long when;

	public String id() { return "guida"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.guida"); }
	public int color() { return 0xFFC79A3B; }
	public String glyph() { return ""; }
	public int order() { return 41; }

	@Override
	public void icon(GuiGraphicsExtractor g, Font font, int cx, int cy) {
		PlaceIcon.STAR.large(g, cx, cy);
	}

	@Override
	public Component search() {
		return Component.translatable("trapani_mafia.guida.cerca");
	}

	@Override
	public void onOpen() {
		query = "";
		page = null;
		ask();
	}

	@Override
	public void typed(String text) {
		query = text.trim();
		page = null;
		ask();
	}

	@Override
	public boolean back() {
		if (page != null) {
			page = null;
			top();
			return true;
		}
		return false;
	}

	@Override
	public boolean click(double x, double y) {
		for (Button b : List.copyOf(buttons)) {
			if (x >= b.x0 && x < b.x1 && y >= b.y0 && y < b.y1) {
				b.what.run();
				return true;
			}
		}
		return false;
	}

	/** What the list shows, and the page that is open: for the autotest. */
	List<Guida.Found> shown() {
		return shown;
	}

	Guida.Found opened() {
		return page;
	}

	/** The middle of the button that leads to the place of the page. */
	int[] guide() {
		return guide;
	}

	private int[] guide = {0, 0};

	private static void top() {
		if (Minecraft.getInstance().gui.screen() instanceof PhoneScreen phone) {
			phone.top();
		}
	}

	/** Opens the page of a place from elsewhere (the map). */
	static void show(Guida.Found f) {
		if (Minecraft.getInstance().gui.screen() instanceof PhoneScreen phone) {
			for (PhoneApps.App a : PhoneApps.apps()) {
				if (a instanceof GuideApp guide) {
					phone.open(guide);
					guide.page = f;
				}
			}
		}
	}

	/** Looks for what was typed, or fills the list, on another thread. */
	private void ask() {
		Minecraft mc = Minecraft.getInstance();
		// in a town of the province, the places of that town
		CityRepository.Loaded near = mc.player == null ? null : CityRepository.ready(mc.player.getBlockX(), mc.player.getBlockZ());
		CityRepository.Loaded city = near == null ? CityRepository.get() : near;
		if (mc.player == null || city == null) {
			shown = List.of();
			return;
		}
		int mine = ++asked;
		when = Util.getMillis();
		String q = query, language = Places.language();
		Tab t = tab;
		double x = mc.player.getX(), z = mc.player.getZ();
		double[] now = Places.now();
		List<String> kept = t == Tab.PREFERITI ? Preferiti.all() : List.of(), lately = t == Tab.PREFERITI ? Preferiti.lately() : List.of();
		CompletableFuture.supplyAsync(() -> {
			if (!q.isEmpty()) {
				return Guida.search(city, q, x, z, language, I18n::get, 40);
			}
			return switch (t) {
				case APERTI -> Guida.open(city, x, z, (long) now[0], now[1], 900, 50);
				case PREFERITI -> {
					List<Guida.Found> out = new ArrayList<>();
					for (String id : kept) {
						add(out, Guida.byId(city, id, language));
					}
					for (String id : lately) {
						if (!kept.contains(id)) {
							add(out, Guida.byId(city, id, language));
						}
					}
					yield out;
				}
				default -> Guida.near(city, Guida.Category.valueOf(t.name()), x, z, language, 50);
			};
		}, Util.backgroundExecutor()).whenCompleteAsync((found, error) -> {
			if (error != null) {
				TrapaniMafiaMod.LOGGER.warn("Guida: ricerca non riuscita", error);
			}
			if (mine == asked) {
				shown = found == null ? List.of() : found;
			}
		}, mc);
	}

	private static void add(List<Guida.Found> to, Guida.Found f) {
		if (f != null) {
			to.add(f);
		}
	}

	// ------------------------------------------------------------------ drawing

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		buttons.clear();
		return page != null ? page(g, font, page, x, y, w) : list(g, font, x, y, w);
	}

	private int list(GuiGraphicsExtractor g, Font font, int x, int y, int w) {
		int start = y;
		if (query.isEmpty()) {
			// the lists, as signs; the name of the one chosen under them
			int step = w / Tab.values().length;
			for (Tab t : Tab.values()) {
				int cx = x + t.ordinal() * step + (step - 16) / 2;
				t.icon.draw(g, cx, y, t == tab ? t.colour : 0xB9B2A6);
				Talianu.hover(g, font, t.title(), cx, y, 16, 16);
				buttons.add(new Button(cx - 1 - x, y - start, cx + 17 - x, y - start + 18, () -> {
					tab = t;
					top();
					ask();
				}));
			}
			y += 20;
			Talianu.text(g, font, tab.title().copy().withStyle(ChatFormatting.BOLD), x, y, 0xFF000000 | tab.colour, false);
			y += 13;
			if (tab == Tab.APERTI && Util.getMillis() - when > 6000) {
				ask(); // one walks, and the hours go by
			}
			if (tab == Tab.METE) {
				y = today(g, font, x, y, w, start);
			}
		}
		if (shown.isEmpty()) {
			Component none = Component.translatable(!query.isEmpty() ? "trapani_mafia.guida.niente" : tab == Tab.PREFERITI ? "trapani_mafia.guida.nessun_preferito" : "trapani_mafia.guida.vuota");
			return y + BuiltinApps.wrap(g, font, none, x, y, w, Places.GREY) + 4 - start;
		}
		for (Guida.Found f : shown) {
			int row = y;
			PlaceIcon.of(f).draw(g, x, y + 2, f.colour());
			g.text(font, it.trapanimafia.client.Corto.di(font, Places.name(f).getString(), w - 36), x + 20, y + 1, Places.INK, false);
			Component state = f.poi() == null ? null : Places.hours(f);
			String what = Places.what(f).getString();
			g.text(font, it.trapanimafia.client.Corto.di(font, what, w - 36), x + 20, y + 11, Places.GREY, false);
			if (state != null && !Places.open(f)) {
				// what is shut says so in a glance
				g.fill(x + 11, y + 13, x + 17, y + 19, 0xFFF4F1EA);
				g.fill(x + 12, y + 14, x + 16, y + 18, Places.RED);
			}
			boolean kept = Preferiti.has(f.id());
			PlaceIcon.HEART.plain(g, x + w - 13, y + 4, kept ? 0xFFC4435A : 0xFFCFC7B8);
			buttons.add(new Button(w - 16, row - start, w, row - start + 20, () -> Preferiti.toggle(f.id())));
			buttons.add(new Button(0, row - start, w - 16, row - start + 22, () -> {
				page = f;
				top();
			}));
			g.fill(x + 20, y + 22, x + w, y + 23, 0xFFDDD6C8);
			y += 25;
		}
		return y - start;
	}

	/** What there is in town today, over the places of always. */
	private int today(GuiGraphicsExtractor g, Font font, int x, int y, int w, int start) {
		double[] now = Places.now();
		List<Oggi.Voce> voices = Oggi.of((long) now[0], now[1]);
		for (Oggi.Voce v : voices) {
			int colour = v.where() == null ? 0xB8483C : v.where().colour();
			g.fill(x, y, x + w, y + 22, 0xFFFBF4E2);
			g.fill(x, y, x + 3, y + 22, 0xFF000000 | colour);
			Talianu.text(g, font, Component.translatable(v.key()).withStyle(ChatFormatting.BOLD), x + 7, y + 2, Places.INK, false);
			String when = now[1] >= v.from() ? Component.translatable("trapani_mafia.oggi.fino", Orari.clock(v.to())).getString() : Component.translatable("trapani_mafia.oggi.dalle", Orari.clock(v.from())).getString();
			g.text(font, it.trapanimafia.client.Corto.di(font, v.where() == null ? when : when + " · " + Places.far(v.where()).getString(), w - 10), x + 7, y + 12, Places.GREY, false);
			if (v.where() != null) {
				buttons.add(new Button(0, y - start, w, y - start + 22, () -> {
					page = v.where();
					top();
				}));
			}
			y += 25;
		}
		return voices.isEmpty() ? y : y + 4;
	}

	private int page(GuiGraphicsExtractor g, Font font, Guida.Found f, int x, int y, int w) {
		int start = y;
		PlaceIcon.of(f).draw(g, x, y, f.colour());
		int ty = y;
		for (var line : font.split(Places.name(f).withStyle(ChatFormatting.BOLD), w - 22)) {
			g.text(font, line, x + 21, ty, Places.INK, false);
			ty += 10;
		}
		g.text(font, Places.what(f), x + 21, ty, Places.GREY, false);
		y = Math.max(y + 20, ty + 14);
		if (f.poi() != null) {
			Component state = Places.hours(f);
			if (state != null) {
				Talianu.text(g, font, state, x, y, Places.open(f) ? Places.GREEN : Places.RED, false);
				y += 11;
				double[] today = it.trapanimafia.world.guide.Bottega.di(f.poi(), f.ref(), (long) Places.now()[0]).ore();
				StringBuilder hours = new StringBuilder();
				for (int k = 0; today != null && k + 1 < today.length; k += 2) {
					hours.append(hours.isEmpty() ? "" : ", ").append(Orari.clock(today[k])).append("-").append(Orari.clock(today[k + 1]));
				}
				if (!hours.isEmpty()) {
					y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.guida.oggi", hours.toString()), x, y, w, Places.GREY);
				}
				y += 3;
			}
		}
		CityRepository.Loaded city = CityRepository.ready((int) Math.floor(f.x()), (int) Math.floor(f.z()));
		String street = city == null ? "" : Guida.street(city, f.x(), f.z());
		if (!street.isEmpty() && !street.equals(f.name())) {
			g.text(font, it.trapanimafia.client.Corto.di(font, street, w), x, y, 0xFF4A5260, false);
			y += 13;
		}
		if (f.meta() != null) {
			y += BuiltinApps.wrap(g, font, Component.literal(f.meta().text(Places.language())), x, y, w, Places.INK) + 4;
			Scene.Luogo told = Scene.at(f.meta().id());
			if (told != null) {
				y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.luogo.here", Orari.clock(told.from()), Orari.clock(told.to())), x, y, w, Places.GREEN) + 4;
			}
		}
		double[] now = Places.now();
		boolean event = f.id().startsWith("oggi:");
		if (event) {
			for (Oggi.Voce v : Oggi.of((long) now[0], now[1])) {
				if (v.where() != null && v.where().id().equals(f.id())) {
					y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.guida.oggi", Orari.clock(v.from()) + "-" + Orari.clock(v.to())), x, y, w, Places.GREY) + 2;
					if (v.news() != null) {
						y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.news.special." + v.news()), x, y, w, Places.INK) + 4;
					}
				}
			}
		}
		if (f.poi() == PoiKind.BUS_STOP && DailyEvents.of((long) now[0]) == DailyEvents.Event.SCIOPERO) {
			y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.news.special.sciopero"), x, y, w, Places.RED) + 4;
		}
		int half = (w - 4) / 2;
		boolean going = Navigator.chosen() != null && Navigator.chosen().x() == f.x() && Navigator.chosen().z() == f.z();
		guide = new int[] {half / 2, y - start + 8};
		button(g, font, Component.translatable(going ? "trapani_mafia.guida.smetti" : "trapani_mafia.guida.guidami"), x, y, half, going ? Places.RED : Places.GREEN, x, start, () -> {
			if (going) {
				Navigator.stop();
			} else {
				Places.guide(f);
			}
		});
		button(g, font, Component.translatable("trapani_mafia.guida.mappa"), x + half + 4, y, half, 0xFF3D7BD9, x, start, () -> MapApp.show(f));
		y += 20;
		if (!event) { // what is here today is gone tomorrow: nothing to keep
			button(g, font, Component.translatable("trapani_mafia.guida.portami"), x, y, half, 0xFF6C7A89, x, start, () -> Places.take(f));
			button(g, font, Component.translatable(Preferiti.has(f.id()) ? "trapani_mafia.guida.togli" : "trapani_mafia.guida.tieni"), x + half + 4, y, half, 0xFFC4435A, x, start,
					() -> Preferiti.toggle(f.id()));
		}
		y += 24;
		if (f.meta() != null) {
			int top = y;
			y += BuiltinApps.wrap(g, font, Component.translatable("trapani_mafia.guida.fonte", f.meta().source()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
			buttons.add(new Button(0, top - start, w, y - start, () -> link(f.meta().url())));
		}
		return y - start + 4;
	}

	private void button(GuiGraphicsExtractor g, Font font, Component label, int x, int y, int w, int colour, int originX, int originY, Runnable what) {
		Places.button(g, font, label, x, y, w, 16, colour);
		buttons.add(new Button(x - originX, y - originY, x - originX + w, y - originY + 16, what));
	}

	private static void link(String url) {
		try {
			ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().gui.screen(), new URI(url), false);
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.warn("Link non valido: {}", url);
		}
	}
}
