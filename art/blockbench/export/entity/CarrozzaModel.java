// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CarrozzaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "carrozzamodel"), "main");
	private final ModelPart body;
	private final ModelPart cassa;

	public CarrozzaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.cassa = this.body.getChild("cassa");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(96, 76).addBox(-9.0F, -5.0F, -86.0F, 18.0F, 4.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(96, 172).addBox(-9.0F, -7.0F, -84.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(96, 172).mirror().addBox(7.0F, -7.0F, -84.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(114, 172).addBox(-9.0F, -7.0F, -66.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(114, 172).mirror().addBox(7.0F, -7.0F, -66.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(96, 76).addBox(-9.0F, -5.0F, 58.0F, 18.0F, 4.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(132, 172).addBox(-9.0F, -7.0F, 59.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(132, 172).mirror().addBox(7.0F, -7.0F, 59.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(150, 172).addBox(-9.0F, -7.0F, 77.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(150, 172).mirror().addBox(7.0F, -7.0F, 77.5F, 2.0F, 7.0F, 7.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 199).addBox(-8.0F, -6.0F, -40.0F, 16.0F, 3.0F, 80.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition cassa = body.addOrReplaceChild("cassa", CubeListBuilder.create().texOffs(0, 0).addBox(-12.0F, -30.0F, -104.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).mirror().addBox(11.0F, -30.0F, -104.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(106, 0).addBox(-12.0F, -30.0F, -52.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(106, 0).mirror().addBox(11.0F, -30.0F, -52.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(212, 0).addBox(-12.0F, -30.0F, 0.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(212, 0).mirror().addBox(11.0F, -30.0F, 0.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(318, 0).addBox(-12.0F, -30.0F, 52.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(318, 0).mirror().addBox(11.0F, -30.0F, 52.0F, 1.0F, 24.0F, 52.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(424, 0).addBox(-11.0F, -9.0F, -104.0F, 22.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(572, 0).addBox(-12.0F, -31.0F, -104.0F, 24.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 76).addBox(-2.0F, -30.0F, -100.0F, 4.0F, 1.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(424, 0).addBox(-11.0F, -9.0F, -52.0F, 22.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(572, 0).addBox(-12.0F, -31.0F, -52.0F, 24.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 76).addBox(-2.0F, -30.0F, -48.0F, 4.0F, 1.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(424, 0).addBox(-11.0F, -9.0F, 0.0F, 22.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(572, 0).addBox(-12.0F, -31.0F, 0.0F, 24.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 76).addBox(-2.0F, -30.0F, 4.0F, 4.0F, 1.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(424, 0).addBox(-11.0F, -9.0F, 52.0F, 22.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(572, 0).addBox(-12.0F, -31.0F, 52.0F, 24.0F, 1.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 76).addBox(-2.0F, -30.0F, 56.0F, 4.0F, 1.0F, 44.0F, new CubeDeformation(0.0F))
		.texOffs(0, 121).addBox(-7.0F, -34.0F, -50.0F, 14.0F, 3.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(0, 121).addBox(-7.0F, -34.0F, 30.0F, 14.0F, 3.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(72, 121).addBox(-12.0F, -30.0F, 104.0F, 24.0F, 24.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 146).addBox(-12.0F, -30.0F, -106.0F, 24.0F, 24.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(122, 121).addBox(-12.0F, -28.0F, -108.0F, 24.0F, 22.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(174, 121).addBox(-12.0F, -25.0F, -110.0F, 24.0F, 19.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(226, 121).addBox(-12.0F, -22.0F, -112.0F, 24.0F, 16.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 172).addBox(-11.0F, -20.0F, -114.0F, 22.0F, 14.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(48, 172).addBox(-11.0F, -18.0F, -116.0F, 22.0F, 12.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 188).addBox(-6.0F, -25.0F, -107.0F, 12.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, -78.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, -74.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, -78.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, -74.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, -46.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, -42.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, -46.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, -42.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, -30.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, -26.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, -30.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, -26.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, -14.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, -10.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, -14.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, -10.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, 2.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, 6.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, 2.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, 6.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, 18.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, 22.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, 18.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, 22.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(-11.0F, -12.0F, 34.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(-11.0F, -17.0F, 38.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 191).addBox(2.0F, -12.0F, 34.0F, 9.0F, 3.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(28, 191).addBox(2.0F, -17.0F, 38.0F, 9.0F, 5.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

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