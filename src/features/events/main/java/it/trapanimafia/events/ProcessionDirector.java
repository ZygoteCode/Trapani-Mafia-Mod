package it.trapanimafia.events;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

/**
 * The vare of the worlds before v0.11.0 were made of block displays: what a crash may have left of one in a chunk is taken away when the chunk is
 * loaded. The processions of today are in {@link it.trapanimafia.events.processioni.Processioni}.
 */
final class ProcessionDirector {
	private static final String MISTERI = "trapani_misteri", MADONNA = "trapani_madonna";

	private ProcessionDirector() {
	}

	/** A piece of a vara of those times. */
	static boolean leftover(Entity e) {
		return e instanceof Display.BlockDisplay && (e.entityTags().contains(MISTERI) || e.entityTags().contains(MADONNA));
	}
}
