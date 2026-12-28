package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Parte;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import java.util.Set;

/** Per-frame snapshot of a citizen for rendering: also of whoever else has the body of the citizens (the bosses of the province). */
public class CittadinoRenderState extends HumanoidRenderState {
	/** How what they ride lies on the ground; null when it lies flat, or they are on foot. */
	public it.trapanimafia.client.mesh.Assetto.Posa lies;
	public Identifier texture;
	/** What the body has more than the plain one. */
	public Set<Parte> parts = Set.of();
	public boolean slim;
	public float scale = 1f;
	/** How broad the body is for its height: 1 as the player. */
	public float breadth = 1f;
	/** Current speech line (dialogue language) and subtitle; null when silent. */
	public String speech;
	public String subtitle;
	/** The colour of the wheelchair, -1 for none; how far its wheels have gone, in blocks. */
	public int sedia = -1;
	public float strada;
	/** In the wheelchair: how fast it goes by its own hands, 0 when somebody pushes; whether the hands have nothing else to do. */
	public float remata;
	public boolean libere;
	/** What the hands are doing. */
	public final GestiState hands = new GestiState();
	/** Who lies on something (Giaciglio): how high it is over their feet, how far their heels are from there; null for who does not. */
	public float[] steso;
}
