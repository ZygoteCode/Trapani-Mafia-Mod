// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CabinaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cabinamodel"), "main");
	private final ModelPart body;
	private final ModelPart cassa;
	private final ModelPart porta_destra_a;
	private final ModelPart porta_destra_b;
	private final ModelPart porta_sinistra_a;
	private final ModelPart porta_sinistra_b;
	private final ModelPart braccio;
	private final ModelPart p0;
	private final ModelPart p1;
	private final ModelPart p2;
	private final ModelPart p3;
	private final ModelPart p4;
	private final ModelPart p5;

	public CabinaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.cassa = this.body.getChild("cassa");
		this.porta_destra_a = this.body.getChild("porta_destra_a");
		this.porta_destra_b = this.body.getChild("porta_destra_b");
		this.porta_sinistra_a = this.body.getChild("porta_sinistra_a");
		this.porta_sinistra_b = this.body.getChild("porta_sinistra_b");
		this.braccio = this.body.getChild("braccio");
		this.p0 = this.body.getChild("p0");
		this.p1 = this.body.getChild("p1");
		this.p2 = this.body.getChild("p2");
		this.p3 = this.body.getChild("p3");
		this.p4 = this.body.getChild("p4");
		this.p5 = this.body.getChild("p5");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition cassa = body.addOrReplaceChild("cassa", CubeListBuilder.create().texOffs(0, 0).addBox(-15.0F, -36.0F, -14.0F, 30.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-15.0F, -36.0F, 13.0F, 30.0F, 36.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(-15.0F, -36.0F, -13.0F, 1.0F, 36.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(-15.0F, -36.0F, 8.0F, 1.0F, 36.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(14.0F, -36.0F, -13.0F, 1.0F, 36.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 37).addBox(14.0F, -36.0F, 8.0F, 1.0F, 36.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(62, 0).addBox(-15.0F, 0.0F, -14.0F, 30.0F, 1.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(12, 37).addBox(-15.0F, -38.0F, -14.0F, 30.0F, 2.0F, 28.0F, new CubeDeformation(0.0F))
		.texOffs(0, 78).addBox(-11.0F, -40.0F, -10.0F, 22.0F, 2.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(0, 100).addBox(-13.0F, 1.0F, -12.0F, 26.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-14.0F, -8.0F, -13.0F, 28.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 177).addBox(-14.0F, -17.0F, -13.0F, 28.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 169).addBox(-13.0F, -6.0F, -11.0F, 26.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 169).addBox(-14.0F, -8.0F, 7.0F, 28.0F, 2.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 177).addBox(-14.0F, -17.0F, 12.0F, 28.0F, 9.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(68, 169).addBox(-13.0F, -6.0F, 9.0F, 26.0F, 6.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 187).addBox(-6.0F, -36.0F, -2.0F, 12.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition porta_destra_a = body.addOrReplaceChild("porta_destra_a", CubeListBuilder.create().texOffs(0, 127).addBox(-1.0F, -34.0F, 0.0F, 1.0F, 34.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-14.0F, 0.0F, -8.0F));

		PartDefinition porta_destra_b = body.addOrReplaceChild("porta_destra_b", CubeListBuilder.create().texOffs(0, 127).addBox(-1.0F, -34.0F, 0.0F, 1.0F, 34.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(-14.0F, 0.0F, 0.0F));

		PartDefinition porta_sinistra_a = body.addOrReplaceChild("porta_sinistra_a", CubeListBuilder.create().texOffs(0, 127).addBox(-1.0F, -34.0F, 0.0F, 1.0F, 34.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(15.0F, 0.0F, -8.0F));

		PartDefinition porta_sinistra_b = body.addOrReplaceChild("porta_sinistra_b", CubeListBuilder.create().texOffs(0, 127).addBox(-1.0F, -34.0F, 0.0F, 1.0F, 34.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(15.0F, 0.0F, 0.0F));

		PartDefinition braccio = body.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(58, 177).addBox(-3.0F, -3.0F, -3.0F, 6.0F, 3.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(178, 0).addBox(-1.5F, -28.0F, -1.5F, 3.0F, 25.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(84, 78).addBox(-3.5F, -33.0F, -7.0F, 7.0F, 5.0F, 14.0F, new CubeDeformation(0.0F))
		.texOffs(0, 192).addBox(-2.0F, -37.0F, -4.0F, 4.0F, 4.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(32, 187).addBox(-4.5F, -38.0F, -7.0F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(32, 187).addBox(-4.5F, -38.0F, 3.0F, 9.0F, 2.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -40.0F, 0.0F));

		PartDefinition p0 = body.addOrReplaceChild("p0", CubeListBuilder.create().texOffs(24, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(122, 169).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(138, 169).addBox(-2.5F, 0.0F, 1.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(10.0F, -8.0F, -8.5F));

		PartDefinition p1 = body.addOrReplaceChild("p1", CubeListBuilder.create().texOffs(40, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(156, 169).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(172, 169).addBox(-2.5F, 0.0F, -5.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(10.0F, -8.0F, 8.5F));

		PartDefinition p2 = body.addOrReplaceChild("p2", CubeListBuilder.create().texOffs(56, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(190, 169).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(206, 169).addBox(-2.5F, 0.0F, 1.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.0F, -8.5F));

		PartDefinition p3 = body.addOrReplaceChild("p3", CubeListBuilder.create().texOffs(72, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(224, 169).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 204).addBox(-2.5F, 0.0F, -5.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -8.0F, 8.5F));

		PartDefinition p4 = body.addOrReplaceChild("p4", CubeListBuilder.create().texOffs(88, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(240, 169).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(18, 204).addBox(-2.5F, 0.0F, 1.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-10.0F, -8.0F, -8.5F));

		PartDefinition p5 = body.addOrReplaceChild("p5", CubeListBuilder.create().texOffs(104, 192).addBox(-2.5F, -8.0F, -1.5F, 5.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(82, 177).addBox(-2.0F, -12.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(36, 204).addBox(-2.5F, 0.0F, -5.5F, 5.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-10.0F, -8.0F, 8.5F));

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