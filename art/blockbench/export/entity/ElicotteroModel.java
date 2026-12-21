// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class ElicotteroModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "elicotteromodel"), "main");
	private final ModelPart body;
	private final ModelPart rotore;
	private final ModelPart rotore_coda;
	private final ModelPart cavo;

	public ElicotteroModel(ModelPart root) {
		this.body = root.getChild("body");
		this.rotore = this.body.getChild("rotore");
		this.rotore_coda = this.body.getChild("rotore_coda");
		this.cavo = this.body.getChild("cavo");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -7.0F, -20.0F, 14.0F, 17.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 45).addBox(-6.0F, -1.0F, -25.0F, 12.0F, 11.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 61).addBox(-5.0F, 10.0F, -18.0F, 10.0F, 2.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(72, 61).addBox(-5.0F, -13.0F, -8.0F, 10.0F, 6.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(0, 89).addBox(-2.0F, -12.0F, 12.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(132, 61).addBox(-4.0F, -6.0F, 8.0F, 8.0F, 11.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(84, 0).addBox(-2.0F, -5.0F, 20.0F, 4.0F, 5.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(172, 61).addBox(-0.5F, -16.0F, 50.0F, 1.0F, 16.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(34, 45).addBox(-0.5F, 0.0F, 50.0F, 1.0F, 6.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(16, 89).addBox(-9.0F, -3.0F, 42.0F, 18.0F, 1.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(62, 89).addBox(-1.0F, -18.0F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(160, 0).addBox(-9.5F, 17.0F, -20.0F, 1.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(70, 89).addBox(-9.5F, 11.0F, -10.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 96).addBox(-9.0F, 11.0F, -10.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(74, 89).addBox(-9.5F, 11.0F, 4.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 96).addBox(-9.0F, 11.0F, 4.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(230, 0).addBox(8.5F, 17.0F, -20.0F, 1.0F, 1.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(78, 89).addBox(8.5F, 11.0F, -10.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(24, 96).addBox(4.0F, 11.0F, -10.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(82, 89).addBox(8.5F, 11.0F, 4.0F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(36, 96).addBox(4.0F, 11.0F, 4.0F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 98).addBox(-1.0F, -14.0F, 6.0F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition rotore = body.addOrReplaceChild("rotore", CubeListBuilder.create().texOffs(0, 101).addBox(-44.0F, -1.0F, -1.5F, 88.0F, 1.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 105).addBox(-1.5F, -1.0F, -44.0F, 3.0F, 1.0F, 88.0F, new CubeDeformation(0.0F))
		.texOffs(86, 89).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -18.0F, 0.0F));

		PartDefinition rotore_coda = body.addOrReplaceChild("rotore_coda", CubeListBuilder.create().texOffs(46, 45).addBox(-1.0F, -7.0F, -1.0F, 1.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, -10.0F, 54.0F));

		PartDefinition cavo = body.addOrReplaceChild("cavo", CubeListBuilder.create().texOffs(182, 105).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 64.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(190, 61).addBox(-5.0F, 65.0F, -5.0F, 10.0F, 11.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(48, 96).addBox(-5.0F, 64.0F, -0.5F, 10.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));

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