// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class FurgoneCorriereModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "furgonecorrieremodel"), "main");
	private final ModelPart body;
	private final ModelPart parabrezza;
	private final ModelPart wheel_fl;
	private final ModelPart wheel_fr;
	private final ModelPart wheel_rl;
	private final ModelPart wheel_rr;
	private final ModelPart porta_lato;

	public FurgoneCorriereModel(ModelPart root) {
		this.body = root.getChild("body");
		this.parabrezza = this.body.getChild("parabrezza");
		this.wheel_fl = this.body.getChild("wheel_fl");
		this.wheel_fr = this.body.getChild("wheel_fr");
		this.wheel_rl = this.body.getChild("wheel_rl");
		this.wheel_rr = this.body.getChild("wheel_rr");
		this.porta_lato = this.body.getChild("porta_lato");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -17.0F, -54.0F, 32.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-16.0F, -17.0F, -47.0F, 32.0F, 11.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(106, 18).addBox(-16.0F, -31.0F, -43.0F, 32.0F, 14.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-18.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 50).addBox(16.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-17.0F, -38.0F, -26.0F, 34.0F, 32.0F, 62.0F, new CubeDeformation(0.0F))
		.texOffs(0, 149).addBox(-16.2F, -36.0F, -25.0F, 0.0F, 29.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 190).addBox(-17.0F, -7.0F, -55.0F, 34.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(72, 190).addBox(-16.0F, -6.0F, 36.0F, 32.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 196).addBox(-5.0F, -6.0F, -55.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(20, 196).addBox(-5.0F, -5.6F, 39.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(0, 198).addBox(-17.0F, -16.0F, 36.0F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 198).addBox(15.0F, -16.0F, 36.0F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition parabrezza = body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15.0F, -14.0F, -0.5F, 30.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-16.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(15.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -47.0F, -0.2793F, 0.0F, 0.0F));

		PartDefinition wheel_fl = body.addOrReplaceChild("wheel_fl", CubeListBuilder.create().texOffs(0, 206).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(150, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(202, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, -40.0F));

		PartDefinition wheel_fr = body.addOrReplaceChild("wheel_fr", CubeListBuilder.create().texOffs(28, 206).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(218, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(246, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(270, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, -40.0F));

		PartDefinition wheel_rl = body.addOrReplaceChild("wheel_rl", CubeListBuilder.create().texOffs(56, 206).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(286, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(316, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(342, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.0F, -5.0F, 24.0F));

		PartDefinition wheel_rr = body.addOrReplaceChild("wheel_rr", CubeListBuilder.create().texOffs(86, 206).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(360, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(390, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.0F, -5.0F, 24.0F));

		PartDefinition porta_lato = body.addOrReplaceChild("porta_lato", CubeListBuilder.create().texOffs(0, 226).addBox(-1.0F, -28.0F, 0.0F, 1.0F, 28.0F, 14.0F, new CubeDeformation(0.0F)), PartPose.offset(-17.0F, -8.0F, -26.0F));

		return LayerDefinition.create(meshdefinition, 512, 512);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}