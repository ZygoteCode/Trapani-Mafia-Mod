// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CompattatoreModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "compattatoremodel"), "main");
	private final ModelPart body;
	private final ModelPart parabrezza;
	private final ModelPart luce_dx;
	private final ModelPart luce_sx;
	private final ModelPart operatore_dx;
	private final ModelPart operatore_sx;
	private final ModelPart wheel_l0;
	private final ModelPart wheel_r0;
	private final ModelPart wheel_l1;
	private final ModelPart wheel_r1;
	private final ModelPart wheel_l2;
	private final ModelPart wheel_r2;
	private final ModelPart sollevatore;

	public CompattatoreModel(ModelPart root) {
		this.body = root.getChild("body");
		this.parabrezza = this.body.getChild("parabrezza");
		this.luce_dx = this.body.getChild("luce_dx");
		this.luce_sx = this.body.getChild("luce_sx");
		this.operatore_dx = this.body.getChild("operatore_dx");
		this.operatore_sx = this.body.getChild("operatore_sx");
		this.wheel_l0 = this.body.getChild("wheel_l0");
		this.wheel_r0 = this.body.getChild("wheel_r0");
		this.wheel_l1 = this.body.getChild("wheel_l1");
		this.wheel_r1 = this.body.getChild("wheel_r1");
		this.wheel_l2 = this.body.getChild("wheel_l2");
		this.wheel_r2 = this.body.getChild("wheel_r2");
		this.sollevatore = this.body.getChild("sollevatore");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-16.0F, -17.0F, -54.0F, 32.0F, 11.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(0, 18).addBox(-16.0F, -17.0F, -47.0F, 32.0F, 11.0F, 21.0F, new CubeDeformation(0.0F))
		.texOffs(106, 18).addBox(-16.0F, -31.0F, -43.0F, 32.0F, 14.0F, 17.0F, new CubeDeformation(0.0F))
		.texOffs(0, 50).addBox(-18.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(6, 50).addBox(16.5F, -23.0F, -45.0F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(12, 50).addBox(-10.0F, -32.0F, -38.0F, 20.0F, 1.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(0, 61).addBox(-17.0F, -44.0F, -26.0F, 34.0F, 36.0F, 66.0F, new CubeDeformation(0.0F))
		.texOffs(200, 61).addBox(-12.0F, -8.0F, -26.0F, 24.0F, 3.0F, 80.0F, new CubeDeformation(0.0F))
		.texOffs(0, 163).addBox(-16.0F, -32.0F, 40.0F, 32.0F, 26.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(40, 55).addBox(-17.0F, -7.0F, -55.0F, 34.0F, 4.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 201).addBox(-5.0F, -6.0F, -55.1F, 10.0F, 2.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(112, 55).addBox(-16.0F, -31.0F, 52.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(112, 55).addBox(13.0F, -31.0F, 52.0F, 3.0F, 5.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(120, 55).addBox(-17.0F, -6.0F, 52.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(120, 55).addBox(9.0F, -6.0F, 52.0F, 8.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition parabrezza = body.addOrReplaceChild("parabrezza", CubeListBuilder.create().texOffs(78, 0).addBox(-15.0F, -14.0F, -0.5F, 30.0F, 14.0F, 1.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(-16.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(140, 0).addBox(15.0F, -14.0F, -0.5F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -17.0F, -47.0F, -0.2793F, 0.0F, 0.0F));

		PartDefinition luce_dx = body.addOrReplaceChild("luce_dx", CubeListBuilder.create().texOffs(0, 55).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(-6.0F, -32.0F, -36.0F));

		PartDefinition luce_sx = body.addOrReplaceChild("luce_sx", CubeListBuilder.create().texOffs(20, 55).addBox(-3.0F, -2.0F, -2.0F, 6.0F, 2.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(6.0F, -32.0F, -36.0F));

		PartDefinition operatore_dx = body.addOrReplaceChild("operatore_dx", CubeListBuilder.create().texOffs(0, 203).addBox(-2.0F, -8.0F, -1.0F, 4.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(12, 203).addBox(-2.5F, -14.0F, -1.5F, 5.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(28, 203).addBox(-2.0F, -18.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(44, 203).addBox(-4.5F, -18.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-13.0F, -6.0F, 54.0F));

		PartDefinition operatore_sx = body.addOrReplaceChild("operatore_sx", CubeListBuilder.create().texOffs(52, 203).addBox(-2.0F, -8.0F, -1.0F, 4.0F, 8.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(64, 203).addBox(-2.5F, -14.0F, -1.5F, 5.0F, 6.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(80, 203).addBox(-2.0F, -18.0F, -2.0F, 4.0F, 4.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(96, 203).addBox(2.5F, -18.0F, -1.0F, 2.0F, 8.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(13.0F, -6.0F, 54.0F));

		PartDefinition wheel_l0 = body.addOrReplaceChild("wheel_l0", CubeListBuilder.create().texOffs(0, 213).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(150, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(178, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(202, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, -40.0F));

		PartDefinition wheel_r0 = body.addOrReplaceChild("wheel_r0", CubeListBuilder.create().texOffs(28, 213).addBox(-2.0F, -5.0F, -5.0F, 4.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(218, 0).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(246, 0).addBox(-2.0F, -4.0F, -4.0F, 4.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(270, 0).addBox(-2.0F, -5.0F, -2.0F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, -40.0F));

		PartDefinition wheel_l1 = body.addOrReplaceChild("wheel_l1", CubeListBuilder.create().texOffs(56, 213).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(286, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(316, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(342, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, 16.0F));

		PartDefinition wheel_r1 = body.addOrReplaceChild("wheel_r1", CubeListBuilder.create().texOffs(86, 213).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(360, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(390, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(416, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, 16.0F));

		PartDefinition wheel_l2 = body.addOrReplaceChild("wheel_l2", CubeListBuilder.create().texOffs(116, 213).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(434, 0).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(464, 0).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(490, 0).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(13.5F, -5.0F, 30.0F));

		PartDefinition wheel_r2 = body.addOrReplaceChild("wheel_r2", CubeListBuilder.create().texOffs(146, 213).addBox(-2.5F, -5.0F, -5.0F, 5.0F, 10.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(176, 213).addBox(-2.5F, -2.0F, -5.0F, 5.0F, 4.0F, 10.0F, new CubeDeformation(-0.03F))
		.texOffs(206, 213).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 8.0F, 8.0F, new CubeDeformation(-0.03F))
		.texOffs(232, 213).addBox(-2.5F, -5.0F, -2.0F, 5.0F, 10.0F, 4.0F, new CubeDeformation(-0.03F)), PartPose.offset(-13.5F, -5.0F, 30.0F));

		PartDefinition sollevatore = body.addOrReplaceChild("sollevatore", CubeListBuilder.create().texOffs(250, 213).addBox(-7.0F, -10.0F, 0.0F, 2.0F, 14.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(250, 213).addBox(5.0F, -10.0F, 0.0F, 2.0F, 14.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(104, 203).addBox(-7.0F, 2.0F, 2.0F, 14.0F, 2.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -10.0F, 52.0F));

		return LayerDefinition.create(meshdefinition, 512, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}