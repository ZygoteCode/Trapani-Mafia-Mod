package it.trapanimafia.personaggi.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * Zu Gerlando Coppolone's model, from art/blockbench/personaggi/zu_gerlando_coppolone.bbmodel as the Blockbench MCP
 * exports it (template 1.17, Mojang names; the class it writes is in art/blockbench/export/entity). Blockbench's x
 * is mirrored, so its "right_arm" is Minecraft's left arm here (right is -x, as in the player's model).
 * <p>
 * The animation is drawn in code: the waddle of short legs with the body rocking at each step, the glances right and
 * left when he stands still, and the gesture of the cap (the right hand goes up, the cap comes straight, he lets go,
 * it tilts back, he puffs out his chest), the same as the clip "raddrizza" of the Blockbench project.
 */
public final class ZuGerlandoModel extends EntityModel<CapoRenderState> {
	/** The cap's tilt at rest: 8 degrees forward, 25 to the side, over one eye. */
	private static final float CAP_X = 0.1396f, CAP_Z = -0.4363f;

	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart cap;
	private final ModelPart rightArm;
	private final ModelPart leftArm;
	private final ModelPart rightLeg;
	private final ModelPart leftLeg;

	public ZuGerlandoModel(ModelPart root) {
		super(root);
		body = root.getChild("body");
		head = root.getChild("head");
		cap = head.getChild("coppola");
		rightArm = root.getChild("right_arm");
		leftArm = root.getChild("left_arm");
		rightLeg = root.getChild("right_leg");
		leftLeg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		// the chest, the belly in two steps, the watch chain, the shirt collar
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(40, 0).addBox(-5f, 0f, -3f, 10f, 10f, 6f)
				.texOffs(60, 36).addBox(-4f, 2f, -5f, 8f, 7f, 2f)
				.texOffs(80, 36).addBox(-3f, 3f, -6f, 6f, 5f, 1f)
				.texOffs(110, 36).addBox(-3f, 5f, -6.5f, 3f, 1f, 1f)
				.texOffs(94, 36).addBox(-2f, -1f, -2f, 4f, 1f, 4f), PartPose.offset(0f, 5f, 0f));
		// the big head, the nose, the moustache, the toothpick
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5f, -10f, -5f, 10f, 10f, 10f)
				.texOffs(60, 50).addBox(-1f, -6f, -7f, 2f, 3f, 2f)
				.texOffs(68, 50).addBox(-3f, -3f, -6f, 6f, 1f, 1f), PartPose.offset(0f, 4f, 0f));
		head.addOrReplaceChild("stuzzicadenti", CubeListBuilder.create().texOffs(82, 50).addBox(-0.5f, -0.5f, -2.5f, 1f, 1f, 3f),
				PartPose.offsetAndRotation(-2.5f, -2f, -5.5f, 0f, 0.3491f, 0f));
		// the giant crooked cap: crown, puff, visor, red band, golden pin
		head.addOrReplaceChild("coppola", CubeListBuilder.create()
				.texOffs(72, 0).addBox(-6f, -3f, -6f, 12f, 3f, 13f)
				.texOffs(54, 20).addBox(-5f, -4f, -5f, 10f, 1f, 11f)
				.texOffs(96, 20).addBox(-6f, -1f, -9f, 12f, 1f, 4f)
				.texOffs(0, 20).addBox(-6.5f, -1.6f, -6.5f, 13f, 1f, 14f)
				.texOffs(90, 50).addBox(-4f, -2f, -7f, 1f, 1f, 1f), PartPose.offsetAndRotation(0f, -9f, 0f, CAP_X, 0f, CAP_Z));
		root.addOrReplaceChild("left_arm", CubeListBuilder.create()
				.texOffs(32, 36).addBox(-1.5f, -0.5f, -2f, 3f, 9f, 4f)
				.texOffs(36, 50).addBox(-1.5f, 8.5f, -1.5f, 3f, 2f, 3f), PartPose.offset(6.5f, 5.5f, 0f));
		root.addOrReplaceChild("right_arm", CubeListBuilder.create()
				.texOffs(46, 36).addBox(-1.5f, -0.5f, -2f, 3f, 9f, 4f)
				.texOffs(48, 50).addBox(-1.5f, 8.5f, -1.5f, 3f, 2f, 3f), PartPose.offset(-6.5f, 5.5f, 0f));
		root.addOrReplaceChild("left_leg", CubeListBuilder.create()
				.texOffs(0, 36).addBox(-2f, 0f, -2f, 4f, 7f, 4f)
				.texOffs(0, 50).addBox(-2f, 7f, -3f, 4f, 2f, 5f), PartPose.offset(2.5f, 15f, 0f));
		root.addOrReplaceChild("right_leg", CubeListBuilder.create()
				.texOffs(16, 36).addBox(-2f, 0f, -2f, 4f, 7f, 4f)
				.texOffs(18, 50).addBox(-2f, 7f, -3f, 4f, 2f, 5f), PartPose.offset(-2.5f, 15f, 0f));
		return LayerDefinition.create(mesh, 128, 64);
	}

	@Override
	public void setupAnim(CapoRenderState state) {
		super.setupAnim(state);
		head.yRot = state.yRot * Mth.DEG_TO_RAD;
		head.xRot = state.xRot * Mth.DEG_TO_RAD;
		float walk = state.walkAnimationPos * 0.6662f;
		float speed = Math.min(1f, state.walkAnimationSpeed);
		// short legs and a waddle: the body rocks from side to side at each step, the arms held out round the belly
		rightLeg.xRot = Mth.cos(walk) * 1.1f * speed;
		leftLeg.xRot = Mth.cos(walk + Mth.PI) * 1.1f * speed;
		rightArm.xRot = Mth.cos(walk + Mth.PI) * 0.6f * speed;
		leftArm.xRot = Mth.cos(walk) * 0.6f * speed;
		float rock = Mth.sin(walk) * 0.09f * speed;
		body.zRot = rock;
		head.zRot = rock * 0.6f;
		rightArm.zRot = 0.12f + rock;
		leftArm.zRot = -0.12f + rock;
		// standing still he glances right and left, as if someone might be listening
		head.yRot += Mth.sin(state.ageInTicks * 0.045f) * 0.45f * (1f - speed);
		if (state.age >= 0) {
			float t = state.age / state.ticks;
			// the right hand up to the cap and down again
			float up = t < 0.25f ? t / 0.25f : t < 0.55f ? 1f : t < 0.75f ? 1f - (t - 0.55f) / 0.2f : 0f;
			rightArm.xRot = Mth.lerp(up, rightArm.xRot, -2.7f);
			rightArm.zRot = Mth.lerp(up, rightArm.zRot, -0.45f);
			// the cap straight while he holds it, then back to crooked
			float straight = t < 0.3f ? t / 0.3f : t < 0.6f ? 1f : Math.max(0f, 1f - (t - 0.6f) / 0.25f);
			cap.xRot = CAP_X * (1f - straight);
			cap.zRot = CAP_Z * (1f - straight);
			// and the chest puffed out, pleased with himself
			float chest = t > 0.75f ? Mth.sin((t - 0.75f) / 0.25f * Mth.PI) : 0f;
			body.xScale = 1f + 0.06f * chest;
			body.zScale = 1f + 0.14f * chest;
		}
	}
}
