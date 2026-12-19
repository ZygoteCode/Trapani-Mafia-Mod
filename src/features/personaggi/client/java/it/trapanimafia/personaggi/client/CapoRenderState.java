package it.trapanimafia.personaggi.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** What the model of a boss needs for one frame. */
public final class CapoRenderState extends LivingEntityRenderState {
	/** Which gesture is going on, how long since it began (in ticks, -1 when there is none) and how long it lasts. */
	public int gesture;
	public float age = -1, ticks = 1;
	/** Their own clock, in milliseconds. */
	public long clock;
	/** What they are saying. */
	public final Fumetto speech = new Fumetto();

	/** How much of them is the gesture, 0 to 1: it comes and goes gently. */
	public float weight() {
		return age < 0 ? 0 : Math.clamp(Math.min(age, ticks - age) / 4f, 0f, 1f);
	}
}
