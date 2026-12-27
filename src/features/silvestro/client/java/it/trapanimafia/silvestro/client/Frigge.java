package it.trapanimafia.silvestro.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** A sound that goes on and on from a point, for as long as what makes it burns, and dies away with it (phase 31 [CB-9]). */
final class Frigge extends AbstractTickableSoundInstance {
	private final float full;
	private int left;

	Frigge(SoundEvent what, double x, double y, double z, int ticks, float volume) {
		super(what, SoundSource.AMBIENT, RandomSource.create());
		this.x = x;
		this.y = y;
		this.z = z;
		full = volume;
		left = Math.max(2, ticks);
		looping = true;
		delay = 0;
		this.volume = volume;
	}

	@Override
	public void tick() {
		if (--left <= 0) {
			stop();
		} else {
			volume = full * Math.min(1, left / 12f);
		}
	}
}
