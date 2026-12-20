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
 * The removal van as the Blockbench MCP exports it from art/blockbench/traslochi/furgone_traslochi.bbmodel, geometry and clips, sixteen pixels
 * to the metre. Written by tools/gen_furgone.py: change it there.
 */
public final class TraslochiModels {
	private TraslochiModels() {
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

	public static LayerDefinition furgone() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(0, 55).addBox(-17f, -42f, -26f, 34f, 36f, 72f)
				.texOffs(0, 163).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(72, 163).addBox(-16f, -6f, 46f, 32f, 3f, 3f)
				.texOffs(0, 169).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f)
				.texOffs(20, 169).addBox(-5f, -5.6f, 49.1f, 10f, 2f, 0f)
				.texOffs(0, 171).addBox(-17f, -16f, 46f, 2f, 7f, 1f)
				.texOffs(0, 171).addBox(15f, -16f, 46f, 2f, 7f, 1f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 179).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 179).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(56, 179).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(80, 179).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(96, 179).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(126, 179).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(156, 179).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(182, 179).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13f, -5f, 32f));
		body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(200, 179).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(0, 199).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(230, 179).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(30, 199).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13f, -5f, 32f));
		body.addOrReplaceChild("porta_dx", CubeListBuilder.create().texOffs(0, 213).addBox(0f, -32f, -0.5f, 15f, 32f, 1f), PartPose.offset(-15f, -8f, 46.5f));
		body.addOrReplaceChild("porta_sx", CubeListBuilder.create().texOffs(32, 213).addBox(-15f, -32f, -0.5f, 15f, 32f, 1f), PartPose.offset(15f, -8f, 46.5f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static final AnimationDefinition FURGONE_CHIUSO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("porta_dx", turn(false, key(0f, 0f, 0f, 0f)))
			.addAnimation("porta_sx", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition FURGONE_APERTO = AnimationDefinition.Builder.withLength(1.5f).looping()
			.addAnimation("porta_dx", turn(true, key(0f, 0f, 0f, 0f), key(0.9f, 0f, -104f, 0f), key(1.1f, 0f, -100f, 0f), key(1.5f, 0f, -101f, 0f)))
			.addAnimation("porta_sx", turn(true, key(0f, 0f, 0f, 0f), key(0.9f, 0f, 104f, 0f), key(1.1f, 0f, 100f, 0f), key(1.5f, 0f, 101f, 0f))).build();
}
