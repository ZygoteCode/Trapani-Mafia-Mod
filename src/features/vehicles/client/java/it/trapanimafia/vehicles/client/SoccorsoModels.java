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
 * The tow truck as the Blockbench MCP exports it from art/blockbench/soccorso/carro_attrezzi.bbmodel, geometry and clips, sixteen pixels to the metre.
 * Written by tools/gen_carro_attrezzi.py: change it there.
 */
public final class SoccorsoModels {
	private SoccorsoModels() {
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

	/** The way a bone goes in a clip: time, x, y, z, in pixels. */
	private static AnimationChannel shift(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.posVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.POSITION, out);
	}

	/** How large a bone is in a clip, next to nothing when it is not there: time, x, y, z. */
	private static AnimationChannel size(float[]... keys) {
		Keyframe[] out = new Keyframe[keys.length];
		for (int k = 0; k < keys.length; k++) {
			out[k] = new Keyframe(keys[k][0], KeyframeAnimations.scaleVec(keys[k][1], keys[k][2], keys[k][3]), AnimationChannel.Interpolations.LINEAR);
		}
		return new AnimationChannel(AnimationChannel.Targets.SCALE, out);
	}

	public static LayerDefinition carroAttrezzi() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(12, 50).addBox(-10f, -32f, -38f, 20f, 1f, 4f)
				.texOffs(0, 61).addBox(-12f, -10f, -26f, 24f, 4f, 74f)
				.texOffs(196, 61).addBox(-17f, -11f, -22f, 1f, 7f, 66f)
				.texOffs(330, 61).addBox(16f, -11f, -22f, 1f, 7f, 66f)
				.texOffs(40, 55).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(0, 139).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("luce_dx", CubeListBuilder.create().texOffs(0, 55).addBox(-3f, -2f, -2f, 6f, 2f, 4f), PartPose.offset(-6f, -32f, -36f));
		body.addOrReplaceChild("luce_sx", CubeListBuilder.create().texOffs(20, 55).addBox(-3f, -2f, -2f, 6f, 2f, 4f), PartPose.offset(6f, -32f, -36f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 141).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 141).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(246, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(270, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(56, 141).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(286, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(316, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(342, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -5f, 30f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(86, 141).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(360, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(390, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -5f, 30f));
		body.addOrReplaceChild("pianale", CubeListBuilder.create().texOffs(0, 161).addBox(-17f, -2f, 0f, 34f, 2f, 72f)
				.texOffs(212, 161).addBox(-17f, -3f, 0f, 2f, 1f, 72f)
				.texOffs(212, 161).addBox(15f, -3f, 0f, 2f, 1f, 72f)
				.texOffs(0, 235).addBox(-17f, -8f, 0f, 34f, 6f, 2f)
				.texOffs(72, 235).addBox(-5f, -6f, 2f, 10f, 4f, 4f)
				.texOffs(60, 50).addBox(-17f, 0f, 71f, 3f, 4f, 1f)
				.texOffs(60, 50).addBox(14f, 0f, 71f, 3f, 4f, 1f)
				.texOffs(20, 139).addBox(-5f, 1.5f, 72.1f, 10f, 2f, 0f), PartPose.offset(0f, -11f, -24f));
		return LayerDefinition.create(mesh, 512, 256);
	}

	public static final AnimationDefinition CARRO_VIAGGIO = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("luce_dx", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.24f, 1f, 1f, 1f}, new float[] {0.25f, 0.02f, 0.02f, 0.02f}, new float[] {0.49f, 0.02f, 0.02f, 0.02f}, new float[] {0.5f, 1f, 1f, 1f}))
			.addAnimation("luce_sx", size(new float[] {0f, 0.02f, 0.02f, 0.02f}, new float[] {0.24f, 0.02f, 0.02f, 0.02f}, new float[] {0.25f, 1f, 1f, 1f}, new float[] {0.49f, 1f, 1f, 1f}, new float[] {0.5f, 0.02f, 0.02f, 0.02f}))
			.addAnimation("pianale", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CARRO_CARICA = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("luce_dx", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.24f, 1f, 1f, 1f}, new float[] {0.25f, 0.02f, 0.02f, 0.02f}, new float[] {0.49f, 0.02f, 0.02f, 0.02f}, new float[] {0.5f, 1f, 1f, 1f}))
			.addAnimation("luce_sx", size(new float[] {0f, 0.02f, 0.02f, 0.02f}, new float[] {0.24f, 0.02f, 0.02f, 0.02f}, new float[] {0.25f, 1f, 1f, 1f}, new float[] {0.49f, 1f, 1f, 1f}, new float[] {0.5f, 0.02f, 0.02f, 0.02f})).build();
	public static final AnimationDefinition CARRO_INCLINA = AnimationDefinition.Builder.withLength(1.5f).looping()
			.addAnimation("pianale", turn(true, key(0f, 0f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.5f, -10f, 0f, 0f)))
			.addAnimation("pianale", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {1f, 0f, 0f, 20f}, new float[] {1.5f, 0f, 0f, 20f})).build();
}
