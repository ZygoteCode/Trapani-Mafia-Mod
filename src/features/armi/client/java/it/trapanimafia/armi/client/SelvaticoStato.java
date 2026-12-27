package it.trapanimafia.armi.client;

import it.trapanimafia.armi.SelvaticoEntity.Atto;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** What the model of an animal of the country needs for one frame. */
public final class SelvaticoStato extends EntityRenderState {
	String id = "";
	boolean uccello;
	Atto atto = Atto.FERMO, prima = Atto.FERMO;
	/** How far it is from what it did before to what it does now, 0 to 1. */
	float passaggio = 1;
	/** Its own clock, in ticks: no two of a group move together. */
	float tempo;
	/** The way walked, in blocks, and how much it is walking, 0 to 1; how much it leans into a turn. */
	float passi, andatura, inclina, giro;
}
