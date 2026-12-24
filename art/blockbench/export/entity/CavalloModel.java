// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CavalloModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "cavallomodel"), "main");
	private final ModelPart body;
	private final ModelPart collo;
	private final ModelPart testa;
	private final ModelPart orecchio_destro;
	private final ModelPart orecchio_sinistro;
	private final ModelPart coda;
	private final ModelPart zampa_ds;
	private final ModelPart zampa_dd;
	private final ModelPart zampa_ps;
	private final ModelPart zampa_pd;

	public CavalloModel(ModelPart root) {
		this.body = root.getChild("body");
		this.collo = this.body.getChild("collo");
		this.testa = this.collo.getChild("testa");
		this.orecchio_destro = this.testa.getChild("orecchio_destro");
		this.orecchio_sinistro = this.testa.getChild("orecchio_sinistro");
		this.coda = this.body.getChild("coda");
		this.zampa_ds = this.body.getChild("zampa_ds");
		this.zampa_dd = this.body.getChild("zampa_dd");
		this.zampa_ps = this.body.getChild("zampa_ps");
		this.zampa_pd = this.body.getChild("zampa_pd");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -5.0F, -11.0F, 10.0F, 10.0F, 22.0F, new CubeDeformation(0.2F))
		.texOffs(0, 32).addBox(-4.0F, -4.5F, -13.0F, 8.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 6.0F, 0.0F));

		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(0, 43).addBox(-2.5F, -12.0F, -4.0F, 5.0F, 14.0F, 7.0F, new CubeDeformation(0.1F))
		.texOffs(24, 43).addBox(-1.0F, -13.0F, 2.6F, 2.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -10.0F, 0.5585F, 0.0F, 0.0F));

		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(32, 43).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 6.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(20, 32).addBox(-2.5F, -1.6F, -11.0F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(0, 64).addBox(-1.5F, -4.0F, -3.0F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -11.0F, -1.0F, -0.4189F, 0.0F, 0.0F));

		PartDefinition orecchio_destro = testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(14, 64).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, -3.0F, 0.5F));

		PartDefinition orecchio_sinistro = testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(14, 64).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, -3.0F, 0.5F));

		PartDefinition coda = body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(60, 43).addBox(-1.5F, 0.0F, -0.5F, 3.0F, 14.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 11.0F, 0.2793F, 0.0F, 0.0F));

		PartDefinition zampa_ds = body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.9F, 4.4F, -8.5F));

		PartDefinition zampa_dd = body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(2.9F, 4.4F, -8.5F));

		PartDefinition zampa_ps = body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.9F, 4.4F, 8.5F));

		PartDefinition zampa_pd = body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(70, 43).addBox(-1.5F, -0.4F, -1.5F, 3.0F, 14.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(2.9F, 4.4F, 8.5F));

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