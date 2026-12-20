// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CestelloModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cestellomodel"), "main");
	private final ModelPart body;
	private final ModelPart parabrezza;
	private final ModelPart lampeggiante;
	private final ModelPart wheel_l0;
	private final ModelPart wheel_r0;
	private final ModelPart wheel_l1;
	private final ModelPart wheel_r1;
	private final ModelPart braccio_1;
	private final ModelPart braccio_2;
	private final ModelPart cestello;
	private final ModelPart braccio_operaio;

	public CestelloModel(ModelPart root) {
		this.body = root.getChild("body");
		this.parabrezza = this.body.getChild("parabrezza");
		this.lampeggiante = this.body.getChild("lampeggiante");
		this.wheel_l0 = this.body.getChild("wheel_l0");
		this.wheel_r0 = this.body.getChild("wheel_r0");
		this.wheel_l1 = this.body.getChild("wheel_l1");
		this.wheel_r1 = this.body.getChild("wheel_r1");
		this.braccio_1 = this.body.getChild("braccio_1");
		this.braccio_2 = this.braccio_1.getChild("braccio_2");
		this.cestello = this.braccio_2.getChild("cestello");
		this.braccio_operaio = this.cestello.getChild("braccio_operaio");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -17.0F, -54.0F, 32.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-16.0F, -17.0F, -47.0F, 32.0F, 11.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(106, 18).addBox(-16.0F, -31.0F, -43.0F, 32.0F, 14.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-18.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 50).addBox(16.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-12.0F, -8.0F, -26.0F, 24.0F, 3.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(168, 55).addBox(-17.0F, -10.0F, -26.0F, 34.0F, 2.0F, 58.0F, new CubeDeformation(0.0F))
		.texOffs(0, 118).addBox(-17.0F, -25.0F, -26.0F, 1.0F, 15.0F, 58.0F, new CubeDeformation(0.0F))
		.texOffs(118, 118).addBox(16.0F, -25.0F, -26.0F, 1.0F, 15.0F, 58.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-16.0F, -18.0F, 31.0F, 32.0F, 8.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(66, 191).addBox(-17.0F, -7.0F, -55.0F, 34.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 200).addBox(-5.0F, -6.0F, -55.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(12, 50).addBox(-3.0F, -32.0F, -38.0F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(434, 0).addBox(-5.0F, -16.0F, 10.0F, 10.0F, 6.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition parabrezza = body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15.0F, -14.0F, -0.5F, 30.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-16.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(15.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -47.0F, -0.2793F, 0.0F, 0.0F));

		PartDefinition lampeggiante = body.addOrReplaceChild("lampeggiante", CubeListBuilder.create().texOffs(138, 191).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -33.0F, -36.0F));

		PartDefinition wheel_l0 = body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(0, 202).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(150, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(202, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, -40.0F));

		PartDefinition wheel_r0 = body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(28, 202).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(218, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(246, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(270, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, -40.0F));

		PartDefinition wheel_l1 = body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(56, 202).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(286, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(316, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(342, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, 16.0F));

		PartDefinition wheel_r1 = body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(86, 202).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(360, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(390, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, 16.0F));

		PartDefinition braccio_1 = body.addOrReplaceChild("braccio_1", CubeListBuilder.create().texOffs(0, 222).addBox(-2.0F, -2.0F, -35.0F, 4.0F, 3.0F, 36.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -15.0F, 15.0F));

		PartDefinition braccio_2 = braccio_1.addOrReplaceChild("braccio_2", CubeListBuilder.create().texOffs(80, 222).addBox(-1.5F, -4.5F, 0.0F, 3.0F, 3.0F, 32.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -0.5F, -34.0F));

		PartDefinition cestello = braccio_2.addOrReplaceChild("cestello", CubeListBuilder.create().texOffs(474, 0).addBox(-4.0F, -1.0F, -2.0F, 8.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(154, 191).addBox(-2.0F, -6.0F, 0.0F, 4.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(168, 191).addBox(-1.5F, -9.0F, 0.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -2.5F, 31.0F));

		PartDefinition braccio_operaio = cestello.addOrReplaceChild("braccio_operaio", CubeListBuilder.create().texOffs(180, 191).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-3.0F, -8.0F, 1.0F));

		return LayerDefinition.create(meshdefinition, 1024, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}