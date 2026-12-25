package it.trapanimafia.arredi.client;

import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.util.FormattedCharSequence;

/** What the game keeps of a gozzo to draw it: the sign on its bow, its name letter by letter. */
final class GozzoState extends BoatRenderState {
	int segno;
	String nome = "";
	FormattedCharSequence[] lettere = {};
	int[] larghe = {};
	int larga;
}
