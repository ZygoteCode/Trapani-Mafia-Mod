// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CamionModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "camionmodel"), "main");
	private final ModelPart body;
	private final ModelPart wheel_l_anteriore;
	private final ModelPart wheel_r_anteriore;
	private final ModelPart wheel_l_motrice;
	private final ModelPart wheel_r_motrice;
	private final ModelPart wheel_l_rimorchio_0;
	private final ModelPart wheel_r_rimorchio_0;
	private final ModelPart wheel_l_rimorchio_1;
	private final ModelPart wheel_r_rimorchio_1;
	private final ModelPart wheel_l_rimorchio_2;
	private final ModelPart wheel_r_rimorchio_2;

	public CamionModel(ModelPart root) {
		this.body = root.getChild("body");
		this.wheel_l_anteriore = this.body.getChild("wheel_l_anteriore");
		this.wheel_r_anteriore = this.body.getChild("wheel_r_anteriore");
		this.wheel_l_motrice = this.body.getChild("wheel_l_motrice");
		this.wheel_r_motrice = this.body.getChild("wheel_r_motrice");
		this.wheel_l_rimorchio_0 = this.body.getChild("wheel_l_rimorchio_0");
		this.wheel_r_rimorchio_0 = this.body.getChild("wheel_r_rimorchio_0");
		this.wheel_l_rimorchio_1 = this.body.getChild("wheel_l_rimorchio_1");
		this.wheel_r_rimorchio_1 = this.body.getChild("wheel_r_rimorchio_1");
		this.wheel_l_rimorchio_2 = this.body.getChild("wheel_l_rimorchio_2");
		this.wheel_r_rimorchio_2 = this.body.getChild("wheel_r_rimorchio_2");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-18.0F, -58.0F, -112.0F, 36.0F, 42.0F, 30.0F, new CubeDeformation(0.0F))
		.texOffs(0, 72).addBox(-17.0F, -68.0F, -106.0F, 34.0F, 10.0F, 22.0F, new CubeDeformation(0.0F))
		.texOffs(0, 104).addBox(-18.0F, -16.0F, -114.0F, 36.0F, 7.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 114).addBox(-19.0F, -9.0F, -108.0F, 38.0F, 3.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 127).addBox(-11.0F, -14.0F, -112.0F, 22.0F, 6.0F, 70.0F, new CubeDeformation(0.0F))
		.texOffs(112, 72).addBox(-18.0F, -16.0F, -80.0F, 7.0F, 8.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(96, 114).addBox(-22.0F, -48.0F, -110.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(106, 114).addBox(19.0F, -48.0F, -110.0F, 3.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 203).addBox(-8.0F, -18.0F, -66.0F, 16.0F, 3.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(0, 222).addBox(-20.0F, -80.0F, -80.0F, 40.0F, 60.0F, 194.0F, new CubeDeformation(0.0F))
		.texOffs(468, 222).addBox(-18.0F, -20.0F, -80.0F, 36.0F, 4.0F, 194.0F, new CubeDeformation(0.0F))
		.texOffs(0, 476).addBox(-20.0F, -16.0F, -20.0F, 1.0F, 8.0F, 70.0F, new CubeDeformation(0.0F))
		.texOffs(142, 476).addBox(19.0F, -16.0F, -20.0F, 1.0F, 8.0F, 70.0F, new CubeDeformation(0.0F))
		.texOffs(116, 114).addBox(-14.0F, -16.0F, -40.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(124, 114).addBox(12.0F, -16.0F, -40.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(78, 104).addBox(-19.0F, -12.0F, 113.0F, 38.0F, 4.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(0, 554).addBox(-18.0F, -15.0F, 115.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(0, 554).addBox(14.0F, -15.0F, 115.5F, 4.0F, 3.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(10, 554).addBox(-5.0F, -10.4F, 116.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition wheel_l_anteriore = body.addOrReplaceChild("wheel_l_anteriore", CubeListBuilder.create().texOffs(158, 72).addBox(-2.0F, -8.0F, -8.0F, 4.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(198, 72).addBox(-2.0F, -3.0F, -8.0F, 4.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(238, 72).addBox(-2.0F, -5.0F, -7.0F, 4.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(274, 72).addBox(-2.0F, -6.0F, -6.0F, 4.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(306, 72).addBox(-2.0F, -7.0F, -5.0F, 4.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(334, 72).addBox(-2.0F, -8.0F, -3.0F, 4.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, -102.0F));

		PartDefinition wheel_r_anteriore = body.addOrReplaceChild("wheel_r_anteriore", CubeListBuilder.create().texOffs(354, 72).addBox(-2.0F, -8.0F, -8.0F, 4.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(394, 72).addBox(-2.0F, -3.0F, -8.0F, 4.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(434, 72).addBox(-2.0F, -5.0F, -7.0F, 4.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(470, 72).addBox(-2.0F, -6.0F, -6.0F, 4.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(502, 72).addBox(-2.0F, -7.0F, -5.0F, 4.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(530, 72).addBox(-2.0F, -8.0F, -3.0F, 4.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, -102.0F));

		PartDefinition wheel_l_motrice = body.addOrReplaceChild("wheel_l_motrice", CubeListBuilder.create().texOffs(550, 72).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(592, 72).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(634, 72).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(672, 72).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(706, 72).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(736, 72).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, -62.0F));

		PartDefinition wheel_r_motrice = body.addOrReplaceChild("wheel_r_motrice", CubeListBuilder.create().texOffs(758, 72).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(800, 72).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(842, 72).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(880, 72).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(914, 72).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(944, 72).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, -62.0F));

		PartDefinition wheel_l_rimorchio_0 = body.addOrReplaceChild("wheel_l_rimorchio_0", CubeListBuilder.create().texOffs(966, 72).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(0, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(0, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(38, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(72, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(42, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 70.0F));

		PartDefinition wheel_r_rimorchio_0 = body.addOrReplaceChild("wheel_r_rimorchio_0", CubeListBuilder.create().texOffs(0, 604).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(64, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(102, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(140, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(174, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(106, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 70.0F));

		PartDefinition wheel_l_rimorchio_1 = body.addOrReplaceChild("wheel_l_rimorchio_1", CubeListBuilder.create().texOffs(42, 604).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(128, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(204, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(242, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(276, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(170, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 87.0F));

		PartDefinition wheel_r_rimorchio_1 = body.addOrReplaceChild("wheel_r_rimorchio_1", CubeListBuilder.create().texOffs(84, 604).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(192, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(306, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(344, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(378, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(234, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 87.0F));

		PartDefinition wheel_l_rimorchio_2 = body.addOrReplaceChild("wheel_l_rimorchio_2", CubeListBuilder.create().texOffs(126, 604).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(256, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(408, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(446, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(480, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(298, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(16.0F, -8.0F, 104.0F));

		PartDefinition wheel_r_rimorchio_2 = body.addOrReplaceChild("wheel_r_rimorchio_2", CubeListBuilder.create().texOffs(168, 604).addBox(-2.5F, -8.0F, -8.0F, 5.0F, 16.0F, 16.0F, new CubeDeformation(0.0F))
		.texOffs(320, 558).addBox(-2.5F, -3.0F, -8.0F, 5.0F, 6.0F, 16.0F, new CubeDeformation(-0.03F))
		.texOffs(510, 580).addBox(-2.5F, -5.0F, -7.0F, 5.0F, 10.0F, 14.0F, new CubeDeformation(-0.03F))
		.texOffs(548, 580).addBox(-2.5F, -6.0F, -6.0F, 5.0F, 12.0F, 12.0F, new CubeDeformation(-0.03F))
		.texOffs(582, 580).addBox(-2.5F, -7.0F, -5.0F, 5.0F, 14.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(362, 558).addBox(-2.5F, -8.0F, -3.0F, 5.0F, 16.0F, 6.0F, new CubeDeformation(-0.03F)), PartPose.offset(-16.0F, -8.0F, 104.0F));

		return LayerDefinition.create(meshdefinition, 1024, 1024);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}