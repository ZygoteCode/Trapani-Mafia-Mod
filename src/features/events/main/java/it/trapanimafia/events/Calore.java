package it.trapanimafia.events;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.food.FoodFeature;
import it.trapanimafia.world.TrapaniWorld;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The heat (phase 16 [NC-55]): on summer afternoons, and on any day of scirocco, who walks under the open sky at the hours of the controra tires and hungers
 * faster; the shade of a doorway, the inside of a bar or the sea take it away, and a granita keeps it off for a while. The town knows it: at those hours
 * the old are in, the shutters are half closed.
 */
public final class Calore {
	/** Whoever has stayed in the sun of the controra too long (phase 27 [OS-30]): after how many seconds one is told, after how many it is a stroke. */
	private static final int AVVISO = 95, COLPO = 170;
	private static final Map<UUID, Integer> AL_SOLE = new HashMap<>();
	public static volatile java.util.function.Consumer<ServerPlayer> colpo = p -> {
	};

	static final double FROM = 13, TO = 16.5;
	static final float EXHAUSTION = 0.06f;
	static final long GRANITA_TICKS = 20 * 60 * 8;

	private static final Map<UUID, Integer> GRANITE = new HashMap<>();
	private static final Map<UUID, Long> COOL_UNTIL = new HashMap<>();
	private static final Map<UUID, Long> WARNED = new HashMap<>();

	private Calore() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 3) {
				tick(server);
			}
		});
	}

	/** Whether the heat bites at an hour of a day: summer or scirocco, the hours of the controra. */
	static boolean hot(long day, double hour) {
		return (DailyEvents.summer(day) || CityWeather.of(day) == CityWeather.Wind.SCIROCCO) && hour >= FROM && hour < TO;
	}

	private static int granite(ServerPlayer p) {
		return p.getStats().getValue(Stats.ITEM_USED.get(FoodFeature.GRANITA_MANDORLA)) + p.getStats().getValue(Stats.ITEM_USED.get(FoodFeature.GRANITA_LIMONE));
	}

	private static void tick(MinecraftServer server) {
		ServerLevel city = TrapaniWorld.level(server);
		if (city == null) {
			return;
		}
		long clock = city.getOverworldClockTime(), day = CityCalendar.day(clock), now = city.getGameTime();
		boolean hot = hot(day, CityCalendar.hour(clock));
		for (ServerPlayer p : city.players()) {
			int g = granite(p);
			Integer before = GRANITE.put(p.getUUID(), g);
			if (before != null && g > before) {
				// a granita: cool for a while
				COOL_UNTIL.put(p.getUUID(), now + GRANITA_TICKS);
				if (hot) {
					p.sendOverlayMessage(Component.translatable("trapani_mafia.calore.granita").withStyle(ChatFormatting.AQUA));
				}
			}
			if (!hot || p.isCreative() || p.isSpectator() || p.isInWater() || !city.canSeeSky(p.blockPosition().above())
					|| COOL_UNTIL.getOrDefault(p.getUUID(), Long.MIN_VALUE) > now) {
				AL_SOLE.computeIfPresent(p.getUUID(), (k, s) -> s <= 4 ? null : s - 4);
				continue;
			}
			int sun = AL_SOLE.merge(p.getUUID(), 1, Integer::sum);
			if (sun == AVVISO) {
				p.sendSystemMessage(Component.translatable("trapani_mafia.calore.testa").withStyle(ChatFormatting.RED));
			} else if (sun >= COLPO) {
				AL_SOLE.remove(p.getUUID());
				colpo.accept(p);
			}
			p.causeFoodExhaustion(EXHAUSTION);
			if (WARNED.getOrDefault(p.getUUID(), Long.MIN_VALUE) != day) {
				WARNED.put(p.getUUID(), day);
				p.sendSystemMessage(Component.translatable("trapani_mafia.calore.avviso").withStyle(ChatFormatting.GOLD));
			}
		}
	}
}
