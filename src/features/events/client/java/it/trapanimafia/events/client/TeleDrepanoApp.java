package it.trapanimafia.events.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.Granata;
import it.trapanimafia.phone.PhoneData;
import it.trapanimafia.phone.PhoneFeature;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.client.PhoneApps;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

/**
 * The invented local TV, «Tele Drepano» (phase 16 [NC-86]): the schedule of the day, what is on now, and the evening news that reads the headlines of the
 * Gazzetta. The programmes follow the town: the match of the Granata on match days, the weather with the wind of the day, the long night of the feasts.
 */
final class TeleDrepanoApp implements PhoneApps.App {
	private static final int INK = 0xFF20242B, GREY = 0xFF6B7380, NOW = 0xFFB23A48;

	public String id() { return "tele_drepano"; }
	public Component name() { return Component.translatable("trapani_mafia.tv.nome"); }
	public int color() { return 0xFF2C4F7C; }
	public String glyph() { return "TV"; }
	public int order() { return 72; }

	/** A programme: from which hour, its key. */
	record Programma(double from, String key) {
	}

	/** The schedule of a day. */
	static List<Programma> schedule(long day) {
		List<Programma> out = new ArrayList<>();
		out.add(new Programma(7, "buongiorno"));
		out.add(new Programma(9.5, CityWeather.of(day) == CityWeather.Wind.SCIROCCO ? "meteo_scirocco" : "meteo"));
		out.add(new Programma(10, "mercati"));
		out.add(new Programma(13.5, "tg"));
		out.add(new Programma(15, "cantastorie"));
		out.add(new Programma(17, Granata.matchDay(day) ? "partita" : "rioni"));
		out.add(new Programma(20, "tg"));
		out.add(new Programma(20.75, CityCalendar.festa(day).isEmpty() ? "film" : "festa"));
		out.add(new Programma(23.5, "notte"));
		return out;
	}

	/** A headline of the Gazzetta from its key, as the news app reads it. */
	private static Component headline(String news) {
		String[] parts = NewsDesk.words(news).split("\\|");
		Object[] args = new Object[parts.length - 1];
		for (int i = 1; i < parts.length; i++) {
			args[i - 1] = parts[i].startsWith("=") ? Component.literal(parts[i].substring(1)) : Component.translatable(parts[i]);
		}
		return Component.translatable(parts[0], args);
	}

	private static int line(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(text, w)) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}

	@Override
	public int render(GuiGraphicsExtractor g, Font font, int x, int y, int w, int h, int scroll) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) {
			return 0;
		}
		int start = y;
		long clock = mc.level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		y = line(g, font, Component.translatable("trapani_mafia.tv.testata").withStyle(ChatFormatting.BOLD), x, y, w, 0xFF2C4F7C);
		y += 2;
		List<Programma> today = schedule(day);
		String on = null;
		for (int i = 0; i < today.size(); i++) {
			Programma p = today.get(i);
			double end = i + 1 < today.size() ? today.get(i + 1).from() : 24;
			boolean now = hour >= p.from() && hour < end;
			if (now) {
				on = p.key();
			}
			String time = String.format(java.util.Locale.ROOT, "%02d:%02d", (int) p.from(), (int) Math.round((p.from() % 1) * 60));
			g.text(font, time, x, y, now ? NOW : GREY, false);
			y = line(g, font, Component.translatable("trapani_mafia.tv." + p.key()), x + 34, y, w - 34, now ? NOW : INK);
		}
		if ("tg".equals(on)) {
			// the news reads the Gazzetta's headlines
			y += 6;
			y = line(g, font, Component.translatable("trapani_mafia.tv.in_onda").withStyle(ChatFormatting.BOLD), x, y, w, NOW);
			PhoneData d = mc.player.getAttached(PhoneFeature.PHONE);
			if (d != null) {
				for (String key : d.news().subList(0, Math.min(3, d.news().size()))) {
					y = line(g, font, Component.literal("• ").append(headline(key)), x, y, w, INK);
				}
			}
		}
		return y - start + 4;
	}
}
