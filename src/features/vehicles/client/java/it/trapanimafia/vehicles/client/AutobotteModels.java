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
 * The water tanker of the Protezione civile as the Blockbench MCP exports it from art/blockbench/acqua/autobotte.bbmodel, geometry and clips, sixteen
 * pixels to the metre. Written by tools/gen_autobotte.py: change it there.
 */
public final class AutobotteModels {
	private AutobotteModels() {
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

	public static LayerDefinition autobotte() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(0, 55).addBox(-12f, -9f, -26f, 24f, 4f, 74f)
				.texOffs(0, 133).addBox(-13f, -31f, -26f, 26f, 16f, 70f)
				.texOffs(0, 219).addBox(-11f, -34f, -26f, 22f, 22f, 70f)
				.texOffs(0, 311).addBox(-8f, -36f, -26f, 16f, 26f, 70f)
				.texOffs(196, 55).addBox(-3f, -37f, -18f, 6f, 1f, 54f)
				.texOffs(0, 407).addBox(-3f, -39f, 4f, 6f, 2f, 6f)
				.texOffs(24, 407).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(0, 415).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f)
				.texOffs(12, 50).addBox(-15f, -6f, 44f, 30f, 3f, 2f)
				.texOffs(76, 50).addBox(-14f, -9f, 44.5f, 3f, 3f, 1f)
				.texOffs(76, 50).addBox(11f, -9f, 44.5f, 3f, 3f, 1f)
				.texOffs(84, 50).addBox(-3f, -32f, -38f, 6f, 1f, 4f)
				.texOffs(112, 407).addBox(-2f, -13f, 44f, 4f, 4f, 3f)
				.texOffs(20, 415).addBox(-3f, -11f, 47f, 6f, 1f, 1f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("lampeggiante", CubeListBuilder.create().texOffs(96, 407).addBox(-2f, -2f, -2f, 4f, 3f, 4f), PartPose.offset(0f, -33f, -36f));
		body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(0, 417).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(28, 417).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(246, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(270, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(56, 417).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(286, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(316, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(342, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, 26f));
		body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(86, 417).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(360, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(390, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, 26f));
		PartDefinition tubo = body.addOrReplaceChild("tubo", CubeListBuilder.create().texOffs(0, 437).addBox(-1f, 0f, 0f, 2f, 8f, 2f), PartPose.offset(0f, -10f, 47f));
		tubo.addOrReplaceChild("getto", CubeListBuilder.create().texOffs(104, 50).addBox(-0.5f, 0f, -0.5f, 1f, 3f, 1f), PartPose.offset(0f, 8f, 1f));
		return LayerDefinition.create(mesh, 1024, 512);
	}

	public static final AnimationDefinition AUTOBOTTE_FERMO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("lampeggiante", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 0f, -180f, 0f), key(1f, 0f, -360f, 0f)))
			.addAnimation("getto", size(new float[] {0f, 0.02f, 0.02f, 0.02f})).build();
	public static final AnimationDefinition AUTOBOTTE_EROGA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("lampeggiante", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 0f, -180f, 0f), key(1f, 0f, -360f, 0f)))
			.addAnimation("tubo", turn(true, key(0f, -6f, 0f, 0f), key(1f, 6f, 0f, 0f), key(2f, -6f, 0f, 0f)))
			.addAnimation("getto", size(new float[] {0f, 1f, 1f, 1f}, new float[] {0.5f, 1f, 1.15f, 1f}, new float[] {1f, 1f, 1f, 1f}, new float[] {1.5f, 1f, 1.15f, 1f}, new float[] {2f, 1f, 1f, 1f})).build();
}
