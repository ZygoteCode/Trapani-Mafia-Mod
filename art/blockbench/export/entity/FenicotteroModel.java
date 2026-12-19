// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class FenicotteroModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "fenicotteromodel"), "main");
	private final ModelPart body;
	private final ModelPart tail;
	private final ModelPart neck_1;
	private final ModelPart neck_2;
	private final ModelPart neck_3;
	private final ModelPart neck_4;
	private final ModelPart head;
	private final ModelPart folded;
	private final ModelPart right_wing;
	private final ModelPart right_tip;
	private final ModelPart left_wing;
	private final ModelPart left_tip;
	private final ModelPart right_leg;
	private final ModelPart right_shin;
	private final ModelPart right_foot;
	private final ModelPart left_leg;
	private final ModelPart left_shin;
	private final ModelPart left_foot;

	public FenicotteroModel(ModelPart root) {
		this.body = root.getChild("body");
		this.tail = this.body.getChild("tail");
		this.neck_1 = this.body.getChild("neck_1");
		this.neck_2 = this.neck_1.getChild("neck_2");
		this.neck_3 = this.neck_2.getChild("neck_3");
		this.neck_4 = this.neck_3.getChild("neck_4");
		this.head = this.neck_4.getChild("head");
		this.folded = this.body.getChild("folded");
		this.right_wing = this.body.getChild("right_wing");
		this.right_tip = this.right_wing.getChild("right_tip");
		this.left_wing = this.body.getChild("left_wing");
		this.left_tip = this.left_wing.getChild("left_tip");
		this.right_leg = root.getChild("right_leg");
		this.right_shin = this.right_leg.getChild("right_shin");
		this.right_foot = this.right_shin.getChild("right_foot");
		this.left_leg = root.getChild("left_leg");
		this.left_shin = this.left_leg.getChild("left_shin");
		this.left_foot = this.left_shin.getChild("left_foot");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -6.0F, 8.0F, 8.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(40, 0).addBox(-3.0F, -2.0F, -8.0F, 6.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(56, 0).addBox(-3.0F, -2.0F, 6.0F, 6.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(76, 0).addBox(-3.0F, -4.0F, -5.0F, 6.0F, 1.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(76, 10).addBox(-3.0F, 5.0F, -4.0F, 6.0F, 1.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -3.0F, 0.0F));

		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(40, 9).addBox(-2.5F, -1.0F, -0.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 9.0F, -0.2443F, 0.0F, 0.0F));

		PartDefinition neck_1 = body.addOrReplaceChild("neck_1", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, -7.5F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, -6.5F));

		PartDefinition neck_2 = neck_1.addOrReplaceChild("neck_2", CubeListBuilder.create().texOffs(12, 40).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, 0.0F));

		PartDefinition neck_3 = neck_2.addOrReplaceChild("neck_3", CubeListBuilder.create().texOffs(12, 40).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, 0.0F));

		PartDefinition neck_4 = neck_3.addOrReplaceChild("neck_4", CubeListBuilder.create().texOffs(12, 40).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, 0.0F));

		PartDefinition head = neck_4.addOrReplaceChild("head", CubeListBuilder.create().texOffs(20, 40).addBox(-1.5F, -2.0F, -2.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(34, 40).addBox(-1.0F, -1.2F, -5.2F, 2.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(44, 40).addBox(-1.0F, -0.4F, -6.4F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -7.0F, 0.0F));

		PartDefinition folded = body.addOrReplaceChild("folded", CubeListBuilder.create().texOffs(0, 20).addBox(-4.6F, -3.0F, -5.0F, 1.0F, 7.0F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(28, 20).addBox(-3.6F, 1.0F, 7.5F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 20).mirror().addBox(3.6F, -3.0F, -5.0F, 1.0F, 7.0F, 13.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(28, 20).mirror().addBox(2.6F, 1.0F, 7.5F, 1.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_wing = body.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(40, 20).addBox(-10.0F, -0.5F, -1.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, -2.5F, -5.0F));

		PartDefinition right_tip = right_wing.addOrReplaceChild("right_tip", CubeListBuilder.create().texOffs(80, 20).addBox(-12.0F, -0.5F, -1.0F, 12.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)), PartPose.offset(-10.0F, 0.0F, 0.0F));

		PartDefinition left_wing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(40, 20).mirror().addBox(0.0F, -0.5F, -1.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(4.0F, -2.5F, -5.0F));

		PartDefinition left_tip = left_wing.addOrReplaceChild("left_tip", CubeListBuilder.create().texOffs(80, 20).mirror().addBox(0.0F, -0.5F, -1.0F, 12.0F, 1.0F, 9.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(10.0F, 0.0F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(52, 40).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(60, 40).addBox(-0.5F, 2.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 2.0F, 1.0F));

		PartDefinition right_shin = right_leg.addOrReplaceChild("right_shin", CubeListBuilder.create().texOffs(68, 40).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F))
		.texOffs(64, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition right_foot = right_shin.addOrReplaceChild("right_foot", CubeListBuilder.create().texOffs(76, 40).addBox(-1.5F, -0.5F, -3.5F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 10.5F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(52, 40).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(60, 40).mirror().addBox(-0.5F, 2.0F, -0.5F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(2.0F, 2.0F, 1.0F));

		PartDefinition left_shin = left_leg.addOrReplaceChild("left_shin", CubeListBuilder.create().texOffs(68, 40).mirror().addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F)).mirror(false)
		.texOffs(64, 40).mirror().addBox(-0.5F, 0.0F, -0.5F, 1.0F, 11.0F, 1.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition left_foot = left_shin.addOrReplaceChild("left_foot", CubeListBuilder.create().texOffs(76, 40).mirror().addBox(-1.5F, -0.5F, -3.5F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, 10.5F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}