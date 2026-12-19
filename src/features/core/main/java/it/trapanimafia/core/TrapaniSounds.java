package it.trapanimafia.core;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Registers the sounds of the mod: made by tools/gen_suoni.py, which writes sounds.json too. Call it while the features start. */
public final class TrapaniSounds {
	private TrapaniSounds() {
	}

	public static SoundEvent register(String name) {
		return Registry.register(BuiltInRegistries.SOUND_EVENT, TrapaniIds.id(name), SoundEvent.createVariableRangeEvent(TrapaniIds.id(name)));
	}
}
