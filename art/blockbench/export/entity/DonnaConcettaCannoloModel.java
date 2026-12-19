// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class DonnaConcettaCannoloModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "donnaconcettacannolomodel"), "main");
	private final ModelPart body;
	private final ModelPart head;
	private final ModelPart cotonatura;
	private final ModelPart occhiali;
	private final ModelPart right_orecchino;
	private final ModelPart left_orecchino;
	private final ModelPart right_arm;
	private final ModelPart cannolo;
	private final ModelPart left_arm;
	private final ModelPart guantiera;
	private final ModelPart borsetta;
	private final ModelPart gonna;
	private final ModelPart right_leg;
	private final ModelPart left_leg;

	public DonnaConcettaCannoloModel(ModelPart root) {
		this.body = root.getChild("body");
		this.head = this.body.getChild("head");
		this.cotonatura = this.head.getChild("cotonatura");
		this.occhiali = this.head.getChild("occhiali");
		this.right_orecchino = this.head.getChild("right_orecchino");
		this.left_orecchino = this.head.getChild("left_orecchino");
		this.right_arm = this.body.getChild("right_arm");
		this.cannolo = this.right_arm.getChild("cannolo");
		this.left_arm = this.body.getChild("left_arm");
		this.guantiera = this.left_arm.getChild("guantiera");
		this.borsetta = this.left_arm.getChild("borsetta");
		this.gonna = root.getChild("gonna");
		this.right_leg = root.getChild("right_leg");
		this.left_leg = root.getChild("left_leg");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 19).addBox(-4.0F, -11.0F, -2.5F, 8.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 35).addBox(-4.0F, -8.4F, -3.7F, 8.0F, 5.0F, 2.0F, new CubeDeformation(-0.05F))
		.texOffs(38, 0).addBox(-4.5F, -1.0F, -3.0F, 9.0F, 3.0F, 6.0F, new CubeDeformation(0.25F))
		.texOffs(18, 13).addBox(-4.0F, -1.4F, -2.5F, 8.0F, 1.0F, 5.0F, new CubeDeformation(0.2F))
		.texOffs(44, 13).addBox(-1.5F, -12.0F, -1.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(56, 13).addBox(-2.5F, -10.7F, -2.6F, 5.0F, 1.0F, 5.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(26, 19).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 42).addBox(-0.5F, -4.8F, -5.0F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.1F))
		.texOffs(68, 0).addBox(-4.5F, -8.6F, -3.4F, 9.0F, 4.0F, 8.0F, new CubeDeformation(0.05F))
		.texOffs(76, 13).addBox(-4.5F, -8.4F, -4.6F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.05F))
		.texOffs(102, 0).addBox(-4.5F, -5.6F, 0.6F, 9.0F, 5.0F, 4.0F, new CubeDeformation(0.1F)), PartPose.offset(0.0F, -11.0F, 0.0F));

		PartDefinition cotonatura = head.addOrReplaceChild("cotonatura", CubeListBuilder.create().texOffs(58, 19).addBox(-5.0F, -5.0F, -3.0F, 10.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(90, 19).addBox(-5.0F, -4.0F, -4.0F, 10.0F, 3.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 45).addBox(-5.6F, -4.7F, -2.4F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 45).mirror().addBox(4.6F, -4.7F, -2.4F, 1.0F, 4.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(12, 45).addBox(-5.7F, -3.5F, -3.4F, 1.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F))
		.texOffs(12, 45).mirror().addBox(4.7F, -3.5F, -3.4F, 1.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F)).mirror(false)
		.texOffs(98, 13).addBox(-6.2F, -3.2F, -1.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.05F))
		.texOffs(98, 13).mirror().addBox(5.2F, -3.2F, -1.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.05F)).mirror(false)
		.texOffs(106, 13).addBox(-1.0F, -6.4F, -2.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F)), PartPose.offset(0.0F, -8.0F, 0.0F));

		PartDefinition occhiali = head.addOrReplaceChild("occhiali", CubeListBuilder.create().texOffs(20, 35).addBox(-5.0F, -1.7F, -0.8F, 10.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F))
		.texOffs(4, 42).addBox(-5.0F, -1.7F, -0.95F, 10.0F, 1.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(114, 13).addBox(-5.0F, -0.6F, -0.1F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F))
		.texOffs(114, 13).mirror().addBox(4.0F, -0.6F, -0.1F, 1.0F, 1.0F, 5.0F, new CubeDeformation(-0.3F)).mirror(false)
		.texOffs(0, 54).addBox(-4.75F, -0.2F, 0.8F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 54).mirror().addBox(4.75F, -0.2F, 0.8F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offset(0.0F, -4.4F, -4.4F));

		PartDefinition right_orecchino = head.addOrReplaceChild("right_orecchino", CubeListBuilder.create().texOffs(24, 42).addBox(-0.5F, -0.2F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F))
		.texOffs(0, 64).addBox(-1.1F, 0.8F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F)), PartPose.offset(-4.5F, -2.0F, 0.0F));

		PartDefinition left_orecchino = head.addOrReplaceChild("left_orecchino", CubeListBuilder.create().texOffs(24, 42).mirror().addBox(-0.5F, -0.2F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F)).mirror(false)
		.texOffs(0, 64).mirror().addBox(-0.9F, 0.8F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F)).mirror(false), PartPose.offset(4.5F, -2.0F, 0.0F));

		PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(42, 35).addBox(-2.5F, -0.6F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.1F))
		.texOffs(28, 45).addBox(-1.8F, 1.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.12F))
		.texOffs(8, 64).addBox(-1.8F, 7.2F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.22F))
		.texOffs(58, 35).addBox(-1.8F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F))
		.texOffs(20, 64).addBox(-1.8F, 8.8F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F))
		.texOffs(70, 35).addBox(-1.8F, 10.1F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F)), PartPose.offset(-5.2F, -9.4F, 0.0F));

		PartDefinition cannolo = right_arm.addOrReplaceChild("cannolo", CubeListBuilder.create().texOffs(40, 45).addBox(-1.0F, -0.2F, -4.6F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.offset(-0.3F, 12.0F, 0.0F));

		PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(42, 35).mirror().addBox(-1.5F, -0.6F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.1F)).mirror(false)
		.texOffs(28, 45).mirror().addBox(-1.2F, 1.4F, -1.5F, 3.0F, 6.0F, 3.0F, new CubeDeformation(0.12F)).mirror(false)
		.texOffs(8, 64).mirror().addBox(-1.2F, 7.2F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(0.22F)).mirror(false)
		.texOffs(58, 35).mirror().addBox(-1.2F, 8.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F)).mirror(false)
		.texOffs(20, 64).mirror().addBox(-1.2F, 8.8F, -1.5F, 3.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F)).mirror(false)
		.texOffs(70, 35).mirror().addBox(-1.2F, 10.1F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F)).mirror(false), PartPose.offset(5.2F, -9.4F, 0.0F));

		PartDefinition guantiera = left_arm.addOrReplaceChild("guantiera", CubeListBuilder.create().texOffs(56, 45).addBox(-5.5F, 0.4F, -7.2F, 11.0F, 1.0F, 8.0F, new CubeDeformation(-0.15F))
		.texOffs(94, 45).addBox(2.9F, -1.4F, -6.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(94, 45).addBox(0.3F, -1.4F, -6.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(94, 45).addBox(-2.25F, -1.4F, -6.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(94, 45).addBox(-4.8F, -1.4F, -6.4F, 2.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(94, 45).addBox(0.5F, -3.3F, -5.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F))
		.texOffs(94, 45).addBox(-2.3F, -3.3F, -5.8F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.05F)), PartPose.offset(0.3F, 12.0F, 0.0F));

		PartDefinition borsetta = left_arm.addOrReplaceChild("borsetta", CubeListBuilder.create().texOffs(10, 54).addBox(0.0F, -0.4F, -2.5F, 0.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 68).addBox(-1.5F, 3.8F, -3.5F, 3.0F, 4.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(28, 42).addBox(0.8F, 4.6F, -0.5F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)), PartPose.offset(0.3F, 7.4F, 0.0F));

		PartDefinition gonna = partdefinition.addOrReplaceChild("gonna", CubeListBuilder.create().texOffs(12, 0).addBox(-4.0F, 0.0F, -2.5F, 8.0F, 8.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 11.0F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(0, 0).addBox(-1.5F, 0.0F, -1.4F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.2F))
		.texOffs(0, 13).addBox(-1.5F, 10.0F, -3.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F))
		.texOffs(14, 13).addBox(-0.5F, 9.0F, 0.7F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)), PartPose.offset(-1.9F, 12.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 0).mirror().addBox(-1.5F, 0.0F, -1.4F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.2F)).mirror(false)
		.texOffs(0, 13).mirror().addBox(-1.5F, 10.0F, -3.6F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.05F)).mirror(false)
		.texOffs(14, 13).mirror().addBox(-0.5F, 9.0F, 0.7F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.1F)).mirror(false), PartPose.offset(1.9F, 12.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		gonna.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}