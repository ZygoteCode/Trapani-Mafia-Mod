// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class MaterassinoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "materassinomodel"), "main");
	private final ModelPart body;

	public MaterassinoModel(ModelPart root) {
		this.body = root.getChild("body");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(4.5F, -1.5F, -14.0F, 3.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(62, 0).addBox(1.5F, -1.6F, -14.0F, 3.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-1.5F, -1.5F, -14.0F, 3.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(62, 0).addBox(-4.5F, -1.6F, -14.0F, 3.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-7.5F, -1.5F, -14.0F, 3.0F, 3.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 31).addBox(-7.5F, -3.5F, 14.0F, 15.0F, 4.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 40).addBox(-7.0F, -2.5F, 12.0F, 1.0F, 1.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 22.5F, 0.0F));

		return LayerDefinition.create(meshdefinition, 128, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}