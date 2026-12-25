package it.trapanimafia.vehicles.client;

import com.mojang.blaze3d.platform.InputConstants;
import it.trapanimafia.core.Giro;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.vehicles.Radio;
import it.trapanimafia.vehicles.VehicleEntity;
import it.trapanimafia.vehicles.VehicleType;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/**
 * The car radios one hears (phase 16 [NC-89, NC3-127]): that of the vehicle one is in, full, with the voice of the presenter on the screen, and those of the vehicles that go by, softer when the cab is closed.
 * What is on is said by the vehicle ({@link Radio}); here it is played, from where the vehicle is. The R key turns the knob.
 */
public final class Autoradio {
	public static final KeyMapping RADIO = net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.trapani_mafia.autoradio", InputConstants.KEY_R, it.trapanimafia.phone.client.PhoneClient.CATEGORY));
	/** When a radio has to be silent: a procession that goes by, a funeral. */
	public static final List<Predicate<VehicleEntity>> SILENZIO = new CopyOnWriteArrayList<>();
	/** How many lines the presenter has, and every how many ticks one. */
	static final int LINES = 8, EVERY = 500;
	/** From how far a radio in the street is heard, how many at once. */
	private static final double FAR = 26;
	private static final int MOST = 3;

	/** A piece from the vehicle, going with it. */
	static final class Voce extends AbstractTickableSoundInstance {
		private final VehicleEntity car;
		final String what;

		Voce(SoundEvent event, VehicleEntity car, String what) {
			super(event, SoundSource.RECORDS, RandomSource.create());
			this.car = car;
			this.what = what;
			attenuation = SoundInstance.Attenuation.LINEAR;
			follow();
			volume = quanto(car);
		}

		private void follow() {
			x = car.getX();
			y = car.getY() + 0.8;
			z = car.getZ();
		}

		void basta() {
			stop();
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			if (car.isRemoved()) {
				stop();
				return;
			}
			follow();
			volume += (quanto(car) - volume) * 0.2f;
		}
	}

	private static final Map<Integer, Voce> VOCI = new HashMap<>();
	private static boolean mine;

	private Autoradio() {
	}

	/** Whether the radio of the vehicle one is in is playing: the music of the town waits. */
	public static boolean playing() {
		return mine;
	}

	/** How loud a radio is heard: from the seat; through the glass of a closed cab; from what has no doors. */
	private static float quanto(VehicleEntity car) {
		var player = Minecraft.getInstance().player;
		if (player != null && player.getVehicle() == car) {
			return 0.9f;
		}
		boolean open = car.kind() == VehicleType.MOTORINO || car.kind() == VehicleType.MOTOCARRO || car.kind() == VehicleType.TRATTORE;
		return (open ? 0.55f : 0.26f) * Math.clamp(TrapaniConfig.get().audio.otherRadios, 0, 100) / 100f;
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.player == null || mc.level == null) {
				VOCI.clear();
				mine = false;
				return;
			}
			VehicleEntity own = mc.player.getVehicle() instanceof VehicleEntity v ? v : null;
			while (RADIO.consumeClick()) {
				if (own != null && ClientPlayNetworking.canSend(Radio.Manopola.TYPE)) {
					ClientPlayNetworking.send(new Radio.Manopola());
				}
			}
			if (mc.level.getGameTime() % 5 == 0) {
				ascolta(mc, own);
			}
			if (mine && own != null && own.radio().stazione() == Radio.Stazione.TRAMONTANA && mc.level.getGameTime() % EVERY == 0) {
				mc.player.sendOverlayMessage(Component.translatable("trapani_mafia.autoradio.voce." + Giro.di(own.getId(), mc.level.getGameTime() / EVERY, LINES)));
			}
		});
	}

	private static void ascolta(Minecraft mc, VehicleEntity own) {
		List<VehicleEntity> on = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof VehicleEntity v && (v == own || v.distanceToSqr(mc.player) < FAR * FAR) && !v.radio().brano().isEmpty() && SILENZIO.stream().noneMatch(s -> s.test(v))) {
				on.add(v);
			}
		}
		on.sort(Comparator.comparingDouble(v -> v == own ? -1 : v.distanceToSqr(mc.player)));
		if (on.size() > MOST) {
			on = on.subList(0, MOST);
		}
		mine = own != null && on.contains(own);
		Map<Integer, VehicleEntity> wanted = new HashMap<>();
		on.forEach(v -> wanted.put(v.getId(), v));
		for (Iterator<Map.Entry<Integer, Voce>> i = VOCI.entrySet().iterator(); i.hasNext();) {
			var one = i.next();
			VehicleEntity v = wanted.get(one.getKey());
			if (v == null || !one.getValue().what.equals(chiave(v)) || v != one.getValue().car) {
				one.getValue().basta();
				mc.getSoundManager().stop(one.getValue());
				i.remove();
			}
		}
		for (VehicleEntity v : on) {
			if (!VOCI.containsKey(v.getId())) {
				Voce voice = new Voce(SoundEvent.createVariableRangeEvent(Identifier.parse(v.radio().brano())), v, chiave(v));
				VOCI.put(v.getId(), voice);
				mc.getSoundManager().play(voice);
			}
		}
	}

	private static String chiave(VehicleEntity v) {
		Radio.Stato s = v.radio();
		return s.brano() + "@" + s.da();
	}
}
