package it.trapanimafia.memoria.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import it.trapanimafia.TrapaniMafiaMod;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.phone.client.PhoneApps;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * «Provincia» (phase 12): the comuni of the province of Trapani, one page each, as the studies tell them: history, landscape, work, food, feasts, the words of the
 * place, its people, how to get there, «Lo sapevi?», and the documented history of the mafia and of the response to it, always after everything else and always
 * with the response. From the files assets/trapani_mafia/memoria/provincia_*.json. Who is at the station or at the port can leave from the page.
 */
public final class ProvinciaApp implements PhoneApps.App {
	public static final List<String> FILES = List.of("memoria/provincia_ae.json", "memoria/provincia_so.json", "memoria/provincia_eb.json");
	public static final List<String> SECTIONS = List.of("storia", "paesaggio", "lavoro", "cibo", "feste", "dialetto", "persone", "trasporti", "lo_sapevi", "mafia_antimafia");

	/** A comune: its names, its area, how many live there, how one goes, its hamlets, its pages in Italian and English, its sources. */
	public record Comune(String id, String name, String nameScn, String area, String inhabitants, String travel, int minutes, List<String> frazioni,
						 Map<String, String[]> sections, List<MemoriaClient.Source> sources) {
		public String text(String section, boolean english) {
			String[] t = sections.get(section);
			return t == null ? "" : english && !t[1].isEmpty() ? t[1] : t[0];
		}
	}

	private record Link(int y0, int y1, String url, String comune, boolean travel) {
	}

	private static List<Comune> all;
	private final List<Link> links = new ArrayList<>();
	private String open;

	/** Every comune of the province, read once. */
	public static synchronized List<Comune> all() {
		if (all == null) {
			List<Comune> out = new ArrayList<>();
			for (String file : FILES) {
				try (Reader r = Minecraft.getInstance().getResourceManager().openAsReader(TrapaniIds.id(file))) {
					JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
					for (JsonElement e : o.getAsJsonArray("comuni")) {
						out.add(read(e.getAsJsonObject()));
					}
				} catch (Exception e) {
					TrapaniMafiaMod.LOGGER.warn("Provincia: {} non leggibile", file, e);
				}
			}
			all = List.copyOf(out);
		}
		return all;
	}

	/** One comune by its id, or null. */
	public static Comune of(String id) {
		for (Comune c : all()) {
			if (c.id().equals(id)) {
				return c;
			}
		}
		return null;
	}

	static Comune read(JsonObject x) {
		Map<String, String[]> sections = new LinkedHashMap<>();
		JsonObject s = x.getAsJsonObject("sections");
		for (String k : SECTIONS) {
			if (s != null && s.has(k)) {
				JsonObject t = s.getAsJsonObject(k);
				sections.put(k, new String[] {t.has("it") ? t.get("it").getAsString() : "", t.has("en") ? t.get("en").getAsString() : ""});
			}
		}
		List<String> frazioni = new ArrayList<>();
		if (x.has("frazioni")) {
			x.getAsJsonArray("frazioni").forEach(f -> frazioni.add(f.getAsString()));
		}
		List<MemoriaClient.Source> sources = new ArrayList<>();
		if (x.has("sources")) {
			for (JsonElement e : x.getAsJsonArray("sources")) {
				sources.add(new MemoriaClient.Source(e.getAsJsonObject().get("title").getAsString(), e.getAsJsonObject().get("url").getAsString()));
			}
		}
		return new Comune(x.get("id").getAsString(), x.get("name").getAsString(), x.has("name_scn") ? x.get("name_scn").getAsString() : x.get("name").getAsString(),
				x.get("area").getAsString(), x.has("inhabitants") ? x.get("inhabitants").getAsString() : "", x.has("travel") ? x.get("travel").getAsString() : "bus",
				x.has("minutes") ? x.get("minutes").getAsInt() : 0, List.copyOf(frazioni), Map.copyOf(sections), List.copyOf(sources));
	}

