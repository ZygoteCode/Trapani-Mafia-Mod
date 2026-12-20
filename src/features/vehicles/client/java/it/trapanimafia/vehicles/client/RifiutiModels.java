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
 * The garbage truck as the Blockbench MCP exports it from art/blockbench/rifiuti/compattatore.bbmodel, geometry and clips, sixteen pixels to the metre.
 * Written by tools/gen_compattatore.py: change it there.
 */
public final class RifiutiModels {
	private RifiutiModels() {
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

	public static LayerDefinition compattatore() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(12, 50).addBox(-10f, -32f, -38f, 20f, 1f, 4f)
				.texOffs(0, 61).addBox(-17f, -44f, -26f, 34f, 36f, 66f)
				.texOffs(200, 61).addBox(-12f, -8f, -26f, 24f, 3f, 80f)
				.texOffs(0, 163).addBox(-16f, -32f, 40f, 32f, 26f, 12f)
				.texOffs(40, 55).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(0, 201).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f)
				.texOffs(112, 55).addBox(-16f, -31f, 52f, 3f, 5f, 1f)
				.texOffs(112, 55).addBox(13f, -31f, 52f, 3f, 5f, 1f)
				.texOffs(120, 55).addBox(-17f, -6f, 52f, 8f, 2f, 4f)
				.texOffs(120, 55).addBox(9f, -6f, 52f, 8f, 2f, 4f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("luce_dx", CubeListBuilder.create().texOffs(0, 55).addBox(-3f, -2f, -2f, 6f, 2f, 4f), PartPose.offset(-6f, -32f, -36f));
		body.addOrReplaceChild("luce_sx", CubeListBuilder.create().texOffs(20, 55).addBox(-3f, -2f, -2f, 6f, 2f, 4f), PartPose.offset(6f, -32f, -36f));
		body.addOrReplaceChild("operatore_dx", CubeListBuilder.create().texOffs(0, 203).addBox(-2f, -8f, -1f, 4f, 8f, 2f)
				.texOffs(12, 203).addBox(-2.5f, -14f, -1.5f, 5f, 6f, 3f)
				.texOffs(28, 203).addBox(-2f, -18f, -2f, 4f, 4f, 4f)
				.texOffs(44, 203).addBox(-4.5f, -18f, -1f, 2f, 8f, 2f), PartPose.offset(-13f, -6f, 54f));
		body.addOrReplaceChild("operatore_sx", CubeListBuilder.create().texOffs(52, 203).addBox(-2f, -8f, -1f, 4f, 8f, 2f)
				.texOffs(64, 203).addBox(-2.5f, -14f, -1.5f, 5f, 6f, 3f)
				.texOffs(80, 203).addBox(-2f, -18f, -2f, 4f, 4f, 4f)
				.texOffs(96, 203).addBox(2.5f, -18f, -1f, 2f, 8f, 2f), PartPose.offset(13f, -6f, 54f));
		body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(0, 213).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(28, 213).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(246, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(270, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(56, 213).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(286, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(316, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(342, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, 16f));
		body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(86, 213).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(360, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(390, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, 16f));
		body.addOrReplaceChild("wheel_l2", CubeListBuilder.create().texOffs(116, 213).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(434, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(464, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(490, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, 30f));
		body.addOrReplaceChild("wheel_r2", CubeListBuilder.create().texOffs(146, 213).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(176, 213).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(206, 213).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(232, 213).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, 30f));
		body.addOrReplaceChild("sollevatore", CubeListBuilder.create().texOffs(250, 213).addBox(-7f, -10f, 0f, 2f, 14f, 2f)
				.texOffs(250, 213).addBox(5f, -10f, 0f, 2f, 14f, 2f)
				.texOffs(104, 203).addBox(-7f, 2f, 2f, 14f, 2f, 6f), PartPose.offset(0f, -10f, 52f));
		return LayerDefinition.create(mesh, 512, 256);
	}

	public static final AnimationDefinition COMPATTATORE_VIAGGIO = AnimationDefinition.Builder.withLength(0.5f).looping()
			.addAnimation("luce_dx", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.24f, 1f, 1f, 1f}, new float[] {0.25f, 0.02f, 0.02f, 0.02f}, new float[] {0.49f, 0.02f, 0.02f, 0.02f}, new float[] {0.5f, 1f, 1f, 1f}))
			.addAnimation("luce_sx", size(new float[] {0f, 0.02f, 0.02f, 0.02f}, new float[] {0.24f, 0.02f, 0.02f, 0.02f}, new float[] {0.25f, 1f, 1f, 1f}, new float[] {0.49f, 1f, 1f, 1f}, new float[] {0.5f, 0.02f, 0.02f, 0.02f}))
			.addAnimation("sollevatore", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition COMPATTATORE_SVUOTA = AnimationDefinition.Builder.withLength(2.5f).looping()
			.addAnimation("sollevatore", turn(true, key(0f, 0f, 0f, 0f), key(0.9f, 115f, 0f, 0f), key(1.5f, 115f, 0f, 0f), key(2.4f, 0f, 0f, 0f), key(2.5f, 0f, 0f, 0f)))
			.addAnimation("operatore_dx", turn(true, key(0f, 0f, 0f, 0f), key(1.2f, 0f, 20f, 0f), key(2.5f, 0f, 0f, 0f))).build();
}
