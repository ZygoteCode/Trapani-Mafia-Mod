package it.trapanimafia.memoria.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.world.CityLocator;
import it.trapanimafia.world.CityRepository;
import it.trapanimafia.world.city.CityEnums.Landmark;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.io.Reader;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * "Storia": "Trapani che non c'è più", short cards on the history of the town (Drepanon, the Giudecca, the clock of
 * 1596, the Teatro Garibaldi, the tram, 6 April 1943, the 1976 flood...) from docs/studi/TRAPANI.md, each with its
 * sources and, where it still exists, the place on the map to walk to (assets/trapani_mafia/memoria/storia.json).
 */
final class StoriaApp implements PhoneApps.App {
	static final String FILE = "memoria/storia.json";

	record Card(String titleIt, String titleEn, String years, String textIt, String textEn, String place, String landmark,
				List<MemoriaClient.Source> sources) {
	}

	private record Link(int y0, int y1, String url, MemoriaClient.Place place) {
	}

	private List<Card> cards = List.of();
	private final List<Link> links = new ArrayList<>();

	static List<Card> load() {
		try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(TrapaniIds.id(FILE))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			List<Card> out = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("entries")) {
				JsonObject x = e.getAsJsonObject();
				List<MemoriaClient.Source> sources = new ArrayList<>();
				for (JsonElement s : x.getAsJsonArray("sources")) {
					sources.add(new MemoriaClient.Source(s.getAsJsonObject().get("title").getAsString(), s.getAsJsonObject().get("url").getAsString()));
				}
				out.add(new Card(x.get("title_it").getAsString(), x.get("title_en").getAsString(), x.get("years").getAsString(),
						x.get("text_it").getAsString(), x.get("text_en").getAsString(), x.get("place").getAsString(), x.get("landmark").getAsString(),
						List.copyOf(sources)));
			}
			return List.copyOf(out);
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.warn("Storia non leggibile", e);
			return List.of();
		}
	}

	/** Where a card can be visited: a monument of the map or a named street or square, or null. */
	static MemoriaClient.Place where(Card c) {
		if (!c.landmark().isEmpty() && !c.landmark().equals("NONE")) { // «NONE» is no monument: the name of the place counts
			CityRepository.Loaded city = CityRepository.get();
			int[] at;
			try {
				at = city == null ? null : CityLocator.landmarkCentroid(city, Landmark.valueOf(c.landmark()));
			} catch (IllegalArgumentException e) {
				at = null;
			}
			return at == null ? null : new MemoriaClient.Place(c.titleIt(), at[0], at[1]);
		}
		return c.place().isEmpty() ? null : MemoriaClient.locate(c.place());
	}

	public String id() { return "storia"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.storia"); }
	public int color() { return 0xFF8A6D3B; }
	public String glyph() { return "Sto"; }
	public int order() { return 88; }

	@Override
	public void onOpen() {
		cards = load();
	}

	@Override
	public boolean click(double x, double y) {
		for (Link l : List.copyOf(links)) {
			if (y >= l.y0 && y < l.y1) {
				Minecraft mc = Minecraft.getInstance();
				if (l.place != null) {
					MemoriaClient.walk(l.place);
					mc.gui.setScreen(null);
				} else {
					try {
						ConfirmLinkScreen.confirmLinkNow(mc.gui.screen(), new URI(l.url), false);
					} catch (Exception e) {
						TrapaniMafiaMod.LOGGER.warn("Link non valido: {}", l.url);
					}
				}
				return true;
			}
		}
		return false;
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		links.clear();
		int start = y;
		boolean english = Minecraft.getInstance().getLanguageManager().getSelected().startsWith("en");
		y = wrap(g, font, Component.translatable("trapani_mafia.storia.intro").withStyle(ChatFormatting.ITALIC), x, y, w, 0xFF4A5260);
		y += 6;
		for (Card c : cards) {
			y = wrap(g, font, Component.literal(english ? c.titleEn() : c.titleIt()).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
			y = wrap(g, font, Component.literal(c.years()), x, y, w, 0xFF8A6D3B);
			y = wrap(g, font, Component.literal(english ? c.textEn() : c.textIt()), x, y + 2, w, 0xFF20242B);
			MemoriaClient.Place p = where(c);
			if (p != null) {
				int top = y;
				y = wrap(g, font, Component.translatable("trapani_mafia.storia.go").withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF3E6B5A);
				links.add(new Link(top - start, y - start, null, p));
			}
			for (MemoriaClient.Source s : c.sources()) {
				int top = y;
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
				links.add(new Link(top - start, y - start, s.url(), null));
			}
			g.fill(x, y + 3, x + w, y + 4, 0xFFDDD6C8);
			y += 9;
		}
		return y - start + 4;
	}

	private static int wrap(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(text, w)) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}
}
