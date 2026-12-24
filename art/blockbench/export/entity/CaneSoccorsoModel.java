// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class CaneSoccorsoModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "canesoccorsomodel"), "main");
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

	public CaneSoccorsoModel(ModelPart root) {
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

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -5.0F, -8.0F, 7.0F, 7.0F, 16.0F, new CubeDeformation(0.1F))
		.texOffs(0, 23).addBox(-4.0F, -5.6F, -5.0F, 8.0F, 8.0F, 5.0F, new CubeDeformation(0.2F)), PartPose.offset(0.0F, 13.0F, 0.0F));

		PartDefinition collo = body.addOrReplaceChild("collo", CubeListBuilder.create().texOffs(26, 23).addBox(-2.5F, -4.0F, -4.0F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -3.0F, -7.0F, -0.1745F, 0.0F, 0.0F));

		PartDefinition testa = collo.addOrReplaceChild("testa", CubeListBuilder.create().texOffs(0, 36).addBox(-3.0F, -3.5F, -5.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
		.texOffs(0, 48).addBox(-1.5F, -0.5F, -9.0F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, -2.0F, 0.1745F, 0.0F, 0.0F));

		PartDefinition orecchio_destro = testa.addOrReplaceChild("orecchio_destro", CubeListBuilder.create().texOffs(0, 55).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -3.0F, -1.0F, 0.0F, 0.0F, -0.1047F));

		PartDefinition orecchio_sinistro = testa.addOrReplaceChild("orecchio_sinistro", CubeListBuilder.create().texOffs(0, 55).addBox(-1.0F, -3.0F, -0.5F, 2.0F, 3.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -3.0F, -1.0F, 0.0F, 0.0F, 0.1047F));

		PartDefinition coda = body.addOrReplaceChild("coda", CubeListBuilder.create().texOffs(46, 23).addBox(-1.0F, 0.0F, -0.8F, 2.0F, 9.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -4.0F, 8.0F, 0.6981F, 0.0F, 0.0F));

		PartDefinition zampa_ds = body.addOrReplaceChild("zampa_ds", CubeListBuilder.create().texOffs(54, 23).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 1.6F, -6.0F));

		PartDefinition zampa_dd = body.addOrReplaceChild("zampa_dd", CubeListBuilder.create().texOffs(54, 23).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, 1.6F, -6.0F));

		PartDefinition zampa_ps = body.addOrReplaceChild("zampa_ps", CubeListBuilder.create().texOffs(54, 23).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(-2.0F, 1.6F, 6.0F));

		PartDefinition zampa_pd = body.addOrReplaceChild("zampa_pd", CubeListBuilder.create().texOffs(54, 23).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 10.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offset(2.0F, 1.6F, 6.0F));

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