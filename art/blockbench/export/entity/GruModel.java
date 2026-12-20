// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class GruModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "grumodel"), "main");
	private final ModelPart gru;
	private final ModelPart rotore;
	private final ModelPart carrello;
	private final ModelPart fune;
	private final ModelPart gancio;

	public GruModel(ModelPart root) {
		this.gru = root.getChild("gru");
		this.rotore = this.gru.getChild("rotore");
		this.carrello = this.rotore.getChild("carrello");
		this.fune = this.carrello.getChild("fune");
		this.gancio = this.carrello.getChild("gancio");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition gru = partdefinition.addOrReplaceChild("gru", CubeListBuilder.create().texOffs(0, 0).addBox(-20.0F, -12.0F, -20.0F, 40.0F, 12.0F, 40.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -64.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -116.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -168.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -220.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -272.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -324.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -376.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 52).addBox(-12.0F, -428.0F, -12.0F, 24.0F, 52.0F, 24.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition rotore = gru.addOrReplaceChild("rotore", CubeListBuilder.create().texOffs(0, 128).addBox(-14.0F, -6.0F, -14.0F, 28.0F, 6.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(96, 52).addBox(-14.0F, -28.0F, -24.0F, 28.0F, 22.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(160, 0).addBox(-32.0F, -20.0F, -34.0F, 18.0F, 22.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(0, 162).addBox(-8.0F, -26.0F, -144.0F, 16.0F, 20.0F, 120.0F, new CubeDeformation(0.0F))
		.texOffs(0, 162).addBox(-8.0F, -26.0F, -264.0F, 16.0F, 20.0F, 120.0F, new CubeDeformation(0.0F))
		.texOffs(0, 162).addBox(-8.0F, -26.0F, -384.0F, 16.0F, 20.0F, 120.0F, new CubeDeformation(0.0F))
		.texOffs(0, 162).addBox(-8.0F, -26.0F, -504.0F, 16.0F, 20.0F, 120.0F, new CubeDeformation(0.0F))
		.texOffs(112, 128).addBox(-9.0F, -27.0F, -508.0F, 18.0F, 22.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(272, 162).addBox(-10.0F, -20.0F, 24.0F, 20.0F, 14.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(272, 162).addBox(-10.0F, -20.0F, 104.0F, 20.0F, 14.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(156, 128).addBox(-14.0F, -6.0F, 152.0F, 28.0F, 24.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(156, 128).addBox(-14.0F, -6.0F, 159.0F, 28.0F, 24.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(156, 128).addBox(-14.0F, -6.0F, 166.0F, 28.0F, 24.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(156, 128).addBox(-14.0F, -6.0F, 173.0F, 28.0F, 24.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(224, 128).addBox(-10.0F, -30.0F, 120.0F, 20.0F, 10.0F, 24.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -428.0F, 0.0F));

		PartDefinition carrello = rotore.addOrReplaceChild("carrello", CubeListBuilder.create().texOffs(0, 302).addBox(-10.0F, 0.0F, -8.0F, 20.0F, 4.0F, 16.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -6.0F, -220.0F));

		PartDefinition fune = carrello.addOrReplaceChild("fune", CubeListBuilder.create().texOffs(72, 302).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 4.0F, 0.0F));

		PartDefinition gancio = carrello.addOrReplaceChild("gancio", CubeListBuilder.create().texOffs(80, 302).addBox(-5.0F, 0.0F, -4.0F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 322).addBox(-1.0F, 10.0F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 20.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 1024, 1024);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		gru.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}