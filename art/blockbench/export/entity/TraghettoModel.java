// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class TraghettoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "traghettomodel"), "main");
	private final ModelPart body;
	private final ModelPart hull;
	private final ModelPart right_prua_sotto_0;
	private final ModelPart left_prua_sotto_0;
	private final ModelPart right_prua_sotto_1;
	private final ModelPart left_prua_sotto_1;
	private final ModelPart right_prua_sotto_2;
	private final ModelPart left_prua_sotto_2;
	private final ModelPart right_prua_0;
	private final ModelPart left_prua_0;
	private final ModelPart right_prua_1;
	private final ModelPart left_prua_1;
	private final ModelPart right_prua_2;
	private final ModelPart left_prua_2;
	private final ModelPart rampa;
	private final ModelPart ponti;

	public TraghettoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.hull = this.body.getChild("hull");
		this.right_prua_sotto_0 = this.hull.getChild("right_prua_sotto_0");
		this.left_prua_sotto_0 = this.hull.getChild("left_prua_sotto_0");
		this.right_prua_sotto_1 = this.hull.getChild("right_prua_sotto_1");
		this.left_prua_sotto_1 = this.hull.getChild("left_prua_sotto_1");
		this.right_prua_sotto_2 = this.hull.getChild("right_prua_sotto_2");
		this.left_prua_sotto_2 = this.hull.getChild("left_prua_sotto_2");
		this.right_prua_0 = this.hull.getChild("right_prua_0");
		this.left_prua_0 = this.hull.getChild("left_prua_0");
		this.right_prua_1 = this.hull.getChild("right_prua_1");
		this.left_prua_1 = this.hull.getChild("left_prua_1");
		this.right_prua_2 = this.hull.getChild("right_prua_2");
		this.left_prua_2 = this.hull.getChild("left_prua_2");
		this.rampa = this.hull.getChild("rampa");
		this.ponti = this.body.getChild("ponti");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition hull = body.addOrReplaceChild("hull", CubeListBuilder.create().texOffs(0, 0).addBox(-32.0F, -26.0F, -104.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).mirror().addBox(31.0F, -26.0F, -104.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(190, 0).addBox(-32.0F, -26.0F, -10.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F))
		.texOffs(190, 0).mirror().addBox(31.0F, -26.0F, -10.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(380, 0).addBox(-32.0F, -26.0F, 84.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F))
		.texOffs(380, 0).mirror().addBox(31.0F, -26.0F, 84.0F, 1.0F, 44.0F, 94.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 252).addBox(-31.5F, -26.0F, -112.0F, 63.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(142, 252).addBox(-30.5F, -26.0F, -120.0F, 61.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(280, 252).addBox(-29.5F, -26.0F, -128.0F, 59.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(414, 252).addBox(-28.5F, -26.0F, -136.0F, 57.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(544, 252).addBox(-25.5F, -26.0F, -144.0F, 51.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(662, 252).addBox(-22.5F, -26.0F, -152.0F, 45.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(768, 252).addBox(-19.0F, -26.0F, -160.0F, 38.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(860, 252).addBox(-14.5F, -26.0F, -168.0F, 29.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(934, 252).addBox(-8.5F, -26.0F, -176.0F, 17.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(984, 252).addBox(-2.0F, -26.0F, -184.0F, 4.0F, 1.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(0, 261).addBox(-8.0F, -30.0F, -150.0F, 16.0F, 4.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, -104.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, -69.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, -34.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, 1.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, 36.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, 71.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, 106.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(0, 272).addBox(-31.0F, -26.0F, 141.0F, 62.0F, 1.0F, 35.0F, new CubeDeformation(0.0F))
		.texOffs(296, 138).addBox(-31.0F, -26.0F, 176.0F, 62.0F, 44.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition right_prua_sotto_0 = hull.addOrReplaceChild("right_prua_sotto_0", CubeListBuilder.create().texOffs(0, 138).addBox(0.0F, -24.0F, -31.0F, 2.0F, 24.0F, 31.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-30.0F, 18.0F, -104.0F, 0.0F, -0.1974F, 0.0F));

		PartDefinition left_prua_sotto_0 = hull.addOrReplaceChild("left_prua_sotto_0", CubeListBuilder.create().texOffs(0, 138).mirror().addBox(-2.0F, -24.0F, -31.0F, 2.0F, 24.0F, 31.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(30.0F, 18.0F, -104.0F, 0.0F, 0.1974F, 0.0F));

		PartDefinition right_prua_sotto_1 = hull.addOrReplaceChild("right_prua_sotto_1", CubeListBuilder.create().texOffs(66, 138).addBox(0.0F, -24.0F, -29.0F, 2.0F, 24.0F, 29.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-24.0F, 18.0F, -134.0F, 0.0F, -0.4002F, 0.0F));

		PartDefinition left_prua_sotto_1 = hull.addOrReplaceChild("left_prua_sotto_1", CubeListBuilder.create().texOffs(66, 138).mirror().addBox(-2.0F, -24.0F, -29.0F, 2.0F, 24.0F, 29.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(24.0F, 18.0F, -134.0F, 0.0F, 0.4002F, 0.0F));

		PartDefinition right_prua_sotto_2 = hull.addOrReplaceChild("right_prua_sotto_2", CubeListBuilder.create().texOffs(128, 138).addBox(0.0F, -24.0F, -21.0F, 2.0F, 24.0F, 21.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-13.0F, 18.0F, -160.0F, 0.0F, -0.6823F, 0.0F));

		PartDefinition left_prua_sotto_2 = hull.addOrReplaceChild("left_prua_sotto_2", CubeListBuilder.create().texOffs(128, 138).mirror().addBox(-2.0F, -24.0F, -21.0F, 2.0F, 24.0F, 21.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(13.0F, 18.0F, -160.0F, 0.0F, 0.6823F, 0.0F));

		PartDefinition right_prua_0 = hull.addOrReplaceChild("right_prua_0", CubeListBuilder.create().texOffs(0, 193).addBox(0.0F, -24.0F, -35.0F, 2.0F, 24.0F, 35.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-32.0F, -6.0F, -104.0F, 0.0F, -0.1171F, 0.0F));

		PartDefinition left_prua_0 = hull.addOrReplaceChild("left_prua_0", CubeListBuilder.create().texOffs(0, 193).mirror().addBox(-2.0F, -24.0F, -35.0F, 2.0F, 24.0F, 35.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(32.0F, -6.0F, -104.0F, 0.0F, 0.1171F, 0.0F));

		PartDefinition right_prua_1 = hull.addOrReplaceChild("right_prua_1", CubeListBuilder.create().texOffs(174, 138).addBox(0.0F, -24.0F, -31.0F, 2.0F, 24.0F, 31.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-28.0F, -6.0F, -138.0F, 0.0F, -0.4049F, 0.0F));

		PartDefinition left_prua_1 = hull.addOrReplaceChild("left_prua_1", CubeListBuilder.create().texOffs(174, 138).mirror().addBox(-2.0F, -24.0F, -31.0F, 2.0F, 24.0F, 31.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(28.0F, -6.0F, -138.0F, 0.0F, 0.4049F, 0.0F));

		PartDefinition right_prua_2 = hull.addOrReplaceChild("right_prua_2", CubeListBuilder.create().texOffs(240, 138).addBox(0.0F, -24.0F, -26.0F, 2.0F, 24.0F, 26.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-16.0F, -6.0F, -166.0F, 0.0F, -0.6747F, 0.0F));

		PartDefinition left_prua_2 = hull.addOrReplaceChild("left_prua_2", CubeListBuilder.create().texOffs(240, 138).mirror().addBox(-2.0F, -24.0F, -26.0F, 2.0F, 24.0F, 26.0F, new CubeDeformation(0.0F)).mirror(false), PartPose.offsetAndRotation(16.0F, -6.0F, -166.0F, 0.0F, 0.6747F, 0.0F));

		PartDefinition rampa = hull.addOrReplaceChild("rampa", CubeListBuilder.create().texOffs(194, 272).addBox(-21.0F, -26.0F, 0.0F, 42.0F, 26.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -2.0F, 178.0F, 0.2443F, 0.0F, 0.0F));

		PartDefinition ponti = body.addOrReplaceChild("ponti", CubeListBuilder.create().texOffs(570, 0).addBox(-29.0F, -22.0F, -96.0F, 1.0F, 22.0F, 92.0F, new CubeDeformation(0.0F))
		.texOffs(570, 0).mirror().addBox(28.0F, -22.0F, -96.0F, 1.0F, 22.0F, 92.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(756, 0).addBox(-29.0F, -22.0F, -4.0F, 1.0F, 22.0F, 92.0F, new CubeDeformation(0.0F))
		.texOffs(756, 0).mirror().addBox(28.0F, -22.0F, -4.0F, 1.0F, 22.0F, 92.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(424, 138).addBox(-30.0F, -11.0F, -96.0F, 60.0F, 1.0F, 46.0F, new CubeDeformation(0.0F))
		.texOffs(424, 138).addBox(-30.0F, -11.0F, -50.0F, 60.0F, 1.0F, 46.0F, new CubeDeformation(0.0F))
		.texOffs(424, 138).addBox(-30.0F, -11.0F, -4.0F, 60.0F, 1.0F, 46.0F, new CubeDeformation(0.0F))
		.texOffs(424, 138).addBox(-30.0F, -11.0F, 42.0F, 60.0F, 1.0F, 46.0F, new CubeDeformation(0.0F))
		.texOffs(46, 261).addBox(-28.0F, -10.0F, -97.0F, 56.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(160, 261).addBox(-28.0F, -10.0F, 88.0F, 56.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(636, 138).addBox(-30.0F, -22.0F, -90.0F, 60.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(636, 138).addBox(-30.0F, -22.0F, -48.0F, 60.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(636, 138).addBox(-30.0F, -22.0F, -6.0F, 60.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(636, 138).addBox(-30.0F, -22.0F, 36.0F, 60.0F, 1.0F, 42.0F, new CubeDeformation(0.0F))
		.texOffs(274, 261).addBox(-28.0F, -21.0F, -91.0F, 56.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(388, 261).addBox(-28.0F, -21.0F, 78.0F, 56.0F, 10.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(282, 272).addBox(-33.0F, -31.0F, -82.0F, 66.0F, 9.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(0, 308).addBox(33.0F, -28.0F, -78.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(6, 308).addBox(-34.0F, -28.0F, -78.0F, 1.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(450, 272).addBox(-2.0F, -53.0F, -72.0F, 4.0F, 22.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(12, 308).addBox(-8.0F, -46.0F, -71.0F, 16.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(48, 308).addBox(-1.0F, -55.0F, -71.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(840, 138).addBox(-23.0F, -42.0F, 34.0F, 10.0F, 20.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(466, 272).addBox(-35.0F, -17.0F, -6.0F, 8.0F, 5.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(840, 138).addBox(13.0F, -42.0F, 34.0F, 10.0F, 20.0F, 20.0F, new CubeDeformation(0.0F))
		.texOffs(466, 272).addBox(27.0F, -17.0F, -6.0F, 8.0F, 5.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(0, 312).addBox(-30.0F, -5.0F, 88.0F, 1.0F, 5.0F, 88.0F, new CubeDeformation(0.0F))
		.texOffs(0, 312).mirror().addBox(29.0F, -5.0F, 88.0F, 1.0F, 5.0F, 88.0F, new CubeDeformation(0.0F)).mirror(false)
		.texOffs(0, 405).addBox(-18.0F, -2.0F, 104.0F, 36.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 405).addBox(-18.0F, -2.0F, 120.0F, 36.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 405).addBox(-18.0F, -2.0F, 136.0F, 36.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 405).addBox(-18.0F, -2.0F, 152.0F, 36.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(1008, 252).addBox(26.0F, -7.0F, 97.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(1014, 252).addBox(-28.0F, -7.0F, 106.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(502, 261).addBox(26.0F, -7.0F, 115.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(508, 261).addBox(-28.0F, -7.0F, 124.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(514, 261).addBox(26.0F, -7.0F, 133.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(520, 261).addBox(-28.0F, -7.0F, 142.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(526, 261).addBox(26.0F, -7.0F, 151.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(532, 261).addBox(-28.0F, -7.0F, 160.5F, 2.0F, 7.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -26.0F, 0.0F));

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