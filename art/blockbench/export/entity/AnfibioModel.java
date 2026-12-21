// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class AnfibioModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "anfibiomodel"), "main");
	private final ModelPart body;
	private final ModelPart elica_destro;
	private final ModelPart elica_sinistro;

	public AnfibioModel(ModelPart root) {
		this.body = root.getChild("body");
		this.elica_destro = this.body.getChild("elica_destro");
		this.elica_sinistro = this.body.getChild("elica_sinistro");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-10.0F, -14.0F, -48.0F, 20.0F, 26.0F, 84.0F, new CubeDeformation(0.0F))
		.texOffs(0, 110).addBox(-8.0F, -10.0F, -62.0F, 16.0F, 20.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 144).addBox(-5.0F, -6.0F, -70.0F, 10.0F, 13.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 165).addBox(-8.0F, -20.0F, -46.0F, 16.0F, 6.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(0, 187).addBox(-5.0F, 12.0F, -44.0F, 10.0F, 4.0F, 60.0F, new CubeDeformation(0.0F))
		.texOffs(0, 251).addBox(-7.0F, -14.0F, 36.0F, 14.0F, 18.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(72, 251).addBox(-4.0F, -14.0F, 58.0F, 8.0F, 12.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(140, 187).addBox(-1.5F, -44.0F, 60.0F, 3.0F, 30.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(36, 144).addBox(-38.0F, -34.0F, 62.0F, 76.0F, 2.0F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(60, 110).addBox(-112.0F, -23.0F, -20.0F, 224.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 291).addBox(-39.0F, -26.0F, -38.0F, 10.0F, 10.0F, 32.0F, new CubeDeformation(0.0F))
		.texOffs(556, 110).addBox(-95.0F, -12.0F, -20.0F, 6.0F, 6.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(214, 144).addBox(-93.0F, -20.0F, -14.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(54, 333).addBox(-113.0F, -22.0F, -16.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(84, 291).addBox(29.0F, -26.0F, -38.0F, 10.0F, 10.0F, 32.0F, new CubeDeformation(0.0F))
		.texOffs(618, 110).addBox(89.0F, -12.0F, -20.0F, 6.0F, 6.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(234, 144).addBox(91.0F, -20.0F, -14.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(114, 333).addBox(112.0F, -22.0F, -16.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition elica_destro = body.addOrReplaceChild("elica_destro", CubeListBuilder.create().texOffs(612, 110).addBox(-1.0F, -13.0F, -0.5F, 2.0F, 26.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 333).addBox(-13.0F, -1.0F, -0.5F, 26.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 336).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-34.0F, -21.0F, -39.0F));

		PartDefinition elica_sinistro = body.addOrReplaceChild("elica_sinistro", CubeListBuilder.create().texOffs(674, 110).addBox(-1.0F, -13.0F, -0.5F, 2.0F, 26.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(60, 333).addBox(-13.0F, -1.0F, -0.5F, 26.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(14, 336).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(34.0F, -21.0F, -39.0F));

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