// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class TestataModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "testatamodel"), "main");
	private final ModelPart body;

	public TestataModel(ModelPart root) {
		this.body = root.getChild("body");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, 28.0F, -7.0F, 14.0F, 18.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 32).addBox(-49.4F, 24.0F, -5.0F, 99.0F, 6.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-49.4F, 31.0F, -12.0F, 99.0F, 1.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 73).addBox(-49.4F, 25.0F, -12.0F, 99.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(48.6F, 26.0F, -12.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(24.05F, 26.0F, -12.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-0.5F, 26.0F, -12.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-25.05F, 26.0F, -12.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-49.6F, 26.0F, -12.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 73).addBox(-49.4F, 25.0F, 11.0F, 99.0F, 1.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(48.6F, 26.0F, 11.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(24.05F, 26.0F, 11.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-0.5F, 26.0F, 11.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-25.05F, 26.0F, 11.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 75).addBox(-49.6F, 26.0F, 11.0F, 1.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 81).addBox(-43.6F, 10.0F, -2.0F, 4.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).addBox(-44.1F, 6.0F, -40.0F, 5.0F, 4.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, -38.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, -28.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, -18.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, -8.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, 2.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, 12.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, 22.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(-43.1F, 0.0F, 32.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 81).addBox(39.6F, 10.0F, -2.0F, 4.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).addBox(39.1F, 6.0F, -40.0F, 5.0F, 4.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, -38.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, -28.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, -18.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, -8.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, 2.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, 12.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, 22.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(218, 32).addBox(40.1F, 0.0F, 32.0F, 3.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}