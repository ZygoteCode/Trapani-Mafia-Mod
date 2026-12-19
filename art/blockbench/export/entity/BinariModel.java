// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class BinariModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "binarimodel"), "main");
	private final ModelPart body;
	private final ModelPart curva_0;
	private final ModelPart curva_1;
	private final ModelPart curva_2;
	private final ModelPart curva_3;
	private final ModelPart curva_4;
	private final ModelPart curva_5;
	private final ModelPart curva_6;
	private final ModelPart curva_7;
	private final ModelPart curva_8;
	private final ModelPart curva_9;
	private final ModelPart curva_10;
	private final ModelPart curva_11;

	public BinariModel(ModelPart root) {
		this.body = root.getChild("body");
		this.curva_0 = this.body.getChild("curva_0");
		this.curva_1 = this.body.getChild("curva_1");
		this.curva_2 = this.body.getChild("curva_2");
		this.curva_3 = this.body.getChild("curva_3");
		this.curva_4 = this.body.getChild("curva_4");
		this.curva_5 = this.body.getChild("curva_5");
		this.curva_6 = this.body.getChild("curva_6");
		this.curva_7 = this.body.getChild("curva_7");
		this.curva_8 = this.body.getChild("curva_8");
		this.curva_9 = this.body.getChild("curva_9");
		this.curva_10 = this.body.getChild("curva_10");
		this.curva_11 = this.body.getChild("curva_11");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-42.6F, -13.0F, -208.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-45.6F, -17.0F, -208.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-42.6F, -13.0F, -156.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-45.6F, -17.0F, -156.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-42.6F, -13.0F, -104.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-45.6F, -17.0F, -104.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-42.6F, -13.0F, -52.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(-45.6F, -17.0F, -52.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -200.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -184.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -168.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -152.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -136.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -120.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -104.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -88.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -72.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -56.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -40.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(-38.6F, -11.0F, -24.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(40.6F, -13.0F, -208.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(37.6F, -17.0F, -208.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(40.6F, -13.0F, -156.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(37.6F, -17.0F, -156.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(40.6F, -13.0F, -104.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(37.6F, -17.0F, -104.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(40.6F, -13.0F, -52.0F, 2.0F, 3.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 55).addBox(37.6F, -17.0F, -52.0F, 8.0F, 4.0F, 52.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -200.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -184.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -168.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -152.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -136.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -120.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -104.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -88.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -72.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -56.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -40.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 111).addBox(44.6F, -11.0F, -24.0F, 3.0F, 5.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition curva_0 = body.addOrReplaceChild("curva_0", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.4399F, 0.0F));

		PartDefinition curva_1 = body.addOrReplaceChild("curva_1", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 1.1781F, 0.0F));

		PartDefinition curva_2 = body.addOrReplaceChild("curva_2", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.9163F, 0.0F));

		PartDefinition curva_3 = body.addOrReplaceChild("curva_3", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.6545F, 0.0F));

		PartDefinition curva_4 = body.addOrReplaceChild("curva_4", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.3927F, 0.0F));

		PartDefinition curva_5 = body.addOrReplaceChild("curva_5", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.1309F, 0.0F));

		PartDefinition curva_6 = body.addOrReplaceChild("curva_6", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.1309F, 0.0F));

		PartDefinition curva_7 = body.addOrReplaceChild("curva_7", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.3927F, 0.0F));

		PartDefinition curva_8 = body.addOrReplaceChild("curva_8", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.6545F, 0.0F));

		PartDefinition curva_9 = body.addOrReplaceChild("curva_9", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -0.9163F, 0.0F));

		PartDefinition curva_10 = body.addOrReplaceChild("curva_10", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.1781F, 0.0F));

		PartDefinition curva_11 = body.addOrReplaceChild("curva_11", CubeListBuilder.create().texOffs(0, 121).addBox(-5.5F, -13.0F, 40.6F, 11.0F, 3.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 126).addBox(-5.5F, -17.0F, 37.6F, 11.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, -1.4399F, 0.0F));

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