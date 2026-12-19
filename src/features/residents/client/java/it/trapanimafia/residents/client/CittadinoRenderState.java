package it.trapanimafia.residents.client;

import it.trapanimafia.residents.model.Parte;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;

import java.util.Set;

/** Per-frame snapshot of a citizen for rendering: also of whoever else has the body of the citizens (the bosses of the province). */
public class CittadinoRenderState extends HumanoidRenderState {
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
	/** What the hands are doing. */
	public final GestiState hands = new GestiState();
}
