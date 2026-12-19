package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.Granata;
import it.trapanimafia.phone.NewsDesk;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The Sunday of the granata (phase 11 [26]): at the final whistle, a little before five, who is in town hears the result (from the stadium, if they are there, from a
 * radio in a bar otherwise); on Monday the paper has it, with the mood of the curva.
 */
final class Partite {
	static final double WHISTLE = 16.9;
	private static long whistled = Long.MIN_VALUE;

	private Partite() {
	}

	static void register() {
		NewsDesk.addSpecial(day -> {
			long sunday = day - 1;
			if (CityCalendar.weekday(day) != 0 || !Granata.matchDay(sunday)) {
				return null;
			}
			Granata.Partita p = Granata.of(sunday);
			return "trapani_mafia.news.special.granata." + p.outcome() + "." + p.opponent();
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.dimension() == it.trapanimafia.world.TrapaniWorld.LEVEL && level.getGameTime() % 100 == 23) {
				tick(level);
			}
		});
	}

	private static void tick(ServerLevel city) {
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		if (!Granata.matchDay(day) || hour < WHISTLE || hour >= WHISTLE + 0.3 || whistled == day) {
			return;
		}
		whistled = day;
		Granata.Partita m = Granata.of(day);
		Component home = Component.literal(m.home() ? Granata.TEAM : "").append(m.home() ? Component.empty() : Component.translatable("trapani_mafia.granata.squadra." + m.opponent()));
		Component away = m.home() ? Component.translatable("trapani_mafia.granata.squadra." + m.opponent()) : Component.literal(Granata.TEAM);
		int left = m.home() ? m.us() : m.them(), right = m.home() ? m.them() : m.us();
		Component result = Component.translatable("trapani_mafia.granata.finale", home, left, right, away);
		for (ServerPlayer p : city.players()) {
			p.sendSystemMessage(result.copy().withStyle(m.us() > m.them() ? ChatFormatting.GOLD : ChatFormatting.GRAY));
		}
	}
}
