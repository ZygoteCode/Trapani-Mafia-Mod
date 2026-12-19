package it.trapanimafia.personaggi.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;

/** What the model and the renderer of the fishmonger need for one frame. */
public final class PescivendoloRenderState extends LivingEntityRenderState {
	/** Ticks into the abbanniata, with the partial tick, or -1 when he is not crying. */
	public float gesture = -1;
	/** The line he is crying (Sicilian) and its translation, null when he is quiet or there is none. */
	public Component speech;
	public Component subtitle;
}
