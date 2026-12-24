// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class FenicotteroGonfiabileModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "fenicotterogonfiabilemodel"), "main");
	private final ModelPart body;
	private final ModelPart ciambella_0;
	private final ModelPart ciambella_1;
	private final ModelPart ciambella_2;
	private final ModelPart ciambella_3;
	private final ModelPart ciambella_4;
	private final ModelPart ciambella_5;
	private final ModelPart ciambella_6;
	private final ModelPart ciambella_7;
	private final ModelPart collo_0;
	private final ModelPart collo_1;
	private final ModelPart collo_2;
	private final ModelPart testa;
	private final ModelPart coda;
	private final ModelPart ala_destra;
	private final ModelPart ala_sinistra;

	public FenicotteroGonfiabileModel(ModelPart root) {
		this.body = root.getChild("body");
		this.ciambella_0 = this.body.getChild("ciambella_0");
		this.ciambella_1 = this.body.getChild("ciambella_1");
		this.ciambella_2 = this.body.getChild("ciambella_2");
		this.ciambella_3 = this.body.getChild("ciambella_3");
		this.ciambella_4 = this.body.getChild("ciambella_4");
		this.ciambella_5 = this.body.getChild("ciambella_5");
		this.ciambella_6 = this.body.getChild("ciambella_6");
		this.ciambella_7 = this.body.getChild("ciambella_7");
		this.collo_0 = this.body.getChild("collo_0");
		this.collo_1 = this.collo_0.getChild("collo_1");
		this.collo_2 = this.collo_1.getChild("collo_2");
		this.testa = this.collo_2.getChild("testa");
		this.coda = this.body.getChild("coda");
		this.ala_destra = this.body.getChild("ala_destra");
		this.ala_sinistra = this.body.getChild("ala_sinistra");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 12).addBox(-6.0F, 0.4F, -6.0F, 12.0F, 1.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 22.0F, 0.0F));

		PartDefinition ciambella_0 = body.addOrReplaceChild("ciambella_0", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, 0.0F));

		PartDefinition ciambella_1 = body.addOrReplaceChild("ciambella_1", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -0.7854F, 0.0F));

		PartDefinition ciambella_2 = body.addOrReplaceChild("ciambella_2", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -1.5708F, 0.0F));

		PartDefinition ciambella_3 = body.addOrReplaceChild("ciambella_3", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -2.3562F, 0.0F));

		PartDefinition ciambella_4 = body.addOrReplaceChild("ciambella_4", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -3.1416F, 0.0F));

		PartDefinition ciambella_5 = body.addOrReplaceChild("ciambella_5", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -3.927F, 0.0F));

		PartDefinition ciambella_6 = body.addOrReplaceChild("ciambella_6", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -4.7124F, 0.0F));

		PartDefinition ciambella_7 = body.addOrReplaceChild("ciambella_7", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -3.0F, 7.0F, 10.0F, 6.0F, 6.0F, new CubeDeformation(0.05F)), PartPose.offsetAndRotation(0.0F, -1.0F, 0.0F, 0.0F, -5.4978F, 0.0F));

		PartDefinition collo_0 = body.addOrReplaceChild("collo_0", CubeListBuilder.create().texOffs(0, 25).addBox(-2.5F, -8.0F, -2.5F, 5.0F, 9.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -10.0F, -0.3142F, 0.0F, 0.0F));

		PartDefinition collo_1 = collo_0.addOrReplaceChild("collo_1", CubeListBuilder.create().texOffs(32, 0).addBox(-2.0F, -7.0F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, 0.5236F, 0.0F, 0.0F));

		PartDefinition collo_2 = collo_1.addOrReplaceChild("collo_2", CubeListBuilder.create().texOffs(48, 0).addBox(-2.0F, -5.0F, -1.6F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.6F, 0.0F, 0.9076F, 0.0F, 0.0F));

		PartDefinition testa = collo_2.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(64, 0).addBox(-2.5F, -2.4F, -4.4F, 5.0F, 5.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 39).addBox(-1.5F, -0.4F, -7.4F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(12, 39).addBox(-1.5F, 1.0F, -8.8F, 3.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.6F, 0.4F, -1.1519F, 0.0F, 0.0F));

		PartDefinition coda = body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(86, 0).addBox(-3.0F, -5.0F, -1.0F, 6.0F, 6.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 12.0F, 0.4887F, 0.0F, 0.0F));

		PartDefinition ala_destra = body.addOrReplaceChild("ala_destra", CubeListBuilder.create().texOffs(48, 12).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, -4.0F, 2.0F, 0.0F, 0.0F, -0.2443F));

		PartDefinition ala_sinistra = body.addOrReplaceChild("ala_sinistra", CubeListBuilder.create().texOffs(48, 12).addBox(-2.0F, -2.0F, -5.0F, 4.0F, 2.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, -4.0F, 2.0F, 0.0F, 0.0F, 0.2443F));

		return LayerDefinition.create(meshdefinition, 128, 128);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}