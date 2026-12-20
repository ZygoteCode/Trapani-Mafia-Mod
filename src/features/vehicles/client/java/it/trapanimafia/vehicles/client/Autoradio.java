package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.vehicles.VehicleEntity;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxPlayable;

/**
 * The car radio (phase 16 [NC-89]): in a vehicle, the R key goes from off to «Radio Tramontana» (the pieces of the town, with its jingle between them and
 * the voice of the presenter on the screen), to one's own music (the first record in the inventory, as in a jukebox), and off again. The sound comes from
 * the vehicle, and goes with it; out of the vehicle the radio goes off.
 */
public final class Autoradio {
	public static final KeyMapping RADIO = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.autoradio", InputConstants.KEY_R, it.trapanimafia.phone.client.PhoneClient.CATEGORY));

	enum Stazione {
		SPENTA, TRAMONTANA, DISCHI
	}

	/** What Radio Tramontana plays, round and round: the jingle between the pieces. */
	static final String[] PLAYLIST = {"sigla_radio", "tarantella", "sigla_radio", "marina", "sigla_radio", "notte", "sigla_radio", "inseguimento"};
	/** How many lines the presenter has, and every how many ticks one. */
	static final int LINES = 8, EVERY = 500;

	/** A piece from the vehicle, going with it. */
	static final class Voce extends AbstractTickableSoundInstance {
		private final VehicleEntity car;

		Voce(SoundEvent event, VehicleEntity car) {
			super(event, SoundSource.RECORDS, RandomSource.create());
			this.car = car;
			attenuation = SoundInstance.Attenuation.LINEAR;
			volume = 0.9f;
			follow();
		}

		private void follow() {
			x = car.getX();
			y = car.getY() + 0.8;
			z = car.getZ();
		}

		@Override
		public void tick() {
			if (car.isRemoved()) {
				stop();
				return;
			}
			follow();
		}
	}

	private static Stazione station = Stazione.SPENTA;
	private static Voce current;
	private static int track, line, quiet;

	private Autoradio() {
	}

	/** Whether the radio is playing: the music of the town waits. */
	public static boolean playing() {
		return station != Stazione.SPENTA;
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null) {
				station = Stazione.SPENTA;
				current = null;
				return;
			}
			VehicleEntity car = mc.player.getVehicle() instanceof VehicleEntity v ? v : null;
			while (RADIO.consumeClick()) {
				if (car != null) {
					turn(mc, car);
				}
			}
			if (car == null) {
				if (station != Stazione.SPENTA) {
					off(mc);
				}
				return;
			}
			if (station == Stazione.SPENTA) {
				return;
			}
			if (current == null || !mc.getSoundManager().isActive(current)) {
				if (++quiet > 10) {
					next(mc, car);
				}
			} else {
				quiet = 0;
			}
			if (station == Stazione.TRAMONTANA && mc.level.getGameTime() % EVERY == 0) {
				mc.player.sendOverlayMessage(Component.translatable("trapani_mafia.autoradio.voce." + (line++ % LINES)));
			}
		});
	}

	private static void turn(Minecraft mc, VehicleEntity car) {
		station = Stazione.values()[(station.ordinal() + 1) % Stazione.values().length];
		if (station == Stazione.DISCHI && record(mc) == null) {
			mc.player.sendOverlayMessage(Component.translatable("trapani_mafia.autoradio.niente_dischi"));
			station = Stazione.SPENTA;
		}
		if (current != null) {
			mc.getSoundManager().stop(current);
			current = null;
		}
		mc.player.sendOverlayMessage(Component.translatable("trapani_mafia.autoradio." + station.name().toLowerCase(java.util.Locale.ROOT)));
		if (station != Stazione.SPENTA) {
			next(mc, car);
		}
	}

	private static void off(Minecraft mc) {
		station = Stazione.SPENTA;
		if (current != null) {
			mc.getSoundManager().stop(current);
			current = null;
		}
	}

	private static void next(Minecraft mc, VehicleEntity car) {
		quiet = 0;
		SoundEvent event = null;
		if (station == Stazione.TRAMONTANA) {
			event = SoundEvent.createVariableRangeEvent(TrapaniIds.id("musica_" + PLAYLIST[track++ % PLAYLIST.length]));
		} else if (station == Stazione.DISCHI) {
			ItemStack disc = record(mc);
			JukeboxPlayable playable = disc == null ? null : disc.get(DataComponents.JUKEBOX_PLAYABLE);
			event = playable == null ? null : playable.song().value().soundEvent().value();
		}
		if (event != null) {
			current = new Voce(event, car);
			mc.getSoundManager().play(current);
		}
	}

	/** The first record in the inventory, or null. */
	private static ItemStack record(Minecraft mc) {
		for (ItemStack stack : mc.player.getInventory().getNonEquipmentItems()) {
			if (!stack.isEmpty() && stack.has(DataComponents.JUKEBOX_PLAYABLE)) {
				return stack;
			}
		}
		return null;
	}
}
