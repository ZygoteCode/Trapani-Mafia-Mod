package it.trapanimafia.residents.entity;

import net.minecraft.world.entity.Entity;

/**
 * What takes along people standing in it and not sitting (phase 16): the aisle of a full bus at the hour of the schools and of the offices. They are its
 * passengers, but on their feet, a hand on the rail overhead.
 */
public interface InPiedi {
	/** Whether that passenger stands. */
	boolean standing(Entity passenger);
}
