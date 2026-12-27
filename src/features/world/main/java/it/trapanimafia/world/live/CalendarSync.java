package it.trapanimafia.world.live;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.CityWeather;
import it.trapanimafia.core.DailyEvents;
import it.trapanimafia.core.HolyWeek;
import it.trapanimafia.core.SanSilvestro;
import it.trapanimafia.core.TrapaniIds;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Tells the players of a server what day it is there: the events and the wind are the same on both sides by themselves, but not when
 * an administrator has made today a day of another kind, nor with the real calendar of Holy Week, which is the server's choice.
 */
public final class CalendarSync {
	/**
	 * @param day the day the rest is about; {@code event} and {@code wind} what it is like; {@code real} whether Holy Week follows the real year; {@code phase} where we are in it; {@code milo} whether the railway by Milo is open;
	 *            {@code realNewYear} whether New Year's Eve does too; {@code newYear} where we are in it
	 */
	public record Today(long day, int event, int wind, boolean real, int phase, boolean milo, boolean realNewYear, int newYear) implements CustomPacketPayload {
		public static final Type<Today> TYPE = new Type<>(TrapaniIds.id("today"));
		public static final StreamCodec<RegistryFriendlyByteBuf, Today> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_LONG, Today::day, ByteBufCodecs.VAR_INT, Today::event, ByteBufCodecs.VAR_INT, Today::wind,
				ByteBufCodecs.BOOL, Today::real, ByteBufCodecs.VAR_INT, Today::phase, ByteBufCodecs.BOOL, Today::milo, ByteBufCodecs.BOOL, Today::realNewYear, ByteBufCodecs.VAR_INT, Today::newYear, Today::new);

		@Override
		public Type<Today> type() {
			return TYPE;
		}
	}

	/** Whether the railway by Milo is open: the province that lives says so, here on the server. */
	public static volatile java.util.function.LongPredicate milo = day -> false;

	private static Today last;

	private CalendarSync() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(Today.TYPE, Today.CODEC);
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ServerPlayNetworking.canSend(handler.player, Today.TYPE)) {
				ServerPlayNetworking.send(handler.player, now(server));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 40 != 11) {
				return;
			}
			Today today = now(server);
			if (!today.equals(last)) {
				last = today;
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					if (ServerPlayNetworking.canSend(p, Today.TYPE)) {
						ServerPlayNetworking.send(p, today);
					}
				}
			}
		});
	}

	private static Today now(MinecraftServer server) {
		long day = CityCalendar.day(server.overworld().getOverworldClockTime());
		CityCalendar.corrente(day);
		return new Today(day, DailyEvents.of(day).ordinal(), CityWeather.of(day).ordinal(), HolyWeek.real(), HolyWeek.now().ordinal(), milo.test(day), SanSilvestro.reale(), SanSilvestro.adesso().ordinal());
	}

	/** On a client of a server that is not its own: the day is as the server says. */
	public static void follow(Today t) {
		it.trapanimafia.world.live.treno.TreniMilo.aperta = day -> t.milo();
		CityCalendar.corrente(t.day);
		HolyWeek.follow(t.real, HolyWeek.Phase.values()[Math.floorMod(t.phase, HolyWeek.Phase.values().length)]);
		SanSilvestro.follow(t.realNewYear, SanSilvestro.Fase.values()[Math.floorMod(t.newYear, SanSilvestro.Fase.values().length)]);
		DailyEvents.Event event = DailyEvents.Event.values()[Math.floorMod(t.event, DailyEvents.Event.values().length)];
		if (DailyEvents.of(t.day) != event) {
			DailyEvents.force(t.day, event);
		}
		CityWeather.Wind wind = CityWeather.Wind.values()[Math.floorMod(t.wind, CityWeather.Wind.values().length)];
		if (CityWeather.of(t.day) != wind) {
			CityWeather.force(t.day, wind);
		}
	}
}
