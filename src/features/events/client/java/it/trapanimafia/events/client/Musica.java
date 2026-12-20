package it.trapanimafia.events.client;

import it.trapanimafia.core.CityCalendar;
import it.trapanimafia.core.TrapaniConfig;
import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.factions.FactionsFeature;
import it.trapanimafia.factions.Profile;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.Fluids;

/**
 * The music that follows what happens (phase 16 [NC-89]): the tarantella in the evenings of the feasts, the guitar of the Marina in the evening by the
 * sea, the strings of the night, the ostinato of a chase when the police are after you. Pieces composed and played by tools/gen_musica.py, on the music
 * volume of the game; while one plays, the game's own music is silent, and when nothing in particular happens the game's music comes back. The car radio,
 * when it is on, comes first. Switched off with {@code audio.situationalMusic}.
 */
public final class Musica {
	public enum Brano {
		TARANTELLA("tarantella"), MARINA("marina"), NOTTE("notte"), INSEGUIMENTO("inseguimento");

		public final SoundEvent event;

		Brano(String name) {
			event = SoundEvent.createVariableRangeEvent(TrapaniIds.id("musica_" + name));
		}
	}

	/** A piece that loops and fades in and out. */
	static final class Pezzo extends AbstractTickableSoundInstance {
		private float target = 1, level = 0;

		Pezzo(SoundEvent event) {
			super(event, SoundSource.MUSIC, RandomSource.create());
			looping = true;
			delay = 0;
			relative = true;
			attenuation = SoundInstance.Attenuation.NONE;
			volume = 0.001f;
		}

		void fadeOut() {
			target = 0;
		}

		@Override
		public void tick() {
			level += Math.signum(target - level) * Math.min(0.025f, Math.abs(target - level));
			volume = Math.max(0.001f, level * 0.75f);
			if (target == 0 && level <= 0.001f) {
				stop();
			}
		}
	}

	private static Brano playing;
	private static Pezzo current;

	private Musica() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level == null || mc.player == null || mc.level.getGameTime() % 10 != 0) {
				if (mc.level == null) {
					stopAll(mc);
				}
				return;
			}
			Brano want = TrapaniConfig.get().audio.situationalMusic && !it.trapanimafia.vehicles.client.Autoradio.playing() ? choose(mc) : null;
			if (want != playing) {
				if (current != null) {
					current.fadeOut();
				}
				current = want == null ? null : new Pezzo(want.event);
				if (current != null) {
					mc.getSoundManager().play(current);
				}
				playing = want;
			}
			if (playing != null) {
				mc.getMusicManager().stopPlaying(); // the game's own music waits
			}
		});
	}

	private static void stopAll(Minecraft mc) {
		if (current != null) {
			mc.getSoundManager().stop(current);
		}
		current = null;
		playing = null;
	}

	/** The piece for this moment, or null for the game's own music. */
	static Brano choose(Minecraft mc) {
		Profile profile = mc.player.getAttached(FactionsFeature.PROFILE);
		long clock = mc.level.getOverworldClockTime(), day = CityCalendar.day(clock);
		double hour = CityCalendar.hour(clock);
		return pick(profile == null ? 0 : profile.heat(), CityCalendar.holiday(day), hour, nearTheSea(mc), mc.level.canSeeSky(mc.player.blockPosition()));
	}

	/** The rules are those of {@link it.trapanimafia.events.Colonna}. */
	static Brano pick(int heat, boolean feast, double hour, boolean sea, boolean outdoors) {
		it.trapanimafia.events.Colonna.Brano b = it.trapanimafia.events.Colonna.pick(heat, feast, hour, sea, outdoors);
		return b == null ? null : Brano.valueOf(b.name());
	}

	/** Whether the sea is in sight: water at its level a few steps away, in four directions. */
	private static boolean nearTheSea(Minecraft mc) {
		BlockPos at = mc.player.blockPosition();
		int water = 0;
		for (int[] d : new int[][] {{24, 0}, {-24, 0}, {0, 24}, {0, -24}, {16, 16}, {-16, -16}, {16, -16}, {-16, 16}}) {
			BlockPos p = new BlockPos(at.getX() + d[0], 62, at.getZ() + d[1]);
			water += mc.level.getFluidState(p).is(Fluids.WATER) ? 1 : 0;
		}
		return water >= 2;
	}
}
