// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class RuotaModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "ruotamodel"), "main");
	private final ModelPart body;
	private final ModelPart ruota;
	private final ModelPart cerchio_0;
	private final ModelPart cerchio_1;
	private final ModelPart cerchio_2;
	private final ModelPart cerchio_3;
	private final ModelPart cerchio_4;
	private final ModelPart cerchio_5;
	private final ModelPart cerchio_6;
	private final ModelPart cerchio_7;
	private final ModelPart cerchio_8;
	private final ModelPart cerchio_9;
	private final ModelPart cerchio_10;
	private final ModelPart cerchio_11;
	private final ModelPart cerchio_12;
	private final ModelPart cerchio_13;
	private final ModelPart cerchio_14;
	private final ModelPart cerchio_15;
	private final ModelPart cerchio_16;
	private final ModelPart cerchio_17;
	private final ModelPart cerchio_18;
	private final ModelPart cerchio_19;
	private final ModelPart cerchio_20;
	private final ModelPart cerchio_21;
	private final ModelPart cerchio_22;
	private final ModelPart cerchio_23;
	private final ModelPart raggio_0;
	private final ModelPart raggio_1;
	private final ModelPart raggio_2;
	private final ModelPart raggio_3;
	private final ModelPart raggio_4;
	private final ModelPart raggio_5;
	private final ModelPart raggio_6;
	private final ModelPart raggio_7;

	public RuotaModel(ModelPart root) {
		this.body = root.getChild("body");
		this.ruota = this.body.getChild("ruota");
		this.cerchio_0 = this.ruota.getChild("cerchio_0");
		this.cerchio_1 = this.ruota.getChild("cerchio_1");
		this.cerchio_2 = this.ruota.getChild("cerchio_2");
		this.cerchio_3 = this.ruota.getChild("cerchio_3");
		this.cerchio_4 = this.ruota.getChild("cerchio_4");
		this.cerchio_5 = this.ruota.getChild("cerchio_5");
		this.cerchio_6 = this.ruota.getChild("cerchio_6");
		this.cerchio_7 = this.ruota.getChild("cerchio_7");
		this.cerchio_8 = this.ruota.getChild("cerchio_8");
		this.cerchio_9 = this.ruota.getChild("cerchio_9");
		this.cerchio_10 = this.ruota.getChild("cerchio_10");
		this.cerchio_11 = this.ruota.getChild("cerchio_11");
		this.cerchio_12 = this.ruota.getChild("cerchio_12");
		this.cerchio_13 = this.ruota.getChild("cerchio_13");
		this.cerchio_14 = this.ruota.getChild("cerchio_14");
		this.cerchio_15 = this.ruota.getChild("cerchio_15");
		this.cerchio_16 = this.ruota.getChild("cerchio_16");
		this.cerchio_17 = this.ruota.getChild("cerchio_17");
		this.cerchio_18 = this.ruota.getChild("cerchio_18");
		this.cerchio_19 = this.ruota.getChild("cerchio_19");
		this.cerchio_20 = this.ruota.getChild("cerchio_20");
		this.cerchio_21 = this.ruota.getChild("cerchio_21");
		this.cerchio_22 = this.ruota.getChild("cerchio_22");
		this.cerchio_23 = this.ruota.getChild("cerchio_23");
		this.raggio_0 = this.ruota.getChild("raggio_0");
		this.raggio_1 = this.ruota.getChild("raggio_1");
		this.raggio_2 = this.ruota.getChild("raggio_2");
		this.raggio_3 = this.ruota.getChild("raggio_3");
		this.raggio_4 = this.ruota.getChild("raggio_4");
		this.raggio_5 = this.ruota.getChild("raggio_5");
		this.raggio_6 = this.ruota.getChild("raggio_6");
		this.raggio_7 = this.ruota.getChild("raggio_7");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(72, 27).addBox(-3.0F, -36.0F, -3.0F, 6.0F, 30.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition ruota = body.addOrReplaceChild("ruota", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 8.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cerchio_0 = ruota.addOrReplaceChild("cerchio_0", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cerchio_1 = ruota.addOrReplaceChild("cerchio_1", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.2618F, 0.0F));

		PartDefinition cerchio_2 = ruota.addOrReplaceChild("cerchio_2", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.5236F, 0.0F));

		PartDefinition cerchio_3 = ruota.addOrReplaceChild("cerchio_3", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.7854F, 0.0F));

		PartDefinition cerchio_4 = ruota.addOrReplaceChild("cerchio_4", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.0472F, 0.0F));

		PartDefinition cerchio_5 = ruota.addOrReplaceChild("cerchio_5", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.309F, 0.0F));

		PartDefinition cerchio_6 = ruota.addOrReplaceChild("cerchio_6", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.5708F, 0.0F));

		PartDefinition cerchio_7 = ruota.addOrReplaceChild("cerchio_7", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.8326F, 0.0F));

		PartDefinition cerchio_8 = ruota.addOrReplaceChild("cerchio_8", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.0944F, 0.0F));

		PartDefinition cerchio_9 = ruota.addOrReplaceChild("cerchio_9", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.3562F, 0.0F));

		PartDefinition cerchio_10 = ruota.addOrReplaceChild("cerchio_10", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.618F, 0.0F));

		PartDefinition cerchio_11 = ruota.addOrReplaceChild("cerchio_11", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.8798F, 0.0F));

		PartDefinition cerchio_12 = ruota.addOrReplaceChild("cerchio_12", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.1416F, 0.0F));

		PartDefinition cerchio_13 = ruota.addOrReplaceChild("cerchio_13", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.4034F, 0.0F));

		PartDefinition cerchio_14 = ruota.addOrReplaceChild("cerchio_14", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.6652F, 0.0F));

		PartDefinition cerchio_15 = ruota.addOrReplaceChild("cerchio_15", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.927F, 0.0F));

		PartDefinition cerchio_16 = ruota.addOrReplaceChild("cerchio_16", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.1888F, 0.0F));

		PartDefinition cerchio_17 = ruota.addOrReplaceChild("cerchio_17", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.4506F, 0.0F));

		PartDefinition cerchio_18 = ruota.addOrReplaceChild("cerchio_18", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.7124F, 0.0F));

		PartDefinition cerchio_19 = ruota.addOrReplaceChild("cerchio_19", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.9742F, 0.0F));

		PartDefinition cerchio_20 = ruota.addOrReplaceChild("cerchio_20", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.236F, 0.0F));

		PartDefinition cerchio_21 = ruota.addOrReplaceChild("cerchio_21", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.4978F, 0.0F));

		PartDefinition cerchio_22 = ruota.addOrReplaceChild("cerchio_22", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.7596F, 0.0F));

		PartDefinition cerchio_23 = ruota.addOrReplaceChild("cerchio_23", CubeListBuilder.create().texOffs(0, 20).addBox(-6.0F, -2.0F, 39.6F, 12.0F, 4.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -6.0214F, 0.0F));

		PartDefinition raggio_0 = ruota.addOrReplaceChild("raggio_0", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1309F, 0.0F));

		PartDefinition raggio_1 = ruota.addOrReplaceChild("raggio_1", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.9163F, 0.0F));

		PartDefinition raggio_2 = ruota.addOrReplaceChild("raggio_2", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.7017F, 0.0F));

		PartDefinition raggio_3 = ruota.addOrReplaceChild("raggio_3", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -2.4871F, 0.0F));

		PartDefinition raggio_4 = ruota.addOrReplaceChild("raggio_4", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -3.2725F, 0.0F));

		PartDefinition raggio_5 = ruota.addOrReplaceChild("raggio_5", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.0579F, 0.0F));

		PartDefinition raggio_6 = ruota.addOrReplaceChild("raggio_6", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -4.8433F, 0.0F));

		PartDefinition raggio_7 = ruota.addOrReplaceChild("raggio_7", CubeListBuilder.create().texOffs(0, 27).addBox(-1.0F, -1.0F, 6.0F, 2.0F, 2.0F, 34.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -5.6287F, 0.0F));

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