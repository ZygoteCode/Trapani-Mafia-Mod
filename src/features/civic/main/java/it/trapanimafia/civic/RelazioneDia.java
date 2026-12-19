package it.trapanimafia.civic;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.Faction;
import it.trapanimafia.phone.NewsDesk;
import it.trapanimafia.phone.PhoneService;
import it.trapanimafia.residents.ResidentsFeature;
import it.trapanimafia.residents.model.Census;
import it.trapanimafia.residents.model.Resident;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The report of the DIA (phase 13 [19]): every fourteen days the Direzione investigativa antimafia publishes its report, and the Gazzetta gives it a page.
 * The figures are those of the world of the game: how many people the organisations still count and in how many groups, how many confiscated buildings
 * are open to the town, how many reports of extortion were confirmed in court.
 */
final class RelazioneDia {
	static final int EVERY = 14, DAY = 6;
	static final double HOUR = 10;

	private static long told = Long.MIN_VALUE;

	private RelazioneDia() {
	}

	static void register() {
		NewsDesk.addSpecial(day -> due(day) ? "trapani_mafia.news.special.relazione_dia" : null);
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 171) {
				tick(server);
			}
		});
	}

	static boolean due(long day) {
		return Math.floorMod(day, (long) EVERY) == DAY;
	}

	/** The figures of the report: members, groups with members, open confiscated buildings, confirmed reports. */
	static int[] figures(Census census, CivicData civic, Antiracket.Data antiracket, long day) {
		int members = 0, groups = 0;
		for (Faction f : Faction.values()) {
			int n = 0;
			for (Resident r : census.residents()) {
				if (r.alive && f.id().equals(r.faction)) {
					n++;
				}
			}
			members += n;
			groups += n > 0 ? 1 : 0;
		}
		int open = 0;
		for (CivicData.Confiscation c : civic.confiscations()) {
			open += CivicData.Phase.of(c, day) == CivicData.Phase.OPEN ? 1 : 0;
		}
		int confirmed = 0;
		for (Antiracket.Case c : antiracket.cases()) {
			confirmed += "confermata".equals(c.outcome()) ? 1 : 0;
		}
		return new int[] {members, groups, open, confirmed};
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		Census census = ResidentsFeature.census();
		if (city == null || census == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock);
		if (!due(day) || CityCalendar.hour(clock) < HOUR || told == day) {
			return;
		}
		told = day;
		int[] f = figures(census, CivicFeature.data(server), Antiracket.data(server), day);
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			PhoneService.notify(p, Component.translatable("trapani_mafia.dia.mittente"), "dia", Component.translatable("trapani_mafia.dia.relazione", f[0], f[1], f[2], f[3]));
		}
	}
}
