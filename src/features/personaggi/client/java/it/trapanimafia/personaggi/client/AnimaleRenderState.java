package it.trapanimafia.personaggi.client;

import it.trapanimafia.personaggi.fauna.AnimaleEntity.Atto;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** What the model of a ewe or of the dog needs for one frame. */
public final class AnimaleRenderState extends EntityRenderState {
	public Atto act = Atto.RIPOSO, before = Atto.RIPOSO;
	/** How far it is from what it did before to what it does now, 0 to 1. */
	public float passage = 1;
	/** Its own clock, in milliseconds. */
	public long clock;
	/** The way walked, in blocks, and how much it is walking, 0 to 1. */
	public float steps, pace, yRot;
	public int coat;
	public boolean lamb, ram, bell, trembling;
}
