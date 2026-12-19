package it.trapanimafia.personaggi.client;

import it.trapanimafia.core.TrapaniIds;
import it.trapanimafia.personaggi.PescivendoloEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * The fishmonger's model, from art/blockbench/personaggi/pescivendolo.bbmodel as the Blockbench MCP exports it
 * (template 1.17, Mojang names; the class it writes is art/blockbench/export/entity/PescivendoloModel.java). There the
 * groups are named for Minecraft's sides: the right arm, with the mackerel, is at -x.
 * <p>
 * The animation is the clip "abbannia" of the Blockbench project, in Minecraft's signs (Blockbench's x and y
 * rotations are negated here): the right hand holds up the fish beside his face and shakes it a little, then both
 * hands go round the mouth like a funnel and the head goes back for the cry, with its rhythm; at rest he holds the
 * fish a little forward and breathes.
 */
public final class PescivendoloModel extends EntityModel<PescivendoloRenderState> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(TrapaniIds.id("pescivendolo"), "main");
	/** The fish held up: clip key right_arm [95, -30, 0]. */
	private static final float SHOW_X = -95f * Mth.DEG_TO_RAD, SHOW_Y = 30f * Mth.DEG_TO_RAD;
	/** The hands round the mouth: right_arm [124, 20, 0], left_arm [124, -20, 0]; the head back: head [26, 0, 0]. */
	private static final float CRY_X = -124f * Mth.DEG_TO_RAD, CRY_Y = 20f * Mth.DEG_TO_RAD, HEAD_BACK = -26f * Mth.DEG_TO_RAD;

	private final ModelPart head;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public PescivendoloModel(ModelPart root) {
		super(root);
		head = root.getChild("head");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// the shirt, the rubber apron, its waist band, the strap round the neck
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 16).addBox(-4f, 0f, -2f, 8f, 12f, 4f)
				.texOffs(24, 16).addBox(-4f, 2f, -3f, 8f, 16f, 1f, new CubeDeformation(0.2f))
				.texOffs(44, 16).addBox(-4f, 8f, -2f, 8f, 1f, 4f, new CubeDeformation(0.3f))
				.texOffs(70, 16).addBox(-1f, -1f, -3f, 2f, 3f, 1f), PartPose.ZERO);
		// the head, the knitted cap and its turned-up band, the nose, the moustache
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4f, -8f, -4f, 8f, 8f, 8f)
				.texOffs(32, 0).addBox(-4f, -9f, -4f, 8f, 3f, 8f, new CubeDeformation(0.4f))
				.texOffs(64, 0).addBox(-4f, -7f, -4f, 8f, 1f, 8f, new CubeDeformation(0.6f))
				.texOffs(96, 0).addBox(-1f, -5f, -5f, 2f, 2f, 1f)
				.texOffs(104, 0).addBox(-2.5f, -3f, -5f, 5f, 1f, 1f), PartPose.ZERO);
		root.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(0, 32).addBox(-2f, -2f, -2f, 4f, 12f, 4f)
				.texOffs(16, 34).addBox(-2f, 4f, -2f, 4f, 1f, 4f, new CubeDeformation(0.35f)), PartPose.offset(5f, 2f, 0f));
		// the right arm, the rolled-up cuff, the mackerel and its tail in the hand
		root.addOrReplaceChild("right_arm", CubeListBuilder.create()
				.texOffs(32, 32).addBox(-2f, -2f, -2f, 4f, 12f, 4f)
				.texOffs(48, 32).addBox(-2f, 4f, -2f, 4f, 1f, 4f, new CubeDeformation(0.35f))
				.texOffs(80, 16).addBox(-0.5f, 9f, -8f, 1f, 3f, 8f)
				.texOffs(100, 16).addBox(-0.5f, 9f, 0f, 1f, 3f, 2f, new CubeDeformation(-0.1f)), PartPose.offset(-5f, 2f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(0, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f)
				.texOffs(16, 48).addBox(-2f, 7f, -2f, 4f, 5f, 4f, new CubeDeformation(0.25f)), PartPose.offset(2f, 12f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
				.texOffs(32, 48).addBox(-2f, 0f, -2f, 4f, 12f, 4f)
				.texOffs(48, 48).addBox(-2f, 7f, -2f, 4f, 5f, 4f, new CubeDeformation(0.25f)), PartPose.offset(-2f, 12f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	/** 0 before {@code from}, 1 after {@code to}, linear between: one segment of the clip's keys. */
	private static float ramp(float t, float from, float to) {
		return Math.clamp((t - from) / (to - from), 0f, 1f);
	}

	@Override
	public void setupAnim(PescivendoloRenderState state) {
		super.setupAnim(state);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		float walk = state.walkAnimationPos * 0.6662f;
		float speed = Math.min(1f, state.walkAnimationSpeed);
		rightLeg.xRot = Mth.cos(walk) * 1.4f * speed;
		leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.4f * speed;
		// the mackerel a little forward in the right hand; the arms swing when he walks and breathe when he stands
		float breathe = Mth.sin(state.ageInTicks * 0.067f) * 0.05f;
		rightArm.xRot = -0.25f + Mth.cos(walk + Mth.PI) * 0.8f * speed;
		leftArm.xRot = Mth.cos(walk) * 0.8f * speed;
		rightArm.zRot = 0.05f + breathe;
		leftArm.zRot = -0.05f - breathe;
		if (state.gesture < 0) {
			return;
		}
		// the keys of the clip over its 3 seconds: up 0-0.3 s, held to 1.05, to the mouth by 1.35, crying to 2.55,
		// down by 2.85
		float t = state.gesture / PescivendoloEntity.GESTURE_TICKS;
		float show = ramp(t, 0f, 0.1f) * (1f - ramp(t, 0.35f, 0.45f));
		float cry = ramp(t, 0.35f, 0.45f) * (1f - ramp(t, 0.85f, 0.95f));
		float shake = Mth.sin(state.ageInTicks * 0.9f) * 0.06f;
		rightArm.xRot = Mth.lerp(show, rightArm.xRot, SHOW_X + shake);
		rightArm.yRot = Mth.lerp(show, rightArm.yRot, SHOW_Y);
		rightArm.xRot = Mth.lerp(cry, rightArm.xRot, CRY_X);
		rightArm.yRot = Mth.lerp(cry, rightArm.yRot, -CRY_Y);
		rightArm.zRot = Mth.lerp(Math.max(show, cry), rightArm.zRot, 0f);
		leftArm.xRot = Mth.lerp(cry, leftArm.xRot, CRY_X);
		leftArm.yRot = Mth.lerp(cry, leftArm.yRot, CRY_Y);
		leftArm.zRot = Mth.lerp(cry, leftArm.zRot, 0f);
		// the head thrown back for the cry, nodding with its rhythm, straight ahead
		head.xRot = Mth.lerp(cry, head.xRot, HEAD_BACK + Mth.sin(state.ageInTicks * 0.5f) * 0.06f);
		head.yRot = Mth.lerp(cry, head.yRot, 0f);
	}
}
