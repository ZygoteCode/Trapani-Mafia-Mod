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
 * The lorry of the port as the Blockbench MCP exports it from art/blockbench/porto/camion.bbmodel, sixteen pixels to the metre. Written by
 * tools/gen_camion.py: change it there.
 */
public final class PortoModels {
	private PortoModels() {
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

	public static LayerDefinition camion() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-18f, -58f, -112f, 36f, 42f, 30f)
				.texOffs(0, 72).addBox(-17f, -68f, -106f, 34f, 10f, 22f)
				.texOffs(0, 104).addBox(-18f, -16f, -114f, 36f, 7f, 3f)
				.texOffs(0, 114).addBox(-19f, -9f, -108f, 38f, 3f, 10f)
				.texOffs(0, 127).addBox(-11f, -14f, -112f, 22f, 6f, 70f)
				.texOffs(112, 72).addBox(-18f, -16f, -80f, 7f, 8f, 16f)
				.texOffs(96, 114).addBox(-22f, -48f, -110f, 3f, 10f, 2f)
				.texOffs(106, 114).addBox(19f, -48f, -110f, 3f, 10f, 2f)
				.texOffs(0, 203).addBox(-8f, -18f, -66f, 16f, 3f, 16f)
				.texOffs(0, 222).addBox(-20f, -80f, -80f, 40f, 60f, 194f)
				.texOffs(468, 222).addBox(-18f, -20f, -80f, 36f, 4f, 194f)
				.texOffs(0, 476).addBox(-20f, -16f, -20f, 1f, 8f, 70f)
				.texOffs(142, 476).addBox(19f, -16f, -20f, 1f, 8f, 70f)
				.texOffs(116, 114).addBox(-14f, -16f, -40f, 2f, 10f, 2f)
				.texOffs(124, 114).addBox(12f, -16f, -40f, 2f, 10f, 2f)
				.texOffs(78, 104).addBox(-19f, -12f, 113f, 38f, 4f, 3f)
				.texOffs(0, 554).addBox(-18f, -15f, 115.5f, 4f, 3f, 1f)
				.texOffs(0, 554).addBox(14f, -15f, 115.5f, 4f, 3f, 1f)
				.texOffs(10, 554).addBox(-5f, -10.4f, 116.1f, 10f, 2f, 0f), PartPose.offset(0f, 24f, 0f));
		body.addOrReplaceChild("wheel_l_anteriore", CubeListBuilder.create().texOffs(158, 72).addBox(-2f, -8f, -8f, 4f, 16f, 16f)
				.texOffs(198, 72).addBox(-2f, -3f, -8f, 4f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(238, 72).addBox(-2f, -5f, -7f, 4f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(274, 72).addBox(-2f, -6f, -6f, 4f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(306, 72).addBox(-2f, -7f, -5f, 4f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(334, 72).addBox(-2f, -8f, -3f, 4f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, -102f));
		body.addOrReplaceChild("wheel_r_anteriore", CubeListBuilder.create().texOffs(354, 72).addBox(-2f, -8f, -8f, 4f, 16f, 16f)
				.texOffs(394, 72).addBox(-2f, -3f, -8f, 4f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(434, 72).addBox(-2f, -5f, -7f, 4f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(470, 72).addBox(-2f, -6f, -6f, 4f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(502, 72).addBox(-2f, -7f, -5f, 4f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(530, 72).addBox(-2f, -8f, -3f, 4f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, -102f));
		body.addOrReplaceChild("wheel_l_motrice", CubeListBuilder.create().texOffs(550, 72).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(592, 72).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(634, 72).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(672, 72).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(706, 72).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(736, 72).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, -62f));
		body.addOrReplaceChild("wheel_r_motrice", CubeListBuilder.create().texOffs(758, 72).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(800, 72).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(842, 72).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(880, 72).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(914, 72).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(944, 72).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, -62f));
		body.addOrReplaceChild("wheel_l_rimorchio_0", CubeListBuilder.create().texOffs(966, 72).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(0, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(0, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(38, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(72, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(42, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 70f));
		body.addOrReplaceChild("wheel_r_rimorchio_0", CubeListBuilder.create().texOffs(0, 604).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(64, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(102, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(140, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(174, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(106, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 70f));
		body.addOrReplaceChild("wheel_l_rimorchio_1", CubeListBuilder.create().texOffs(42, 604).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(128, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(204, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(242, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(276, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(170, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 87f));
		body.addOrReplaceChild("wheel_r_rimorchio_1", CubeListBuilder.create().texOffs(84, 604).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(192, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(306, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(344, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(378, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(234, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 87f));
		body.addOrReplaceChild("wheel_l_rimorchio_2", CubeListBuilder.create().texOffs(126, 604).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(256, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(408, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(446, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(480, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(298, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(16f, -8f, 104f));
		body.addOrReplaceChild("wheel_r_rimorchio_2", CubeListBuilder.create().texOffs(168, 604).addBox(-2.5f, -8f, -8f, 5f, 16f, 16f)
				.texOffs(320, 558).addBox(-2.5f, -3f, -8f, 5f, 6f, 16f, new CubeDeformation(-0.03f))
				.texOffs(510, 580).addBox(-2.5f, -5f, -7f, 5f, 10f, 14f, new CubeDeformation(-0.03f))
				.texOffs(548, 580).addBox(-2.5f, -6f, -6f, 5f, 12f, 12f, new CubeDeformation(-0.03f))
				.texOffs(582, 580).addBox(-2.5f, -7f, -5f, 5f, 14f, 10f, new CubeDeformation(-0.03f))
				.texOffs(362, 558).addBox(-2.5f, -8f, -3f, 5f, 16f, 6f, new CubeDeformation(-0.03f)), PartPose.offset(-16f, -8f, 104f));
		return LayerDefinition.create(mesh, 1024, 1024);
	}
}
