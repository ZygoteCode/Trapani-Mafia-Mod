package it.trapanimafia.realestate;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.realestate.PropertyRegistry.Ownership;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The full house (phase 16 [NC-61]): when three or more players are together in the home of one of them, it is a «tavolata»: the table laid for everyone,
 * everyone fed, and the host's home remembered by the town as a welcoming one. Once a day per home.
 */
final class CasaPiena {
	static final int FULL = 3;

	private static final Map<String, Long> LAID = new HashMap<>();

	private CasaPiena() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 200 == 113) {
				tick(server);
			}
		});
	}

	/** Whether a house is full: as many players as it takes for a tavolata. */
	static boolean full(int players) {
		return players >= FULL;
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null || city.players().size() < FULL) {
			return;
		}
		long day = CityCalendar.day(city.getOverworldClockTime());
		Map<String, List<ServerPlayer>> inside = new HashMap<>();
		Map<String, Ownership> homes = new HashMap<>();
		for (ServerPlayer p : city.players()) {
			Ownership o = RealEstateService.lotOwnerAt(server, p.getBlockX(), p.getBlockZ());
			if (o == null || RealEstateService.BUSINESS.equals(o.kind()) || RealEstateService.CAPANNONE.equals(o.kind())) {
				continue;
			}
			String key = o.owner() + "@" + o.x() + "," + o.z();
			inside.computeIfAbsent(key, k -> new ArrayList<>()).add(p);
			homes.put(key, o);
		}
		inside.forEach((key, players) -> {
			if (!full(players.size()) || LAID.getOrDefault(key, Long.MIN_VALUE) == day) {
				return;
			}
			LAID.put(key, day);
			Ownership o = homes.get(key);
			ServerPlayer host = server.getPlayerList().getPlayer(java.util.UUID.fromString(o.owner()));
			Component hostName = host == null ? Component.translatable("trapani_mafia.casa_piena.padrone") : host.getName();
			for (ServerPlayer p : players) {
				p.getFoodData().eat(20, 1f);
				city.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.4f, 1.1f);
				p.sendSystemMessage(Component.translatable("trapani_mafia.casa_piena.tavolata", hostName, players.size()).withStyle(ChatFormatting.GOLD));
			}
			if (host != null) {
				it.trapanimafia.factions.FactionsFeature.setProfile(host,
						it.trapanimafia.factions.FactionsFeature.profile(host).withReputation(it.trapanimafia.factions.Profile.CITY, 2));
			}
		});
	}
}
