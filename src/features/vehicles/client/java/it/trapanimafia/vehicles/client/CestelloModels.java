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
 * The truck of the electricians of the public lighting as the Blockbench MCP exports it from art/blockbench/luci/cestello.bbmodel, geometry and clips,
 * sixteen pixels to the metre. Written by tools/gen_cestello.py: change it there.
 */
public final class CestelloModels {
	private CestelloModels() {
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

	public static LayerDefinition cestello() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16f, -17f, -54f, 32f, 11f, 7f)
				.texOffs(0, 18).addBox(-16f, -17f, -47f, 32f, 11f, 21f)
				.texOffs(106, 18).addBox(-16f, -31f, -43f, 32f, 14f, 17f)
				.texOffs(0, 50).addBox(-18.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(6, 50).addBox(16.5f, -23f, -45f, 2f, 4f, 1f)
				.texOffs(0, 55).addBox(-12f, -8f, -26f, 24f, 3f, 60f)
				.texOffs(168, 55).addBox(-17f, -10f, -26f, 34f, 2f, 58f)
				.texOffs(0, 118).addBox(-17f, -25f, -26f, 1f, 15f, 58f)
				.texOffs(118, 118).addBox(16f, -25f, -26f, 1f, 15f, 58f)
				.texOffs(0, 191).addBox(-16f, -18f, 31f, 32f, 8f, 1f)
				.texOffs(66, 191).addBox(-17f, -7f, -55f, 34f, 4f, 2f)
				.texOffs(0, 200).addBox(-5f, -6f, -55.1f, 10f, 2f, 0f)
				.texOffs(12, 50).addBox(-3f, -32f, -38f, 6f, 1f, 4f)
				.texOffs(434, 0).addBox(-5f, -16f, 10f, 10f, 6f, 10f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15f, -14f, -0.5f, 30f, 14f, 1f)
				.texOffs(140, 0).addBox(-16f, -14f, -0.5f, 1f, 14f, 4f)
				.texOffs(140, 0).addBox(15f, -14f, -0.5f, 1f, 14f, 4f), PartPose.offsetAndRotation(0f, -17f, -47f, -0.2793f, 0f, 0f));
		body.addOrReplaceChild("lampeggiante", CubeListBuilder.create().texOffs(138, 191).addBox(-2f, -2f, -2f, 4f, 3f, 4f), PartPose.offset(0f, -33f, -36f));
		body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(0, 202).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(150, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(178, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(202, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(28, 202).addBox(-2f, -5f, -5f, 4f, 10f, 10f)
				.texOffs(218, 0).addBox(-2f, -2f, -5f, 4f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(246, 0).addBox(-2f, -4f, -4f, 4f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(270, 0).addBox(-2f, -5f, -2f, 4f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, -40f));
		body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(56, 202).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(286, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(316, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(342, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(13.5f, -5f, 16f));
		body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(86, 202).addBox(-2.5f, -5f, -5f, 5f, 10f, 10f)
				.texOffs(360, 0).addBox(-2.5f, -2f, -5f, 5f, 4f, 10f, new CubeDeformation(-0.03f))
				.texOffs(390, 0).addBox(-2.5f, -4f, -4f, 5f, 8f, 8f, new CubeDeformation(-0.03f))
				.texOffs(416, 0).addBox(-2.5f, -5f, -2f, 5f, 10f, 4f, new CubeDeformation(-0.03f)), PartPose.offset(-13.5f, -5f, 16f));
		PartDefinition braccio1 = body.addOrReplaceChild("braccio_1", CubeListBuilder.create().texOffs(0, 222).addBox(-2f, -2f, -35f, 4f, 3f, 36f), PartPose.offset(0f, -15f, 15f));
		PartDefinition braccio2 = braccio1.addOrReplaceChild("braccio_2", CubeListBuilder.create().texOffs(80, 222).addBox(-1.5f, -4.5f, 0f, 3f, 3f, 32f), PartPose.offset(0f, -0.5f, -34f));
		PartDefinition cestello = braccio2.addOrReplaceChild("cestello", CubeListBuilder.create().texOffs(474, 0).addBox(-4f, -1f, -2f, 8f, 7f, 7f)
				.texOffs(154, 191).addBox(-2f, -6f, 0f, 4f, 5f, 3f)
				.texOffs(168, 191).addBox(-1.5f, -9f, 0f, 3f, 3f, 3f), PartPose.offset(0f, -2.5f, 31f));
		cestello.addOrReplaceChild("braccio_operaio", CubeListBuilder.create().texOffs(180, 191).addBox(-1f, -1f, -1f, 2f, 6f, 2f), PartPose.offset(-3f, -8f, 1f));
		return LayerDefinition.create(mesh, 1024, 512);
	}

	public static final AnimationDefinition CESTELLO_FERMO = AnimationDefinition.Builder.withLength(1f).looping()
			.addAnimation("lampeggiante", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 0f, -180f, 0f), key(1f, 0f, -360f, 0f)))
			.addAnimation("braccio_1", turn(false, key(0f, 0f, 0f, 0f)))
			.addAnimation("braccio_2", turn(false, key(0f, 0f, 0f, 0f)))
			.addAnimation("cestello", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition CESTELLO_SALE = AnimationDefinition.Builder.withLength(6f).looping()
			.addAnimation("lampeggiante", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 0f, -180f, 0f), key(1f, 0f, -360f, 0f)))
			.addAnimation("braccio_1", turn(true, key(0f, 0f, 0f, 0f), key(3f, -52f, 0f, 0f), key(6f, -52f, 0f, 0f)))
			.addAnimation("braccio_2", turn(true, key(0f, 0f, 0f, 0f), key(3f, 118f, 0f, 0f), key(6f, 118f, 0f, 0f)))
			.addAnimation("cestello", turn(true, key(0f, 0f, 0f, 0f), key(3f, -66f, 0f, 0f), key(6f, -66f, 0f, 0f)))
			.addAnimation("braccio_operaio", turn(true, key(0f, 0f, 0f, 0f), key(3f, 0f, 0f, 0f), key(4f, 40f, 0f, 0f), key(5f, 10f, 0f, 0f), key(6f, 40f, 0f, 0f))).build();
}
