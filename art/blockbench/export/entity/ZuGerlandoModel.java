// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class ZuGerlandoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "zugerlandomodel"), "main");
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart coppola;
	private final ModelPart right_arm;
	private final ModelPart left_arm;
	private final ModelPart right_leg;
	private final ModelPart left_leg;

	public ZuGerlandoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.head = root.getChild("head");
		this.coppola = this.head.getChild("coppola");
		this.right_arm = root.getChild("right_arm");
		this.left_arm = root.getChild("left_arm");
		this.right_leg = root.getChild("right_leg");
		this.left_leg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(40, 0).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 10.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(60, 36).addBox(-4.0F, 2.0F, -5.0F, 8.0F, 7.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(80, 36).addBox(-3.0F, 3.0F, -6.0F, 6.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(110, 36).addBox(-3.0F, 5.0F, -6.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(94, 36).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 5.0F, 0.0F));

		PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(60, 50).addBox(-1.0F, -6.0F, -7.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(68, 50).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

		PartDefinition stuzzicadenti_r1 = head.addOrReplaceChild("stuzzicadenti_r1", CubeListBuilder.create().texOffs(82, 50).addBox(-0.5F, -0.5F, -2.5F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.5F, -2.0F, -5.5F, 0.0F, 0.3491F, 0.0F));

		PartDefinition coppola = head.addOrReplaceChild("coppola", CubeListBuilder.create().texOffs(72, 0).addBox(-6.0F, -3.0F, -6.0F, 12.0F, 3.0F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(54, 20).addBox(-5.0F, -4.0F, -5.0F, 10.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(96, 20).addBox(-6.0F, -1.0F, -9.0F, 12.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 20).addBox(-6.5F, -1.6F, -6.5F, 13.0F, 1.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(90, 50).addBox(-4.0F, -2.0F, -7.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.1396F, 0.0F, -0.4363F));

		PartDefinition right_arm = partdefinition.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 36).addBox(-1.5F, -0.5F, -2.0F, 3.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(36, 50).addBox(-1.5F, 8.5F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(6.5F, 5.5F, 0.0F));

		PartDefinition left_arm = partdefinition.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(46, 36).addBox(-1.5F, -0.5F, -2.0F, 3.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(48, 50).addBox(-1.5F, 8.5F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.5F, 5.5F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-2.0F, 7.0F, -3.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(2.5F, 15.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(16, 36).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 7.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(18, 50).addBox(-2.0F, 7.0F, -3.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.5F, 15.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}