	/** Asks the server for the trip: set by the travel feature, which knows the coaches and the boats. */
	public static java.util.function.Consumer<String> traveller = id -> {
	};
	/** Whether the player stands where a trip to a comune leaves from: set by the travel feature. */
	public static java.util.function.Predicate<String> canLeave = id -> false;

	public String id() { return "provincia"; }
	public Component name() { return Component.translatable("trapani_mafia.phone.app.provincia"); }
	public int color() { return 0xFF3E6B8A; }
	public String glyph() { return "Prv"; }
	public int order() { return 89; }

	@Override
	public void onOpen() {
		open = null;
		all();
	}

	@Override
	public boolean click(double x, double y) {
		for (Link l : List.copyOf(links)) {
			if (y >= l.y0 && y < l.y1) {
				Minecraft mc = Minecraft.getInstance();
				if (l.travel) {
					traveller.accept(l.comune);
					mc.gui.setScreen(null);
				} else if (l.comune != null) {
					open = l.comune.isEmpty() ? null : l.comune;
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
		Comune c = open == null ? null : of(open);
		if (c == null) {
			y = wrap(g, font, Component.translatable("trapani_mafia.provincia.intro").withStyle(ChatFormatting.ITALIC), x, y, w, 0xFF4A5260);
			String area = "";
			for (Comune k : all()) {
				if (!k.area().equals(area)) {
					area = k.area();
					y += 4;
					y = wrap(g, font, Component.translatable("trapani_mafia.provincia.area." + area).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF3E6B8A);
				}
				int top = y;
				y = wrap(g, font, Component.literal("• " + k.name() + (k.inhabitants().isEmpty() ? "" : "  ·  " + k.inhabitants())), x, y, w, 0xFF20242B);
				links.add(new Link(top - start, y - start, null, k.id(), false));
			}
			return y - start + 4;
		}
		int top = y;
		y = wrap(g, font, Component.translatable("trapani_mafia.provincia.indietro").withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
		links.add(new Link(top - start, y - start, null, "", false));
		y += 2;
		y = wrap(g, font, Component.literal(c.name() + (c.nameScn().equals(c.name()) ? "" : " (" + c.nameScn() + ")")).withStyle(ChatFormatting.BOLD), x, y, w, 0xFF20242B);
		if (!c.inhabitants().isEmpty()) {
			y = wrap(g, font, Component.translatable("trapani_mafia.provincia.abitanti", c.inhabitants()), x, y, w, 0xFF8A6D3B);
		}
		if (!c.frazioni().isEmpty()) {
			y = wrap(g, font, Component.translatable("trapani_mafia.provincia.frazioni", String.join(", ", c.frazioni())), x, y, w, 0xFF6A7480);
		}
		// how to get there, and, from where one leaves, the trip
		y = wrap(g, font, Component.translatable("trapani_mafia.provincia.viaggio." + c.travel(), c.minutes()), x, y + 2, w, 0xFF3E6B5A);
		if (canLeave.test(c.id())) {
			top = y;
			y = wrap(g, font, Component.translatable("trapani_mafia.provincia.parti").withStyle(ChatFormatting.UNDERLINE, ChatFormatting.BOLD), x, y, w, 0xFF2E7D4F);
			links.add(new Link(top - start, y - start, null, c.id(), true));
		}
		for (String section : SECTIONS) {
			String text = c.text(section, english);
			if (text.isEmpty()) {
				continue;
			}
			y += 4;
			y = wrap(g, font, Component.translatable("trapani_mafia.provincia.sezione." + section).withStyle(ChatFormatting.BOLD), x, y, w,
					section.equals("mafia_antimafia") ? 0xFF6A3B3B : 0xFF3E6B8A);
			y = wrap(g, font, Component.literal(text), x, y, w, 0xFF20242B);
		}
		y += 4;
		for (MemoriaClient.Source s : c.sources()) {
			top = y;
			y = wrap(g, font, Component.translatable("trapani_mafia.memoria.source", s.title()).withStyle(ChatFormatting.UNDERLINE), x, y, w, 0xFF2F5FA8);
			links.add(new Link(top - start, y - start, s.url(), null, false));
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
