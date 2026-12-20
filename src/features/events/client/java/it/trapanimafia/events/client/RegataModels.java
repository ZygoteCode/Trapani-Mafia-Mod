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
 * The gozzo of the regatta as the Blockbench MCP exports it from art/blockbench/regata/gozzo_regata.bbmodel, geometry and clips, sixteen pixels
 * to the metre. Written by tools/gen_regata.py: change it there.
 */
public final class RegataModels {
	private RegataModels() {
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

	public static LayerDefinition gozzoRegata() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition scafo = root.addOrReplaceChild("scafo", CubeListBuilder.create().texOffs(0, 0).addBox(-14f, -13f, -30f, 1f, 13f, 30f)
				.texOffs(0, 0).addBox(13f, -13f, -30f, 1f, 13f, 30f)
				.texOffs(0, 0).addBox(-14f, -13f, 0f, 1f, 13f, 30f)
				.texOffs(0, 0).addBox(13f, -13f, 0f, 1f, 13f, 30f)
				.texOffs(0, 43).addBox(-1f, 0f, -47f, 2f, 1f, 47f)
				.texOffs(0, 43).addBox(-1f, 0f, 0f, 2f, 1f, 47f)
				.texOffs(0, 91).addBox(-1f, -19f, -50.5f, 2f, 19f, 3f)
				.texOffs(0, 91).addBox(-1f, -17f, 47.5f, 2f, 17f, 3f)
				.texOffs(106, 0).addBox(-13f, -1f, -30f, 26f, 1f, 30f)
				.texOffs(106, 0).addBox(-13f, -1f, 0f, 26f, 1f, 30f)
				.texOffs(0, 113).addBox(-9f, -1f, -40f, 18f, 1f, 10f)
				.texOffs(0, 113).addBox(-9f, -1f, 30f, 18f, 1f, 10f)
				.texOffs(0, 124).addBox(-11f, -2f, -28f, 22f, 1f, 28f)
				.texOffs(0, 124).addBox(-11f, -2f, 0f, 22f, 1f, 28f)
				.texOffs(56, 113).addBox(-5f, -12f, -44f, 10f, 1f, 9f)
				.texOffs(56, 113).addBox(-5f, -12f, 41f, 10f, 1f, 5f)
				.texOffs(0, 153).addBox(-13f, -9f, -28f, 26f, 1f, 4f)
				.texOffs(0, 153).addBox(-13f, -9f, -12f, 26f, 1f, 4f)
				.texOffs(0, 153).addBox(-13f, -9f, 4f, 26f, 1f, 4f)
				.texOffs(0, 153).addBox(-13f, -9f, 20f, 26f, 1f, 4f)
				.texOffs(0, 153).addBox(-9f, -9f, 35f, 18f, 1f, 4f)
				.texOffs(94, 113).addBox(-3.5f, -12f, -24.5f, 7f, 3f, 8f)
				.texOffs(124, 113).addBox(-3f, -10f, -17f, 6f, 8f, 2f)
				.texOffs(94, 113).addBox(-3.5f, -12f, -8.5f, 7f, 3f, 8f)
				.texOffs(160, 113).addBox(-3f, -10f, -1f, 6f, 8f, 2f)
				.texOffs(94, 113).addBox(-3.5f, -12f, 7.5f, 7f, 3f, 8f)
				.texOffs(196, 113).addBox(-3f, -10f, 15f, 6f, 8f, 2f)
				.texOffs(94, 113).addBox(-3.5f, -12f, 23.5f, 7f, 3f, 8f)
				.texOffs(232, 113).addBox(-3f, -10f, 31f, 6f, 8f, 2f)
				.texOffs(94, 113).addBox(-3.5f, -12f, 27.5f, 7f, 3f, 8f), PartPose.offset(0f, 24f, 0f));
		scafo.addOrReplaceChild("prua_dx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5f, -13f, -21f, 1f, 13f, 21f), PartPose.offsetAndRotation(-13.5f, 0f, -30f, 0f, -0.5685f, 0f));
		scafo.addOrReplaceChild("poppa_dx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5f, -13f, 0f, 1f, 13f, 21f), PartPose.offsetAndRotation(-13.5f, 0f, 30f, 0f, 0.5685f, 0f));
		scafo.addOrReplaceChild("prua_sx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5f, -13f, -21f, 1f, 13f, 21f), PartPose.offsetAndRotation(13.5f, 0f, -30f, 0f, 0.5685f, 0f));
		scafo.addOrReplaceChild("poppa_sx", CubeListBuilder.create().texOffs(62, 0).addBox(-0.5f, -13f, 0f, 1f, 13f, 21f), PartPose.offsetAndRotation(13.5f, 0f, 30f, 0f, -0.5685f, 0f));
		PartDefinition busto0 = scafo.addOrReplaceChild("busto_0", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5f, -10f, -2f, 7f, 10f, 4f), PartPose.offset(0f, -9.5f, -26f));
		busto0.addOrReplaceChild("testa_0", CubeListBuilder.create().texOffs(22, 158).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -10f, 0f));
		busto0.addOrReplaceChild("braccia_0", CubeListBuilder.create().texOffs(140, 113).addBox(-5.5f, -0.5f, -1f, 2f, 3f, 8f)
				.texOffs(140, 113).addBox(3.5f, -0.5f, -1f, 2f, 3f, 8f), PartPose.offset(0f, -8.5f, 0f));
		scafo.addOrReplaceChild("remo_0", CubeListBuilder.create().texOffs(0, 172).addBox(-30f, -0.5f, -0.5f, 51f, 1f, 1f)
				.texOffs(60, 153).addBox(-30f, -1.5f, -0.5f, 12f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(104, 172).addBox(16f, -0.5f, -0.5f, 5f, 1f, 1f, new CubeDeformation(0.2f)), PartPose.offset(-13.5f, -13.5f, -20f));
		PartDefinition busto1 = scafo.addOrReplaceChild("busto_1", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5f, -10f, -2f, 7f, 10f, 4f), PartPose.offset(0f, -9.5f, -10f));
		busto1.addOrReplaceChild("testa_1", CubeListBuilder.create().texOffs(46, 158).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -10f, 0f));
		busto1.addOrReplaceChild("braccia_1", CubeListBuilder.create().texOffs(176, 113).addBox(-5.5f, -0.5f, -1f, 2f, 3f, 8f)
				.texOffs(176, 113).addBox(3.5f, -0.5f, -1f, 2f, 3f, 8f), PartPose.offset(0f, -8.5f, 0f));
		scafo.addOrReplaceChild("remo_1", CubeListBuilder.create().texOffs(0, 172).addBox(-21f, -0.5f, -0.5f, 51f, 1f, 1f)
				.texOffs(60, 153).addBox(18f, -1.5f, -0.5f, 12f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(104, 172).addBox(-21f, -0.5f, -0.5f, 5f, 1f, 1f, new CubeDeformation(0.2f)), PartPose.offset(13.5f, -13.5f, -4f));
		PartDefinition busto2 = scafo.addOrReplaceChild("busto_2", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5f, -10f, -2f, 7f, 10f, 4f), PartPose.offset(0f, -9.5f, 6f));
		busto2.addOrReplaceChild("testa_2", CubeListBuilder.create().texOffs(70, 158).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -10f, 0f));
		busto2.addOrReplaceChild("braccia_2", CubeListBuilder.create().texOffs(212, 113).addBox(-5.5f, -0.5f, -1f, 2f, 3f, 8f)
				.texOffs(212, 113).addBox(3.5f, -0.5f, -1f, 2f, 3f, 8f), PartPose.offset(0f, -8.5f, 0f));
		scafo.addOrReplaceChild("remo_2", CubeListBuilder.create().texOffs(0, 172).addBox(-30f, -0.5f, -0.5f, 51f, 1f, 1f)
				.texOffs(60, 153).addBox(-30f, -1.5f, -0.5f, 12f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(104, 172).addBox(16f, -0.5f, -0.5f, 5f, 1f, 1f, new CubeDeformation(0.2f)), PartPose.offset(-13.5f, -13.5f, 12f));
		PartDefinition busto3 = scafo.addOrReplaceChild("busto_3", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5f, -10f, -2f, 7f, 10f, 4f), PartPose.offset(0f, -9.5f, 22f));
		busto3.addOrReplaceChild("testa_3", CubeListBuilder.create().texOffs(94, 158).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -10f, 0f));
		busto3.addOrReplaceChild("braccia_3", CubeListBuilder.create().texOffs(118, 158).addBox(-5.5f, -0.5f, -1f, 2f, 3f, 8f)
				.texOffs(118, 158).addBox(3.5f, -0.5f, -1f, 2f, 3f, 8f), PartPose.offset(0f, -8.5f, 0f));
		scafo.addOrReplaceChild("remo_3", CubeListBuilder.create().texOffs(0, 172).addBox(-21f, -0.5f, -0.5f, 51f, 1f, 1f)
				.texOffs(60, 153).addBox(18f, -1.5f, -0.5f, 12f, 3f, 1f, new CubeDeformation(-0.2f))
				.texOffs(104, 172).addBox(-21f, -0.5f, -0.5f, 5f, 1f, 1f, new CubeDeformation(0.2f)), PartPose.offset(13.5f, -13.5f, 28f));
		PartDefinition timoniere = scafo.addOrReplaceChild("timoniere", CubeListBuilder.create().texOffs(0, 158).addBox(-3.5f, -10f, -2f, 7f, 10f, 4f), PartPose.offset(0f, -9.5f, 37f));
		timoniere.addOrReplaceChild("testa_t", CubeListBuilder.create().texOffs(138, 158).addBox(-3f, -6f, -3f, 6f, 6f, 6f), PartPose.offset(0f, -10f, 0f));
		timoniere.addOrReplaceChild("braccio_t", CubeListBuilder.create().texOffs(0, 174).addBox(-5.5f, -0.5f, -1f, 2f, 5f, 2f), PartPose.offset(0f, -8.5f, 0f));
		scafo.addOrReplaceChild("timone", CubeListBuilder.create().texOffs(0, 181).addBox(-0.5f, -8f, -7f, 1f, 1f, 8f)
				.texOffs(10, 91).addBox(-0.5f, -5f, 0.5f, 1f, 13f, 4f), PartPose.offset(0f, -6f, 47f));
		return LayerDefinition.create(mesh, 256, 256);
	}

	public static final AnimationDefinition GOZZO_REGATA_FERMO = AnimationDefinition.Builder.withLength(4f).looping()
			.addAnimation("remo_0", turn(false, key(0f, 0f, 0f, 3f)))
			.addAnimation("busto_0", turn(true, key(0f, 0f, 0f, 0f), key(2f, -2f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("braccia_0", turn(false, key(0f, -10f, 0f, 0f)))
			.addAnimation("remo_1", turn(false, key(0f, 0f, 0f, -3f)))
			.addAnimation("busto_1", turn(true, key(0f, 0f, 0f, 0f), key(2f, -2f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("braccia_1", turn(false, key(0f, -10f, 0f, 0f)))
			.addAnimation("remo_2", turn(false, key(0f, 0f, 0f, 3f)))
			.addAnimation("busto_2", turn(true, key(0f, 0f, 0f, 0f), key(2f, -2f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("braccia_2", turn(false, key(0f, -10f, 0f, 0f)))
			.addAnimation("remo_3", turn(false, key(0f, 0f, 0f, -3f)))
			.addAnimation("busto_3", turn(true, key(0f, 0f, 0f, 0f), key(2f, -2f, 0f, 0f), key(4f, 0f, 0f, 0f)))
			.addAnimation("braccia_3", turn(false, key(0f, -10f, 0f, 0f)))
			.addAnimation("timoniere", turn(false, key(0f, 0f, 0f, 0f))).build();
	public static final AnimationDefinition GOZZO_REGATA_VOGA = AnimationDefinition.Builder.withLength(1.25f).looping()
			.addAnimation("remo_0", turn(true, key(0f, 0f, -35f, -14f), key(0.25f, 0f, 0f, -18f), key(0.5f, 0f, 35f, -14f), key(0.7f, 0f, 25f, 2f), key(1f, 0f, -15f, 2f), key(1.25f, 0f, -35f, -14f)))
			.addAnimation("busto_0", turn(true, key(0f, -22f, 0f, 0f), key(0.5f, 14f, 0f, 0f), key(1.25f, -22f, 0f, 0f)))
			.addAnimation("braccia_0", turn(true, key(0f, 16f, 0f, 0f), key(0.5f, -28f, 0f, 0f), key(1.25f, 16f, 0f, 0f)))
			.addAnimation("testa_0", turn(true, key(0f, 6f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.25f, 6f, 0f, 0f)))
			.addAnimation("remo_1", turn(true, key(0f, 0f, 35f, 14f), key(0.25f, 0f, 0f, 18f), key(0.5f, 0f, -35f, 14f), key(0.7f, 0f, -25f, -2f), key(1f, 0f, 15f, -2f), key(1.25f, 0f, 35f, 14f)))
			.addAnimation("busto_1", turn(true, key(0f, -22f, 0f, 0f), key(0.5f, 14f, 0f, 0f), key(1.25f, -22f, 0f, 0f)))
			.addAnimation("braccia_1", turn(true, key(0f, 16f, 0f, 0f), key(0.5f, -28f, 0f, 0f), key(1.25f, 16f, 0f, 0f)))
			.addAnimation("testa_1", turn(true, key(0f, 6f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.25f, 6f, 0f, 0f)))
			.addAnimation("remo_2", turn(true, key(0f, 0f, -35f, -14f), key(0.25f, 0f, 0f, -18f), key(0.5f, 0f, 35f, -14f), key(0.7f, 0f, 25f, 2f), key(1f, 0f, -15f, 2f), key(1.25f, 0f, -35f, -14f)))
			.addAnimation("busto_2", turn(true, key(0f, -22f, 0f, 0f), key(0.5f, 14f, 0f, 0f), key(1.25f, -22f, 0f, 0f)))
			.addAnimation("braccia_2", turn(true, key(0f, 16f, 0f, 0f), key(0.5f, -28f, 0f, 0f), key(1.25f, 16f, 0f, 0f)))
			.addAnimation("testa_2", turn(true, key(0f, 6f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.25f, 6f, 0f, 0f)))
			.addAnimation("remo_3", turn(true, key(0f, 0f, 35f, 14f), key(0.25f, 0f, 0f, 18f), key(0.5f, 0f, -35f, 14f), key(0.7f, 0f, -25f, -2f), key(1f, 0f, 15f, -2f), key(1.25f, 0f, 35f, 14f)))
			.addAnimation("busto_3", turn(true, key(0f, -22f, 0f, 0f), key(0.5f, 14f, 0f, 0f), key(1.25f, -22f, 0f, 0f)))
			.addAnimation("braccia_3", turn(true, key(0f, 16f, 0f, 0f), key(0.5f, -28f, 0f, 0f), key(1.25f, 16f, 0f, 0f)))
			.addAnimation("testa_3", turn(true, key(0f, 6f, 0f, 0f), key(0.5f, -6f, 0f, 0f), key(1.25f, 6f, 0f, 0f)))
			.addAnimation("timoniere", turn(true, key(0f, -4f, 0f, 0f), key(0.5f, 4f, 0f, 0f), key(1.25f, -4f, 0f, 0f)))
			.addAnimation("testa_t", turn(true, key(0f, 0f, 6f, 0f), key(0.6f, 0f, -6f, 0f), key(1.25f, 0f, 6f, 0f))).build();
	public static final AnimationDefinition GOZZO_REGATA_FESTA = AnimationDefinition.Builder.withLength(2f).looping()
			.addAnimation("remo_0", turn(false, key(0f, 0f, 0f, 80f)))
			.addAnimation("braccia_0", turn(true, key(0f, 80f, 0f, 0f), key(0.5f, 100f, 0f, 0f), key(1f, 80f, 0f, 0f), key(1.5f, 96f, 0f, 0f), key(2f, 80f, 0f, 0f)))
			.addAnimation("busto_0", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 5f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.5f, 4f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("remo_1", turn(false, key(0f, 0f, 0f, -80f)))
			.addAnimation("braccia_1", turn(true, key(0f, 86f, 0f, 0f), key(0.5f, 100f, 0f, 0f), key(1f, 86f, 0f, 0f), key(1.5f, 96f, 0f, 0f), key(2f, 86f, 0f, 0f)))
			.addAnimation("busto_1", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 5f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.5f, 4f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("remo_2", turn(false, key(0f, 0f, 0f, 80f)))
			.addAnimation("braccia_2", turn(true, key(0f, 92f, 0f, 0f), key(0.5f, 100f, 0f, 0f), key(1f, 92f, 0f, 0f), key(1.5f, 96f, 0f, 0f), key(2f, 92f, 0f, 0f)))
			.addAnimation("busto_2", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 5f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.5f, 4f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("remo_3", turn(false, key(0f, 0f, 0f, -80f)))
			.addAnimation("braccia_3", turn(true, key(0f, 98f, 0f, 0f), key(0.5f, 100f, 0f, 0f), key(1f, 98f, 0f, 0f), key(1.5f, 96f, 0f, 0f), key(2f, 98f, 0f, 0f)))
			.addAnimation("busto_3", turn(true, key(0f, 0f, 0f, 0f), key(0.5f, 5f, 0f, 0f), key(1f, 0f, 0f, 0f), key(1.5f, 4f, 0f, 0f), key(2f, 0f, 0f, 0f)))
			.addAnimation("braccio_t", turn(true, key(0f, 150f, 0f, 0f), key(0.5f, 170f, 0f, 0f), key(1f, 150f, 0f, 0f), key(1.5f, 165f, 0f, 0f), key(2f, 150f, 0f, 0f))).build();
}
