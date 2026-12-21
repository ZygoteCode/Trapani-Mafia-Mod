// Made with Blockbench MCP headless 1.10.1
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class EscavatoreModel<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "escavatoremodel"), "main");
	private final ModelPart escavatore;
	private final ModelPart torretta;
	private final ModelPart operatore;
	private final ModelPart operatore_braccio_destro;
	private final ModelPart operatore_braccio_sinistro;
	private final ModelPart operatore_coscia_destra;
	private final ModelPart operatore_stinco_destra;
	private final ModelPart operatore_coscia_sinistra;
	private final ModelPart operatore_stinco_sinistra;
	private final ModelPart braccio;
	private final ModelPart avambraccio;
	private final ModelPart benna;

	public EscavatoreModel(ModelPart root) {
		this.escavatore = root.getChild("escavatore");
		this.torretta = this.escavatore.getChild("torretta");
		this.operatore = this.torretta.getChild("operatore");
		this.operatore_braccio_destro = this.operatore.getChild("operatore_braccio_destro");
		this.operatore_braccio_sinistro = this.operatore.getChild("operatore_braccio_sinistro");
		this.operatore_coscia_destra = this.operatore.getChild("operatore_coscia_destra");
		this.operatore_stinco_destra = this.operatore.getChild("operatore_stinco_destra");
		this.operatore_coscia_sinistra = this.operatore.getChild("operatore_coscia_sinistra");
		this.operatore_stinco_sinistra = this.operatore.getChild("operatore_stinco_sinistra");
		this.braccio = this.torretta.getChild("braccio");
		this.avambraccio = this.braccio.getChild("avambraccio");
		this.benna = this.avambraccio.getChild("benna");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition escavatore = partdefinition.addOrReplaceChild("escavatore", CubeListBuilder.create().texOffs(0, 0).addBox(7.0F, -8.0F, -17.0F, 5.0F, 8.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-12.0F, -8.0F, -17.0F, 5.0F, 8.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(0, 42).addBox(-7.0F, -8.0F, -9.0F, 14.0F, 5.0F, 18.0F, new CubeDeformation(0.0F))
		.texOffs(0, 65).addBox(-12.0F, -8.0F, -23.0F, 24.0F, 7.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(0, 74).addBox(5.0F, -5.0F, -21.0F, 2.0F, 2.0F, 13.0F, new CubeDeformation(0.0F))
		.texOffs(30, 74).addBox(-7.0F, -5.0F, -21.0F, 2.0F, 2.0F, 13.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition torretta = escavatore.addOrReplaceChild("torretta", CubeListBuilder.create().texOffs(60, 74).addBox(-5.0F, 0.0F, -5.0F, 10.0F, 1.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(78, 0).addBox(-11.0F, -3.0F, -12.0F, 22.0F, 3.0F, 26.0F, new CubeDeformation(0.0F))
		.texOffs(64, 42).addBox(-11.0F, -13.0F, 4.0F, 22.0F, 10.0F, 9.0F, new CubeDeformation(0.0F))
		.texOffs(100, 74).addBox(-10.0F, -10.0F, 14.0F, 20.0F, 9.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(52, 65).addBox(-9.0F, -18.0F, 7.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(60, 65).addBox(1.0F, -6.0F, 0.0F, 8.0F, 3.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(174, 0).addBox(-1.0F, -28.0F, -11.0F, 12.0F, 25.0F, 15.0F, new CubeDeformation(0.0F))
		.texOffs(248, 74).addBox(8.0F, -12.0F, -9.0F, 1.0F, 9.0F, 1.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, -9.0F, 0.0F));

		PartDefinition operatore = torretta.addOrReplaceChild("operatore", CubeListBuilder.create().texOffs(144, 74).addBox(-4.0F, -9.0F, -2.0F, 8.0F, 9.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(126, 42).addBox(-4.0F, -17.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(168, 74).addBox(-4.0F, -18.0F, -4.0F, 8.0F, 4.0F, 8.0F, new CubeDeformation(0.45F))
		.texOffs(0, 89).addBox(-4.0F, -15.0F, -7.0F, 8.0F, 1.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offset(5.0F, -6.0F, 0.0F));

		PartDefinition operatore_braccio_destro = operatore.addOrReplaceChild("operatore_braccio_destro", CubeListBuilder.create().texOffs(200, 74).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -8.0F, 0.0F, -0.733F, 0.0F, 0.1222F));

		PartDefinition operatore_braccio_sinistro = operatore.addOrReplaceChild("operatore_braccio_sinistro", CubeListBuilder.create().texOffs(212, 74).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, -8.0F, 0.0F, -0.733F, 0.0F, -0.1222F));

		PartDefinition operatore_coscia_destra = operatore.addOrReplaceChild("operatore_coscia_destra", CubeListBuilder.create().texOffs(224, 74).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, -1.0F, 0.0F, 0.1095F, 0.0F, 0.0F));

		PartDefinition operatore_stinco_destra = operatore.addOrReplaceChild("operatore_stinco_destra", CubeListBuilder.create().texOffs(236, 74).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-2.0F, 5.9581F, 0.7648F, -1.9898F, 0.0F, 0.0F));

		PartDefinition operatore_coscia_sinistra = operatore.addOrReplaceChild("operatore_coscia_sinistra", CubeListBuilder.create().texOffs(0, 93).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 7.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, -1.0F, 0.0F, 0.1095F, 0.0F, 0.0F));

		PartDefinition operatore_stinco_sinistra = operatore.addOrReplaceChild("operatore_stinco_sinistra", CubeListBuilder.create().texOffs(0, 103).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.0F, 5.9581F, 0.7648F, -1.9898F, 0.0F, 0.0F));

		PartDefinition braccio = torretta.addOrReplaceChild("braccio", CubeListBuilder.create().texOffs(0, 114).addBox(-2.0F, -3.0F, -32.0F, 4.0F, 6.0F, 34.0F, new CubeDeformation(0.0F))
		.texOffs(158, 42).addBox(-1.0F, -5.0F, -24.0F, 2.0F, 2.0F, 18.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, -5.0F, -10.0F, -0.5236F, 0.0F, 0.0F));

		PartDefinition avambraccio = braccio.addOrReplaceChild("avambraccio", CubeListBuilder.create().texOffs(228, 0).addBox(-2.0F, -3.0F, -2.0F, 4.0F, 28.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(198, 42).addBox(-1.0F, 2.0F, -4.0F, 2.0F, 16.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, -31.0F, 0.2443F, 0.0F, 0.0F));

		PartDefinition benna = avambraccio.addOrReplaceChild("benna", CubeListBuilder.create().texOffs(0, 154).addBox(-5.0F, -1.0F, -4.0F, 10.0F, 11.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(12, 93).addBox(-5.0F, 8.0F, -2.0F, 10.0F, 2.0F, 8.0F, new CubeDeformation(0.0F))
		.texOffs(206, 42).addBox(4.0F, -1.0F, -2.0F, 1.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(222, 42).addBox(-5.0F, -1.0F, -2.0F, 1.0F, 9.0F, 7.0F, new CubeDeformation(0.0F))
		.texOffs(22, 89).addBox(3.0F, 9.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(28, 89).addBox(1.0F, 9.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(34, 89).addBox(-2.0F, 9.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(40, 89).addBox(-4.0F, 9.0F, 6.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 24.0F, 0.0F, 0.3491F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		escavatore.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}