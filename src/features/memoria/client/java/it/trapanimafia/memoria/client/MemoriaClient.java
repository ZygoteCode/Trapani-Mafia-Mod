package it.trapanimafia.memoria.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.client.test.ClientAutotest;
import it.trapanimafia.client.test.ClientAutotest.Step;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.phone.client.PhoneScreen;
import it.trapanimafia.world.client.Navigator;
import net.fabricmc.api.ClientModInitializer;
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
 * "Memoria": documentary entries on the innocent victims of the mafias in the Trapani area, with their sources
 * (assets/trapani_mafia/memoria/vittime.json). Not part of the game: no rewards, no missions, nothing celebratory;
 * the names of perpetrators are deliberately left out. Sources open in the browser after a confirmation.
 */
public final class MemoriaClient implements ClientModInitializer {
	static final String FILE = "memoria/vittime.json";

	public record Source(String title, String url) {
	}

	record Entry(String name, String roleIt, String roleEn, String date, String place, String textIt, String textEn, List<Source> sources,
			List<String> places) {
	}

	/** A step of a judicial chronology (phase 13 [36]): the date as the sources give it, the text in the two languages. */
	record Tappa(String date, String it, String en) {
	}

	/** The judicial chronology of a card: the steps, the family as a civil party, the sources; {@code match} is the card's name. */
	record Chronology(String match, List<Tappa> steps, String familyIt, String familyEn, List<Source> sources) {
	}

	static final String CHRONOLOGIES = "memoria/cronologie.json";

