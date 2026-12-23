// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class GattoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "gattomodel"), "main");
	private final ModelPart body;
	private final ModelPart collo;
	private final ModelPart testa;
	private final ModelPart orecchio_destro;
	private final ModelPart orecchio_sinistro;
	private final ModelPart coda;
	private final ModelPart coda_punta;
	private final ModelPart zampa_ds;
	private final ModelPart zampa_dd;
	private final ModelPart zampa_ps;
	private final ModelPart zampa_pd;

	public GattoModel(ModelPart root) {
		this.body = root.getChild("body");
		this.collo = this.body.getChild("collo");
		this.testa = this.collo.getChild("testa");
		this.orecchio_destro = this.testa.getChild("orecchio_destro");
		this.orecchio_sinistro = this.testa.getChild("orecchio_sinistro");
		this.coda = this.body.getChild("coda");
		this.coda_punta = this.coda.getChild("coda_punta");
		this.zampa_ds = this.body.getChild("zampa_ds");
		this.zampa_dd = this.body.getChild("zampa_dd");
		this.zampa_ps = this.body.getChild("zampa_ps");
		this.zampa_pd = this.body.getChild("zampa_pd");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -6.0F, 6.0F, 5.0F, 12.0F, new CubeDeformation(0.1F))
		.texOffs(0, 17).addBox(-2.0F, -2.0F, -7.0F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 16.0F, 0.0F));

		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create(), PartPose.offset(0.0F, -2.0F, -6.0F));

		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 22).addBox(-3.5F, -3.0F, -4.0F, 7.0F, 5.0F, 5.0F, new CubeDeformation(0.0F))
		.texOffs(10, 17).addBox(-1.5F, 0.0F, -5.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -1.0F, -1.0F));

		PartDefinition orecchio_destro = testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(18, 17).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.2F, -3.0F, -1.5F));

		PartDefinition orecchio_sinistro = testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(18, 17).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(2.2F, -3.0F, -1.5F));

		PartDefinition coda = body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(24, 22).addBox(-0.25F, 0.0F, -0.7F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.25F)), PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, 0.6632F, 0.0F, 0.0F));

		PartDefinition coda_punta = coda.addOrReplaceChild("coda_punta", CubeListBuilder.create().texOffs(28, 22).addBox(-0.25F, -0.4F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.2F)), PartPose.offsetAndRotation(0.0F, 5.6F, -0.2F, 0.3491F, 0.0F, 0.0F));

		PartDefinition zampa_ds = body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(32, 22).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 1.4F, -4.4F));

		PartDefinition zampa_dd = body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(32, 22).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, 1.4F, -4.4F));

		PartDefinition zampa_ps = body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(32, 22).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 1.4F, 4.6F));

		PartDefinition zampa_pd = body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(32, 22).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, 1.4F, 4.6F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}