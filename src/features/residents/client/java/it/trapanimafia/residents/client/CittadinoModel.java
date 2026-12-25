package it.trapanimafia.residents.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.residents.model.Parte;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The body of the citizens ({@link CittadinoMesh}): the player's shape, whose arms narrow for slim skins, with the nose, the hair, the belly and the skirt of
 * each one; the hands do what the citizen is doing ({@link GestiPose}), and a skirt goes along with the legs.
 */
public final class CittadinoModel extends HumanoidModel<CittadinoRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("cittadino"), "main");

	private final GestiPose gestures;
	private final Map<Parte, List<ModelPart>> parts = new EnumMap<>(Parte.class);
	private final ModelPart skirtFront, skirtBack;

	public CittadinoModel(ModelPart root) {
		super(root);
		gestures = new GestiPose(this);
		for (Parte p : Parte.values()) {
			List<ModelPart> bones = new ArrayList<>();
			for (String bone : p.bones()) {
				bones.add((root.hasChild(bone) ? root : head.hasChild(bone) ? head : body).getChild(bone));
			}
			parts.put(p, List.copyOf(bones));
		}
		skirtFront = root.getChild("gonna_davanti");
		skirtBack = root.getChild("gonna_dietro");
	}

	@Override
	public void setupAnim(CittadinoRenderState state) {
		super.setupAnim(state);
		float arm = state.slim ? 0.75f : 1f;
		rightArm.xScale = arm;
		leftArm.xScale = arm;
		if (state.sedia >= 0 && state.libere) {
			// the hands on the rims: they reach back and push forward with the road
			float stroke = Mth.sin(state.strada * 3.4f) * 0.34f * state.remata;
			rightArm.xRot = leftArm.xRot = -0.34f + stroke;
			rightArm.zRot = 0.2f;
			leftArm.zRot = -0.2f;
		}
		gestures.apply(state.hands);
		parts.forEach((part, bones) -> bones.forEach(b -> b.visible = state.parts.contains(part)));
		// the cloth before goes with the leg that is further on, the one behind with the other; both are in the lap of who sits
		skirtFront.xRot = Math.min(rightLeg.xRot, leftLeg.xRot);
		skirtBack.xRot = state.isPassenger ? skirtFront.xRot : Math.max(rightLeg.xRot, leftLeg.xRot);
		skirtFront.y = skirtBack.y = 12 + (body.y - body.getInitialPose().y()) * 0.2f;
		if (state.isPassenger) {
			skirtBack.visible = false;
		}
		float sway = Mth.sin(state.walkAnimationPos * 0.6662f) * 0.04f * Math.min(1f, state.walkAnimationSpeed);
		skirtFront.zRot = skirtBack.zRot = sway;
	}
}
