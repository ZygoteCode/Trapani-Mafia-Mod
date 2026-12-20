// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CarroAttrezziModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "carroattrezzimodel"), "main");
	private final ModelPart body;
	private final ModelPart parabrezza;
	private final ModelPart luce_dx;
	private final ModelPart luce_sx;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart pianale;

	public CarroAttrezziModel(ModelPart root) {
		this.body = root.getChild("body");
		this.parabrezza = this.body.getChild("parabrezza");
		this.luce_dx = this.body.getChild("luce_dx");
		this.luce_sx = this.body.getChild("luce_sx");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.pianale = this.body.getChild("pianale");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -17.0F, -54.0F, 32.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-16.0F, -17.0F, -47.0F, 32.0F, 11.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(106, 18).addBox(-16.0F, -31.0F, -43.0F, 32.0F, 14.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-18.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 50).addBox(16.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 50).addBox(-10.0F, -32.0F, -38.0F, 20.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 61).addBox(-12.0F, -10.0F, -26.0F, 24.0F, 4.0F, 74.0F, new CubeDeformation(0.0F))
		.texOffs(196, 61).addBox(-17.0F, -11.0F, -22.0F, 1.0F, 7.0F, 66.0F, new CubeDeformation(0.0F))
		.texOffs(330, 61).addBox(16.0F, -11.0F, -22.0F, 1.0F, 7.0F, 66.0F, new CubeDeformation(0.0F))
		.texOffs(40, 55).addBox(-17.0F, -7.0F, -55.0F, 34.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 139).addBox(-5.0F, -6.0F, -55.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition parabrezza = body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15.0F, -14.0F, -0.5F, 30.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-16.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(15.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -47.0F, -0.2793F, 0.0F, 0.0F));

		PartDefinition luce_dx = body.addOrReplaceChild("luce_dx", CubeListBuilder.create().texOffs(0, 55).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.0F, -32.0F, -36.0F));

		PartDefinition luce_sx = body.addOrReplaceChild("luce_sx", CubeListBuilder.create().texOffs(20, 55).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(6.0F, -32.0F, -36.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 141).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(150, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(202, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, -40.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 141).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(218, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(246, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(270, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, -40.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(56, 141).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(286, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(316, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(342, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -5.0F, 30.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(86, 141).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(360, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(390, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -5.0F, 30.0F));

		PartDefinition pianale = body.addOrReplaceChild("pianale", CubeListBuilder.create().texOffs(0, 161).addBox(-17.0F, -2.0F, 0.0F, 34.0F, 2.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(212, 161).addBox(-17.0F, -3.0F, 0.0F, 2.0F, 1.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(212, 161).addBox(15.0F, -3.0F, 0.0F, 2.0F, 1.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(0, 235).addBox(-17.0F, -8.0F, 0.0F, 34.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(72, 235).addBox(-5.0F, -6.0F, 2.0F, 10.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(60, 50).addBox(-17.0F, 0.0F, 71.0F, 3.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 50).addBox(14.0F, 0.0F, 71.0F, 3.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(20, 139).addBox(-5.0F, 1.5F, 72.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -11.0F, -24.0F));

		return LayerDefinition.create(meshdefinition, 512, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}