package it.trapanimafia.events.client;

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
 * The van of the couriers as the Blockbench MCP exports it from art/blockbench/corrieri/furgone_corriere.bbmodel, geometry and clips, sixteen pixels
 * to the metre. Written by tools/gen_corriere.py: change it there.
 */
public final class CorriereModels {
	private CorriereModels() {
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

	public static LayerDefinition corriere() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(0, 55).addBox(-17f, -38f, -26f, 34f, 32f, 62f)
				.texOffs(0, 149).addBox(-16.2f, -36f, -25f, 0f, 29f, 12f)
				.texOffs(0, 190).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(72, 190).addBox(-16f, -6f, 36f, 32f, 3f, 3f)
				.texOffs(0, 196).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f)
				.texOffs(20, 196).addBox(-5f, -5.6f, 39.1f, 10f, 2f, 0f)
				.texOffs(0, 198).addBox(-17f, -16f, 36f, 2f, 7f, 1f)
				.texOffs(0, 198).addBox(15f, -16f, 36f, 2f, 7f, 1f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 206).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 206).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(246, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(270, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(56, 206).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(286, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(316, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(342, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -5f, 24f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(86, 206).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(360, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(390, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -5f, 24f));
		body.addOrReplaceChild("porta_lato", CubeListBuilder.create().texOffs(0, 226).addBox(-1f, -28f, 0f, 1f, 28f, 14f), PartPose.offset(-17f, -8f, -26f));
		return LayerDefinition.create(mesh, 512, 512);
	}

	public static final AnimationDefinition CORRIERE_CHIUSO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("porta_lato", shift(new float[] {0f, 0f, 0f, 0f})).build();
	public static final AnimationDefinition CORRIERE_APERTO = AnimationDefinition.Builder.withLength(1.2f).looping()
			.addAnimation("porta_lato", shift(new float[] {0f, 0f, 0f, 0f}, new float[] {0.3f, -0.8f, 0f, 0f}, new float[] {1.2f, -0.8f, 0f, 15f})).build();
}
