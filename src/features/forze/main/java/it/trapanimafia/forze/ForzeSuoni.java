package it.trapanimafia.forze;

import it.trapanimafia.core.TrapaniSounds;
import it.trapanimafia.forze.Orario.Squillo;
import it.trapanimafia.forze.Rumori.Rumore;
import net.minecraft.sounds.SoundEvent;

import java.util.EnumMap;
import java.util.Map;

/** The sounds of the barracks (phase 28), made from nothing by tools/gen_suoni.py: the calls are tunes of ours. */
public final class ForzeSuoni {
	private static final Map<Squillo, SoundEvent> SQUILLI = new EnumMap<>(Squillo.class);
	private static final Map<Rumore, SoundEvent> RUMORI = new EnumMap<>(Rumore.class);

	private ForzeSuoni() {
	}

	static void register() {
		for (Squillo s : Squillo.values()) {
			SQUILLI.put(s, TrapaniSounds.register("squillo_" + s.id()));
		}
		for (Rumore r : Rumore.values()) {
			RUMORI.put(r, TrapaniSounds.register(r.id()));
		}
	}

	public static SoundEvent di(Squillo s) {
		return SQUILLI.get(s);
	}

	public static SoundEvent di(Rumore r) {
		return RUMORI.get(r);
	}
}
