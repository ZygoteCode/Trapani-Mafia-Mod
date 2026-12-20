package it.trapanimafia.viaggi.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.phone.client.PhoneApps;
import it.trapanimafia.world.live.mare.Navigazione;
import it.trapanimafia.world.live.mare.Viaggio;
import it.trapanimafia.world.live.treno.Treni;
import it.trapanimafia.world.signals.Linee;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * The departures board (phase 16 [NC-66]): the next buses at the nearest stop, each with its line, where it goes, in how many minutes and how late it
 * is; the trains for Paceco and Marsala; the hydrofoils for the Egadi, or that they do not go with the maestrale; and the strike, when there is one.
 * It reads the same timetable the buses follow, so what it says is what comes.
 */
final class PartenzeApp implements PhoneApps.App {
	private static final int INK = 0xFF20242B, GREY = 0xFF6B7380, LATE = 0xFFB23A48, HEAD = 0xFF1F5F8B;

	public String id() { return "partenze"; }
	public Component name() { return Component.translatable("trapani_mafia.partenze.nome"); }
	public int color() { return 0xFF1F5F8B; }
	public String glyph() { return "BUS"; }
	public int order() { return 44; }

	private static int line(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		for (FormattedCharSequence l : font.split(text, w)) {
			g.text(font, l, x, y, color, false);
			y += 10;
		}
		return y;
	}

	private static String time(double clock) {
		double hour = CityCalendar.hour((long) clock);
		int m = (int) Math.round(hour * 60) % (24 * 60);
		return String.format(java.util.Locale.ROOT, "%02d:%02d", m / 60, m % 60);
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
		int px = mc.player.getBlockX(), pz = mc.player.getBlockZ();
		if (Linee.sciopero(day)) {
			y = line(g, font, Component.translatable("trapani_mafia.partenze.sciopero").withStyle(ChatFormatting.BOLD), x, y, w, LATE);
			y += 3;
		}
		// the buses at the nearest stop
		String stop = null;
		double nearest = 90;
		for (Linee.Linea l : Linee.all()) {
			for (Linee.Fermata f : l.stops) {
				double d = Math.hypot(f.x() - px, f.z() - pz);
				if (d < nearest) {
					nearest = d;
					stop = f.name();
				}
			}
		}
		y = line(g, font, Component.translatable("trapani_mafia.partenze.autobus", stop == null ? "—" : stop).withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		List<Linee.Passa> next = stop == null ? List.of() : Linee.at(px, pz, 90, day, hour);
		if (next.isEmpty()) {
			y = line(g, font, Component.translatable("trapani_mafia.partenze.nessuno"), x, y, w, GREY);
		}
		for (Linee.Passa p : next.subList(0, Math.min(6, next.size()))) {
			int late = p.line().late(day, hour, p.way());
			Component row = Component.translatable("trapani_mafia.partenze.riga", p.line().label, p.towards(), p.minutes());
			y = line(g, font, row, x, y, w, INK);
			if (late > 0) {
				y = line(g, font, Component.translatable("trapani_mafia.partenze.ritardo", late), x + 8, y, w - 8, LATE);
			}
		}
		y += 4;
		// the trains
		y = line(g, font, Component.translatable("trapani_mafia.partenze.treni").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		int trains = 0;
		for (long d = day; d <= day + 1 && trains < 3; d++) {
			for (double leaves : Treni.departures(d)) {
				if (leaves > clock && trains < 3) {
					y = line(g, font, Component.translatable("trapani_mafia.partenze.treno", time(leaves)), x, y, w, INK);
					trains++;
				}
			}
		}
		y += 4;
		// the hydrofoils
		y = line(g, font, Component.translatable("trapani_mafia.partenze.aliscafi").withStyle(ChatFormatting.BOLD), x, y, w, HEAD);
		if (CityWeather.of(day) == CityWeather.Wind.MAESTRALE) {
			y = line(g, font, Component.translatable("trapani_mafia.partenze.maestrale"), x, y, w, LATE);
		} else {
			int boats = 0;
			for (Viaggio v : Navigazione.hydrofoils(day)) {
				if (v.leaves > clock && boats < 3) {
					y = line(g, font, Component.translatable("trapani_mafia.partenze.aliscafo", time(v.leaves)), x, y, w, INK);
					boats++;
				}
			}
			if (boats == 0) {
				y = line(g, font, Component.translatable("trapani_mafia.partenze.finite"), x, y, w, GREY);
			}
		}
		return y - start + 4;
	}
}
