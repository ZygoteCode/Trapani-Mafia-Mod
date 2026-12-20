package it.trapanimafia.vehicles.client;

import net.minecraft.client.animation.AnimationChannel;
import net.minecraft.client.animation.AnimationDefinition;
import net.minecraft.client.animation.Keyframe;
import net.minecraft.client.animation.KeyframeAnimations;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * The street sweeper as the Blockbench MCP exports it from art/blockbench/pulizia/spazzatrice.bbmodel, geometry and clip, sixteen pixels to the metre.
 * Written by tools/gen_spazzatrice.py: change it there.
 */
public final class SpazzatriceModels {
	private SpazzatriceModels() {
	}

	private static Keyframe key(float time, float x, float y, float z) {
		return new Keyframe(time, KeyframeAnimations.degreeVec(x, y, z), AnimationChannel.Interpolations.LINEAR);
	}

	/** The turns of a bone in a clip, along a curve or held. */
	private static AnimationChannel turn(boolean curve, Keyframe... keys) {
		if (curve) {
			for (int k = 0; k < keys.length; k++) {
				keys[k] = new Keyframe(keys[k].timestamp(), keys[k].postTarget(), AnimationChannel.Interpolations.CATMULLROM);
			}
		}
		return new AnimationChannel(AnimationChannel.Targets.ROTATION, keys);
	}

	/** How large a bone is in a clip, next to nothing when it is not there: time, x, y, z. */
	private static AnimationChannel size(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.scaleVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.SCALE, out);
	}

	public static LayerDefinition spazzatrice() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-10f, -24f, -22f, 20f, 18f, 14f)
				.texOffs(0, 32).addBox(-10.5f, -25f, -22.5f, 21f, 1f, 15f)
				.texOffs(0, 48).addBox(-10f, -7f, -24f, 20f, 4f, 52f)
				.texOffs(144, 48).addBox(-11f, -24f, -8f, 22f, 17f, 34f)
				.texOffs(0, 104).addBox(-9f, -28f, -6f, 18f, 4f, 30f)
				.texOffs(0, 138).addBox(-6f, -4f, -20f, 12f, 3f, 5f)
				.texOffs(0, 146).addBox(-2f, -26f, -18f, 4f, 1f, 3f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("lampeggiante", CubeListBuilder.create().texOffs(0, 150).addBox(-1.5f, -1f, -1.5f, 3f, 2f, 3f), PartPose.offset(0f, -27f, -16.5f));
		body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(72, 32).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(94, 32).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(116, 32).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(134, 32).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(10.5f, -4f, -14f));
		body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(148, 32).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(170, 32).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(192, 32).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(210, 32).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-10.5f, -4f, -14f));
		body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(224, 32).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(246, 32).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(268, 32).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(286, 32).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(10.5f, -4f, 18f));
		body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(300, 32).addBox(-1.5f, -4f, -4f, 3f, 8f, 8f)
				.texOffs(322, 32).addBox(-1.5f, -2f, -4f, 3f, 4f, 8f, new CubeDeformation(-0.03f))
				.texOffs(344, 32).addBox(-1.5f, -3f, -3f, 3f, 6f, 6f, new CubeDeformation(-0.03f))
				.texOffs(362, 32).addBox(-1.5f, -4f, -2f, 3f, 8f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-10.5f, -4f, 18f));
		body.addOrReplaceChild("spazzola_dx", CubeListBuilder.create().texOffs(0, 155).addBox(-4f, -1f, -4f, 8f, 2f, 8f)
				.texOffs(14, 146).addBox(-5f, -0.5f, -0.5f, 10f, 1f, 1f), PartPose.offset(-9f, -1f, -24f));
		body.addOrReplaceChild("spazzola_sx", CubeListBuilder.create().texOffs(32, 155).addBox(-4f, -1f, -4f, 8f, 2f, 8f)
				.texOffs(36, 146).addBox(-5f, -0.5f, -0.5f, 10f, 1f, 1f), PartPose.offset(9f, -1f, -24f));
		body.addOrReplaceChild("getti", CubeListBuilder.create().texOffs(58, 146).addBox(-7f, 0f, -2f, 2f, 2f, 2f)
				.texOffs(66, 146).addBox(5f, 0f, -2f, 2f, 2f, 2f), PartPose.offset(0f, -2f, -25f));
		return LayerDefinition.create(mesh, 512, 256);
	}

	public static final AnimationDefinition SPAZZATRICE_SPAZZA = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("spazzola_dx", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, 180f, 0f), key(0.5f, 0f, 360f, 0f)))
			.addAnimation("spazzola_sx", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -180f, 0f), key(0.5f, 0f, -360f, 0f)))
			.addAnimation("lampeggiante", turn(true, key(0f, 0f, 0f, 0f), key(0.25f, 0f, -180f, 0f), key(0.5f, 0f, -360f, 0f)))
			.addAnimation("getti", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.25f, 1.2f, 1f, 1.2f}, new float[] {0.5f, 1f, 1f, 1f})).build();
}
