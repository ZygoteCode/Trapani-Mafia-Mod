package it.trapanimafia.personaggi.client;

import it.trapanimafia.personaggi.fauna.Atto;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** What the model of a bird needs for one frame. */
public final class UccelloRenderState extends EntityRenderState {
	public Atto act = Atto.RIPOSO;
	public Atto before = Atto.RIPOSO;
	/** How far it is from what it did before to what it does now, 0 to 1. */
	public float passage = 1;
	/** Its own clock, in milliseconds: no two birds of a flock move together. */
	public long clock;
	/** The way walked, in blocks, and how much it is walking, 0 to 1. */
	public float steps, pace;
	public float yRot, roll, tilt;
	public boolean young;
}
