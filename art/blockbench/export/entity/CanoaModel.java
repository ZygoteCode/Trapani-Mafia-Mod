// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CanoaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "canoamodel"), "main");
	private final ModelPart body;

	public CanoaModel(ModelPart root) {
		this.body = root.getChild("body");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -4.0F, -10.0F, 10.0F, 6.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(0, 26).addBox(-4.0F, -3.6F, -17.0F, 8.0F, 5.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(30, 26).addBox(-3.0F, -3.2F, -23.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(54, 26).addBox(-1.5F, -3.0F, -28.0F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(70, 26).addBox(-4.0F, -3.6F, 10.0F, 8.0F, 5.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(100, 26).addBox(-3.0F, -3.2F, 17.0F, 6.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 38).addBox(-1.5F, -3.0F, 23.0F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 46).addBox(-3.0F, -4.7F, -5.0F, 6.0F, 1.0F, 11.0F, new CubeDeformation(0.0F))
		.texOffs(0, 58).addBox(-2.5F, -8.0F, 4.0F, 5.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 63).addBox(-1.0F, -4.2F, -25.0F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 22.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}