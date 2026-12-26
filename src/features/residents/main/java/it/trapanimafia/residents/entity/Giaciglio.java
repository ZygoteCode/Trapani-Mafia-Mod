package it.trapanimafia.residents.entity;

import net.minecraft.world.entity.Entity;

/**
 * What people lie on (phase 27 [OS-5, OS-12]): a stretcher, the bed of a ward, the ground where somebody has fainted. Whoever is on it is its passenger, on their back, the head at the end it looks to.
 */
public interface Giaciglio {
	/** Whether that passenger lies on it, and does not sit. */
	boolean steso(Entity who);

	/** How high what one lies on is, over the feet of a passenger as the game holds them, in blocks. */
	float sopra(Entity who);

	/** How far from the feet of a passenger, towards the end the head is at, the heels are: less than nothing, for the middle of the body is over the middle of the bed. */
	default float talloni(Entity who) {
		return -0.88f;
	}
}
