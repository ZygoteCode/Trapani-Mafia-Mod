package it.trapanimafia.provincia;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * «Radio Ficodindia», the radio of the province, invented (phase 20 [PV-13]): three times a day the road bulletin, that who has it on in the car, or is on a bus or a coach, hears with
 * its jingle; the same words are in the app for who wants them at any time.
 */
public final class RadioFicodindia {
	public static final SoundEvent SIGLA = TrapaniSounds.register("radio_ficodindia");
	/** When it is on the air, in hours. */
	static final double[] ORE = {7.5, 13, 18.25};
	private static final Set<UUID> HEARD = new HashSet<>();
	private static long slot = Long.MIN_VALUE;

	private RadioFicodindia() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 != 11 || server.getPlayerList().getPlayers().isEmpty()) {
				return;
			}
			long clock = server.overworld().getOverworldClockTime(), day = CityCalendar.day(clock);
			double hour = CityCalendar.hour(clock);
			for (int k = 0; k < ORE.length; k++) {
				if (hour < ORE[k] || hour >= ORE[k] + 0.35) {
					continue;
				}
				if (slot != day * 4 + k) {
					slot = day * 4 + k;
					HEARD.clear();
				}
				for (ServerPlayer p : server.getPlayerList().getPlayers()) {
					if (p.getVehicle() instanceof VehicleEntity v && (v.kind().bus() || v.radio().stazione() == it.trapanimafia.vehicles.Radio.Stazione.FICODINDIA) && HEARD.add(p.getUUID())) {
						p.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SIGLA), SoundSource.RECORDS, p.getX(), p.getY(), p.getZ(), 0.7f, 1f, p.getRandom().nextLong()));
						for (Component line : Bollettino.di(ProvinciaServer.today(server))) {
							p.sendSystemMessage(line.copy().withStyle(ChatFormatting.GOLD));
						}
					}
				}
			}
		});
	}
}
