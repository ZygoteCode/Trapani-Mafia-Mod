// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class ChiattaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "chiattamodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart braccio;

	public ChiattaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.braccio = this.hull.getChild("braccio");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-28.0F, -6.0F, -72.0F, 56.0F, 14.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(256, 0).addBox(-28.0F, -6.0F, 0.0F, 56.0F, 14.0F, 72.0F, new CubeDeformation(0.0F))
		.texOffs(0, 86).addBox(-24.0F, -5.0F, -76.0F, 48.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).addBox(-30.0F, -6.0F, -60.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).mirror().addBox(28.0F, -6.0F, -60.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 99).addBox(-30.0F, -6.0F, -34.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).mirror().addBox(28.0F, -6.0F, -34.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 99).addBox(-30.0F, -6.0F, -8.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).mirror().addBox(28.0F, -6.0F, -8.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 99).addBox(-30.0F, -6.0F, 18.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).mirror().addBox(28.0F, -6.0F, 18.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 99).addBox(-30.0F, -6.0F, 44.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 99).mirror().addBox(28.0F, -6.0F, 44.0F, 2.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 115).addBox(-11.0F, -28.0F, 44.0F, 22.0F, 22.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(0, 157).addBox(-13.0F, -30.0F, 41.0F, 26.0F, 2.0F, 25.0F, new CubeDeformation(0.0F))
		.texOffs(102, 157).addBox(-1.0F, -46.0F, 52.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 184).addBox(-1.5F, -49.0F, 51.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(20, 99).addBox(-12.0F, -19.0F, 50.0F, 1.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(110, 157).addBox(-8.0F, -10.0F, -58.0F, 16.0F, 4.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(84, 115).addBox(-7.0F, -24.0F, -57.0F, 14.0F, 14.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(140, 115).addBox(-0.5F, -58.0F, -93.5F, 1.0F, 34.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(104, 86).addBox(-2.0F, -24.0F, -95.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(174, 157).addBox(4.0F, -8.0F, -34.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(144, 115).addBox(5.0F, -20.0F, -33.0F, 16.0F, 12.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(174, 157).addBox(-20.0F, -8.0F, -36.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(246, 157).addBox(-19.0F, -17.0F, -35.0F, 16.0F, 9.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(174, 157).addBox(2.0F, -8.0F, -10.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(310, 157).addBox(3.0F, -17.0F, -9.0F, 16.0F, 9.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(174, 157).addBox(-22.0F, -8.0F, -12.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(208, 115).addBox(-21.0F, -20.0F, -11.0F, 16.0F, 12.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(174, 157).addBox(4.0F, -8.0F, 14.0F, 18.0F, 2.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(374, 157).addBox(5.0F, -14.0F, 15.0F, 16.0F, 6.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(120, 86).addBox(-18.0F, -9.0F, 12.0F, 14.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(120, 86).addBox(-19.5F, -12.0F, 12.0F, 14.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(120, 86).addBox(-18.0F, -15.0F, 12.0F, 14.0F, 3.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(438, 157).addBox(-16.0F, -19.0F, 25.0F, 10.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(166, 86).addBox(-14.0F, -9.0F, 27.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 250).addBox(5.0F, -13.0F, 19.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 250).addBox(13.0F, -13.0F, 33.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 250).addBox(-21.0F, -13.0F, -48.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(190, 86).addBox(12.0F, -42.0F, 64.0F, 1.0F, 12.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 258).addBox(13.0F, -42.0F, 65.0F, 0.0F, 7.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition braccio = hull.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(0, 190).addBox(-2.0F, -2.0F, -56.0F, 4.0F, 4.0F, 56.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -22.0F, -50.0F, -0.6981F, 0.0F, 0.0F));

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