	/** The chronologies, by the name of their card (an empty map without the file). */
	static java.util.Map<String, Chronology> chronologies() {
		java.util.Map<String, Chronology> out = new java.util.HashMap<>();
		try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(TrapaniIds.id(CHRONOLOGIES))) {
			for (JsonElement e : JsonParser.parseReader(r).getAsJsonObject().getAsJsonArray("entries")) {
				JsonObject x = e.getAsJsonObject();
				List<Tappa> steps = new ArrayList<>();
				for (JsonElement s : x.getAsJsonArray("steps")) {
					JsonObject o = s.getAsJsonObject();
					steps.add(new Tappa(o.get("date").getAsString(), o.get("it").getAsString(), o.get("en").getAsString()));
				}
				out.put(x.get("match").getAsString(), new Chronology(x.get("match").getAsString(), List.copyOf(steps),
						x.has("famiglia_it") ? x.get("famiglia_it").getAsString() : "", x.has("famiglia_en") ? x.get("famiglia_en").getAsString() : "",
						sources(x.getAsJsonArray("sources"))));
			}
		} catch (java.io.FileNotFoundException e) {
			return out;
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.warn("Cronologie della Memoria non leggibili", e);
		}
		return out;
	}

	/** A place of the city named after one of the people of the Memoria, with its position (blocks). */
	record Place(String name, int x, int z) {
	}

	/** A place of the game that bears the real name of one of the victims (phase 27 [OS-15]): what is known of the name, when the sources were looked at, where it is. */
	record Named(String titleIt, String titleEn, String textIt, String textEn, String checked, int x, int z, List<Source> sources) {
	}

	record Book(List<Entry> entries, List<Named> named, String footerIt, String footerEn, List<Source> footerSources) {
		static final Book EMPTY = new Book(List.of(), List.of(), "", "", List.of());
	}

	static Book load() {
		try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(TrapaniIds.id(FILE))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			List<Entry> entries = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("entries")) {
				JsonObject x = e.getAsJsonObject();
				entries.add(new Entry(x.get("name").getAsString(), x.get("role_it").getAsString(), x.get("role_en").getAsString(),
						x.get("date").getAsString(), x.get("place").getAsString(), x.get("text_it").getAsString(), x.get("text_en").getAsString(),
						sources(x.getAsJsonArray("sources")), places(x.getAsJsonArray("places"))));
			}
			List<Named> named = new ArrayList<>();
			for (JsonElement e : o.has("luoghi") ? o.getAsJsonArray("luoghi") : new JsonArray()) {
				JsonObject x = e.getAsJsonObject();
				named.add(new Named(x.get("title_it").getAsString(), x.get("title_en").getAsString(), x.get("text_it").getAsString(), x.get("text_en").getAsString(), x.get("checked").getAsString(), x.get("x").getAsInt(), x.get("z").getAsInt(), sources(x.getAsJsonArray("sources"))));
			}
			return new Book(List.copyOf(entries), List.copyOf(named), o.get("footer_it").getAsString(), o.get("footer_en").getAsString(),
					sources(o.getAsJsonArray("footer_sources")));
		} catch (Exception e) {
			TrapaniMafiaMod.LOGGER.warn("Memoria non leggibile", e);
			return Book.EMPTY;
		}
	}

	private static List<String> places(JsonArray a) {
		List<String> out = new ArrayList<>();
		if (a != null) {
			for (JsonElement e : a) {
				out.add(e.getAsString());
			}
		}
		return List.copyOf(out);
	}

	/** Where a named square, street or school of the map is (centre of the square, middle of the street), or null. */
	static Place locate(String name) {
		var city = it.trapanimafia.world.CityRepository.get();
		if (city == null) {
			return null;
		}
		var data = city.data();
		for (var a : data.areas()) {
			if (name.equals(data.string(a.name()))) {
				double[] c = a.shape().centroid();
				return new Place(name, (int) Math.floor(c[0] / 10.0), (int) Math.floor(c[1] / 10.0));
			}
		}
		int[] street = city.streetMidpoint(name);
		if (street != null) {
			return new Place(name, street[0], street[1]);
		}
		for (var p : data.pois()) {
			if (name.equals(data.string(p.name()))) {
				return new Place(name, p.blockX(), p.blockZ());
			}
		}
		return null;
	}

	private static List<Source> sources(JsonArray a) {
		List<Source> out = new ArrayList<>();
		if (a != null) {
			for (JsonElement e : a) {
				out.add(new Source(e.getAsJsonObject().get("title").getAsString(), e.getAsJsonObject().get("url").getAsString()));
			}
		}
		return List.copyOf(out);
	}

	/** 1983-01-25 -> 25/01/1983 */
	static String date(String iso) {
		String[] p = iso.split("-");
		return p.length == 3 ? p[2] + "/" + p[1] + "/" + p[0] : iso;
	}

	@Override
	public void onInitializeClient() {
		PhoneApps.register(new MemoriaApp());
		PhoneApps.register(new StoriaApp());
		// the places named after the people of the Memoria, in grey on the phone map
		PhoneApps.registerMarkers(() -> {
			List<PhoneApps.Marker> out = new ArrayList<>();
			for (Place p : placesOfMemory()) {
				out.add(new PhoneApps.Marker(p.x(), p.z(), 0xFF9AA0A6, p.name()));
			}
			return out;
		});
		List<Step> steps = new ArrayList<>();
		steps.add(ctx -> {
			Book b = load();
			ctx.check(b.entries().size() >= 6, "Memoria: documentary entries loaded: " + b.entries().size());
			ctx.check(b.entries().stream().allMatch(e -> !e.sources().isEmpty() && e.sources().stream().allMatch(s -> s.url().startsWith("https://"))),
					"every Memoria entry has at least one https source");
			List<StoriaApp.Card> history = StoriaApp.load();
			ctx.check(history.size() >= 8 && history.stream().allMatch(c -> !c.sources().isEmpty()
					&& c.sources().stream().allMatch(s -> s.url().startsWith("https://"))), "history cards with https sources: " + history.size());
			long visitable = history.stream().filter(c -> StoriaApp.where(c) != null).count();
			ctx.check(visitable >= 4, "history cards with a place to walk to on the map: " + visitable);
			long named = b.entries().stream().flatMap(e -> e.places().stream()).count();
			List<Place> found = placesOfMemory();
			ctx.check(named >= 6 && found.size() == named, "places of the city named after the people of the Memoria, all on the map: " + found.size() + " of " + named
					+ " " + found.stream().map(Place::name).toList());
			if (!found.isEmpty()) {
				walk(found.getFirst());
				ctx.check(Navigator.chosen() != null, "the player can walk to " + found.getFirst().name());
				Navigator.stop();
			}
			ctx.mc.gui.setScreen(new PhoneScreen());
			return true;
		});
		steps.add(ClientAutotest.waitTicks(5));
		steps.add(ctx -> {
			if (ctx.mc.gui.screen() instanceof PhoneScreen phone) {
				phone.open(PhoneApps.apps().stream().filter(a -> a.id().equals("memoria")).findFirst().orElseThrow());
			}
			return true;
		});
		steps.add(ClientAutotest.waitTicks(10));
		steps.add(ctx -> {
			ctx.screenshot("32-telefono-memoria");
			ctx.mc.gui.setScreen(null);
			return true;
		});
		ClientAutotest.scenario("city", steps);
	}

	private static List<Place> placesCache;

	/** Every place of the Memoria found in the map data (cached). */
	static List<Place> placesOfMemory() {
		if (placesCache == null) {
			List<Place> out = new ArrayList<>();
			for (Entry e : load().entries()) {
				for (String name : e.places()) {
					Place p = locate(name);
					if (p != null) {
						out.add(p);
					}
				}
			}
			if (it.trapanimafia.world.CityRepository.get() == null) {
				return out; // the city data is not loaded yet: try again later
			}
			placesCache = List.copyOf(out);
		}
		return placesCache;
	}

	/** Walks there, along the streets and without a sound, or stops when one was already going there. */
	static void walk(Place to) {
		Navigator.Goal now = Navigator.chosen();
		if (now != null && now.x() == to.x() && now.z() == to.z()) {
			Navigator.stop();
		} else {
			Navigator.go(new Navigator.Goal(null, Component.literal(to.name()), to.x(), to.z(), 0xFF9AA0A6, 12, Component.translatable("trapani_mafia.memoria.arrived", to.name())));
		}
	}

	/** The phone app. */
	static final class MemoriaApp implements PhoneApps.App {
		private record Link(int y0, int y1, String url, Place place) {
		}

		private Book book = Book.EMPTY;
		private java.util.Map<String, Chronology> chronologies = java.util.Map.of();
		private final List<Link> links = new ArrayList<>();

		public String id() { return "memoria"; }
		public Component name() { return Component.translatable("trapani_mafia.phone.app.memoria"); }
		public int color() { return 0xFF3A3A3A; }
		public String glyph() { return "21/3"; }
		public int order() { return 90; }

		@Override
		public void onOpen() {
			book = load();
			chronologies = chronologies();
		}

		@Override
		public boolean click(double x, double y) {
			for (Link l : List.copyOf(links)) {
				if (y >= l.y0 && y < l.y1 && l.place != null) {
					// walk there: the phone closes and a quiet indication shows the way
					walk(l.place);
					Minecraft.getInstance().gui.setScreen(null);
					return true;
				}
				if (y >= l.y0 && y < l.y1) {
					Minecraft mc = Minecraft.getInstance();
					try {
						ConfirmLinkScreen.confirmLinkNow(mc.gui.screen(), new URI(l.url), false);
					} catch (Exception e) {
						TrapaniMafiaMod.LOGGER.warn("Link non valido: {}", l.url);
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
			y = wrap(g, font, Component.translatable("trapani_mafia.memoria.intro").withStyle(ChatFormatting.ITALIC), x, y, w, 0xFF4A5260);
			y += 6;
			for (Entry e : book.entries()) {
				y = wrap(g, font, Component.literal(e.name()).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
				y = wrap(g, font, Component.literal((english ? e.roleEn() : e.roleIt()) + " · " + date(e.date()) + " · " + e.place()), x, y, w, 0xFF6B7380);
				y = wrap(g, font, Component.literal(english ? e.textEn() : e.textIt()), x, y + 2, w, 0xFF20242B);
				Chronology chronology = chronologies.get(e.name());
				if (chronology != null) {
					y = wrap(g, font, Component.translatable("trapani_mafia.memoria.cronologia").withStyle(ChatFormatting.BOLD), x, y + 3, w, 0xFF4A5260);
					for (Tappa s : chronology.steps()) {
						y = wrap(g, font, Component.literal(date(s.date()) + " — " + (english ? s.en() : s.it())), x + 4, y, w - 4, 0xFF30353D);
					}
					String family = english ? chronology.familyEn() : chronology.familyIt();
					if (!family.isEmpty()) {
						y = wrap(g, font, Component.literal(family).withStyle(ChatFormatting.ITALIC), x + 4, y + 1, w - 4, 0xFF4A5260);
					}
					for (Source s : chronology.sources()) {
						int top = y;
						y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x + 4, y, w - 4, 0xFF2F5FA8);
						links.add(new Link(top - start, y - start, s.url(), null));
					}
					y += 2;
				}
				for (Source s : e.sources()) {
					int top = y;
					y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
					links.add(new Link(top - start, y - start, s.url(), null));
				}
				for (String name : e.places()) {
					Place p = locate(name);
					if (p == null) {
						continue;
					}
					var me = Minecraft.getInstance().player;
					int dist = me == null ? 0 : (int) Math.round(Math.hypot(p.x() + 0.5 - me.getX(), p.z() + 0.5 - me.getZ()));
					int top = y;
					y = wrap(g, font, Component.translatable("trapani_mafia.memoria.place", name, dist).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF3E6B5A);
					links.add(new Link(top - start, y - start, null, p));
				}
				g.fill(x, y + 3, x + w, y + 4, 0xFFDDD6C8);
				y += 9;
			}
			if (!book.named().isEmpty()) {
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.luoghi").withStyle(ChatFormatting.ITALIC), x, y, w, 0xFF4A5260) + 3;
			}
			for (Named n : book.named()) {
				y = wrap(g, font, Component.literal(english ? n.titleEn() : n.titleIt()).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
				y = wrap(g, font, Component.literal(english ? n.textEn() : n.textIt()), x, y + 2, w, 0xFF20242B);
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.verificato", date(n.checked())), x, y, w, 0xFF6B7380);
				for (Source s : n.sources()) {
					int top = y;
					y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
					links.add(new Link(top - start, y - start, s.url(), null));
				}
				int top = y;
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.portami").withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF3E6B5A);
				links.add(new Link(top - start, y - start, null, new Place(english ? n.titleEn() : n.titleIt(), n.x(), n.z())));
				g.fill(x, y + 3, x + w, y + 4, 0xFFDDD6C8);
				y += 9;
			}
			y = wrap(g, font, Component.literal(english ? book.footerEn() : book.footerIt()), x, y, w, 0xFF4A5260);
			for (Source s : book.footerSources()) {
				int top = y;
				y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
				links.add(new Link(top - start, y - start, s.url(), null));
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
}
