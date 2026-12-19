package it.trapanimafia.justice;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import it.trapanimafia.missions.Mission;
import it.trapanimafia.missions.MissionsFeature;
import it.trapanimafia.world.city.CityEnums.PoiKind;
import it.trapanimafia.world.city.CityFeatures.Poi;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * The special surveillance (phase 13 [15]): after a definitive conviction for the crimes of the organisations, a preventive measure for two cycles. Every
 * fourth day the obligation to sign at the police station; the measure is written in the profile as {@code sorveglianza:<last day>} and ends by itself.
 */
final class Sorveglianza {
	static final String FLAG = "sorveglianza:";
	static final int EVERY = 4;

	private Sorveglianza() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 400 == 211) {
				tick(server);
			}
		});
	}

	/** The last day of the measure written in a profile, or Long.MIN_VALUE. */
	static long until(Profile p) {
		for (String f : p.flags()) {
			if (f.startsWith(FLAG)) {
				try {
					return Long.parseLong(f.substring(FLAG.length()));
				} catch (NumberFormatException e) {
					return Long.MIN_VALUE;
				}
			}
		}
		return Long.MIN_VALUE;
	}

	/** Whether the obligation to sign falls on a day of the measure. */
	static boolean signDay(long until, long day) {
		return day <= until && Math.floorMod(until - day, EVERY) == 0;
	}

	static void impose(ServerPlayer p, long day) {
		Profile profile = FactionsFeature.profile(p);
		long old = until(profile);
		if (old != Long.MIN_VALUE) {
			profile = profile.withoutFlag(FLAG + old);
		}
		long last = day + 2L * CityCalendar.CYCLE;
		FactionsFeature.setProfile(p, profile.withFlag(FLAG + last));
		p.sendSystemMessage(Component.translatable("trapani_mafia.sorveglianza.inizio", 2 * CityCalendar.CYCLE, EVERY).withStyle(ChatFormatting.GOLD));
	}

	private static void tick(MinecraftServer server) {
		for (ServerPlayer p : server.getPlayerList().getPlayers()) {
			Profile profile = FactionsFeature.profile(p);
			long until = until(profile);
			if (until == Long.MIN_VALUE) {
				continue;
			}
			long day = CityCalendar.day(p.level().getOverworldClockTime());
			if (day > until) {
				FactionsFeature.setProfile(p, profile.withoutFlag(FLAG + until));
				p.sendSystemMessage(Component.translatable("trapani_mafia.sorveglianza.fine").withStyle(ChatFormatting.GREEN));
				continue;
			}
			if (signDay(until, day) && MissionsFeature.find(p, "obbligo_firma") == null) {
				Poi station = Places.nearest(PoiKind.POLICE, p.getX(), p.getZ());
				if (station != null) {
					String name = Places.name(station);
					MissionsFeature.add(p, new Mission(MissionsFeature.newId(p), "obbligo_firma",
							List.of(name.isEmpty() ? "trapani_mafia.justice.station.default" : name),
							0, station.blockX(), station.blockZ(), "", "", 0, day + 1, ""));
				}
			}
		}
	}
}
