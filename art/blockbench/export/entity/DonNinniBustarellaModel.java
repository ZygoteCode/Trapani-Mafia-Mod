// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class DonNinniBustarellaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "donninnibustarellamodel"), "main");
	private final ModelPart body;
	private final ModelPart sciarpa;
	private final ModelPart timbro;
	private final ModelPart head;
	private final ModelPart right_arm;
	private final ModelPart busta;
	private final ModelPart left_arm;
	private final ModelPart tasca_1;
	private final ModelPart tasca_2;
	private final ModelPart tasca_3;
	private final ModelPart tasca_4;
	private final ModelPart tasca_5;
	private final ModelPart tasca_6;
	private final ModelPart tasca_7;
	private final ModelPart tasca_8;
	private final ModelPart tasca_9;
	private final ModelPart tasca_10;
	private final ModelPart right_leg;
	private final ModelPart left_leg;

	public DonNinniBustarellaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.sciarpa = this.body.getChild("sciarpa");
		this.timbro = this.body.getChild("timbro");
		this.head = this.body.getChild("head");
		this.right_arm = this.body.getChild("right_arm");
		this.busta = this.right_arm.getChild("busta");
		this.left_arm = this.body.getChild("left_arm");
		this.tasca_1 = this.body.getChild("tasca_1");
		this.tasca_2 = this.body.getChild("tasca_2");
		this.tasca_3 = this.body.getChild("tasca_3");
		this.tasca_4 = this.body.getChild("tasca_4");
		this.tasca_5 = this.body.getChild("tasca_5");
		this.tasca_6 = this.body.getChild("tasca_6");
		this.tasca_7 = this.body.getChild("tasca_7");
		this.tasca_8 = this.body.getChild("tasca_8");
		this.tasca_9 = this.body.getChild("tasca_9");
		this.tasca_10 = this.body.getChild("tasca_10");
		this.right_leg = root.getChild("right_leg");
		this.left_leg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 9).addBox(-6.0F, -12.0F, -4.0F, 12.0F, 11.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(36, 0).addBox(-5.0F, -9.0F, -6.0F, 10.0F, 7.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(40, 9).addBox(-7.0F, -9.0F, -3.0F, 14.0F, 7.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 28).addBox(-6.0F, -1.6F, -4.0F, 12.0F, 4.0F, 8.0F, new CubeDeformation(0.55F))
		.texOffs(40, 28).addBox(-5.0F, -12.4F, -4.2F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.35F)), PartPose.offset(0.0F, 18.0F, 0.0F));

		PartDefinition sciarpa = body.addOrReplaceChild("sciarpa", CubeListBuilder.create().texOffs(76, 28).addBox(-3.5F, -2.4F, 0.2F, 7.0F, 2.0F, 8.0F, new CubeDeformation(0.45F))
		.texOffs(60, 0).addBox(-3.4F, -0.6F, -2.3F, 3.0F, 8.0F, 1.0F, new CubeDeformation(0.05F))
		.texOffs(68, 0).addBox(0.2F, -0.6F, -2.2F, 3.0F, 6.0F, 1.0F, new CubeDeformation(0.05F)), PartPose.offset(0.0F, -11.0F, -4.6F));

		PartDefinition timbro = body.addOrReplaceChild("timbro", CubeListBuilder.create().texOffs(48, 40).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F))
		.texOffs(32, 43).addBox(-0.5F, 1.4F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.15F))
		.texOffs(52, 40).addBox(-1.5F, 4.4F, -1.0F, 3.0F, 1.0F, 2.0F, new CubeDeformation(0.1F)), PartPose.offset(6.8F, -3.0F, -3.0F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(80, 9).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-4.5F, -4.0F, -4.4F, 9.0F, 4.0F, 8.0F, new CubeDeformation(0.05F))
		.texOffs(36, 43).addBox(-1.5F, -5.2F, -6.1F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F))
		.texOffs(46, 43).addBox(-4.9F, -6.0F, -0.9F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(46, 43).mirror().addBox(3.9F, -6.0F, -0.9F, 1.0F, 3.0F, 2.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(76, 0).addBox(-4.4F, -7.6F, 0.2F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.12F))
		.texOffs(76, 0).mirror().addBox(3.4F, -7.6F, 0.2F, 1.0F, 4.0F, 4.0F, new CubeDeformation(0.12F)).mirror(false)
		.texOffs(86, 0).addBox(-4.0F, -7.6F, 3.3F, 8.0F, 5.0F, 1.0F, new CubeDeformation(0.15F))
		.texOffs(0, 60).addBox(-4.0F, -8.6F, -3.0F, 8.0F, 1.0F, 6.0F, new CubeDeformation(0.12F)), PartPose.offset(0.0F, -12.0F, 0.0F));

		PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(112, 9).addBox(-2.6F, -0.8F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.1F))
		.texOffs(104, 0).addBox(-2.0F, 7.8F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offset(-6.4F, -10.4F, 0.0F));

		PartDefinition busta = right_arm.addOrReplaceChild("busta", CubeListBuilder.create().texOffs(52, 43).addBox(-2.5F, -0.4F, -4.6F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F)), PartPose.offset(-0.4F, 9.8F, -1.0F));

		PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(112, 9).mirror().addBox(-1.4F, -0.8F, -2.0F, 4.0F, 9.0F, 4.0F, new CubeDeformation(0.1F)).mirror(false)
		.texOffs(104, 0).mirror().addBox(-1.0F, 7.8F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F)).mirror(false), PartPose.offset(6.4F, -10.4F, 0.0F));

		PartDefinition tasca_1 = body.addOrReplaceChild("tasca_1", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-3.5F, -9.0F, -5.9F, 0.0F, 0.0F, 0.1396F));

		PartDefinition tasca_2 = body.addOrReplaceChild("tasca_2", CubeListBuilder.create().texOffs(8, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(3.5F, -9.0F, -5.9F, 0.0F, 0.0F, -0.1047F));

		PartDefinition tasca_3 = body.addOrReplaceChild("tasca_3", CubeListBuilder.create().texOffs(16, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-3.5F, -5.0F, -6.1F, 0.0F, 0.0F, -0.1571F));

		PartDefinition tasca_4 = body.addOrReplaceChild("tasca_4", CubeListBuilder.create().texOffs(24, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(3.5F, -5.0F, -6.1F, 0.0F, 0.0F, 0.1745F));

		PartDefinition tasca_5 = body.addOrReplaceChild("tasca_5", CubeListBuilder.create().texOffs(0, 43).addBox(-0.5F, -1.9F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-7.1F, -9.0F, -0.5F, -0.1396F, 0.0F, 0.0F));

		PartDefinition tasca_6 = body.addOrReplaceChild("tasca_6", CubeListBuilder.create().texOffs(8, 43).addBox(-0.5F, -1.9F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(7.1F, -9.0F, -0.5F, 0.1222F, 0.0F, 0.0F));

		PartDefinition tasca_7 = body.addOrReplaceChild("tasca_7", CubeListBuilder.create().texOffs(16, 43).addBox(-0.5F, -1.9F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-7.2F, -5.0F, 0.5F, 0.1571F, 0.0F, 0.0F));

		PartDefinition tasca_8 = body.addOrReplaceChild("tasca_8", CubeListBuilder.create().texOffs(24, 43).addBox(-0.5F, -1.9F, -1.5F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(7.2F, -5.0F, 0.5F, -0.1047F, 0.0F, 0.0F));

		PartDefinition tasca_9 = body.addOrReplaceChild("tasca_9", CubeListBuilder.create().texOffs(32, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(-2.5F, -8.0F, 4.1F, 0.0F, 0.0F, 0.1222F));

		PartDefinition tasca_10 = body.addOrReplaceChild("tasca_10", CubeListBuilder.create().texOffs(40, 40).addBox(-1.5F, -1.9F, -0.5F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F)), PartPose.offsetAndRotation(2.5F, -8.0F, 4.1F, 0.0F, 0.0F, -0.1571F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-2.3F, -0.5F, -1.6F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(16, 0).addBox(-2.3F, 4.0F, -3.8F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.6F, 18.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.7F, -0.5F, -1.6F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(16, 0).mirror().addBox(-1.7F, 4.0F, -3.8F, 4.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(2.6F, 18.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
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